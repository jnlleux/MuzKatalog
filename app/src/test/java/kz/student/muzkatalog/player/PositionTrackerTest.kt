package kz.student.muzkatalog.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PositionTrackerTest {

    private val tracker = PositionTracker()

    private fun tick(position: Long, elapsed: Long = 200, speed: Float = 1f) =
        tracker.update(position, elapsed, speed, durationMs = 30_000)

    @Test
    fun `плеер дұрыс жауап берсе, соның уақыты көрінеді`() {
        assertEquals(listOf(0L, 200L, 400L, 9_000L), listOf(0L, 200L, 400L, 9_000L).map { tick(it) })
    }

    @Test
    fun `плеер 0-де тұрып қалса, уақыт өзі саналады`() {
        tick(0)
        repeat(49) { tick(0) }
        assertEquals(10_000L, tick(0))
    }

    @Test
    fun `жылдамдық та ескеріледі`() {
        tick(0)
        repeat(9) { tick(0, speed = 1.5f) }
        assertEquals(3_000L, tick(0, speed = 1.5f))
    }

    @Test
    fun `буферлеу кезінде уақыт жүрмейді`() {
        tick(0)
        repeat(20) { tick(0, elapsed = 0) }
        assertEquals(0L, tick(0, elapsed = 0))
    }

    @Test
    fun `айналдырған соң жаңа орыннан жалғасады`() {
        repeat(20) { tick(0) }
        tracker.reset(15_000)
        assertEquals(15_000L, tick(0))
        repeat(9) { tick(0) }
        assertEquals(17_000L, tick(0))
    }

    @Test
    fun `трек ұзақтығынан асып кетпейді`() {
        repeat(300) { tick(0) }
        assertEquals(30_000L, tick(0))
    }
}
