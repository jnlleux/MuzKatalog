package kz.student.muzkatalog.player

import kz.student.muzkatalog.domain.model.Track
import org.junit.Assert.*
import org.junit.Test

class PreviewQueueTest {
    @Test fun completionAdvancesPastUnavailableTracks() {
        val queue = requireNotNull(PreviewQueue.select(first, listOf(first, missing, last)))
        assertEquals(last, queue.afterCompletion(false)?.current)
    }

    @Test fun completionStopsAtEndWithoutWrapping() {
        val queue = requireNotNull(PreviewQueue.select(last, listOf(first, last)))
        assertNull(queue.afterCompletion(false))
    }

    @Test fun repeatWorksForSinglePreviewAndCanBeDisabled() {
        val queue = requireNotNull(PreviewQueue.select(first, listOf(first)))
        assertSame(queue, queue.afterCompletion(true))
        assertNull(queue.afterCompletion(false))
    }

    @Test fun manualNextStillWorksWhenRepeating() {
        val queue = requireNotNull(PreviewQueue.select(first, listOf(first, last)))
        val repeated = requireNotNull(queue.afterCompletion(true))
        assertEquals(first, repeated.current)
        assertEquals(last, repeated.next()?.current)
    }

    @Test fun completionFollowsExistingShuffleOrder() {
        val queue = requireNotNull(PreviewQueue.select(last, listOf(first, last)))
            .toggleShuffle(kotlin.random.Random(1))
        assertSame(queue, queue.afterCompletion(true))
        val advanced = requireNotNull(queue.afterCompletion(false))
        assertTrue(advanced.shuffled)
        assertEquals(first, advanced.current)
        assertNull(advanced.afterCompletion(false))
    }

    @Test fun shuffleKeepsCurrentAndVisitsEveryPlayableTrackOnce() {
        val middle = first.copy(id = 4L)
        val tracks = listOf(first, missing, middle, last, last)
        val queue = requireNotNull(PreviewQueue.select(middle, tracks))
            .toggleShuffle(kotlin.random.Random(42))
        assertTrue(queue.shuffled)
        assertFalse(queue.hasPrevious)
        assertEquals(middle, queue.current)
        val order = generateSequence(queue) { it.next() }.map { it.current }.toList()
        assertEquals(3, order.size)
        assertEquals(setOf(first, middle, last), order.toSet())
        assertEquals(middle, queue.next()?.previous()?.current)
    }

    @Test fun disablingShuffleRestoresOriginalPositionAfterMoving() {
        val queue = requireNotNull(PreviewQueue.select(last, listOf(first, last)))
        val moved = requireNotNull(queue.toggleShuffle().next())
        assertTrue(moved.shuffled)
        val restored = moved.toggleShuffle()
        assertFalse(restored.shuffled)
        assertEquals(first, restored.current)
        assertFalse(restored.hasPrevious)
        assertEquals(last, restored.next()?.current)
    }

    @Test fun singleTrackCannotBeShuffled() {
        val queue = requireNotNull(PreviewQueue.select(first, listOf(first, missing)))
        assertFalse(queue.toggleShuffle().shuffled)
    }

    private val first = Track(1L, "A", "Artist", null, null, null, "a", "")
    private val last = first.copy(id = 3L, previewUrl = "b")
    private val missing = first.copy(id = 2L, previewUrl = null)

    @Test fun skipsMissingAndBlankPreviewsInBothDirections() {
        val tracks = listOf(first, missing, missing.copy(id = 4L, previewUrl = " "), last)
        val queue = requireNotNull(PreviewQueue.select(first, tracks))
        assertEquals(last, queue.next()?.current)
        assertEquals(first, queue.next()?.previous()?.current)
    }

    @Test fun stopsAtBothEnds() {
        val queue = requireNotNull(PreviewQueue.select(last, listOf(first, last)))
        assertFalse(queue.hasNext)
        assertNull(queue.next())
        assertNull(queue.previous()?.previous())
    }

    @Test fun rejectsUnavailableTrack() {
        assertNull(PreviewQueue.select(missing, listOf(first)))
    }

    @Test fun missingSourceFallsBackToSingleTrack() {
        val queue = requireNotNull(PreviewQueue.select(first, emptyList()))
        assertEquals(first, queue.current)
        assertFalse(queue.hasPrevious)
        assertFalse(queue.hasNext)
    }

    @Test fun keepsSnapshotAndSkipsDuplicateIds() {
        val tracks = mutableListOf(last, last, first)
        val queue = requireNotNull(PreviewQueue.select(last, tracks))
        tracks.clear()
        assertEquals(first, queue.next()?.current)
    }
}
