package kz.student.muzkatalog.ui.catalog

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.isActive
import kz.student.muzkatalog.R
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.player.WaveMode
import kz.student.muzkatalog.ui.components.isDarkTheme
import kz.student.muzkatalog.ui.theme.Apricot
import kz.student.muzkatalog.ui.theme.DawnSkyLight
import kz.student.muzkatalog.ui.theme.Mist
import kz.student.muzkatalog.ui.theme.Moon
import kz.student.muzkatalog.ui.theme.OnApricot
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.WaveHills
import kz.student.muzkatalog.ui.theme.WaveNight
import kotlin.math.PI
import kotlin.math.sin

private const val WAVE_MS = 12_000
private const val WAVE_STEPS = 48
private const val SWELL_MS = 900

/** Күннің орталығы карточка биіктігінің осы бөлігінде: батырма да, сәулесі де соған туралайды. */
private const val SUN_Y = 0.29f

/**
 * «Менің толқыным»: дала үстінен көтерілген күн (түнде – ай) ойнату батырмасының өзі.
 * Музыка ойнағанда дала толқындары қозғалып, биіктейді. Астында көңіл күй таңдалады.
 */
@Composable
fun WaveHero(playerState: PlayerState, waveMode: WaveMode?, onWave: (WaveMode) -> Unit) {
    val isDark = isDarkTheme()
    val isPlaying = waveMode != null && playerState.isPlaying
    val phase = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        // Телефонда анимация өшірулі болса, толқын қозғалмайды
        val animationsOff = coroutineContext[MotionDurationScale]?.scaleFactor == 0f
        while (isPlaying && !animationsOff && isActive) {
            phase.animateTo(1f, tween(((1f - phase.value) * WAVE_MS).toInt().coerceAtLeast(1), easing = LinearEasing))
            phase.snapTo(0f)
        }
    }
    val swell by animateFloatAsState(if (isPlaying) 1f else 0.55f, tween(SWELL_MS), label = "swell")
    val sun = if (isDark) Moon else Color.White

    Box(
        Modifier
            .fillMaxWidth()
            .height(Spacing.waveHero)
            .clip(Radius.panel)
            .background(Brush.verticalGradient(if (isDark) WaveNight else DawnSkyLight))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height * SUN_Y)
            val glow = size.height * (0.34f + 0.10f * swell)
            drawCircle(Brush.radialGradient(listOf(sun.copy(alpha = 0.60f), sun.copy(alpha = 0f)), center, glow), glow, center)
            WaveHills.forEachIndexed { layer, color -> drawPath(hill(size, layer, phase.value, swell), color) }
        }
        Surface(
            onClick = { onWave(waveMode ?: WaveMode.FOR_YOU) },
            shape = CircleShape,
            color = sun,
            contentColor = OnApricot,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = Spacing.waveSunTop)
                .size(Spacing.waveSun)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (isPlaying) R.string.player_pause else R.string.wave_play),
                    modifier = Modifier.size(Spacing.iconLarge)
                )
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(bottom = Spacing.l)
        ) {
            Text(
                text = stringResource(R.string.wave_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Mist,
                modifier = Modifier
                    .padding(horizontal = Spacing.xl)
                    .semantics { heading() }
            )
            val track = playerState.track?.takeIf { waveMode != null }
            Text(
                text = track?.let { "${it.name} · ${it.artistName}" } ?: stringResource(R.string.wave_body),
                style = MaterialTheme.typography.bodyMedium,
                color = Mist.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = Spacing.xl)
            )
            Row(
                modifier = Modifier
                    .padding(top = Spacing.m)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.l),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s)
            ) {
                WaveMode.entries.forEach { mode -> MoodChip(mode, isSelected = mode == waveMode) { onWave(mode) } }
            }
        }
    }
}

@Composable
private fun MoodChip(mode: WaveMode, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) Apricot else Mist.copy(alpha = 0.18f))
            .clickable(onClick = onClick)
            .heightIn(min = Spacing.iconLarge)
            .padding(horizontal = Spacing.l),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(mode.label()),
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) OnApricot else Mist
        )
    }
}

@StringRes
fun WaveMode.label(): Int = when (this) {
    WaveMode.FOR_YOU -> R.string.wave_for_you
    WaveMode.LOVED -> R.string.wave_loved
    WaveMode.NEW -> R.string.wave_new
    WaveMode.CALM -> R.string.wave_calm
    WaveMode.ENERGY -> R.string.wave_energy
}

/** Алдыңғы төбе жылдамырақ жүреді. phase 0..1 – бүтін айналым саны, сондықтан қайталанғанда секірмейді. */
private fun hill(size: Size, layer: Int, phase: Float, swell: Float) = Path().apply {
    val top = size.height * (0.50f + 0.075f * layer)
    val height = size.height * (0.055f - 0.008f * layer) * swell
    val turn = 2 * PI.toFloat()
    moveTo(0f, size.height)
    repeat(WAVE_STEPS + 1) { i ->
        val t = i.toFloat() / WAVE_STEPS
        val main = sin(turn * (t * (0.9f + 0.25f * layer) - phase * (layer + 1) + layer * 0.37f))
        val ripple = sin(turn * (t * 2.3f + phase * 2 + layer * 0.6f))
        lineTo(size.width * t, top + height * (main + 0.35f * ripple))
    }
    lineTo(size.width, size.height)
    close()
}
