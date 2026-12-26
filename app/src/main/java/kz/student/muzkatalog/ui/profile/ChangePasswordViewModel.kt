package kz.student.muzkatalog.ui.profile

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
import kz.student.muzkatalog.ui.auth.authMessage
import kz.student.muzkatalog.ui.auth.validatePassword
import kz.student.muzkatalog.ui.auth.validateRepeat

data class ChangePasswordUiState(
    val current: String = "",
    val new: String = "",
    val repeat: String = "",
    @StringRes val currentError: Int? = null,
    @StringRes val newError: Int? = null,
    val isLoading: Boolean = false,
    val isDone: Boolean = false
) {
    val canSubmit: Boolean
        get() = !isLoading && current.isNotEmpty() &&
            validatePassword(new) == null && validateRepeat(new, repeat) == null
}

class ChangePasswordViewModel(private val repository: AuthRepository) : ViewModel() {

    var state by mutableStateOf(ChangePasswordUiState())
        private set

    fun onCurrentChange(value: String) {
        state = state.copy(current = value, currentError = null)
    }

    fun onNewChange(value: String) {
        state = state.copy(new = value, newError = null)
    }

    fun onRepeatChange(value: String) {
        state = state.copy(repeat = value)
    }

    fun submit() {
        val form = state
        if (!form.canSubmit) return
        state = form.copy(isLoading = true)
        viewModelScope.launch {
            state = when (val result = repository.changePassword(form.current, form.new)) {
                AuthResult.Success -> ChangePasswordUiState(isDone = true)
                AuthResult.WeakPassword -> form.copy(newError = R.string.auth_error_password_weak)
                is AuthResult.Failed -> form.copy(currentError = result.error.authMessage())
                else -> form.copy(currentError = R.string.auth_error_current_password)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                ChangePasswordViewModel(app.container.authRepository)
            }
        }
    }
}
