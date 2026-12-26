package kz.student.muzkatalog.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kz.student.muzkatalog.ui.theme.Dusk
import kz.student.muzkatalog.ui.theme.CoverColors
import kz.student.muzkatalog.ui.theme.coverColorsFrom

/** Плеер, мини-плеер, альбом басы мен карточкалар – бәрі бір аспан көк: мұқабаға қарай құбылмайды. */
@Composable
fun brandColors(): CoverColors {
    val background = MaterialTheme.colorScheme.background
    return remember(background) { coverColorsFrom(Dusk, background) }
}
