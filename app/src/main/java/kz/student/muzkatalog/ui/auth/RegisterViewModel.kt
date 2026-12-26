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

enum class RegisterField { NAME, EMAIL, PASSWORD, REPEAT }

data class RegisterUiState(
    val values: Map<RegisterField, String> = emptyMap(),
    /** Пайдаланушы толтырып, шығып кеткен өрістер: қате тек соларда көрінеді. */
    val visited: Set<RegisterField> = emptySet(),
    val emailTaken: Boolean = false,
    val weakPassword: Boolean = false,
    /** Желі не сервер қатесі. */
    @StringRes val failure: Int? = null,
    /** Код жіберілді: код бетін ашу керек. */
    val needsCode: Boolean = false,
    val isLoading: Boolean = false
) {
    fun value(field: RegisterField): String = values[field].orEmpty()

    @StringRes
    private fun validate(field: RegisterField): Int? = when (field) {
        RegisterField.NAME -> validateName(value(field))
        RegisterField.EMAIL -> validateEmail(value(field))
        RegisterField.PASSWORD -> validatePassword(value(field))
        RegisterField.REPEAT -> validateRepeat(value(RegisterField.PASSWORD), value(field))
    }

    @StringRes
    fun visibleError(field: RegisterField): Int? = when {
        field == RegisterField.EMAIL && emailTaken -> R.string.auth_error_email_taken
        field == RegisterField.PASSWORD && weakPassword -> R.string.auth_error_password_weak
        field in visited -> validate(field)
        else -> null
    }

    val canSubmit: Boolean
        get() = !isLoading && !emailTaken && !weakPassword && RegisterField.entries.all { validate(it) == null }
}

class RegisterViewModel(private val repository: AuthRepository) : ViewModel() {

    var state by mutableStateOf(RegisterUiState())
        private set

    fun onChange(field: RegisterField, value: String) {
        val limited = if (field == RegisterField.NAME) value.take(NAME_MAX) else value
        state = state.copy(
            values = state.values + (field to limited),
            emailTaken = state.emailTaken && field != RegisterField.EMAIL,
            weakPassword = state.weakPassword && field != RegisterField.PASSWORD,
            failure = null
        )
    }

    fun onBlur(field: RegisterField) {
        if (state.value(field).isNotEmpty()) state = state.copy(visited = state.visited + field)
    }

    fun submit() {
        val form = state
        if (!form.canSubmit) return
        state = form.copy(isLoading = true, failure = null)
        viewModelScope.launch {
            val result = repository.register(
                name = form.value(RegisterField.NAME),
                email = form.value(RegisterField.EMAIL),
                password = form.value(RegisterField.PASSWORD)
            )
            state = when (result) {
                AuthResult.Success -> RegisterUiState()
                AuthResult.CodeSent -> form.copy(needsCode = true, failure = null)
                AuthResult.EmailTaken -> form.copy(emailTaken = true)
                AuthResult.WeakPassword -> form.copy(weakPassword = true)
                is AuthResult.Failed -> form.copy(failure = result.error.authMessage())
                AuthResult.InvalidCredentials, AuthResult.WrongCode -> form.copy(failure = R.string.auth_error_server)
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
                RegisterViewModel(app.container.authRepository)
            }
        }
    }
}
