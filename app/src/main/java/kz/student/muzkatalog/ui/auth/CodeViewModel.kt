package kz.student.muzkatalog.ui.auth

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.repository.AuthRepository
import kz.student.muzkatalog.data.repository.AuthResult

/** Әдепкіде 6 сан, бірақ Supabase баптауында 10-ға дейін ұзартуға болады. */
private const val CODE_MIN = 6
private const val CODE_MAX = 10

/** Supabase бір поштаға минутына бір хат қана жібереді. */
private const val RESEND_SECONDS = 60

data class CodeUiState(
    val email: String,
    val code: String = "",
    @StringRes val error: Int? = null,
    val isLoading: Boolean = false,
    /** 0 болғанда кодты қайта сұрауға болады. */
    val secondsLeft: Int = 0
) {
    val canSubmit: Boolean get() = code.length >= CODE_MIN && !isLoading
    val canResend: Boolean get() = secondsLeft == 0 && !isLoading
}

class CodeViewModel(private val repository: AuthRepository, savedState: SavedStateHandle) : ViewModel() {

    var state by mutableStateOf(CodeUiState(email = checkNotNull(savedState[ARG_EMAIL])))
        private set

    init {
        startCountdown()
    }

    /** Кодты хаттан бос орынмен көшірсе де жарайды. */
    fun onCodeChange(value: String) {
        state = state.copy(code = value.filter { it.isDigit() }.take(CODE_MAX), error = null)
    }

    fun submit() {
        if (!state.canSubmit) return
        state = state.copy(isLoading = true, error = null)
        viewModelScope.launch {
            // Сәтті болса, сессия ашылып, AppNavigation негізгі экранға өзі өтеді
            val result = repository.confirmCode(state.email, state.code)
            state = state.copy(isLoading = false, error = result.errorText())
        }
    }

    fun resend() {
        if (!state.canResend) return
        startCountdown()
        viewModelScope.launch {
            val result = repository.resendCode(state.email)
            if (result != AuthResult.CodeSent) state = state.copy(error = result.errorText())
        }
    }

    @StringRes
    private fun AuthResult.errorText(): Int? = when (this) {
        AuthResult.Success -> null
        is AuthResult.Failed -> error.authMessage()
        else -> R.string.auth_error_code
    }

    private fun startCountdown() {
        state = state.copy(secondsLeft = RESEND_SECONDS)
        viewModelScope.launch {
            while (state.secondsLeft > 0) {
                delay(1_000)
                state = state.copy(secondsLeft = state.secondsLeft - 1)
            }
        }
    }

    companion object {
        const val ARG_EMAIL = "email"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                CodeViewModel(app.container.authRepository, createSavedStateHandle())
            }
        }
    }
}
