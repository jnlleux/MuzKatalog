package kz.student.muzkatalog.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.ApiResult
import kz.student.muzkatalog.data.repository.FullTrackRepository
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState

/** YouTube-тағы толық әннің күйі: OFF – ән аудио файлдан ойнайды. */
enum class FullSongStatus { OFF, SEARCHING, PLAYING, FAILED }

data class FullSong(
    val status: FullSongStatus = FullSongStatus.OFF,
    val videoIds: List<String> = emptyList()
) {
    val videoId: String? get() = videoIds.firstOrNull()
}

/**
 * YouTube-тағы ән. Activity деңгейінде тұрады, сондықтан бет ауысса да ойнай береді:
 * плеер бетінде үлкен, қалған беттерде мини-плеердің ішінде.
 */
class VideoViewModel(private val fullTracks: FullTrackRepository?) : ViewModel() {

    private val _song = MutableStateFlow(FullSong())
    val song: StateFlow<FullSong> = _song.asStateFlow()

    private val _progress = MutableStateFlow(VideoProgress())
    val progress: StateFlow<VideoProgress> = _progress.asStateFlow()

    val controller = YoutubeController()

    private var current: Track? = null
    private var handledRequest = 0
    private var search: Job? = null

    /** Плеердің әр сұранысы: жаңа ән – іздейміз, сол ән – кідіртеміз не жалғастырамыз. */
    fun onPlayerState(state: PlayerState) {
        val track = state.track.takeIf { state.isVideo }
        if (track == null) {
            search?.cancel()
            current = null
            _song.value = FullSong()
            return
        }
        // Экран бұрылса, сол сұраныс қайта келеді
        if (state.videoRequests == handledRequest) return
        handledRequest = state.videoRequests
        val isSame = track.id == current?.id
        when {
            isSame && _song.value.status == FullSongStatus.PLAYING -> if (_progress.value.isPlaying) controller.pause() else controller.play()
            isSame && _song.value.status == FullSongStatus.SEARCHING -> Unit
            else -> find(track)
        }
    }

    private fun find(track: Track) {
        current = track
        val repository = fullTracks ?: return
        search?.cancel()
        _progress.value = VideoProgress()
        _song.value = FullSong(FullSongStatus.SEARCHING)
        search = viewModelScope.launch {
            val ids = (repository.findVideos(track) as? ApiResult.Success)?.data.orEmpty()
            _song.value = if (ids.isEmpty()) FullSong(FullSongStatus.FAILED) else FullSong(FullSongStatus.PLAYING, ids)
        }
    }

    /** Интернет қосылған соң не күндік шек жаңарған соң қайта іздейді. */
    fun retry() {
        current?.let(::find)
    }

    fun onProgress(progress: VideoProgress) {
        // Келесі ән ізделіп жатқанда алдыңғы видеоның уақыты керек емес
        if (_song.value.status == FullSongStatus.PLAYING) _progress.value = progress
    }

    fun seekTo(positionMs: Long) {
        _progress.update { it.copy(positionMs = positionMs) }
        controller.seekTo(positionMs)
    }

    /** Кей видеоны иесі басқа қолданбада көрсетпейді: келесі нұсқасын қосамыз. */
    fun onVideoError(videoId: String) {
        _song.update { song ->
            val rest = song.videoIds - videoId
            when {
                song.videoId != videoId -> song // ескі плеерден кешігіп келген хабар
                rest.isEmpty() -> FullSong(FullSongStatus.FAILED)
                else -> song.copy(videoIds = rest)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                VideoViewModel(app.container.fullTrackRepository)
            }
        }
    }
}

/** Экрандарға бір ғана күй беріледі: ән файлдан ба, YouTube-тан ба – оларға бәрібір. */
fun PlayerState.withVideo(song: FullSong, progress: VideoProgress): PlayerState =
    if (!isVideo) {
        this
    } else {
        copy(
            isPlaying = song.status == FullSongStatus.PLAYING && progress.isPlaying,
            isLoading = song.status == FullSongStatus.SEARCHING ||
                song.status == FullSongStatus.PLAYING &&
                (progress.durationMs == 0L || progress.isPlaying && progress.positionMs == 0L),
            positionMs = progress.positionMs,
            durationMs = progress.durationMs,
            hasError = song.status == FullSongStatus.FAILED
        )
    }
