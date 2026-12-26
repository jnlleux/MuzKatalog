package kz.student.muzkatalog.player

/** Плеер осынша уақыт бір орынды қайтара берсе, оған сенбейміз. */
private const val STALL_MS = 1_000L

/**
 * Кей эмуляторда дыбыс шығып тұрса да, MediaPlayer.currentPosition 0-де тұрып қалады.
 * Сондай кезде уақытты өзіміз санаймыз. Плеер қайта дұрыс жауап берсе, соныкін аламыз.
 */
class PositionTracker {
    private var reported = -1L
    private var base = 0L
    private var stalledMs = 0L

    fun reset(positionMs: Long = 0L) {
        reported = -1L
        base = positionMs
        stalledMs = 0L
    }

    /** elapsedMs – алдыңғы шақырудан бері ойнаған уақыт (буферлеу кезінде 0). */
    fun update(playerPositionMs: Long, elapsedMs: Long, speed: Float, durationMs: Long): Long {
        when {
            // reset-тен кейінгі алғашқы жауап: seek әлі орындалмаған болуы мүмкін, base өзгермейді
            reported < 0 -> reported = playerPositionMs
            playerPositionMs != reported -> {
                reported = playerPositionMs
                base = playerPositionMs
                stalledMs = 0L
            }
            else -> stalledMs += (elapsedMs * speed).toLong()
        }
        val position = if (stalledMs > STALL_MS) base + stalledMs else base
        return position.coerceIn(0L, durationMs.coerceAtLeast(0L))
    }
}
