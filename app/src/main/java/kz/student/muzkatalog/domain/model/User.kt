package kz.student.muzkatalog.domain.model

/** Кірген пайдаланушы. Құпия сөздің хэші экранға ешқашан шықпайды. */
data class User(val id: Long, val name: String, val email: String)

/** Қолданба тақырыбы (Профиль → Тақырып). */
enum class AppTheme { SYSTEM, LIGHT, DARK }
