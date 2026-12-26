package kz.student.muzkatalog.data.repository

import kz.student.muzkatalog.data.local.entity.ArtistEntity
import kz.student.muzkatalog.data.local.entity.CatalogTrackEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.mapper.decodeHtml
import kz.student.muzkatalog.data.mapper.localTrackId
import kz.student.muzkatalog.data.mapper.toFreeTrackOrNull
import kz.student.muzkatalog.data.mapper.toTrackEntityOrNull
import kz.student.muzkatalog.data.remote.ItunesApi
import kz.student.muzkatalog.data.remote.JamendoApi
import kz.student.muzkatalog.domain.model.CatalogSection
import kz.student.muzkatalog.domain.model.SearchType

/** Каталогтың бір сұраныспен жүктелетін бөлігі. key базада белгіленеді: үзілсе, қалғанынан жалғасады. */
data class CatalogBatch(
    val key: String,
    val section: CatalogSection,
    val term: String,
    val page: Int = 0,
    /** Берілсе, орындаушының бәрі емес, тек атауы осыған сай ән алынады. */
    val titles: List<String> = emptyList(),
    /** true – term жанр тегі емес, іздеу сөзі. */
    val isSearch: Boolean = false,
    /** Алдыңғы сұраныстан кейінгі үзіліс: сервер шектеп тастамауы үшін. */
    val pauseMs: Long
)

data class CatalogItem(val track: TrackEntity, val info: CatalogTrackEntity)

/** Каталог қайдан толады. Екі іске асырылуы бар, таңдау AppContainer-де. */
interface CatalogSource {
    val batches: List<CatalogBatch>
    suspend fun load(batch: CatalogBatch, now: Long): ApiResult<List<CatalogItem>>

    /** Осы аптаның тренді. Дереккөзде ондай тізім болмаса, бос. */
    suspend fun loadTrending(now: Long): ApiResult<List<CatalogItem>> = ApiResult.Success(emptyList())

    /** Карусельге арналған фотолары бар орындаушылар. */
    suspend fun loadArtists(): ApiResult<List<ArtistEntity>> = ApiResult.Success(emptyList())
}

/** Бірнеше дереккөзді біріктіреді: қазақ эстрадасы iTunes-тен, күй мен терме – YouTube-тан, толық тректер Jamendo-дан. */
class CombinedCatalogSource(
    private val main: CatalogSource,
    private val extra: CatalogSource,
    private val heritage: CatalogSource? = null
) : CatalogSource {
    private val sources = listOfNotNull(heritage, extra, main)

    // Күй мен терме желісіз, бірден жазылады, сондықтан бірінші; чиптерде «Қазақстаннан» кейін тұрады
    override val batches: List<CatalogBatch> = sources.flatMap { it.batches }

    override suspend fun load(batch: CatalogBatch, now: Long): ApiResult<List<CatalogItem>> =
        sources.first { batch in it.batches }.load(batch, now)

    override suspend fun loadTrending(now: Long) = main.loadTrending(now)
    override suspend fun loadArtists() = main.loadArtists()
}

/**
 * Толық тректер: Jamendo-ның ең танымалдары, бір бетте 150. Негізгі 9 жанрдан pages бет, қалған 8 жанрдан
 * бір беттен алынады. Бірнеше жанрға кіретін трек бір рет саналады.
 */
