package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.auth.PasswordHasher
import kz.student.muzkatalog.data.local.entity.SavedTrackEntity
import kz.student.muzkatalog.testutil.FakeSessionStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAuthRepositoryTest {

    private val session = FakeSessionStore()
    private val savedTracks = FakeSavedTrackDao()
    private val users = FakeUserDao(savedTracks)
    private val storage = FakeAudioStorage()
    private val repository =
        LocalAuthRepository(users, storage, session, PasswordHasher(iterations = 1_000), now = { 1L })

    @Test
    fun `тіркелген адам бірден кіреді, құпия сөзі ашық сақталмайды`() = runTest {
        assertEquals(AuthResult.Success, repository.register(" Айгерім ", " Aigerim@Mail.KZ ", "12345678"))

        val user = repository.currentUser.first()
        assertEquals("Айгерім", user?.name)
        assertEquals("aigerim@mail.kz", user?.email)
        assertFalse(users.users.value.single().passwordHash.contains("12345678"))
        // Ескі «иесіз» плейлисттер осы адамға берілді
        assertEquals(listOf(1L), users.claimedBy)
    }

    @Test
    fun `бір поштамен екі рет тіркелуге болмайды`() = runTest {
        repository.register("А", "a@mail.kz", "12345678")
        assertEquals(AuthResult.EmailTaken, repository.register("Б", "A@mail.kz", "87654321"))
    }

    @Test
    fun `қате құпия сөз бен белгісіз пошта бірдей жауап береді`() = runTest {
        repository.register("А", "a@mail.kz", "12345678")
        repository.logout()

        assertEquals(AuthResult.InvalidCredentials, repository.login("a@mail.kz", "қате-сөз"))
        assertEquals(AuthResult.InvalidCredentials, repository.login("b@mail.kz", "12345678"))
        assertNull(session.currentUserId.value)
        assertEquals(AuthResult.Success, repository.login("A@mail.kz", "12345678"))
    }

    @Test
    fun `құпия сөзді өзгерткен соң тек жаңасы жұмыс істейді`() = runTest {
        repository.register("А", "a@mail.kz", "12345678")

        assertEquals(AuthResult.InvalidCredentials, repository.changePassword("қате-сөз", "жаңа-сөз-1"))
        assertEquals(AuthResult.Success, repository.changePassword("12345678", "жаңа-сөз-1"))
        assertEquals(AuthResult.InvalidCredentials, repository.login("a@mail.kz", "12345678"))
        assertEquals(AuthResult.Success, repository.login("a@mail.kz", "жаңа-сөз-1"))
    }

    @Test
    fun `аккаунт өшкенде оның файлдары да өшеді, басқанікі қалады`() = runTest {
        repository.register("А", "a@mail.kz", "12345678")
        fun saved(userId: Long, file: String) =
            SavedTrackEntity(0, userId, file, "Ән", "", null, null, null, file, 1L)
        savedTracks.insert(saved(1L, "own"))
        savedTracks.insert(saved(2L, "other"))
        storage.files += listOf("own", "other")

        assertEquals(AuthResult.InvalidCredentials, repository.deleteAccount("қате-сөз"))
        assertEquals(AuthResult.Success, repository.deleteAccount("12345678"))

        assertNull(session.currentUserId.value)
        assertTrue(users.users.value.isEmpty())
        assertEquals(setOf("other"), storage.files)
        assertEquals(2L, savedTracks.rows.value.single().userId)
    }

    @Test
    fun `файлды бірден өшіру сәтсіз болса кезек кейін орындалады`() = runTest {
        repository.register("А", "a@mail.kz", "12345678")
        val file = "own"
        savedTracks.insert(SavedTrackEntity(0, 1L, file, "Ән", "", null, null, null, file, 1L))
        storage.files += file
        storage.failDelete = true

        assertEquals(AuthResult.Success, repository.deleteAccount("12345678"))
        assertTrue(users.pendingFileDeletions(10).any { it.fileName == file })

        storage.failDelete = false
        drainPendingFileDeletions(users, storage)

        assertFalse(file in storage.files)
        assertTrue(users.pendingFileDeletions(10).isEmpty())
    }
}
