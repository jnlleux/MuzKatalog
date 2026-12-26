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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.auth.SessionStore
import kz.student.muzkatalog.data.repository.AuthRepository
import kz.student.muzkatalog.data.repository.AuthResult
import kz.student.muzkatalog.data.repository.MusicRepository
import kz.student.muzkatalog.data.repository.PlaylistRepository
import kz.student.muzkatalog.data.repository.ReviewRepository
import kz.student.muzkatalog.domain.model.AppTheme
import kz.student.muzkatalog.domain.model.User
import kz.student.muzkatalog.player.PlayerSettingsStore
import kz.student.muzkatalog.ui.auth.authMessage

data class ProfileUiState(
    val user: User? = null,
    val playlistCount: Int = 0,
    val reviewCount: Int = 0,
    val theme: AppTheme = AppTheme.SYSTEM,
    val usesYoutube: Boolean = true
)

class ProfileViewModel(
    private val auth: AuthRepository,
    private val music: MusicRepository,
    private val session: SessionStore,
    playlists: PlaylistRepository,
    reviews: ReviewRepository,
    private val playerSettings: PlayerSettingsStore
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> =
        combine(
            auth.currentUser,
            playlists.observePlaylists(),
            reviews.observeReviews(),
            session.theme,
            playerSettings.settings
        ) { user, playlistList, reviewList, theme, settings ->
            ProfileUiState(user, playlistList.size, reviewList.size, theme, settings.usesYoutube)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    /** Аккаунтты өшіру диалогындағы қате (құпия сөз сәйкес емес). */
    @get:StringRes
    var deleteError by mutableStateOf<Int?>(null)
        private set
    var isDeleting by mutableStateOf(false)
        private set

    fun rename(name: String) {
        viewModelScope.launch { auth.rename(name) }
    }

    fun toggleYoutube() = playerSettings.settings.value.let { playerSettings.update(it.copy(usesYoutube = !it.usesYoutube)) }

    fun setTheme(theme: AppTheme) = session.setTheme(theme)

    fun clearCache(onDone: () -> Unit) {
        viewModelScope.launch {
            music.clearOldCache(olderThan = Long.MAX_VALUE)
            onDone()
        }
    }

    fun logout() = auth.logout()

    fun deleteAccount(password: String) {
        if (isDeleting) return
        isDeleting = true
        viewModelScope.launch {
            // Сәтті болса, сессия жабылып, кіру беті өзі ашылады
            val result = auth.deleteAccount(password)
            isDeleting = false
            deleteError = when (result) {
                AuthResult.Success -> null
                is AuthResult.Failed -> result.error.authMessage()
                else -> R.string.auth_error_current_password
            }
        }
    }

    fun clearDeleteError() {
        deleteError = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                val c = app.container
                ProfileViewModel(
                    c.authRepository, c.musicRepository, c.sessionStore, c.playlistRepository, c.reviewRepository,
                    c.playerSettings
                )
            }
        }
    }
}
