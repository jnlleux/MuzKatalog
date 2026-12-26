package kz.student.muzkatalog.ui.auth

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.repository.AuthResult
import kz.student.muzkatalog.testutil.FakeAuthRepository
import kz.student.muzkatalog.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelsTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()

    @Test
    fun `кіру кезінде батырма сөніп, екі рет жіберілмейді`() = runTest {
        val viewModel = LoginViewModel(repository)
        viewModel.onEmailChange("a@mail.kz")
        viewModel.onPasswordChange("12345678")
        assertTrue(viewModel.state.canSubmit)

        viewModel.submit()
        viewModel.submit()
        assertTrue(viewModel.state.isLoading)
        advanceUntilIdle()

        assertEquals(1, repository.loginCalls)
        assertFalse(viewModel.state.isLoading)
        // Сәтті кірген соң құпия сөз жадта қалмайды
        assertEquals("", viewModel.state.password)
    }

    @Test
    fun `қате құпия сөзде түсінікті хабарлама шығады`() = runTest {
        val viewModel = LoginViewModel(repository)
        viewModel.onEmailChange("a@mail.kz")
        viewModel.onPasswordChange("қате-сөз")
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(R.string.auth_error_credentials, viewModel.state.passwordError)
        viewModel.onPasswordChange("қате-сөз2")
        assertNull(viewModel.state.passwordError)
    }

    @Test
    fun `тіркелу қатесі өрістен шыққанда ғана көрінеді`() = runTest {
        val viewModel = RegisterViewModel(repository)
        viewModel.onChange(RegisterField.EMAIL, "aigerim")
        assertNull(viewModel.state.visibleError(RegisterField.EMAIL))
        viewModel.onBlur(RegisterField.EMAIL)
        assertEquals(R.string.auth_error_email, viewModel.state.visibleError(RegisterField.EMAIL))
        assertFalse(viewModel.state.canSubmit)
    }

    @Test
    fun `бос емес пошта қатесі поштаны өзгерткенше тұрады`() = runTest {
        repository.registerResult = AuthResult.EmailTaken
        val viewModel = RegisterViewModel(repository)
        viewModel.onChange(RegisterField.NAME, "Айгерім")
        viewModel.onChange(RegisterField.EMAIL, "a@mail.kz")
        viewModel.onChange(RegisterField.PASSWORD, "12345678")
        viewModel.onChange(RegisterField.REPEAT, "12345678")
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(R.string.auth_error_email_taken, viewModel.state.visibleError(RegisterField.EMAIL))
        assertFalse(viewModel.state.canSubmit)
        viewModel.onChange(RegisterField.EMAIL, "b@mail.kz")
        assertTrue(viewModel.state.canSubmit)
    }

    @Test
    fun `тіркелген соң код беті ашылады`() = runTest {
        repository.registerResult = AuthResult.CodeSent
        val viewModel = RegisterViewModel(repository)
        viewModel.onChange(RegisterField.NAME, "Айгерім")
        viewModel.onChange(RegisterField.EMAIL, "a@mail.kz")
        viewModel.onChange(RegisterField.PASSWORD, "12345678")
        viewModel.onChange(RegisterField.REPEAT, "12345678")
        viewModel.submit()
        advanceUntilIdle()

        assertTrue(viewModel.state.needsCode)
        viewModel.onCodeScreenOpened()
        assertFalse(viewModel.state.needsCode)
    }

    private fun codeViewModel() =
        CodeViewModel(repository, SavedStateHandle(mapOf(CodeViewModel.ARG_EMAIL to "a@mail.kz")))

    @Test
    fun `қате код хабарлама береді, тек сан қабылданады`() = runTest {
        val viewModel = codeViewModel()
        viewModel.onCodeChange("00 00-00a")
        assertEquals("000000", viewModel.state.code)
        viewModel.submit()
        advanceUntilIdle()
        assertEquals(R.string.auth_error_code, viewModel.state.error)

        viewModel.onCodeChange("123456")
        assertNull(viewModel.state.error)
        viewModel.submit()
        advanceUntilIdle()
        assertNull(viewModel.state.error)
    }

    @Test
    fun `кодты бір минут өтпей қайта жіберуге болмайды`() = runTest {
        val viewModel = codeViewModel()
        viewModel.resend()
        runCurrent()
        assertEquals(0, repository.resendCalls)

        advanceTimeBy(61_000)
        assertEquals(0, viewModel.state.secondsLeft)
        viewModel.resend()
        runCurrent()
        assertEquals(1, repository.resendCalls)
        assertEquals(60, viewModel.state.secondsLeft)
    }
}
