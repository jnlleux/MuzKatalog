package kz.student.muzkatalog.player

import kz.student.muzkatalog.domain.model.Track
import org.junit.Assert.*
import org.junit.Test

class PreviewQueueTest {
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
