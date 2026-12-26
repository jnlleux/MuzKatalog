package kz.student.muzkatalog.ui.auth

import kz.student.muzkatalog.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {

    @Test
    fun `пошта пішімі тексеріледі`() {
        assertNull(validateEmail(" aigerim@example.com "))
        assertNull(validateEmail("a.b+c@mail.edu.kz"))
        listOf("", "aigerim", "aigerim@", "@mail.kz", "a@mail", "a b@mail.kz").forEach {
            assertEquals(it, R.string.auth_error_email, validateEmail(it))
        }
    }

    @Test
    fun `құпия сөз кемінде 8 таңба`() {
        assertEquals(R.string.auth_error_password_short, validatePassword("1234567"))
        assertNull(validatePassword("12345678"))
    }

    @Test
    fun `қайталау бірдей, аты бос емес болуы керек`() {
        assertEquals(R.string.auth_error_password_mismatch, validateRepeat("12345678", "12345679"))
        assertNull(validateRepeat("12345678", "12345678"))
        assertEquals(R.string.auth_error_name_empty, validateName("   "))
        assertNull(validateName("Айгерім"))
    }
}
