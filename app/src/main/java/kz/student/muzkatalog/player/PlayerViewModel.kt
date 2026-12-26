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
class PlayerViewModel(private val player: PreviewPlayer, private val wave: WaveStation) : ViewModel() {

    val state: StateFlow<PlayerState> = player.state
    val waveMode: StateFlow<WaveMode?> = wave.mode

    fun play(track: Track) = playQueue(track, emptyList())

    fun playQueue(track: Track, queue: List<Track>) {
        wave.stop()
        player.playQueue(track, queue)
    }

    /** Сол толқын қосулы болса – кідіртеді не жалғастырады, әйтпесе жаңасын бастайды. */
    fun playWave(mode: WaveMode) = if (wave.mode.value == mode) player.togglePause() else wave.start(mode)

    fun jumpTo(track: Track) = player.jumpTo(track)
    fun togglePause() = player.togglePause()
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    fun next() = player.next()
    fun previous() = player.previous()
    fun stop() = player.stop()

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                PlayerViewModel(app.container.previewPlayer, app.container.waveStation)
            }
        }
    }
}
