package kz.student.muzkatalog.player

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kz.student.muzkatalog.domain.model.PlayerSettings

interface PlayerSettingsStore {
    val settings: StateFlow<PlayerSettings>
    fun update(settings: PlayerSettings)
}

class PrefsPlayerSettingsStore(context: Context) : PlayerSettingsStore {
    private val prefs = context.applicationContext.getSharedPreferences("player", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(
        // Жылдамдық әдейі сақталмайды: байқаусызда басылса, келесі ашқанда 1x-тен басталады
        PlayerSettings(
            repeatOne = prefs.getBoolean(KEY_REPEAT, false),
            autoplay = prefs.getBoolean(KEY_AUTOPLAY, true),
            usesYoutube = prefs.getBoolean(KEY_YOUTUBE, true)
        )
    )
    override val settings: StateFlow<PlayerSettings> = _settings.asStateFlow()

    override fun update(settings: PlayerSettings) {
        prefs.edit()
            .putBoolean(KEY_REPEAT, settings.repeatOne)
            .putBoolean(KEY_AUTOPLAY, settings.autoplay)
            .putBoolean(KEY_YOUTUBE, settings.usesYoutube)
            .apply()
        _settings.value = settings
    }

    private companion object {
        const val KEY_REPEAT = "repeat_one"
        const val KEY_AUTOPLAY = "autoplay"
        const val KEY_YOUTUBE = "uses_youtube"
    }
}
