package kz.student.muzkatalog.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.StateFlow
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.domain.model.Track

/**
 * Плеерді экрандарға береді. Activity деңгейінде бір рет алынады:
 * іздеу, альбом беті және мини-плеер бір күйді көреді.
 */
class PlayerViewModel(private val player: PreviewPlayer) : ViewModel() {

    val state: StateFlow<PlayerState> = player.state

    fun play(track: Track, source: List<Track>) = player.play(track, source)
    fun toggleRepeat() = player.toggleRepeat()
    fun toggleShuffle() = player.toggleShuffle()
    fun previous() = player.previous()
    fun next() = player.next()
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    fun togglePause() = player.togglePause()
    fun stop() = player.stop()

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                PlayerViewModel(app.container.previewPlayer)
            }
        }
    }
}
