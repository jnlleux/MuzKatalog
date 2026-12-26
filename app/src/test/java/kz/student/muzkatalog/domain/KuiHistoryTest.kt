package kz.student.muzkatalog.domain

import kz.student.muzkatalog.data.repository.HeritageCatalogSource
import kz.student.muzkatalog.domain.model.KuiHistory
import kz.student.muzkatalog.testutil.testTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KuiHistoryTest {

    @Test
    fun `әр күйші мен тарихы бар күй каталогта бар`() {
        val catalog = HeritageCatalogSource.KUI.toMap()
        assertEquals(catalog.keys, KuiHistory.all.map { it.name }.toSet())
        KuiHistory.all.forEach { kuishi ->
            assertTrue(kuishi.name, kuishi.sources.isNotEmpty())
            kuishi.stories.forEach { assertTrue(it.title, it.title in catalog.getValue(kuishi.name)) }
        }
    }

    @Test
    fun `тарих күйдің атауы мен авторы бойынша табылады`() {
        val track = testTrack(1, "Ақсақ құлан")
        assertEquals("Ақсақ құлан", KuiHistory.story(track.copy(artistName = "Халық күйі"))?.title)
        assertNull(KuiHistory.story(track.copy(artistName = "Басқа әнші")))
    }
}
