package kz.student.muzkatalog.player

import kotlinx.coroutines.flow.StateFlow
import kz.student.muzkatalog.domain.model.Track

/** Плеердің күйі. track == null болса, мини-плеер көрінбейді. */
data class PlayerState(
    val track: Track? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val hasError: Boolean = false,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val shuffled: Boolean = false,
    val repeatOne: Boolean = false
) {
    val canSeek: Boolean
        get() = track != null && durationMs > 0 && !isLoading && !hasError

    fun seekTarget(requestedMs: Long): Long? =
        if (canSeek) requestedMs.coerceIn(0L, durationMs) else null

    /** 0f..1f: превью сақинасы мен прогресс сызығы үшін. */
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/**
 * 30 секундтық превью ойнатқыш. Интерфейс болғандықтан, тестте
 * MediaPlayer-сіз жалған нұсқасын қолдана аламыз.
 */
interface PreviewPlayer {
    val state: StateFlow<PlayerState>

    /** Басқа трек болса – соны бастайды, сол трек болса – кідіртеді/жалғастырады. */
    fun play(track: Track, source: List<Track> = listOf(track))
    fun toggleRepeat()
    fun toggleShuffle()
    fun previous()
    fun next()
    fun seekTo(positionMs: Long)
    fun togglePause()
    fun stop()
}
