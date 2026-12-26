package kz.student.muzkatalog.player

import kz.student.muzkatalog.domain.model.Track
import org.junit.Assert.*
import org.junit.Test

class PlayerSeekTest {
    private val track = Track(1L, "A", "Artist", null, null, null, "a", "")
    private val paused = PlayerState(track = track, durationMs = 30000L, positionMs = 4000L)

    @Test fun rewindStopsAtZero() = assertEquals(0L, paused.seekTarget(-1000L))
    @Test fun forwardStopsAtDuration() = assertEquals(30000L, paused.seekTarget(34000L))
    @Test fun pausedTrackAllowsSeek() = assertEquals(12000L, paused.seekTarget(12000L))
    @Test fun playingTrackAllowsSeek() = assertEquals(5000L, paused.copy(isPlaying = true).seekTarget(5000L))
    @Test fun loadingAndFailedTracksRejectSeek() {
        assertNull(paused.copy(isLoading = true).seekTarget(100L))
        assertNull(paused.copy(hasError = true).seekTarget(100L))
    }
    @Test fun unknownDurationAndClosedPlayerRejectSeek() {
        assertNull(paused.copy(durationMs = 0L).seekTarget(100L))
        assertNull(paused.copy(track = null).seekTarget(100L))
    }
}
