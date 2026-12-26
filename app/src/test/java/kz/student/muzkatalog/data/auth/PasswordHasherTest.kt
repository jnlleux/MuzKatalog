package kz.student.muzkatalog.data.auth

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    // Тест жылдам өтуі үшін қайталау саны аз
    private val hasher = PasswordHasher(iterations = 1_000)

    @Test
    fun `бірдей құпия сөздің хэші екі рет екі түрлі болады`() = runTest {
        val first = hasher.hash("құпия-сөз")
        val second = hasher.hash("құпия-сөз")

        assertNotEquals(first.salt, second.salt)
        assertNotEquals(first.hash, second.hash)
        assertFalse(first.hash.contains("құпия"))
    }

    @Test
    fun `дұрыс құпия сөз ғана өтеді`() = runTest {
        val saved = hasher.hash("құпия-сөз")

        assertTrue(hasher.verify("құпия-сөз", saved))
        assertFalse(hasher.verify("басқа-сөз", saved))
    }
}
