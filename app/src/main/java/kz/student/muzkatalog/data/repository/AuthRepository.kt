package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.audio.AudioStorage
import kz.student.muzkatalog.data.auth.HashedPassword
import kz.student.muzkatalog.data.auth.PasswordHasher
import kz.student.muzkatalog.data.auth.SessionStore
import kz.student.muzkatalog.data.auth.forCurrentUser
import kz.student.muzkatalog.data.auth.requireUserId
import kz.student.muzkatalog.data.local.dao.UserDao
import kz.student.muzkatalog.data.local.entity.UserEntity
import kz.student.muzkatalog.domain.model.User

sealed interface AuthResult {
    data object Success : AuthResult
    data object EmailTaken : AuthResult

    /** Пошта не құпия сөз қате. Қайсысы екенін айтпаймыз: бөтен адам поштаны тексере алмасын. */
    data object InvalidCredentials : AuthResult

    /** Поштаға код жіберілді: енді оны енгізу керек. */
    data object CodeSent : AuthResult

    /** Код қате немесе мерзімі өткен. */
    data object WrongCode : AuthResult

    /** Сервер құпия сөзді тым оңай деп санады. */
    data object WeakPassword : AuthResult

    /** Желі не сервер қатесі. */
    data class Failed(val error: AppError) : AuthResult
}

/**
 * Екі іске асырылуы бар (таңдау AppContainer-де):
 * CloudAuthRepository – Supabase, поштаға код келеді;
 * LocalAuthRepository – Supabase бапталмаған кезде, аккаунт тек осы телефонда.
 */
interface AuthRepository {
    val currentUser: Flow<User?>
    suspend fun register(name: String, email: String, password: String): AuthResult

    /** Поштаға келген кодпен тіркелуді аяқтайды және бірден кіреді. */
    suspend fun confirmCode(email: String, code: String): AuthResult
    suspend fun resendCode(email: String): AuthResult
    suspend fun login(email: String, password: String): AuthResult
    fun logout()
    suspend fun rename(name: String)

    /** Қазіргі құпия сөз қате болса, InvalidCredentials. */
    suspend fun changePassword(current: String, new: String): AuthResult

    /** Аккаунтты барлық дерегімен өшіреді. Құпия сөз қате болса, InvalidCredentials. */
    suspend fun deleteAccount(password: String): AuthResult
}

/** Жергілікті аккаунттар: бәрі телефондағы Room-да, интернет те, код та керек емес. */
class LocalAuthRepository(
    private val dao: UserDao,
    private val storage: AudioStorage,
    private val session: SessionStore,
    private val hasher: PasswordHasher = PasswordHasher(),
    private val now: () -> Long = System::currentTimeMillis
) : AuthRepository {

    override val currentUser: Flow<User?> = dao.observeCurrentUser(session)

    override suspend fun register(name: String, email: String, password: String): AuthResult {
        val normalized = email.normalizeEmail()
        if (dao.findByEmail(normalized) != null) return AuthResult.EmailTaken
        val hashed = hasher.hash(password)
        val id = dao.register(
            UserEntity(
                name = name.trim(),
                email = normalized,
                passwordHash = hashed.hash,
                salt = hashed.salt,
                createdAt = now()
            )
        )
        if (id == -1L) return AuthResult.EmailTaken
        session.login(id)
        return AuthResult.Success
    }

    // Жергілікті тіркелуде код жоқ, сондықтан бұл екеуі шақырылмайды
    override suspend fun confirmCode(email: String, code: String): AuthResult = AuthResult.WrongCode
    override suspend fun resendCode(email: String): AuthResult = AuthResult.Failed(AppError.Unknown)

    override suspend fun login(email: String, password: String): AuthResult {
        val user = dao.findByEmail(email.normalizeEmail()) ?: return AuthResult.InvalidCredentials
        if (!user.matches(password)) return AuthResult.InvalidCredentials
        session.login(user.id)
        return AuthResult.Success
    }

    override fun logout() = session.logout()

    override suspend fun rename(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) dao.updateName(session.requireUserId(), trimmed)
    }

    override suspend fun changePassword(current: String, new: String): AuthResult {
        val user = dao.findById(session.requireUserId()) ?: return AuthResult.InvalidCredentials
        if (!user.matches(current)) return AuthResult.InvalidCredentials
        val hashed = hasher.hash(new)
        dao.updatePassword(user.id, hashed.hash, hashed.salt)
        return AuthResult.Success
    }

    override suspend fun deleteAccount(password: String): AuthResult {
        val user = dao.findById(session.requireUserId()) ?: return AuthResult.InvalidCredentials
        if (!user.matches(password)) return AuthResult.InvalidCredentials
        eraseLocalUser(user.id, dao, storage, session)
        return AuthResult.Success
    }

    private suspend fun UserEntity.matches(password: String) =
        hasher.verify(password, HashedPassword(passwordHash, salt))
}

internal fun UserDao.observeCurrentUser(session: SessionStore): Flow<User?> =
    session.forCurrentUser<User?>(empty = null) { id ->
        observeById(id).map { user -> user?.let { User(it.id, it.name, it.email) } }
    }

/** Телефондағы бәрін өшіреді: база жолдарын, сессияны және музыка файлдарын. */
internal suspend fun eraseLocalUser(
    userId: Long,
    dao: UserDao,
    storage: AudioStorage,
    session: SessionStore
) {
    dao.deleteUserWithData(userId)
    session.logout()
    drainPendingFileDeletions(dao, storage)
}

/** Кезек дерекқорда қалады: файлды өшіру сәтсіз болса, келесі іске қосылғанда қайта байқалады. */
internal suspend fun drainPendingFileDeletions(
    dao: UserDao,
    storage: AudioStorage,
    batchSize: Int = Int.MAX_VALUE
) {
    for (pending in dao.pendingFileDeletions(batchSize)) {
        try {
            storage.delete(pending.fileName)
            dao.acknowledgeFileDeletion(pending.fileName)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Файл/кезек келесі қолданба іске қосылғанша сақталады; атын логқа жазбаймыз.
            // Қате кезінде кезек жолын қалдырамыз; қолданба келесі ашылғанда қайта байқайды.
        }
    }
}

/** " Aigerim@Mail.kz " мен "aigerim@mail.kz" – бір аккаунт. */
fun String.normalizeEmail(): String = trim().lowercase()
