package kz.student.muzkatalog.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

/** Мұқаба қандай түсті болса да, мәтін оқылуы керек (контраст ≥ 4.5:1). */
class CoverColorsTest {

    private val lightBg = Color(0xFFF7F5EF)
    private val darkBg = Color(0xFF0C1B26)

    private val covers = listOf(
        Color(0xFF5A3B2E), // қоңыр
        Color(0xFFFFE680), // ашық сары – ең қиын жағдай
        Color(0xFFF2F2F2), // ақ дерлік
        Color(0xFF101010), // қара дерлік
        Color(0xFF2E7DD7)  // көк
    )

    @Test
    fun `ақ мәтін карточкада оқылады`() {
        covers.forEach { cover ->
            val colors = coverColorsFrom(cover, lightBg)
            assertTrue("$cover", contrast(Color.White, colors.container) >= 4.5)
        }
    }

    @Test
    fun `ашық фондағы акцент мәтіні оқылады`() {
        covers.forEach { cover ->
            val colors = coverColorsFrom(cover, lightBg)
            assertTrue("$cover", contrast(colors.accentText, lightBg) >= 4.5)
        }
    }

    @Test
    fun `қараңғы фондағы акцент мәтіні оқылады`() {
        covers.forEach { cover ->
            val colors = coverColorsFrom(cover, darkBg)
            assertTrue("$cover", contrast(colors.accentText, darkBg) >= 4.5)
        }
    }

    @Test
    fun `контраст формуласы ақ пен қараға 21 береді`() {
        val value = contrast(Color.White, Color.Black)
        assertTrue(value > 20.9 && value < 21.1)
    }

    @Test
    fun `мұқабасыз тректің фоны ақ белгішемен анық көрінеді`() {
        PlaceholderColors.forEach { assertTrue(contrast(Color.White, it) >= 4.5) }
        assertEquals(placeholderColor("SOS"), placeholderColor("SOS"))
    }

    @Test
    fun `екі темада да мәтін мен батырма оқылады`() {
        listOf(LightColors, DarkColors).forEach { scheme ->
            assertTrue(contrast(scheme.onPrimary, scheme.primary) >= 4.5)
            assertTrue(contrast(scheme.onSurfaceVariant, scheme.background) >= 4.5)
            assertTrue(contrast(scheme.onSurfaceVariant, scheme.surfaceContainerHigh) >= 4.5)
            assertTrue(contrast(scheme.primary, scheme.background) >= 4.5)
            assertTrue(contrast(scheme.error, scheme.background) >= 4.5)
        }
        assertTrue(contrast(OnApricot, Apricot) >= 4.5)
    }
}
