package kz.student.muzkatalog.work

import org.junit.Assert.assertEquals
import org.junit.Test

class CachePolicyTest {

    @Test
    fun `шек дәл жеті күн бұрынғы уақыт`() {
        val day = 24 * 60 * 60 * 1000L

        assertEquals(3 * day, cacheCutoff(now = 10 * day))
    }
}
