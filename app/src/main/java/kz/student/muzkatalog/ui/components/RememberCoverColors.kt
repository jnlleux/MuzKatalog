package kz.student.muzkatalog.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kz.student.muzkatalog.ui.theme.CoverColors
import kz.student.muzkatalog.ui.theme.coverColorsFrom
import kz.student.muzkatalog.ui.theme.fallbackCoverColors

/**
 * Мұқабаның негізгі түсін алып, CoverColors қайтарады.
 * Алдымен бейтарап түс көрсетіледі, сурет жүктелген соң түс ауысады.
 * Сурет Coil кэшінен алынады, сондықтан желіге қайта сұраныс кетпейді.
 */
@Composable
fun rememberCoverColors(url: String?): CoverColors {
    val context = LocalContext.current
    val background = MaterialTheme.colorScheme.background
    var colors by remember(url, background) { mutableStateOf(fallbackCoverColors(background)) }

    LaunchedEffect(url, background) {
        if (url == null) return@LaunchedEffect
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(128) // түс табуға кішкене сурет жеткілікті
            .allowHardware(false) // Palette пиксельдерді оқи алуы үшін
            .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return@LaunchedEffect
        val base = withContext(Dispatchers.Default) {
            val palette = Palette.from(result.drawable.toBitmap()).generate()
            palette.darkMutedSwatch?.rgb
                ?: palette.darkVibrantSwatch?.rgb
                ?: palette.dominantSwatch?.rgb
        } ?: return@LaunchedEffect
        colors = coverColorsFrom(Color(base), background)
    }
    return colors
}
