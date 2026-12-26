package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.remote.dto.ItunesItemDto
import kz.student.muzkatalog.data.remote.dto.ItunesResponseDto
import kz.student.muzkatalog.domain.model.SearchType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class MusicRepositoryTest {

    private val api = FakeItunesApi()
    private val dao = FakeMusicDao()
    private val repository = MusicRepositoryImpl(api, dao, now = { 1_000L })

    private fun trackDto(id: Long, name: String) = ItunesItemDto(
        wrapperType = "track", trackId = id, collectionId = 10L, artistId = 1L,
        trackName = name, collectionName = "Альбом", artistName = "Орындаушы",
        artworkUrl100 = null, previewUrl = null, trackTimeMillis = 180_000L,
        trackNumber = 1, trackCount = null, releaseDate = null, primaryGenreName = null
    )

    @Test
    fun `сәтті іздеу Room-ға жазылады және ретімен оқылады`() = runTest {
        api.response = ItunesResponseDto(2, listOf(trackDto(1, "Бірінші"), trackDto(2, "Екінші")))

        val result = repository.refreshSearch("  Dimash ", SearchType.TRACK)

        assertEquals(RefreshResult.Success, result)
        // Іздеу сөзі бір қалыпқа келтірілгендіктен, "dimash" деп те табылады
        val saved = repository.observeTracks("dimash").first()
        assertEquals(listOf("Бірінші", "Екінші"), saved.map { it.name })
    }

    @Test
    fun `бос жауап Empty қайтарады`() = runTest {
        api.response = ItunesResponseDto(0, emptyList())

        assertEquals(RefreshResult.Empty, repository.refreshSearch("xyz", SearchType.TRACK))
    }

    @Test
    fun `интернет жоқ болса кэш сақталып қалады`() = runTest {
        // Алдымен интернет бар кезде іздейміз
        api.response = ItunesResponseDto(1, listOf(trackDto(1, "Кэштегі ән")))
        repository.refreshSearch("dimash", SearchType.TRACK)

        // Енді интернет өшті
        api.error = IOException("offline")
        val result = repository.refreshSearch("dimash", SearchType.TRACK)

        assertEquals(RefreshResult.Error(AppError.NoInternet), result)
        assertEquals("Кэштегі ән", repository.observeTracks("dimash").first().single().name)
    }

    @Test
    fun `бос іздеу сөзі желіге бармайды`() = runTest {
        api.error = IllegalStateException("желіге бармауы керек еді")

        assertEquals(RefreshResult.Empty, repository.refreshSearch("   ", SearchType.TRACK))
    }

    @Test
    fun `альбом тректері lookup-тан сақталады`() = runTest {
        val albumDto = trackDto(0, "").copy(wrapperType = "collection", collectionName = "Альбом", trackCount = 2)
        api.response = ItunesResponseDto(3, listOf(albumDto, trackDto(1, "А"), trackDto(2, "Б")))

        val result = repository.refreshAlbum(10L)

        assertEquals(RefreshResult.Success, result)
        assertEquals("Альбом", repository.observeAlbum(10L).first()?.name)
        assertEquals(2, repository.observeAlbumTracks(10L).first().size)
        assertTrue(dao.albums.value.containsKey(10L))
    }

    @Test
    fun `ескі кэш тазаланады, жаңасы қалады`() = runTest {
        // Репозиторий cachedAt = 1000 деп сақтайды
        val albumDto = trackDto(0, "").copy(wrapperType = "collection")
        api.response = ItunesResponseDto(2, listOf(albumDto, trackDto(1, "А")))
        repository.refreshAlbum(10L)
        repository.refreshSearch("dimash", SearchType.TRACK)

        // Шек cachedAt-қа тең: дерек әлі ескі емес
        assertEquals(0, repository.clearOldCache(olderThan = 1_000L))
        // Бір іздеу жолы + бір трек + бір альбом
        assertEquals(3, repository.clearOldCache(olderThan = 1_001L))
        assertTrue(repository.observeTracks("dimash").first().isEmpty())
        assertTrue(dao.albums.value.isEmpty())
    }

    @Test
    fun `қазақша сөз латынша да ізделіп, өз сөзімен сақталады`() = runTest {
        api.responsesByTerm["димаш"] = ItunesResponseDto(1, listOf(trackDto(1, "Қазақша")))
        api.responsesByTerm["dimash"] = ItunesResponseDto(2, listOf(trackDto(1, "Қазақша"), trackDto(2, "SOS")))

        repository.refreshSearch("Димаш", SearchType.TRACK)

        assertEquals(listOf("димаш", "dimash"), api.searchedTerms)
        assertEquals(listOf("Қазақша", "SOS"), repository.observeTracks("Димаш").first().map { it.name })
    }

    @Test
    fun `нәтиже жеткілікті болса, артық сұраныс кетпейді`() = runTest {
        api.response = ItunesResponseDto(10, List(10) { trackDto(it + 1L, "Ән $it") })
        repository.refreshSearch("Димаш", SearchType.TRACK)
        assertEquals(listOf("димаш"), api.searchedTerms)
    }

    @Test
    fun `интернетсіз жаңа сөз базадағы тректерден ізделеді, қазақша да`() = runTest {
        api.response = ItunesResponseDto(1, listOf(trackDto(1, "SOS").copy(artistName = "Dimash")))
        repository.refreshSearch("басқа сөз", SearchType.TRACK)
        api.error = IOException("offline")

        assertEquals(RefreshResult.Error(AppError.NoInternet), repository.refreshSearch("Димаш", SearchType.TRACK))
        assertEquals("SOS", repository.observeTracks("Димаш").first().single().name)
        repository.refreshSearch("жоқ нәрсе", SearchType.TRACK)
        assertTrue(repository.observeTracks("жоқ нәрсе").first().isEmpty())
    }
}
