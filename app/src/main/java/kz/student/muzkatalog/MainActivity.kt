package kz.student.muzkatalog

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.student.muzkatalog.domain.model.AppTheme
import kz.student.muzkatalog.ui.navigation.AppNavigation
import kz.student.muzkatalog.ui.theme.MuzKatalogTheme

/** Жалғыз Activity: экрандар арасындағы ауысуды Navigation Compose басқарады. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val session = (application as MuzKatalogApp).container.sessionStore
        setContent {
            val theme by session.theme.collectAsStateWithLifecycle()
            val darkTheme = when (theme) {
                AppTheme.SYSTEM -> isSystemInDarkTheme()
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }
            // Статус-бар белгішелері телефон тақырыбына емес, қолданба тақырыбына сай болсын
            DisposableEffect(darkTheme) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            MuzKatalogTheme(darkTheme = darkTheme) {
                AppNavigation()
            }
        }
    }
}
