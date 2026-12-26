package kz.student.muzkatalog.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.isActive
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.TonearmGrey
import kz.student.muzkatalog.ui.theme.VinylBlack

/*
 * Фирмалық ход: «күйтабақ». Әр трек – қабынан шығып тұрған табақ, плеер – граммофон.
 * Барлығы Canvas арқылы салынады, қосымша сурет файлы жоқ.
 */

private const val TURN_MS = 6_000
private const val SLEEVE_MS = 350
private const val GROOVES = 12

/** Айналатын күйтабақ, ортасында мұқаба. Трек кідірсе, сол қалпында тоқтайды. */
@Composable
fun Vinyl(
    coverUrl: String?,
    name: String,
    spinning: Boolean,
    modifier: Modifier = Modifier,
    labelFraction: Float = 0.42f
) {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        // Телефонда анимация өшірулі болса (қимылға сезімтал адамдар), табақ қозғалмайды
        val animationsOff = coroutineContext[MotionDurationScale]?.scaleFactor == 0f
        while (spinning && !animationsOff && isActive) {
            angle.snapTo(angle.value % 360f)
            angle.animateTo(angle.value + 360f, tween(TURN_MS, easing = LinearEasing))
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            // graphicsLayer: айналғанда мазмұн қайта салынбайды, тек бұрылады
            .graphicsLayer { rotationZ = angle.value },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) { drawDisc(labelFraction) }
        Artwork(coverUrl, Modifier.fillMaxSize(labelFraction), shape = CircleShape, name = name)
        Canvas(Modifier.fillMaxSize()) { drawCircle(TonearmGrey, radius = size.minDimension * 0.02f) }
    }
}

private fun DrawScope.drawDisc(labelFraction: Float) {
    val radius = size.minDimension / 2
    drawCircle(VinylBlack, radius)
    val inner = radius * (labelFraction + 0.06f)
    repeat(GROOVES) { i ->
        val r = inner + (radius * 0.97f - inner) * i / (GROOVES - 1)
        drawCircle(Color.White.copy(alpha = 0.10f), r, style = Stroke(width = radius * 0.007f))
    }
    // Жарық шағылысы: екі қарама-қарсы сына
    listOf(-42f, 138f).forEach { start ->
        drawArc(Color.White.copy(alpha = 0.09f), startAngle = start, sweepAngle = 22f, useCenter = true)
    }
    // Жиегі: қараңғы темада табақ фонға сіңіп кетпеуі керек
    drawCircle(Color.White.copy(alpha = 0.16f), radius * 0.99f, style = Stroke(width = radius * 0.012f))
}

/** Картон қаптан шығып тұрған табақ. Ойнағанда қап тарылып, табақ көбірек көрінеді де, айналады. */
@Composable
fun Sleeve(
    coverUrl: String?,
    name: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val cover by animateFloatAsState(if (isPlaying) 0.68f else 0.84f, tween(SLEEVE_MS), label = "sleeve")
    Box(modifier.aspectRatio(1f)) {
        Vinyl(
            coverUrl = coverUrl,
            name = name,
            spinning = isPlaying,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxSize(0.8f)
        )
        Artwork(
            url = coverUrl,
            name = name,
            shape = Radius.medium,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxSize(cover)
        )
    }
}
