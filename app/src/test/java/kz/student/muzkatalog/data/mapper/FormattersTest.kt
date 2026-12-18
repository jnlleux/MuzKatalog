package kz.student.muzkatalog.data.mapper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {

    @Test
    fun `ұзақтық минут пен секундқа айналады`() {
        assertEquals("3:05", 185_000L.toDurationText())
        assertEquals("0:59", 59_999L.toDurationText())
    }

    @Test
    fun `ұзақтық жоқ болса сызықша`() {
        val unknown: Long? = null
        assertEquals("–", unknown.toDurationText())
        assertEquals("–", 0L.toDurationText())
    }

    @Test
    fun `шығу жылы күннен алынады`() {
        assertEquals(2017, "2017-01-21T12:00:00Z".toReleaseYear())
        assertNull("белгісіз".toReleaseYear())
        assertNull((null as String?).toReleaseYear())
    }

    @Test
    fun `мұқаба URL-і үлкейтіледі`() {
        val url = "https://is1-ssl.mzstatic.com/image/thumb/a/cover.jpg/100x100bb.jpg"
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/a/cover.jpg/600x600bb.jpg",
            url.toLargeArtwork()
        )
    }

    @Test
    fun `іздеу сөзі бір қалыпқа келеді`() {
        assertEquals("dimash kudaibergen", "  Dimash   Kudaibergen ".normalizeQuery())
    }

    @Test
    fun `плеер уақыты нөлде де көрсетіледі`() {
        assertEquals("0:00", 0L.toClockText())
        assertEquals("0:18", 18_400L.toClockText())
        assertEquals("0:00", (-500L).toClockText())
    }

    @Test
    fun `рецензия күні қазақша жазылады`() {
        // 2025-12-17 12:00 UTC: уақыт белдеуі қандай болса да, күні бірдей
        val text = 1_765_972_800_000L.toDateText()
        assertTrue(text, text.contains("2025"))
        assertTrue(text, text.contains("17"))
    }
}
