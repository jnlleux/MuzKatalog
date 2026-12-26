package kz.student.muzkatalog.data.repository

import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.local.dao.CatalogDao
import kz.student.muzkatalog.data.local.entity.ArtistCover
import kz.student.muzkatalog.data.local.entity.ArtistEntity
import kz.student.muzkatalog.data.local.entity.CatalogBatchEntity
import kz.student.muzkatalog.data.local.entity.CatalogTrackEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.local.entity.TrendingTrackEntity
import kz.student.muzkatalog.data.mapper.toFreeTrackOrNull
import kz.student.muzkatalog.data.mapper.toThumbnail
import kz.student.muzkatalog.data.remote.dto.ItunesItemDto
import kz.student.muzkatalog.data.remote.dto.ItunesResponseDto
import kz.student.muzkatalog.data.remote.dto.JamendoArtistDto
import kz.student.muzkatalog.data.remote.dto.JamendoHeadersDto
import kz.student.muzkatalog.data.remote.dto.JamendoResponseDto
import kz.student.muzkatalog.data.remote.dto.JamendoTrackDto
import kz.student.muzkatalog.domain.model.CatalogSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class CatalogRepositoryTest {

    private class FakeCatalogDao : CatalogDao {
        private val tracks = MutableStateFlow<Map<Long, TrackEntity>>(emptyMap())
        private val items = MutableStateFlow<Map<Long, CatalogTrackEntity>>(emptyMap())
        private val batches = MutableStateFlow<List<String>>(emptyList())

        private fun select(filter: (CatalogTrackEntity) -> Boolean) = items.map { all ->
            all.values.filter(filter).sortedWith(compareBy({ it.position }, { it.trackId }))
                .map { tracks.value.getValue(it.trackId) }
        }

        override fun observeAll(): Flow<List<TrackEntity>> = select { true }
        override fun observeSection(section: CatalogSection): Flow<List<TrackEntity>> = select { it.section == section }
        override fun observeLoadedBatches(): Flow<List<String>> = batches
        override suspend fun findInfo(trackId: Long) = items.value[trackId]
        override suspend fun findTrack(trackId: Long) = tracks.value[trackId]
        override suspend fun insertTracks(tracks: List<TrackEntity>) {
            this.tracks.value += tracks.associateBy { it.trackId }
        }

        override suspend fun insertItems(items: List<CatalogTrackEntity>) {
            this.items.value = items.associateBy { it.trackId } + this.items.value
        }

        override suspend fun insertBatch(batch: CatalogBatchEntity) {
            batches.value += batch.batchKey
        }

        override suspend fun deleteItems() {
            items.value = emptyMap()
        }

        override suspend fun deleteBatches() {
            batches.value = emptyList()
        }

        private val trending = MutableStateFlow<List<TrendingTrackEntity>>(emptyList())
        private val artists = MutableStateFlow<List<ArtistEntity>>(emptyList())
        override fun observeTrending(): Flow<List<TrackEntity>> =
            trending.map { list -> list.sortedBy { it.position }.map { tracks.value.getValue(it.trackId) } }

        override suspend fun trendingLoadedAt(): Long? = trending.value.maxOfOrNull { it.loadedAt }
        override fun observeArtists(): Flow<List<ArtistEntity>> = artists
        override fun observeArtistCovers(): Flow<List<ArtistCover>> = select { it.remoteId == null }
            .map { list -> list.map { ArtistCover(it.artistName, it.artworkUrl) }.distinctBy { it.name } }

        override suspend fun insertTrending(items: List<TrendingTrackEntity>) {
            trending.value += items
        }

        override suspend fun insertArtists(artists: List<ArtistEntity>) {
            this.artists.value += artists
        }

        override suspend fun deleteTrending() {
            trending.value = emptyList()
        }

        override suspend fun deleteArtists() {
            artists.value = emptyList()
        }
    }

    private val dao = FakeCatalogDao()
    private val jamendo = FakeJamendoApi()
    private val itunes = FakeItunesApi()
    private val full = CatalogRepositoryImpl(JamendoCatalogSource(jamendo, "key"), dao, now = { 1L })
    private val previews = CatalogRepositoryImpl(ItunesCatalogSource(itunes), dao, now = { 1L })

    private fun song(id: String, allowed: Boolean = true, image: String? = "https://img?width=600") = JamendoTrackDto(
        id, "Ән $id", "Орындаушы", image, "https://stream/$id", "https://file/$id", allowed, null, 215L
    )

    private fun page(songs: List<JamendoTrackDto>) = JamendoResponseDto(JamendoHeadersDto(0), songs)

    @Test
    fun `кілт бар болса, каталогта 4500-ден көп толық трек болады`() = runTest {
        // Әр бетте 150 трек, оның 20-сы басқа жанрда да бар
        jamendo.byTag = { tag, offset ->
            page(List(150) { i -> if (i < 20) song("common-$offset-$i") else song("$tag-$offset-$i") })
        }
        assertEquals(RefreshResult.Success, full.fill())

        val tracks = full.observeTracks(null).first()
        assertTrue("${tracks.size}", tracks.size in 4_500..4_800)
        assertTrue(tracks.all { it.isFullTrack && it.artworkUrl != null && it.durationText == "3:35" })
        assertTrue(full.observeProgress().first().isComplete)
    }

    @Test
    fun `рұқсаты бар трек қана жүктеледі`() = runTest {
        jamendo.byTag = { tag, offset ->
            page(if (tag == "pop" && offset == 0) listOf(song("1"), song("2", allowed = false), song("3", image = "")) else emptyList())
        }
        full.fill()
        val (first, second) = full.observeTracks(CatalogSection.POP).first()

        assertEquals("https://file/1", full.findFreeTrack(first.id)?.downloadUrl)
        assertNull(full.findFreeTrack(second.id)?.downloadUrl)
        assertEquals(2, full.observeTracks(null).first().size)
    }

    @Test
    fun `кілт кейін қосылса, превьюлердің орнын толық тректер басады`() = runTest {
        itunes.response = ItunesResponseDto(
            1,
            listOf(
                ItunesItemDto(
                    "track", 5L, 1L, 1L, "Ән", "Альбом", "Орындаушы", "https://img", "https://a", 1L, 1, 1, null, null
                )
            )
        )
        previews.fill()
        assertEquals(listOf(false), previews.observeTracks(null).first().map { it.isFullTrack })
        assertNull(previews.findFreeTrack(5L))

        jamendo.byTag = { _, _ -> page(listOf(song("1"))) }
        full.fill()
        assertEquals(listOf(true), full.observeTracks(null).first().map { it.isFullTrack })
    }

    @Test
    fun `интернет үзілсе, қалған жерінен жалғасады`() = runTest {
        var calls = 0
        jamendo.byTag = { _, _ -> if (++calls == 5) throw IOException("offline") else page(emptyList()) }
        assertEquals(RefreshResult.Error(AppError.NoInternet), full.fill())
        assertEquals(4, full.observeProgress().first().loaded)

        full.fill()
        val total = JamendoCatalogSource.PAGES * JamendoCatalogSource.TAGS.size + JamendoCatalogSource.EXTRA_TAGS.size // іздеу бөліктерінде тег жоқ
        assertEquals(total + 1, calls)
        full.fill()
        assertEquals(total + 1, calls)
    }

    @Test
    fun `кілт қате болса, каталог бос деп белгіленбейді`() = runTest {
        jamendo.byTag = { _, _ -> JamendoResponseDto(JamendoHeadersDto(5), emptyList()) }
        assertEquals(RefreshResult.Error(AppError.Unknown), full.fill())
        assertEquals(0, full.observeProgress().first().loaded)
    }

    private fun itunesSong(id: Long, name: String, artist: String) = ItunesItemDto(
        "track", id, 1L, 1L, name, "Альбом", artist, "https://img", "https://a", 1L, 1, 1, null, null
    )

    @Test
    fun `Өкініш әні тізімнің басында, белгілі әншілер толық тректермен бір жанрда`() = runTest {
        val hits = listOf(itunesSong(1, "Басқа ән", "Kairat Nurtas"), itunesSong(2, "Өкініш", "Kairat Nurtas"))
        itunes.responsesByTerm["Кайрат Нуртас Өкініш"] = ItunesResponseDto(2, hits)
        itunes.responsesByTerm["Kairat Nurtas"] = ItunesResponseDto(2, hits)
        jamendo.byTag = { tag, offset -> page(if (tag == "pop" && offset == 0) listOf(song("1")) else emptyList()) }
        jamendo.bySearch = page(emptyList())
        jamendo.artists = listOf(JamendoArtistDto("9", "Lina &amp; Co", "https://photo"), JamendoArtistDto("8", "Фотосыз", ""),
            JamendoArtistDto("7", "Танымал емес", "https://photo"))
        jamendo.response = page(listOf(song("trend").copy(artistId = "9"), song("trend2").copy(artistId = "8")))
        val source = CombinedCatalogSource(
            JamendoCatalogSource(jamendo, "key"),
            ItunesCatalogSource(itunes, listOf(CatalogSection.POP to listOf("Kairat Nurtas")))
        )
        val combined = CatalogRepositoryImpl(source, dao, now = { 1L })
        assertEquals(RefreshResult.Success, combined.fill())

        val pop = combined.observeTracks(CatalogSection.POP).first()
        assertEquals(setOf("Өкініш", "Басқа ән", "Ән 1"), pop.map { it.name }.toSet())
        assertEquals("Өкініш", pop.first().name)
        // YouTube өшірілсе, 30 секундтық әндер мен олардың әншілері мүлде көрінбейді
        val fullOnly = CatalogRepositoryImpl(source, dao, showsYoutube = flowOf(false), now = { 1L })
        assertEquals(listOf("Ән 1", "Ән trend", "Ән trend2"), fullOnly.observeTracks(null).first().map { it.name })
        assertEquals(listOf("Ән 1"), fullOnly.observeTracks(CatalogSection.POP).first().map { it.name })
        assertEquals(listOf("Lina & Co"), fullOnly.observeArtists().first().map { it.name })
        assertEquals(listOf("Ән trend", "Ән trend2"), combined.observeTrending().first().map { it.name })
        assertEquals(listOf("Kairat Nurtas", "Lina & Co"), combined.observeArtists().first().map { it.name })
        assertTrue(CatalogSection.TRENDING !in combined.sections)
    }

    @Test
    fun `Бакр іздегенде аттас әншілер кірмейді`() = runTest {
        itunes.responsesByTerm["Bakr"] = ItunesResponseDto(
            3, listOf(itunesSong(1, "За любовь", "Bakr"), itunesSong(2, "Дуэт", "Bakr & Orda"), itunesSong(3, "Нашид", "Abu Bakr"))
        )
        val repository = CatalogRepositoryImpl(
            ItunesCatalogSource(itunes, listOf(CatalogSection.POP to listOf("Bakr"))), dao, now = { 1L }
        )
        repository.fill()
        assertEquals(setOf("Bakr", "Bakr & Orda"), repository.observeTracks(CatalogSection.POP).first().map { it.artistName }.toSet())
    }

    /** 2026-12-22 күні Jamendo-дан келген нақты жауаптың қысқартылған түрі. */
    @Test
    fun `Jamendo-ның нақты жауабы дұрыс оқылады`() {
        val json = """{"headers":{"status":"success","code":0,"error_message":"","warnings":"","results_count":1},
            "results":[{"id":"1932670","name":"RED LIGHT","duration":190,"artist_id":"510867",
            "artist_name":"Egor &amp; Co","license_ccurl":"http://creativecommons.org/licenses/by-nc-nd/3.0/",
            "audio":"https://prod-1.storage.jamendo.com/?trackid=1932670&format=mp32",
            "audiodownload":"https://prod-1.storage.jamendo.com/download/track/1932670/mp32/","lyrics":"",
            "image":"https://usercontent.jamendo.com?type=album&id=477294&width=600&trackid=1932670",
            "audiodownload_allowed":true}]}"""
        val track = Gson().fromJson(json, JamendoResponseDto::class.java).results!!.single().toFreeTrackOrNull()!!

        assertEquals("Egor & Co", track.artist)
        assertEquals(190_000L, track.durationMs)
        assertEquals("https://prod-1.storage.jamendo.com/download/track/1932670/mp32/", track.downloadUrl)
        assertTrue(track.artworkUrl!!.toThumbnail().contains("width=300"))
    }

    @Test
    fun `домбыра әуендері Қазақстан бөліміне толық түседі`() = runTest {
        jamendo.byTag = { _, _ -> page(emptyList()) }
        jamendo.bySearch = page(listOf(song("dombyra")))
        full.fill()

        assertTrue(("kazakh" to "relevance") in jamendo.queries)
        assertEquals(listOf(true), full.observeTracks(CatalogSection.FOLK).first().map { it.isFullTrack })
    }
}
