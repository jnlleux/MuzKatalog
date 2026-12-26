package kz.student.muzkatalog.player

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kz.student.muzkatalog.domain.model.Track
import java.io.IOException

private const val TICK_MS = 200L

/** Интернет жоқта MediaPlayer ұзақ үнсіз күтеді, сондықтан өз шегімізді қоямыз. */
private const val PREPARE_TIMEOUT_MS = 10_000L

/**
 * Android MediaPlayer негізіндегі превью плеер.
 * AppContainer-де бір рет жасалады, сондықтан экран ауысқанда музыка үзілмейді.
 * scope – Dispatchers.Main: MediaPlayer-дің callback-тері де main ағынында келеді.
 */
class MediaPreviewPlayer(private val scope: CoroutineScope) : PreviewPlayer {

    private val _state = MutableStateFlow(PlayerState())
    override val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var ticker: Job? = null
    private var prepareTimeout: Job? = null

    private var queue: PreviewQueue? = null

    override fun play(track: Track, source: List<Track>) {
        val ordered = PreviewQueue.select(track, source) ?: return
        val selected = if (queue?.shuffled == true) ordered.toggleShuffle() else ordered
        queue = selected
        if (track.id == _state.value.track?.id && !_state.value.hasError) {
            _state.update { it.copy(hasPrevious = selected.hasPrevious, hasNext = selected.hasNext, shuffled = selected.shuffled) }
            togglePause()
            return
        }
        start(selected)
    }

    override fun toggleRepeat() {
        _state.update { if (it.track == null) it else it.copy(repeatOne = !it.repeatOne) }
    }

    override fun toggleShuffle() {
        val updated = queue?.toggleShuffle() ?: return
        queue = updated
        _state.update {
            it.copy(
                hasPrevious = updated.hasPrevious,
                hasNext = updated.hasNext,
                shuffled = updated.shuffled
            )
        }
    }

    override fun previous() { queue?.previous()?.let(::start) }
    override fun next() { queue?.next()?.let(::start) }

    private fun start(selected: PreviewQueue) {
        val track = selected.current
        val url = track.previewUrl ?: return
        queue = selected
        release()
        _state.value = PlayerState(
            track = track, isLoading = true,
            repeatOne = _state.value.repeatOne,
            hasPrevious = selected.hasPrevious, hasNext = selected.hasNext, shuffled = selected.shuffled
        )

        val player = MediaPlayer()
        mediaPlayer = player
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        player.setOnPreparedListener {
            if (it !== mediaPlayer) return@setOnPreparedListener
            prepareTimeout?.cancel()
            it.start()
            _state.update { s -> s.copy(isLoading = false, isPlaying = true, durationMs = it.duration.toLong()) }
            startTicker()
        }
        player.setOnSeekCompleteListener {
            if (it !== mediaPlayer) return@setOnSeekCompleteListener
            if (_state.value.isPlaying) startTicker()
        }
        player.setOnCompletionListener {
            if (it !== mediaPlayer) return@setOnCompletionListener
            stopTicker()
            val state = _state.value
            if (!state.isPlaying) return@setOnCompletionListener
            val target = queue?.afterCompletion(state.repeatOne)
            when {
                target == null -> _state.update { s ->
                    s.copy(isPlaying = false, positionMs = s.durationMs)
                }
                target.current.id == state.track?.id -> {
                    // PlaybackCompleted күйінде start() сол превьюді басынан ойнатады.
                    it.start()
                    _state.update { s -> s.copy(positionMs = 0L) }
                    startTicker()
                }
                else -> start(target)
            }
        }
        player.setOnErrorListener { failed, _, _ ->
            if (failed !== mediaPlayer) return@setOnErrorListener true
            showError()
            true // қатені өзіміз өңдедік
        }
        try {
            player.setDataSource(url)
            player.prepareAsync() // желіден жүктеу UI ағынын бөгемейді
            prepareTimeout = scope.launch {
                delay(PREPARE_TIMEOUT_MS)
                if (_state.value.isLoading) showError()
            }
        } catch (e: IOException) {
            showError()
        } catch (e: IllegalStateException) {
            showError()
        }
    }

    override fun seekTo(positionMs: Long) {
        val target = _state.value.seekTarget(positionMs) ?: return
        val player = mediaPlayer ?: return
        stopTicker()
        _state.update { it.copy(positionMs = target) }
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            player.seekTo(target, MediaPlayer.SEEK_CLOSEST)
        } else {
            player.seekTo(target.toInt())
        }
    }

    override fun togglePause() {
        val player = mediaPlayer ?: return
        val current = _state.value
        if (current.isLoading || current.hasError) return
        if (current.isPlaying) {
            player.pause()
            stopTicker()
            _state.update { it.copy(isPlaying = false) }
        } else {
            // Превью соңына жетсе, басынан бастаймыз
            if (current.positionMs >= current.durationMs) player.seekTo(0)
            player.start()
            _state.update { it.copy(isPlaying = true) }
            startTicker()
        }
    }

    override fun stop() {
        queue = null
        release()
        _state.value = PlayerState()
    }

    private fun showError() {
        release()
        _state.update { it.copy(isLoading = false, isPlaying = false, hasError = true) }
    }

    /** Ойнап тұрғанда позицияны 200 мс сайын жаңартамыз (сақина мен сызық үшін). */
    private fun startTicker() {
        stopTicker()
        ticker = scope.launch {
            while (isActive) {
                val position = mediaPlayer?.currentPosition?.toLong() ?: break
                _state.update { it.copy(positionMs = position) }
                delay(TICK_MS)
            }
        }
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    /** MediaPlayer жадты және аудио ресурсты ұстайды, сондықтан міндетті түрде босатамыз. */
    private fun release() {
        stopTicker()
        prepareTimeout?.cancel()
        prepareTimeout = null
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
