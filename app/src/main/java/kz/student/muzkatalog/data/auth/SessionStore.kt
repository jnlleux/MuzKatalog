package kz.student.muzkatalog.data.auth

import android.content.Context
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kz.student.muzkatalog.domain.model.AppTheme

/** Қазір кім кіріп тұр және қандай тақырып таңдалған. Құпия сөз мұнда сақталмайды. */
interface SessionStore {
    /** null – ешкім кірмеген. */
    val currentUserId: StateFlow<Long?>
    val theme: StateFlow<AppTheme>
    fun login(userId: Long)
    fun logout()
    fun setTheme(theme: AppTheme)
}

class PrefsSessionStore(context: Context) : SessionStore {

    private val prefs = context.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)

    private val _currentUserId = MutableStateFlow(prefs.getLong(KEY_USER, NO_USER).takeIf { it != NO_USER })
    override val currentUserId: StateFlow<Long?> = _currentUserId.asStateFlow()

    private val _theme = MutableStateFlow(
        AppTheme.entries.firstOrNull { it.name == prefs.getString(KEY_THEME, null) } ?: AppTheme.SYSTEM
    )
    override val theme: StateFlow<AppTheme> = _theme.asStateFlow()

    override fun login(userId: Long) {
        prefs.edit().putLong(KEY_USER, userId).apply()
        _currentUserId.value = userId
    }

    override fun logout() {
        prefs.edit().remove(KEY_USER).apply()
        _currentUserId.value = null
    }

    override fun setTheme(theme: AppTheme) {
        prefs.edit().putString(KEY_THEME, theme.name).apply()
        _theme.value = theme
    }

    private companion object {
        const val KEY_USER = "userId"
        const val KEY_THEME = "theme"
        const val NO_USER = -1L
    }
}

/** Пайдаланушы ауысса, ескі сұраныс тоқтап, жаңа пайдаланушының дерегі оқылады. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> SessionStore.forCurrentUser(empty: T, query: (Long) -> Flow<T>): Flow<T> =
    currentUserId.flatMapLatest { id -> if (id == null) flowOf(empty) else query(id) }

fun SessionStore.requireUserId(): Long = checkNotNull(currentUserId.value) { "Алдымен аккаунтқа кіру керек" }
