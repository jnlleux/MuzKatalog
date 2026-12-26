package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.remote.dto.JamendoHeadersDto
import kz.student.muzkatalog.data.remote.dto.JamendoResponseDto
import kz.student.muzkatalog.data.remote.dto.JamendoTrackDto
import kz.student.muzkatalog.domain.model.DownloadStatus
import kz.student.muzkatalog.domain.model.FreeTrack
import kz.student.muzkatalog.testutil.FakeSessionStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRepositoryTest {

    private val api = FakeJamendoApi()
    private val dao = FakeSavedTrackDao()
    private val storage = FakeAudioStorage()
    private val session = FakeSessionStore(userId = 1L)

    private fun TestScope.repository() =
        LibraryRepositoryImpl(api, "key", dao, storage, session, scope = this, now = { 1L })

    private val track = FreeTrack("77", "Calm", "Artist", null, "https://a", "https://d", "CC BY 3.0", 90_000L)

    private fun dto(id: String, allowed: Boolean = true) = JamendoTrackDto(
        id, "Трек $id", "Орындаушы", "", "https://stream/$id", "https://file/$id", allowed,
        "http://creativecommons.org/licenses/by-nc-nd/3.0/", 90L
    )

    @Test
    fun `жүктелген трек телефондағы файлдан ойнайды`() = runTest {
        val repository = repository()
        repository.download(track)
        assertEquals(DownloadStatus.IN_PROGRESS, repository.downloads.value["77"])
        advanceUntilIdle()

        val saved = repository.observeSaved().first().single()
        assertEquals("/music/file1", saved.track.previewUrl)
        assertEquals("1:30", saved.track.durationText)
        assertTrue(repository.downloads.value.isEmpty())
    }

    @Test
    fun `интернетсіз жүктеу FAILED болады, қайталауға болады`() = runTest {
        val repository = repository()
        storage.isOffline = true
        repository.download(track)
        advanceUntilIdle()
        assertEquals(DownloadStatus.FAILED, repository.downloads.value["77"])

        storage.isOffline = false
        repository.download(track)
        advanceUntilIdle()
        assertEquals(1, repository.observeSaved().first().size)
    }

    @Test
    fun `қайта жүктеу көшірме қалдырмайды`() = runTest {
        val repository = repository()
        repeat(2) {
            repository.download(track)
            advanceUntilIdle()
        }
        assertEquals(1, dao.rows.value.size)
        assertEquals(setOf("file1"), storage.files)
    }

    @Test
    fun `рұқсатсыз трек жүктелмейді`() = runTest {
        val repository = repository()
        repository.download(track.copy(downloadUrl = null))
        advanceUntilIdle()
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `өшіргенде файл да өшеді`() = runTest {
        val repository = repository()
        assertTrue(repository.import("content://song"))
        repository.delete(repository.observeSaved().first().single().id)

        assertTrue(storage.files.isEmpty())
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `аудио емес файл қосылмайды`() = runTest {
        storage.imported = { null }
        assertFalse(repository().import("content://photo"))
    }

    @Test
    fun `басқа аккаунттың музыкасы көрінбейді`() = runTest {
        val repository = repository()
        repository.import("content://song")
        session.login(2L)
        assertTrue(repository.observeSaved().first().isEmpty())
    }

    @Test
    fun `бос сөз танымал тректерді, қазақша сөз аудармасын сұрайды`() = runTest {
        val repository = repository()
        repository.search("  ", 0)
        repository.search("Тыныш фортепиано", 0)

        assertEquals(listOf(null to "popularity_month", "calm piano" to "relevance"), api.queries)
    }

    @Test
    fun `толық бет келсе жалғасы бар, рұқсат пен лицензия оқылады`() = runTest {
        val repository = repository()
        val size = LibraryRepositoryImpl.PAGE_SIZE
        api.response = JamendoResponseDto(JamendoHeadersDto(0), List(size) { dto("$it", allowed = it != 0) })

        val page = (repository.search("rock", 0) as ApiResult.Success).data

        assertEquals(size, page.nextOffset)
        assertNull(page.tracks[0].downloadUrl)
        assertEquals("https://file/1", page.tracks[1].downloadUrl)
        assertEquals("CC BY-NC-ND 3.0", page.tracks[1].license)
        assertEquals(90_000L, page.tracks[1].durationMs)
    }

    @Test
    fun `Jamendo қатесі HTTP 200 болса да қате болып саналады`() = runTest {
        api.response = JamendoResponseDto(JamendoHeadersDto(5), emptyList())
        assertEquals(ApiResult.Failure(AppError.Unknown), repository().search("rock", 0))
    }

    @Test
    fun `мұқаба да телефонға сақталады, болмаса сілтемесі қалады`() = runTest {
        val repository = repository()
        storage.cover = "/music/file1.jpg"
        repository.download(track.copy(artworkUrl = "https://img/1"))
        advanceUntilIdle()
        storage.cover = null
        repository.download(track.copy(id = "78", artworkUrl = "https://img/2"))
        advanceUntilIdle()

        val covers = repository.observeSaved().first().associate { it.remoteId to it.track.artworkUrl }
        assertEquals(mapOf("77" to "/music/file1.jpg", "78" to "https://img/2"), covers)
    }
}
