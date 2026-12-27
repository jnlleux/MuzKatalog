package kz.student.muzkatalog.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.mapper.isSameSong
import kz.student.muzkatalog.data.repository.CatalogRepository
import kz.student.muzkatalog.data.repository.LibraryRepository
import kz.student.muzkatalog.data.repository.UserMusicRepository
import kz.student.muzkatalog.domain.model.DownloadStatus
import kz.student.muzkatalog.domain.model.FreeTrack
import kz.student.muzkatalog.domain.model.Lyrics
import kz.student.muzkatalog.domain.model.PlayerSettings
import kz.student.muzkatalog.domain.model.Reaction
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerSettingsStore

/** Плеердегі жүктеу батырмасының күйі. NOT_ALLOWED – YouTube әні не автор рұқсат бермеген: өз файлын қосуға болады. */
enum class PlayerDownload { NOT_ALLOWED, AVAILABLE, IN_PROGRESS, DONE, FAILED }

data class PlayerActions(
    val download: PlayerDownload = PlayerDownload.NOT_ALLOWED,
    /** Плейлистке тек tracks кестесіндегі трек қосылады. */
    val canAddToPlaylist: Boolean = false,
    val reaction: Reaction? = null,
    val lyrics: Lyrics? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerActionsViewModel(
    private val catalog: CatalogRepository,
    private val library: LibraryRepository,
    private val userMusic: UserMusicRepository,
    private val settingsStore: PlayerSettingsStore
) : ViewModel() {

    private data class Selected(val track: Track, val free: FreeTrack?)

    private val current = MutableStateFlow<Selected?>(null)

    private val _isLoadingLyrics = MutableStateFlow(false)
    val isLoadingLyrics: StateFlow<Boolean> = _isLoadingLyrics.asStateFlow()
    private var trackJob: Job? = null

    val settings: StateFlow<PlayerSettings> = settingsStore.settings

    val actions: StateFlow<PlayerActions> = current
        .flatMapLatest { selected -> if (selected == null) flowOf(PlayerActions()) else observe(selected) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerActions())

    private fun observe(selected: Selected): Flow<PlayerActions> {
        val (track, free) = selected
        return combine(
            library.observeSaved(),
            library.downloads,
            userMusic.observeReactions(),
            userMusic.observeLyrics(track.id)
        ) { saved, downloads, reactions, lyrics ->
            PlayerActions(
                download = when {
                    saved.any { it.track.id == track.id || !track.isFullTrack && it.track.isSameSong(track) } -> PlayerDownload.DONE
                    free?.downloadUrl == null -> PlayerDownload.NOT_ALLOWED
                    downloads[free.id] == DownloadStatus.IN_PROGRESS -> PlayerDownload.IN_PROGRESS
                    downloads[free.id] == DownloadStatus.FAILED -> PlayerDownload.FAILED
                    else -> PlayerDownload.AVAILABLE
                },
                canAddToPlaylist = free != null || !track.isFullTrack,
                reaction = reactions[track.id],
                lyrics = lyrics
            )
        }
    }

    fun onTrackChange(track: Track) {
        trackJob?.cancel()
        trackJob = viewModelScope.launch {
            _isLoadingLyrics.value = true
            val free = catalog.findFreeTrack(track.id)
            current.value = Selected(track, free)
            userMusic.loadLyrics(track, free?.id)
            _isLoadingLyrics.value = false
        }
    }

    fun download() {
        current.value?.free?.let(library::download)
    }

    /** Сол белгіні екінші рет басса, алынады. */
    fun toggleReaction(reaction: Reaction) {
        val track = current.value?.track ?: return
        val next = reaction.takeIf { it != actions.value.reaction }
        viewModelScope.launch { userMusic.setReaction(track, next) }
    }

    fun saveLyrics(text: String) {
        val track = current.value?.track ?: return
        viewModelScope.launch { userMusic.saveLyrics(track.id, text) }
    }

    fun toggleShuffle() = settingsStore.update(settings.value.copy(shuffle = !settings.value.shuffle))

    fun toggleRepeat() = settingsStore.update(settings.value.copy(repeatOne = !settings.value.repeatOne))

    fun toggleAutoplay() = settingsStore.update(settings.value.copy(autoplay = !settings.value.autoplay))

    fun turnOffYoutube() = settingsStore.update(settings.value.copy(usesYoutube = false))

    fun setSpeed(speed: Float) = settingsStore.update(settings.value.copy(speed = speed))

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                val c = app.container
                PlayerActionsViewModel(c.catalogRepository, c.libraryRepository, c.userMusicRepository, c.playerSettings)
            }
        }
    }
}
