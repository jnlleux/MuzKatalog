package kz.student.muzkatalog.testutil

import kotlinx.coroutines.flow.MutableStateFlow
import kz.student.muzkatalog.data.auth.SessionStore
import kz.student.muzkatalog.domain.model.AppTheme

/** SharedPreferences-сіз сессия. */
class FakeSessionStore(userId: Long? = null) : SessionStore {
    override val currentUserId = MutableStateFlow(userId)
    override val theme = MutableStateFlow(AppTheme.SYSTEM)

    override fun login(userId: Long) {
        currentUserId.value = userId
    }

    override fun logout() {
        currentUserId.value = null
    }

    override fun setTheme(theme: AppTheme) {
        this.theme.value = theme
    }
}
