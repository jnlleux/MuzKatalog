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
}
