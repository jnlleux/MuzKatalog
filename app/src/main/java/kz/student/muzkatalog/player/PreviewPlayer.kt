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
    /** Кезектегі келесі әндер (ең көбі 10). */
    val upNext: List<Track> = emptyList(),
    /** true – әнді YouTube плеері ойнатады, MediaPlayer қатыспайды. */
    val isVideo: Boolean = false,
    /** YouTube-тағы ән сұралған сайын өседі: VideoViewModel соған қарап іздейді не кідіртеді. */
    val videoRequests: Int = 0
) {
    val hasNext: Boolean get() = upNext.isNotEmpty()

    /** 0f..1f: превью сақинасы мен прогресс сызығы үшін. */
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/**
 * Ойнатқыш: iTunes превьюі, Jamendo-дағы толық трек және телефондағы файл. Интерфейс болғандықтан, тестте
 * MediaPlayer-сіз жалған нұсқасын қолдана аламыз.
 */
interface PreviewPlayer {
    val state: StateFlow<PlayerState>

    /** Басқа трек болса – соны бастайды, сол трек болса – кідіртеді/жалғастырады. */
    fun play(track: Track)

    /** play сияқты, бірақ трек біткенде queue ішіндегі келесісі өзі басталады. */
    fun playQueue(track: Track, queue: List<Track>)

    /** Кезектегі басқа әнге секіру: кезек өзгермейді. */
    fun jumpTo(track: Track)

    /** Кезектің соңына қосады: «Менің толқыным» осылай бітпейді. */
    fun addToQueue(tracks: List<Track>)
    fun togglePause()
    fun seekTo(positionMs: Long)
    fun next()

    /** Трек 3 секундтан артық ойнаса – басына, әйтпесе алдыңғы трекке. */
    fun previous()
    fun stop()
}

/** Кезекке тек аудиосы бар тректер кіреді, әйтпесе ойнату сол жерде тоқтап қалады. */
fun List<Track>.playable(): List<Track> = filter { it.canPlay }
