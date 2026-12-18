package kz.student.muzkatalog.ui.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.PlaylistRepository
import kz.student.muzkatalog.domain.model.Playlist
import kz.student.muzkatalog.domain.model.Track

/** «Плейлистке қосу» терезесінің күйі. track == null болса, терезе жабық. */
data class AddToPlaylistUiState(
    val track: Track? = null,
    val playlists: List<Playlist> = emptyList(),
    /** Трек қазір бар плейлисттер: белгі (✓) қойылады. */
    val selectedIds: Set<Long> = emptySet()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AddToPlaylistViewModel(private val repository: PlaylistRepository) : ViewModel() {

    private val track = MutableStateFlow<Track?>(null)

    val uiState: StateFlow<AddToPlaylistUiState> =
        combine(
            track,
            repository.observePlaylists(),
            track.flatMapLatest { t ->
                if (t == null) flowOf(emptyList()) else repository.observePlaylistIdsWithTrack(t.id)
            }
        ) { t, playlists, ids -> AddToPlaylistUiState(t, playlists, ids.toSet()) }
            // replayExpirationMillis = 0: экраннан кеткенде ескі мәнді ұмытамыз,
            // қайта оралғанда ескі тізім жыпылықтамай, Room-нан жаңасы келеді
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), AddToPlaylistUiState())

    fun open(t: Track) {
        track.value = t
    }

    fun close() {
        track.value = null
    }

    /** Бар болса – алып тастаймыз, жоқ болса – қосамыз. */
    fun toggle(playlistId: Long) {
        val t = track.value ?: return
        val isInside = playlistId in uiState.value.selectedIds
        viewModelScope.launch {
            if (isInside) repository.removeTrack(playlistId, t.id)
            else repository.addTrack(playlistId, t.id)
        }
    }

    /** Жаңа плейлист жасап, тректі бірден соған қосады. */
    fun createAndAdd(name: String): Boolean {
        val t = track.value ?: return false
        if (validatePlaylistName(name) != null) return false
        viewModelScope.launch {
            val id = repository.createPlaylist(name.trim())
            repository.addTrack(id, t.id)
        }
        return true
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                AddToPlaylistViewModel(app.container.playlistRepository)
            }
        }
    }
}
