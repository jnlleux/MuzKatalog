package kz.student.muzkatalog.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Түс токендері (DESIGN.md, 2-бөлім). Экран бейтарап, ал түсті дақты
 * тек мұқабадан алынған түс береді (CoverColors.kt).
 */

// Ашық тема
private val BgLight = Color(0xFFF4F4F1)
private val FieldLight = Color(0xFFE8E7E2)
private val LineLight = Color(0xFFDEDDD7)
private val InkLight = Color(0xFF121212)
private val MutedLight = Color(0xFF5C5B57)

// Қараңғы тема
private val BgDark = Color(0xFF121212)
private val FieldDark = Color(0xFF242424)
private val LineDark = Color(0xFF2A2A2A)
private val InkDark = Color(0xFFF2EFEA)
private val MutedDark = Color(0xFFA8A39B)

/** Мұқаба жоқ немесе әлі жүктелмеген кездегі түс. */
val TintFallback = Color(0xFF3D3A36)

/** «Интернет жоқ» жолағы. */
val WarnContainerLight = Color(0xFFFFF1C9)
val OnWarnContainerLight = Color(0xFF4A3A00)
val WarnContainerDark = Color(0xFF3A3000)
val OnWarnContainerDark = Color(0xFFFFE08A)

val LightColors = lightColorScheme(
    primary = InkLight,
    onPrimary = Color.White,
    secondaryContainer = FieldLight,
    onSecondaryContainer = InkLight,
    background = BgLight,
    onBackground = InkLight,
    surface = BgLight,
    onSurface = InkLight,
    surfaceVariant = FieldLight,
    onSurfaceVariant = MutedLight,
    surfaceContainer = BgLight,
    surfaceContainerHigh = FieldLight,
    surfaceContainerHighest = FieldLight,
    surfaceContainerLowest = Color.White,
    // Төменгі терезе (bottom sheet) фоны: Material-дың күлгін реңкінің орнына
    surfaceContainerLow = Color.White,
    outline = MutedLight,
    outlineVariant = LineLight,
    error = Color(0xFFB3261E),
)

val DarkColors = darkColorScheme(
    primary = InkDark,
    onPrimary = BgDark,
    secondaryContainer = FieldDark,
    onSecondaryContainer = InkDark,
    background = BgDark,
    onBackground = InkDark,
    surface = BgDark,
    onSurface = InkDark,
    surfaceVariant = FieldDark,
    onSurfaceVariant = MutedDark,
    surfaceContainer = BgDark,
    surfaceContainerHigh = FieldDark,
    surfaceContainerHighest = FieldDark,
    surfaceContainerLowest = Color(0xFF1C1C1C),
    surfaceContainerLow = Color(0xFF1C1C1C),
    outline = MutedDark,
    outlineVariant = LineDark,
    error = Color(0xFFF2B8B5),
)
