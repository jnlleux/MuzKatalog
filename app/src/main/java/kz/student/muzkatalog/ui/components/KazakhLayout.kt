package kz.student.muzkatalog.ui.components

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.fromKazakhLayout

private const val KEY_LAYOUT = "kazakh_layout"

/** Компьютер пернетақтасы (эмулятор) тек ағылшын әріптерін жібереді. Қосулы болса, өрістер оны қазақшаға айналдырады. */
class KazakhLayout(private val prefs: SharedPreferences?, isOnByDefault: Boolean) {
    // Таңдау есте сақталады және барлық өріске ортақ. Preview-та prefs жоқ
    var isOn by mutableStateOf(prefs?.getBoolean(KEY_LAYOUT, isOnByDefault) ?: isOnByDefault)
        private set

    fun toggle() {
        isOn = !isOn
        prefs?.edit()?.putBoolean(KEY_LAYOUT, isOn)?.apply()
    }

    fun convert(text: String): String = if (isOn) text.fromKazakhLayout() else text
}

@Composable
fun rememberKazakhLayout(): KazakhLayout {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember {
        // Компьютер пернетақтасы жалғанса, бірден ҚАЗ; телефонның өз пернетақтасында қазақша әріп бар
        val hasComputerKeyboard = configuration.keyboard == Configuration.KEYBOARD_QWERTY
        KazakhLayout(context.getSharedPreferences("search", Context.MODE_PRIVATE), hasComputerKeyboard)
    }
}

/** Өріс ішіндегі ҚАЗ / ENG батырмасы. */
@Composable
fun LayoutButton(layout: KazakhLayout) {
    TextButton(onClick = layout::toggle) {
        Text(stringResource(if (layout.isOn) R.string.search_layout_kk else R.string.search_layout_en))
    }
}