class JamendoCatalogSource(
    private val api: JamendoApi,
    private val clientId: String,
    pages: Int = PAGES
) : CatalogSource {

    override val batches: List<CatalogBatch> = (0 until pages).flatMap { page ->
        val tags = if (page == 0) TAGS + EXTRA_TAGS else TAGS
        tags.map { (section, tag) -> CatalogBatch("jamendo:$tag:$page", section, tag, page, pauseMs = 500L) }
    } + KAZAKH_SEARCHES.map { word ->
        // Jamendo-да қазақ тегі жоқ, сондықтан домбыра мен дала әуендерін сөзбен іздейміз
        CatalogBatch("jamendo:folk-search:$word", CatalogSection.FOLK, word, isSearch = true, pauseMs = 500L)
    }

    override suspend fun load(batch: CatalogBatch, now: Long): ApiResult<List<CatalogItem>> =
        if (batch.isSearch) {
            request("relevance", 0, PAGE_SIZE, null, batch.section, now, query = batch.term)
        } else {
            request("popularity_total", batch.page * PAGE_SIZE, PAGE_SIZE, batch.term, batch.section, now)
        }

    override suspend fun loadTrending(now: Long): ApiResult<List<CatalogItem>> =
        request("popularity_week", 0, TRENDING_SIZE, null, CatalogSection.TRENDING, now)

    /**
     * /artists тізімінің өзінде тректері аз жаңа орындаушылар келеді, сондықтан алдымен танымал
     * тректердің авторларын аламыз, содан кейін солардың фотосын сұраймыз.
     */
    override suspend fun loadArtists(): ApiResult<List<ArtistEntity>> {
        val popular = safeApiCall {
            api.tracks(clientId, query = null, order = "popularity_total", offset = 0, limit = ARTIST_TRACKS)
        }
        val ids = when (popular) {
            is ApiResult.Failure -> return popular
            is ApiResult.Success -> popular.data.results.orEmpty().mapNotNull { it.artistId }.distinct()
        }
        if (ids.isEmpty()) return ApiResult.Success(emptyList())
        val response = when (val result = safeApiCall { api.artists(clientId, ids.joinToString("+")) }) {
            is ApiResult.Failure -> return result
            is ApiResult.Success -> result.data
        }
        if (response.headers?.code != 0) return ApiResult.Failure(AppError.Unknown)
        val artists = response.results.orEmpty()
            .filter { !it.name.isNullOrBlank() && !it.image.isNullOrBlank() }
            .sortedBy { ids.indexOf(it.id) }
            .take(CAROUSEL_SIZE)
            .mapIndexed { index, artist -> ArtistEntity(artist.name.orEmpty().decodeHtml(), artist.image.orEmpty(), index) }
        return ApiResult.Success(artists)
    }

    private suspend fun request(
        order: String, offset: Int, limit: Int, tags: String?, section: CatalogSection, now: Long, query: String? = null
    ): ApiResult<List<CatalogItem>> {
        val result = safeApiCall {
            api.tracks(clientId = clientId, query = query, order = order, offset = offset, limit = limit, tags = tags)
        }
        val response = when (result) {
            is ApiResult.Failure -> return result
            is ApiResult.Success -> result.data
        }
        if (response.headers?.code != 0) return ApiResult.Failure(AppError.Unknown)

        val items = response.results.orEmpty()
            .mapNotNull { it.toFreeTrackOrNull() }
            .filter { it.artworkUrl != null }
            .mapIndexed { index, free ->
                val trackId = localTrackId(free.id)
                CatalogItem(
                    track = TrackEntity(
                        trackId = trackId,
                        name = free.title,
                        artistName = free.artist,
                        albumId = null,
                        albumName = null,
                        artworkUrl = free.artworkUrl,
                        previewUrl = free.audioUrl,
                        durationMs = free.durationMs,
                        trackNumber = null,
                        cachedAt = now
                    ),
                    info = CatalogTrackEntity(
                        trackId = trackId,
                        section = section,
                        position = offset + index,
                        remoteId = free.id,
                        downloadUrl = free.downloadUrl,
                        license = free.license
                    )
                )
            }
        return ApiResult.Success(items)
    }

    companion object {
        const val PAGES = 3
        const val PAGE_SIZE = 150
        const val TRENDING_SIZE = 20
        val KAZAKH_SEARCHES = listOf("kazakh", "kazakhstan")
        private const val ARTIST_TRACKS = 100
        private const val CAROUSEL_SIZE = 20

        val TAGS = listOf(
            CatalogSection.POP to "pop",
            CatalogSection.ROCK to "rock",
            CatalogSection.HIP_HOP to "hiphop",
            CatalogSection.ELECTRONIC to "electronic",
            CatalogSection.JAZZ to "jazz",
            CatalogSection.CLASSICAL to "classical",
            CatalogSection.CHILL to "lounge",
            CatalogSection.FOLK to "folk",
            CatalogSection.SOUNDTRACK to "soundtrack"
        )

        val EXTRA_TAGS = listOf(
            CatalogSection.DANCE to "dance",
            CatalogSection.RNB to "rnb",
            CatalogSection.INDIE to "indie",
            CatalogSection.ACOUSTIC to "acoustic",
            CatalogSection.AMBIENT to "ambient",
            CatalogSection.COUNTRY to "country",
            CatalogSection.REGGAE to "reggae",
            CatalogSection.METAL to "metal"
        )

        val SECTIONS = (TAGS + EXTRA_TAGS).map { it.first }.toSet()
    }
}

