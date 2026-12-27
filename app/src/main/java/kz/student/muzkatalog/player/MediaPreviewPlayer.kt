package kz.student.muzkatalog.player

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kz.student.muzkatalog.domain.model.PlayerSettings
import kz.student.muzkatalog.domain.model.Track
import java.io.IOException

private const val TICK_MS = 200L
private const val NORMAL_SPEED = 1f
private const val UP_NEXT_SIZE = 10
private const val RESTART_AFTER_MS = 3_000L

/** Интернет жоқта MediaPlayer ұзақ үнсіз күтеді, сондықтан өз шегімізді қоямыз. */
private const val PREPARE_TIMEOUT_MS = 10_000L

/**
 * Android MediaPlayer негізіндегі плеер.
 * AppContainer-де бір рет жасалады, сондықтан экран ауысқанда музыка үзілмейді.
 * scope – Dispatchers.Main: MediaPlayer-дің callback-тері де main ағынында келеді.
 */
class MediaPreviewPlayer(
    context: android.content.Context,
    private val scope: CoroutineScope,
    private val settings: StateFlow<PlayerSettings>,
    /** true – iTunes әндері 30 секундтық үзіндімен емес, YouTube-тан толық ойнайды. */
    private val playsFull: Boolean = false,
    /** Трек жүктелген болса, телефондағы файлдың жолы: интернетсіз де, трафиксіз де ойнайды. */
    private val offlineFile: (Track) -> String? = { null }
) : PreviewPlayer {

    private val _state = MutableStateFlow(PlayerState())
    override val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val focus = PlaybackFocus(context) {
        if (_state.value.isPlaying && mediaPlayer != null) togglePause()
    }
    private var mediaPlayer: MediaPlayer? = null
    private var appliedSpeed = NORMAL_SPEED
    private var ticker: Job? = null
    private val position = PositionTracker()
    private var isBuffering = false
    private var prepareTimeout: Job? = null
    private val queue = PreviewQueue()

    init {
        scope.launch {
            settings.map { it.shuffle }.distinctUntilChanged().collect { enabled ->
                val track = _state.value.track ?: return@collect
                queue.setShuffle(track, enabled)
                _state.update { it.copy(upNext = upNext(track)) }
            }
        }
        // Жылдамдық ойнап тұрғанда ауысса, бірден қолданылады
        scope.launch {
            settings.map { it.speed }.distinctUntilChanged().collect {
                if (_state.value.isPlaying) applySpeed()
            }
        }
    }

    /** Кідіріп тұрған MediaPlayer-ге жылдамдық берсе, ол өзі ойнап кетеді: тек ойнап тұрғанда шақырамыз. */
    private fun applySpeed() {
        val player = mediaPlayer ?: return
        val speed = settings.value.speed
        // 1x – MediaPlayer-дің өз қалпы. Оған тиіспейміз: кейбір эмулятор 1x берілсе де дыбысты бұзады
        if (speed == appliedSpeed) return
        try {
            player.playbackParams = PlaybackParams().setSpeed(speed).setPitch(1f)
            appliedSpeed = speed
        } catch (e: IllegalArgumentException) {
            // Құрылғы бұл жылдамдықты қолдамайды: қалыпты жылдамдықпен жалғасады
        } catch (e: IllegalStateException) {
            // Трек дәл осы сәтте аяқталған
        }
    }

    override fun play(track: Track) = playQueue(track, emptyList())

    override fun playQueue(track: Track, queue: List<Track>) {
        this.queue.select(track, queue, settings.value.shuffle)
        if (track.id == _state.value.track?.id && !_state.value.hasError && !_state.value.isVideo) {
            _state.update { it.copy(upNext = upNext(track)) }
            togglePause()
            return
        }
        start(track)
    }

    private fun upNext(track: Track) = queue.upcoming(track, UP_NEXT_SIZE)

    override fun jumpTo(track: Track) = start(track)

    override fun addToQueue(tracks: List<Track>) {
        queue.append(tracks)
        _state.update { state -> state.copy(upNext = state.track?.let(::upNext).orEmpty()) }
    }

    override fun next() {
        val track = _state.value.track ?: return
        queue.neighbour(track, +1)?.let(::start)
    }

    override fun previous() {
        val current = _state.value
        val track = current.track ?: return
        val previous = queue.neighbour(track, -1)
        if (current.positionMs > RESTART_AFTER_MS || previous == null) seekTo(0) else start(previous)
    }

    override fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: return
        val current = _state.value
        if (current.isLoading || current.hasError) return
        val target = positionMs.coerceIn(0, current.durationMs)
        player.seekTo(target.toInt())
        position.reset(target)
        _state.update { it.copy(positionMs = target) }
    }

    private fun Track.isVideo(): Boolean = isVideoOnly || (playsFull && !isFullTrack)

    private fun start(track: Track) {
        val file = offlineFile(track)
        if (file == null && track.isVideo() && !settings.value.usesYoutube) {
            // Видео өшірулі, ал 30 секундтық үзінді ойнатпаймыз
            release()
            _state.value = PlayerState(
                track, upNext = upNext(track), hasError = true, videoRequests = _state.value.videoRequests
            )
            return
        }
        if (file == null && track.isVideo()) {
            // Толық нұсқасы YouTube-та: әрі қарай VideoViewModel ойнатады
            val requests = _state.value.videoRequests + 1
            release()
            _state.value = PlayerState(
                track, upNext = upNext(track), isVideo = true, videoRequests = requests
            )
            return
        }
        val url = file ?: track.previewUrl ?: return
        release()
        _state.value = PlayerState(
            track = track,
            isLoading = true,
            upNext = upNext(track),
            videoRequests = _state.value.videoRequests
        )

        val player = MediaPlayer()
        appliedSpeed = NORMAL_SPEED // жаңа плеер әрқашан қалыпты жылдамдықтан басталады
        mediaPlayer = player
        position.reset()
        isBuffering = false
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        player.setOnPreparedListener {
            if (it !== mediaPlayer) return@setOnPreparedListener
            prepareTimeout?.cancel()
            if (!focus.acquire()) {
                _state.update { s -> s.copy(isLoading = false, durationMs = it.duration.toLong()) }
                return@setOnPreparedListener
            }
            it.start()
            applySpeed()
            _state.update { s -> s.copy(isLoading = false, isPlaying = true, durationMs = it.duration.toLong()) }
            startTicker()
        }
        player.setOnCompletionListener {
            if (it !== mediaPlayer || !_state.value.isPlaying) return@setOnCompletionListener
            if (settings.value.repeatOne) {
                position.reset()
                it.start()
                _state.update { s -> s.copy(positionMs = 0L) }
                startTicker()
                return@setOnCompletionListener
            }
            stopTicker()
            focus.release()
            _state.update { s -> s.copy(isPlaying = false, positionMs = s.durationMs) }
            if (settings.value.autoplay) next()
        }
        player.setOnInfoListener { _, what, _ ->
            when (what) {
                MediaPlayer.MEDIA_INFO_BUFFERING_START -> isBuffering = true
                MediaPlayer.MEDIA_INFO_BUFFERING_END -> isBuffering = false
            }
            false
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

    override fun togglePause() {
        _state.value.track?.takeIf { _state.value.isVideo }?.let { return start(it) }
        val player = mediaPlayer ?: return
        val current = _state.value
        if (current.isLoading || current.hasError) return
        if (current.isPlaying) {
            player.pause()
            focus.release()
            stopTicker()
            _state.update { it.copy(isPlaying = false) }
        } else {
            if (!focus.acquire()) return
            // Превью соңына жетсе, басынан бастаймыз
            if (current.positionMs >= current.durationMs) {
                player.seekTo(0)
                position.reset()
            }
            player.start()
            applySpeed()
            _state.update { it.copy(isPlaying = true) }
            startTicker()
        }
    }

    override fun stop() {
        release()
        _state.value = PlayerState(videoRequests = _state.value.videoRequests)
    }

    private fun showError() {
        release()
        _state.update { it.copy(isLoading = false, isPlaying = false, hasError = true) }
    }

    /** Ойнап тұрғанда позицияны 200 мс сайын жаңартамыз (сақина мен сызық үшін). */
    private fun startTicker() {
        stopTicker()
        ticker = scope.launch {
            var lastTick = SystemClock.elapsedRealtime()
            while (isActive) {
                val reported = mediaPlayer?.currentPosition?.toLong() ?: break
                val now = SystemClock.elapsedRealtime()
                val elapsed = if (isBuffering) 0L else now - lastTick
                lastTick = now
                _state.update {
                    it.copy(positionMs = position.update(reported, elapsed, appliedSpeed, it.durationMs))
                }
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
        focus.release()
        stopTicker()
        prepareTimeout?.cancel()
        prepareTimeout = null
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
