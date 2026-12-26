package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.local.dao.MusicDao
import kz.student.muzkatalog.data.local.entity.SearchResultEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.mapper.latinVariants
import kz.student.muzkatalog.data.mapper.normalizeQuery
import kz.student.muzkatalog.data.mapper.toAlbum
import kz.student.muzkatalog.data.mapper.toAlbumEntityOrNull
import kz.student.muzkatalog.data.mapper.toTrack
import kz.student.muzkatalog.data.mapper.toTrackEntityOrNull
import kz.student.muzkatalog.data.remote.ItunesApi
import kz.student.muzkatalog.data.remote.dto.ItunesItemDto
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.SearchType
import kz.student.muzkatalog.domain.model.Track

/**
 * Каталог деректері. Ереже: observe* тек Room-нан оқиды,
 * refresh* тек желіден алып, Room-ға жазады.
 */
interface MusicRepository {
    fun observeTracks(query: String): Flow<List<Track>>
    fun observeAlbums(query: String): Flow<List<Album>>
    suspend fun refreshSearch(query: String, type: SearchType): RefreshResult

    fun observeAlbum(albumId: Long): Flow<Album?>
    fun observeAlbumTracks(albumId: Long): Flow<List<Track>>
    suspend fun refreshAlbum(albumId: Long): RefreshResult

    /** Берілген уақыттан ескі кэшті өшіреді, өшкен жол санын қайтарады. */
    suspend fun clearOldCache(olderThan: Long): Int
}

class MusicRepositoryImpl(
    private val api: ItunesApi,
    private val dao: MusicDao,
    private val now: () -> Long = System::currentTimeMillis
) : MusicRepository {

    override fun observeTracks(query: String): Flow<List<Track>> =
        dao.observeTracksForQuery(query.normalizeQuery())
            .map { list -> list.map { it.toTrack() } }

    override fun observeAlbums(query: String): Flow<List<Album>> =
        dao.observeAlbumsForQuery(query.normalizeQuery())
            .map { list -> list.map { it.toAlbum() } }

    override suspend fun refreshSearch(query: String, type: SearchType): RefreshResult {
        val normalized = query.normalizeQuery()
        if (normalized.isEmpty()) return RefreshResult.Empty

        val items = when (val result = searchWithLatin(normalized, type)) {
            is ApiResult.Failure -> {
                if (type == SearchType.TRACK) searchInDatabase(normalized)
                return RefreshResult.Error(result.error)
            }
            is ApiResult.Success -> result.data
        }
        val time = now()

        val savedIds = when (type) {
            SearchType.TRACK -> {
                val tracks = items.mapNotNull { it.toTrackEntityOrNull(time) }
                // Каталогта толық нұсқасы барлар бірінші тұрады, содан кейін iTunes превьюлері
                val ids = findInDatabase(normalized) { it.trackId < 0 }.take(FULL_LIMIT) + tracks.map { it.trackId }
                dao.saveTrackSearch(normalized, tracks, searchRows(normalized, type, ids, time))
                ids.size
            }
            SearchType.ALBUM -> {
                val albums = items.mapNotNull { it.toAlbumEntityOrNull(time) }
                dao.saveAlbumSearch(normalized, albums, searchRows(normalized, type, albums.map { it.albumId }, time))
                albums.size
            }
        }
        return if (savedIds == 0) RefreshResult.Empty else RefreshResult.Success
    }

    /**
     * Интернет жоқ әрі бұл сөз бұрын ізделмеген: базадағы тректерден (каталогтың ~3500 трегінен) табамыз.
     * Нәтиже кәдімгі іздеу сияқты жазылады да, интернет қосылғанда жаңарады.
     * SQLite-тың LIKE-і кирилл әріптің үлкен-кішісін ажырата алмайды, сондықтан Kotlin-де салыстырамыз.
     */
    private suspend fun searchInDatabase(query: String) {
        if (dao.observeTracksForQuery(query).first().isNotEmpty()) return
        val ids = findInDatabase(query) { true }.take(LOCAL_LIMIT)
        dao.replaceSearchResults(query, SearchType.TRACK, searchRows(query, SearchType.TRACK, ids, now()))
    }

    private suspend fun findInDatabase(query: String, accept: (TrackEntity) -> Boolean): List<Long> {
        val words = listOf(query) + query.latinVariants()
        return dao.allTracks()
            .filter { track ->
                accept(track) && words.any { "${track.artistName} ${track.name}".contains(it, ignoreCase = true) }
            }
            .map { it.trackId }
    }

    /**
     * «Димаш» деп іздегенде нәтиже аз болса, «dimash» деп те сұраймыз.
     * Бәрі бастапқы сөзбен сақталады, сондықтан офлайнда да қазақша табылады.
     */
    private suspend fun searchWithLatin(query: String, type: SearchType): ApiResult<List<ItunesItemDto>> {
        val first = when (val result = safeApiCall { api.search(query, type.apiEntity) }) {
            is ApiResult.Failure -> return result
            is ApiResult.Success -> result.data.results.orEmpty()
        }
        var found = first
        for (variant in query.latinVariants()) {
            if (found.size >= ENOUGH_RESULTS) break
            // Қосымша сұраныс сәтсіз болса, бірінші нәтиже бәрібір көрсетіледі
            val more = safeApiCall { api.search(variant, type.apiEntity) }
            if (more is ApiResult.Success) found = found + more.data.results.orEmpty()
        }
        return ApiResult.Success(
            found.distinctBy { if (type == SearchType.TRACK) it.trackId else it.collectionId }
        )
    }

    override fun observeAlbum(albumId: Long): Flow<Album?> =
        dao.observeAlbum(albumId).map { it?.toAlbum() }

    override fun observeAlbumTracks(albumId: Long): Flow<List<Track>> =
        dao.observeAlbumTracks(albumId).map { list -> list.map { it.toTrack() } }

    override suspend fun refreshAlbum(albumId: Long): RefreshResult {
        val response = when (val result = safeApiCall { api.albumTracks(albumId) }) {
            is ApiResult.Failure -> return RefreshResult.Error(result.error)
            is ApiResult.Success -> result.data
        }

        val time = now()
        val items = response.results.orEmpty()
        // lookup жауабында алдымен альбомның өзі, содан кейін тректері келеді
        val album = items.firstNotNullOfOrNull { it.toAlbumEntityOrNull(time) }
        val tracks = items.mapNotNull { it.toTrackEntityOrNull(time) }

        dao.saveAlbumWithTracks(album, tracks)
        return if (album == null && tracks.isEmpty()) RefreshResult.Empty else RefreshResult.Success
    }

    override suspend fun clearOldCache(olderThan: Long): Int =
        dao.deleteOldCache(olderThan)

    private fun searchRows(query: String, type: SearchType, ids: List<Long>, time: Long) =
        ids.mapIndexed { index, id ->
            SearchResultEntity(query = query, type = type, itemId = id, position = index, cachedAt = time)
        }

    private companion object {
        /** Осыншама табылса, латынша қайта іздемейміз: iTunes минутына ~20 сұранысқа рұқсат береді. */
        const val ENOUGH_RESULTS = 10
        const val LOCAL_LIMIT = 100
        const val FULL_LIMIT = 30
    }
}