/** Jamendo кілті жоқ кезде: белгілі орындаушылардың iTunes-тегі 30 секундтық превьюлері. */
class ItunesCatalogSource(
    private val api: ItunesApi,
    artists: List<Pair<CatalogSection, List<String>>> = ARTISTS
) : CatalogSource {

    override val batches: List<CatalogBatch> = PINNED_SONGS + artists.flatMap { (section, names) ->
        names.map { CatalogBatch("itunes:genre:$it", section, it, pauseMs = PAUSE_MS) }
    }

    override suspend fun load(batch: CatalogBatch, now: Long): ApiResult<List<CatalogItem>> {
        val result = safeApiCall {
            api.search(
                batch.term,
                SearchType.TRACK.apiEntity,
                limit = API_LIMIT,
                attribute = if (batch.titles.isEmpty()) "artistTerm" else null
            )
        }
        val response = when (result) {
            is ApiResult.Failure -> return result
            is ApiResult.Success -> result.data
        }
        val items = response.results.orEmpty()
            .mapNotNull { it.toTrackEntityOrNull(now) }
            .filter { it.artworkUrl != null && it.previewUrl != null }
            .filter { track -> batch.term !in EXACT_NAMES || track.isBy(batch.term) }
            .filter { track -> batch.titles.isEmpty() || batch.titles.any { track.name.contains(it, ignoreCase = true) } }
            // Бір ән бірнеше альбомда қайталанады
            .distinctBy { it.name.lowercase() to it.artistName.lowercase() }
            .take(if (batch.titles.isEmpty()) TRACKS_PER_ARTIST else 1)
            .mapIndexed { index, track ->
                // Арнайы қосылған ән тізімнің басында тұрады
                val position = if (batch.titles.isEmpty()) index else -1
                CatalogItem(track, CatalogTrackEntity(track.trackId, batch.section, position))
            }
        return ApiResult.Success(items)
    }

    /** «Bakr», «Bakr & Orda» – иә, «Abu Bakr» – жоқ. */
    private fun TrackEntity.isBy(name: String): Boolean =
        artistName.split(",", "&", " feat").any { it.trim().equals(name, ignoreCase = true) }

    companion object {
        /** Қысқа есімдер: iTunes ұқсас аттас әншілерді де қайтарады, сондықтан дәл салыстырамыз. */
        private val EXACT_NAMES = setOf("Bakr", "Бакр", "Basta", "Баста", "Rayhon", "Yenlik")

        private const val API_LIMIT = 200

        /** iTunes минутына ~20 сұранысқа рұқсат береді, сондықтан асықпаймыз. */
        private const val PAUSE_MS = 4_000L

        /** Міндетті түрде болуы керек әндер. iTunes-те жоқ болса, жай өткізіп жіберіледі. */
        val PINNED_SONGS = listOf(
            CatalogBatch(
                key = "itunes:song:okinish",
                section = CatalogSection.POP,
                term = "Кайрат Нуртас Өкініш",
                titles = listOf("өкініш", "окиниш", "okinish", "okinis", "ökiniş"),
                pauseMs = PAUSE_MS
            ),
            CatalogBatch(
                key = "itunes:song:okinish-latin",
                section = CatalogSection.POP,
                term = "Kairat Nurtas Okinish",
                titles = listOf("өкініш", "окиниш", "okinish", "okinis", "ökiniş"),
                pauseMs = PAUSE_MS
            )
        )
        const val TRACKS_PER_ARTIST = 95

        /** YouTube кілті жоқ кезде тек осы қазақ әншілері қосылады. */
        val KAZAKH_ARTISTS = setOf(
            "Kairat Nurtas", "Zhanar Dugalova", "Жанар Дугалова", "Dimash Qudaibergen", "Ninety One", "RaiM", "Moldanazar",
            "Sadraddin", "Yenlik", "Skriptonit", "Jah Khalib", "Irina Kairatovna", "Imanbek", "Ulytau"
        )

        /** Елге емес, жанрға бөлінеді: бір жанрда әр елдің әншісі қатар тұрады. */
        val ARTISTS = listOf(
            CatalogSection.POP to listOf(
                "Kairat Nurtas", "Zhanar Dugalova", "Жанар Дугалова", "Bakr", "Бакр", "Billie Eilish", "Dimash Qudaibergen",
                "Ninety One", "Shahzoda", "The Weeknd", "Yulduz Usmonova", "Mirbek Atabekov", "Dua Lipa", "RaiM", "Tarkan",
                "Munisa Rizayeva", "Ed Sheeran", "Zivert", "Moldanazar", "Adele", "Rayhon", "Rihanna", "Sadraddin", "Murat Boz",
                "Bruno Mars", "Polina Gagarina", "Ariana Grande", "Yenlik", "Taylor Swift"
            ),
            CatalogSection.HIP_HOP to listOf(
                "Skriptonit", "Eminem", "Jah Khalib", "Drake", "Irina Kairatovna", "Miyagi", "Kendrick Lamar", "Basta", "Баста",
                "Travis Scott", "Post Malone"
            ),
            CatalogSection.ROCK to listOf(
                "Queen", "Imagine Dragons", "Ulytau", "Linkin Park", "Земфира", "Coldplay", "Nirvana", "Arctic Monkeys"
            ),
            CatalogSection.ELECTRONIC to listOf("Imanbek", "Daft Punk", "David Guetta", "Calvin Harris", "Avicii", "Alan Walker"),
            CatalogSection.RNB to listOf("SZA", "Beyoncé", "Frank Ocean"),
            CatalogSection.LATIN to listOf("Shakira", "Luis Fonsi", "Bad Bunny"),
            CatalogSection.K_POP to listOf("BTS", "BLACKPINK", "Stray Kids", "TWICE"),
            CatalogSection.CLASSICAL to listOf("Ludovico Einaudi", "Hans Zimmer", "Mozart", "Chopin", "Beethoven")
        )
    }
}
