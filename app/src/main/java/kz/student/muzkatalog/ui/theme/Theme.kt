package kz.student.muzkatalog.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Material-да жоқ қосымша түстер (офлайн жолағы). */
@Immutable
data class ExtraColors(val warnContainer: Color, val onWarnContainer: Color)

val LocalExtraColors = staticCompositionLocalOf {
    ExtraColors(WarnContainerLight, OnWarnContainerLight)
}

@Composable
fun MuzKatalogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val extra = if (darkTheme) {
        ExtraColors(WarnContainerDark, OnWarnContainerDark)
    } else {
        ExtraColors(WarnContainerLight, OnWarnContainerLight)
    }
    CompositionLocalProvider(LocalExtraColors provides extra) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            content = content
        )
    }
}
