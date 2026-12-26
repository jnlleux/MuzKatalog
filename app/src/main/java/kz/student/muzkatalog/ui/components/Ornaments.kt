package kz.student.muzkatalog.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.sqrt

/*
 * Қазақ ою-өрнектері. Бәрі бір мотивтен – қошқар мүйізден құралады да, Canvas арқылы салынады.
 * Ережесі: бір бетте бір ғана ұсақ өрнек, тізім мен мәтіннің жанында өрнек болмайды.
 *  - HornEmblem      – мұқабасы жоқ туындының белгісі;
 *  - Shanyraq        – жүктелу белгісі.
 * Өрнек – безендіру, сондықтан TalkBack оны оқымайды.
 */

private const val SHANYRAQ_TURN_MS = 4_000
private const val FINE_LINE = 6f

/** Қошқар мүйіз: түбі (0, 0) нүктесінде, 80 бірлік жоғары өседі. */
private fun hornPath() = Path().apply {
    listOf(-1f, 1f).forEach { side ->
        moveTo(0f, 0f)
        cubicTo(0f, -40f, side * 6, -80f, side * 26, -80f)
        cubicTo(side * 44, -80f, side * 50, -55f, side * 39, -41f)
        cubicTo(side * 29, -29f, side * 13, -37f, side * 15, -52f)
        cubicTo(side * 17, -63f, side * 29, -62f, side * 29, -53f)
    }
}

private fun DrawScope.drawHorn(horn: Path, color: Color, width: Float = 12f) =
    drawPath(horn, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

/** middle нүктесінен degrees бағытына қараған мүйіз. length – ұзындығы. */
private fun DrawScope.drawFineHorn(horn: Path, middle: Offset, degrees: Float, length: Float, color: Color) {
    translate(middle.x, middle.y) {
        rotate(degrees, pivot = Offset.Zero) {
            scale(length / 84f, pivot = Offset.Zero) { drawHorn(horn, color, FINE_LINE) }
        }
    }
}

/** Кішкентай қошқар мүйіз: мұқабасы жоқ туындының белгісі. */
@Composable
fun HornEmblem(color: Color, modifier: Modifier = Modifier) {
    val horn = remember { hornPath() }
    Canvas(modifier) {
        val length = size.minDimension * 0.36f
        drawFineHorn(horn, center.copy(y = center.y + length / 2), 0f, length, color)
    }
}

/** Айналып тұрған шаңырақ. Телефонда анимация өшірулі болса, қозғалмайды. */
@Composable
fun Shanyraq(color: Color, modifier: Modifier = Modifier) {
    val angle by rememberInfiniteTransition(label = "shanyraq").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(SHANYRAQ_TURN_MS, easing = LinearEasing)),
        label = "angle"
    )
    Canvas(modifier.graphicsLayer { rotationZ = angle }) { drawShanyraq(color, center, size.minDimension / 2) }
}

fun DrawScope.drawShanyraq(color: Color, middle: Offset, radius: Float) {
    // Күлдіреуіш: бір-бірін қиған үш-үштен иілген ағаш
    val bars = Path().apply {
        listOf(-17f, 0f, 17f).forEach { shift ->
            val end = sqrt(86f * 86f - shift * shift)
            moveTo(shift, -end)
            quadraticTo(shift * 2.2f, 0f, shift, end)
            moveTo(-end, shift)
            quadraticTo(0f, shift * 2.2f, end, shift)
        }
    }
    translate(middle.x, middle.y) {
        scale(radius / 100f, pivot = Offset.Zero) {
            drawCircle(color, radius = 92f, center = Offset.Zero, style = Stroke(14f))
            drawPath(bars, color, style = Stroke(7f))
        }
    }
}
