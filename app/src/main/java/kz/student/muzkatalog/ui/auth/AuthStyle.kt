package kz.student.muzkatalog.ui.auth

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kz.student.muzkatalog.ui.theme.DawnSkyDark
import kz.student.muzkatalog.ui.theme.DawnSkyLight
import kz.student.muzkatalog.ui.theme.Dusk
import kz.student.muzkatalog.ui.theme.Moon

/**
 * Кіру беттерінің фоны: ашық темада таңғы, қараңғыда түнгі дала. hasScene = false болса, тек аспан қалады:
 * ұзын форманың астында төбелер мәтінге кедергі жасар еді.
 */
fun Modifier.dawn(background: Color, hasScene: Boolean = false): Modifier = drawWithCache {
    val isDark = background.luminance() < 0.5f
    val sky = Brush.verticalGradient(if (isDark) DawnSkyDark else DawnSkyLight)
    val w = size.width
    val bottom = 470.dp.toPx()
    // Әр төбе: сол жағы, ортасы және оң жағы (жоғарыдан dp)
    val hills = listOf(Triple(262f, 214f, 258f), Triple(306f, 268f, 276f), Triple(352f, 344f, 318f)).map { (left, middle, right) ->
        Path().apply {
            moveTo(0f, left.dp.toPx())
            cubicTo(w * 0.3f, middle.dp.toPx(), w * 0.62f, (middle + 46).dp.toPx(), w, right.dp.toPx())
            lineTo(w, bottom)
            lineTo(0f, bottom)
            close()
        }
    }
    val hill = Dusk.copy(alpha = if (isDark) 0.55f else 0.26f)
    val fade = Brush.verticalGradient(listOf(hill, hill, hill.copy(alpha = 0f)), startY = 214.dp.toPx(), endY = bottom)
    // Киіз үй: табаны (x, y) нүктесінде
    val x = w * 0.27f
    val y = 336.dp.toPx()
    val u = 1.dp.toPx()
    val yurt = Path().apply {
        moveTo(x - 24 * u, y)
        lineTo(x - 24 * u, y - 13 * u)
        cubicTo(x - 20 * u, y - 25 * u, x - 8 * u, y - 30 * u, x - 5 * u, y - 31 * u)
        lineTo(x + 5 * u, y - 31 * u)
        cubicTo(x + 8 * u, y - 30 * u, x + 20 * u, y - 25 * u, x + 24 * u, y - 13 * u)
        lineTo(x + 24 * u, y)
        close()
    }
    onDrawBehind {
        drawRect(sky)
        if (hasScene) {
            hills.take(2).forEach { drawPath(it, fade) }
            drawPath(yurt, if (isDark) Moon else Color.White)
            drawPath(hills.last(), fade)
        }
    }
}
