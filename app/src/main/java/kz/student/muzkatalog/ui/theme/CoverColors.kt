package kz.student.muzkatalog.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

/**
 * Мұқабадан алынған түстер (фирмалық ход, DESIGN.md).
 * container – ақ мәтінмен карточка фоны; soft – альбом бетінің жоғарғы бөлігі;
 * accentText – фондағы «ойнап тұр» мәтіні.
 */
@Immutable
data class CoverColors(
    val container: Color,
    val onContainer: Color,
    val onContainerMuted: Color,
    val soft: Color,
    val accentText: Color
)

private const val MIN_CONTRAST = 4.5

/** WCAG контрасты: (ашық + 0.05) / (қою + 0.05). */
fun contrast(a: Color, b: Color): Double {
    val la = a.luminance().toDouble()
    val lb = b.luminance().toDouble()
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
}

/** Түсті шартқа жеткенше біртіндеп target түсіне жақындатады (ең көбі 20 қадам). */
private fun Color.shiftUntil(target: Color, ok: (Color) -> Boolean): Color {
    var color = this
    repeat(20) {
        if (ok(color)) return color
        color = lerp(color, target, 0.15f)
    }
    return color
}

/**
 * Негізгі түстен (base) экранға қажет реңктерді есептейді.
 * background – экран фоны (ашық не қараңғы тема).
 */
fun coverColorsFrom(base: Color, background: Color): CoverColors {
    val darkBackground = background.luminance() < 0.5f

    // Ақ мәтін оқылатындай қоюлатамыз
    val container = base.shiftUntil(Color.Black) { contrast(Color.White, it) >= MIN_CONTRAST }

    val soft = lerp(base, background, if (darkBackground) 0.7f else 0.85f)

    // Фондағы мәтін: ашық фонда қоюлатамыз, қараңғы фонда ашамыз
    val accentText = base.shiftUntil(if (darkBackground) Color.White else Color.Black) {
        contrast(it, background) >= MIN_CONTRAST && contrast(it, soft) >= MIN_CONTRAST
    }

    return CoverColors(
        container = container,
        onContainer = Color.White,
        onContainerMuted = Color.White.copy(alpha = 0.8f),
        soft = soft,
        accentText = accentText
    )
}

/** Мұқаба жоқ немесе әлі жүктелмеген кезде. */
fun fallbackCoverColors(background: Color) = coverColorsFrom(TintFallback, background)
