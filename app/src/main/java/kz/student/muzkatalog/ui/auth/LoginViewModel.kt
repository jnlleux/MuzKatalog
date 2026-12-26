package kz.student.muzkatalog.ui.auth

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.repository.AuthRepository
import kz.student.muzkatalog.data.repository.AuthResult

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    @StringRes val emailError: Int? = null,
    @StringRes val passwordError: Int? = null,
    val isLoading: Boolean = false,
    /** Пошта расталмаған: код бетін ашу керек. */
    val needsCode: Boolean = false
) {
    val canSubmit: Boolean get() = validateEmail(email) == null && password.isNotEmpty() && !isLoading
}

class LoginViewModel(private val repository: AuthRepository) : ViewModel() {

    /**
     * Compose State: өріс мәнді сол сәтте алады. Flow арқылы берсек,
     * жылдам тергенде әріп жоғалуы мүмкін (ReviewEditorViewModel-дегідей).
     */
    var state by mutableStateOf(LoginUiState())
        private set

    fun onEmailChange(value: String) {
        state = state.copy(email = value, emailError = null, passwordError = null)
    }

    fun onPasswordChange(value: String) {
        state = state.copy(password = value, passwordError = null)
    }

    /** Қате пайдаланушы өрістен шыққанда ғана көрінеді, бірінші әріпте емес. */
    fun onEmailBlur() {
        if (state.email.isNotEmpty()) state = state.copy(emailError = validateEmail(state.email))
    }

    fun submit() {
        val form = state
        if (!form.canSubmit) return
        state = form.copy(isLoading = true)
        viewModelScope.launch {
            val result = repository.login(form.email, form.password)
            // Сәтті болса, сессия өзгереді де, AppNavigation негізгі экранды өзі ашады
            state = when (result) {
                AuthResult.Success -> LoginUiState()
                AuthResult.CodeSent -> form.copy(needsCode = true)
                is AuthResult.Failed -> form.copy(passwordError = result.error.authMessage())
                else -> form.copy(passwordError = R.string.auth_error_credentials)
            }
        }
    }

    fun onCodeScreenOpened() {
        state = state.copy(needsCode = false)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                LoginViewModel(app.container.authRepository)
            }
        }
    }
}
