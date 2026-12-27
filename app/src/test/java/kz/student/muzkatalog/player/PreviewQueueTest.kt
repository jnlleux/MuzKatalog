package kz.student.muzkatalog.player

import kz.student.muzkatalog.domain.model.Track
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class PreviewQueueTest {
    private val tracks = (1L..15L).map { Track(it, "T$it", "Artist", null, null, null, "url", "") }
    private val current = tracks[4]
    private val queue = PreviewQueue(Random(42))

    @Test fun shuffleKeepsCurrentAndVisitsEachTrackOnce() {
        queue.select(current, tracks + current, true)
        val rest = queue.upcoming(current, 20)
        assertNull(queue.neighbour(current, -1))
        assertEquals(14, rest.size)
        assertEquals((tracks - current).toSet(), rest.toSet())
        assertEquals(current, queue.neighbour(rest.first(), -1))
    }

    @Test fun disablingRestoresOrderAtNewPosition() {
        queue.select(current, tracks, true)
        val moved = requireNotNull(queue.neighbour(current, 1))
        queue.setShuffle(moved, false)
        val index = tracks.indexOf(moved)
        assertEquals(tracks.getOrNull(index - 1), queue.neighbour(moved, -1))
        assertEquals(tracks.getOrNull(index + 1), queue.neighbour(moved, 1))
    }

    @Test fun shuffleIsStableWhenAlreadyEnabled() {
        queue.select(current, tracks, true)
        val order = queue.upcoming(current, 20)
        queue.setShuffle(current, true)
        assertEquals(order, queue.upcoming(current, 20))
    }

    @Test fun singleTrackDoesNotWrap() {
        queue.select(current, emptyList(), true)
        assertNull(queue.neighbour(current, 1))
        assertTrue(queue.upcoming(current, 10).isEmpty())
    }

    @Test fun displayLimitDoesNotTruncateQueue() {
        queue.select(tracks.first(), tracks, false)
        assertEquals(10, queue.upcoming(tracks.first(), 10).size)
        assertEquals(tracks.last(), queue.neighbour(tracks[13], 1))
    }

    @Test fun appendedWaveSurvivesRestore() {
        queue.select(current, tracks.take(5), true)
        queue.append(tracks.drop(5))
        queue.setShuffle(current, false)
        assertEquals(tracks.drop(5), queue.upcoming(current, 10))
    }

    @Test fun waveCanReusePreviouslyPlayedSongs() {
        queue.select(current, tracks.take(5), false)
        queue.append(tracks.take(3))
        assertEquals(tracks.take(3), queue.upcoming(current, 10))
    }
}
