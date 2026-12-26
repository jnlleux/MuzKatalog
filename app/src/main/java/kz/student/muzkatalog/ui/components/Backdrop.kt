package kz.student.muzkatalog.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.R
import kz.student.muzkatalog.domain.model.AppTheme
import kz.student.muzkatalog.ui.theme.BackdropDark
import kz.student.muzkatalog.ui.theme.BackdropLight
import kz.student.muzkatalog.ui.theme.Moon
import kz.student.muzkatalog.ui.theme.MoonCrater

@Composable
fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Шыны сияқты жартылай мөлдір бет: астынан таң түстері көрініп тұрады. */
@Composable
fun glass(): Color = Color.White.copy(alpha = if (isDarkTheme()) 0.10f else 0.62f)

/**
 * Беттің фонындағы жұмсақ таң түстері. Blur емес, радиалды градиент: Android 8-де де жұмыс істейді
 * және тізім айналғанда қайта есептелмейді.
 */
fun Modifier.dawnBackdrop(background: Color): Modifier = drawWithCache {
    val colors = if (background.luminance() < 0.5f) BackdropDark else BackdropLight
    val spots = listOf(0.05f to 0.08f, 0.95f to 0.22f, 0.10f to 0.60f, 0.95f to 0.88f)
    val brushes = colors.zip(spots) { color, (x, y) ->
        Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = 0f)),
            center = Offset(size.width * x, size.height * y),
            radius = size.maxDimension * 0.42f
        )
    }
    onDrawBehind {
        drawRect(background)
        brushes.forEach { drawRect(it) }
    }
}

/** Ашық ↔ қараңғы. Таңдау есте сақталады; «Жүйе бойынша» күйі профильде қалады. */
@Composable
fun rememberThemeToggle(): () -> Unit {
    val session = (LocalContext.current.applicationContext as MuzKatalogApp).container.sessionStore
    val next = if (isDarkTheme()) AppTheme.LIGHT else AppTheme.DARK
    return { session.setTheme(next) }
}

/** Басты беттегі бір ғана белгіше: қараңғыда – күн, ашықта – ай. */
@Composable
fun ThemeButton(onToggle: () -> Unit) {
    val isDark = isDarkTheme()
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = stringResource(if (isDark) R.string.theme_to_light else R.string.theme_to_dark)
        )
    }
}

/** Кіру бетіндегі күн не ай. Басса, күн мен түн ауысады. */
@Composable
fun SunOrMoon(size: Dp, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val isDark = isDarkTheme()
    val label = stringResource(if (isDark) R.string.theme_to_light else R.string.theme_to_dark)
    Box(
        modifier
            .size(size)
            .drawBehind {
                val glow = if (isDark) Moon else Color.White
                drawCircle(
                    brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.55f), glow.copy(alpha = 0f)), center, this.size.minDimension),
                    radius = this.size.minDimension
                )
            }
            .clip(CircleShape)
            .clickable(onClick = onToggle)
            .semantics { contentDescription = label }
            .drawBehind {
                val r = this.size.minDimension / 2
                drawCircle(if (isDark) Moon else Color.White, r)
                if (isDark) {
                    listOf(Triple(-0.30f, -0.25f, 0.17f), Triple(0.28f, 0.18f, 0.24f), Triple(-0.18f, 0.42f, 0.11f)).forEach { (x, y, k) ->
                        drawCircle(MoonCrater, r * k, Offset(center.x + r * x, center.y + r * y))
                    }
                }
            }
    )
}
