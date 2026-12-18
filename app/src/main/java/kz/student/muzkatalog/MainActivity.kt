package kz.student.muzkatalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kz.student.muzkatalog.ui.navigation.AppNavigation
import kz.student.muzkatalog.ui.theme.MuzKatalogTheme

/** Жалғыз Activity: экрандар арасындағы ауысуды Navigation Compose басқарады. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MuzKatalogTheme {
                AppNavigation()
            }
        }
    }
}
