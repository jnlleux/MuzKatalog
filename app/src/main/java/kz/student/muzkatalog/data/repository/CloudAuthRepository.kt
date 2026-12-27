package kz.student.muzkatalog.data.repository

import com.google.gson.Gson
import com.google.gson.JsonParseException
import kotlinx.coroutines.flow.Flow
import kz.student.muzkatalog.data.audio.AudioStorage
import kz.student.muzkatalog.data.auth.SessionStore
import kz.student.muzkatalog.data.auth.requireUserId
import kz.student.muzkatalog.data.local.dao.UserDao
import kz.student.muzkatalog.data.local.entity.UserEntity
import kz.student.muzkatalog.data.remote.SupabaseApi
import kz.student.muzkatalog.data.remote.dto.AuthErrorDto
import kz.student.muzkatalog.data.remote.dto.AuthReplyDto
import kz.student.muzkatalog.data.remote.dto.CredentialsDto
import kz.student.muzkatalog.data.remote.dto.NewPasswordDto
import kz.student.muzkatalog.data.remote.dto.ResendDto
import kz.student.muzkatalog.data.remote.dto.SignUpDto
import kz.student.muzkatalog.data.remote.dto.UserMetadataDto
import kz.student.muzkatalog.data.remote.dto.VerifyCodeDto
import kz.student.muzkatalog.domain.model.User
import retrofit2.HttpException
import retrofit2.Response

/**
 * Серверлік аккаунт (Supabase): тіркелгенде поштаға код келеді, бір аккаунтпен кез келген телефоннан кіруге болады.
 * Кірген соң сессия телефонда қалады, сондықтан қолданба интернетсіз де ашылады.
 *
 * Токенді сақтамаймыз: серверге тиетін әрекеттің бәрі (құпия сөзді өзгерту, аккаунтты өшіру)
 * құпия сөзді қайта сұрайды да, сол сәтте жаңа токен алады.
 */
class CloudAuthRepository(
    private val api: SupabaseApi,
    private val dao: UserDao,
    private val storage: AudioStorage,
    private val session: SessionStore,
    private val now: () -> Long = System::currentTimeMillis
) : AuthRepository {

    /** Код күтіп тұрған тіркелу. Тек жадта: құпия сөз дискіге жазылмайды. */
    private class Pending(val email: String, val password: String)

    private var pending: Pending? = null

    override val currentUser: Flow<User?> = dao.observeCurrentUser(session)

    override suspend fun register(name: String, email: String, password: String): AuthResult {
        val normalized = email.normalizeEmail()
        val reply = request {
            api.signUp(SignUpDto(normalized, password, UserMetadataDto(name.trim())))
        }
        return when (reply) {
            is Reply.Failed -> AuthResult.Failed(reply.error)
            is Reply.Rejected -> reply.toResult()
            is Reply.Ok -> when {
                // Supabase-те поштаны растау өшірулі болса, бірден кіреді
                reply.data.accessToken != null -> openSession(normalized, reply.data)
                reply.data.identities?.isEmpty() == true -> AuthResult.EmailTaken
                else -> {
                    pending = Pending(normalized, password)
                    AuthResult.CodeSent
                }
            }
        }
    }

    override suspend fun confirmCode(email: String, code: String): AuthResult {
        val normalized = email.normalizeEmail()
        return when (val reply = request { api.verifyCode(VerifyCodeDto(normalized, code)) }) {
            is Reply.Failed -> AuthResult.Failed(reply.error)
            is Reply.Rejected -> reply.toResult()
            is Reply.Ok -> {
                val token = reply.data.accessToken ?: return AuthResult.Failed(AppError.Unknown)
                // Расталмаған поштамен екінші рет тіркелсе, сервер бірінші құпия сөзді сақтап қалады.
                // Пошта иесі расталған соң, соңғы енгізген құпия сөзін орнатамыз.
                pending?.takeIf { it.email == normalized }?.let { waiting ->
                    val saved = requestUnit { api.changePassword(bearer(token), NewPasswordDto(waiting.password)) }
                    if (saved is Reply.Failed) return AuthResult.Failed(saved.error)
                }
                openSession(normalized, reply.data)
            }
        }
    }

    override suspend fun resendCode(email: String): AuthResult =
        when (val reply = requestUnit { api.resendCode(ResendDto(email.normalizeEmail())) }) {
            is Reply.Ok -> AuthResult.CodeSent
            is Reply.Failed -> AuthResult.Failed(reply.error)
            is Reply.Rejected -> reply.toResult()
        }

    override suspend fun login(email: String, password: String): AuthResult {
        val normalized = email.normalizeEmail()
        return when (val reply = request { api.signIn(CredentialsDto(normalized, password)) }) {
            is Reply.Ok -> openSession(normalized, reply.data)
            is Reply.Failed -> AuthResult.Failed(reply.error)
            is Reply.Rejected -> {
                if (reply.code != "email_not_confirmed") return reply.toResult()
                // Тіркеліп, кодты енгізбей кеткен: код бетін қайта ашамыз
                pending = Pending(normalized, password)
                val sent = resendCode(normalized)
                // Жаңа ғана жіберілген болса, сервер шектейді, бірақ алдыңғы код әлі жарайды
                if (sent == AuthResult.Failed(AppError.TooManyRequests)) AuthResult.CodeSent else sent
            }
        }
    }

    override fun logout() = session.logout()

    /** Аты тек осы телефонда өзгереді. */
    override suspend fun rename(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) dao.updateName(session.requireUserId(), trimmed)
    }

    override suspend fun changePassword(current: String, new: String): AuthResult =
        withFreshToken(current) { token ->
            when (val reply = requestUnit { api.changePassword(token, NewPasswordDto(new)) }) {
                is Reply.Ok -> AuthResult.Success
                is Reply.Failed -> AuthResult.Failed(reply.error)
                is Reply.Rejected -> if (reply.code == "same_password") AuthResult.Success else reply.toResult()
            }
        }

    override suspend fun deleteAccount(password: String): AuthResult =
        withFreshToken(password) { token ->
            when (val reply = requestUnit { api.deleteAccount(token) }) {
                // Алдымен сервер, содан кейін телефон: сервер өшірмесе, дерек жоғалмайды
                is Reply.Ok -> {
                    eraseLocalUser(session.requireUserId(), dao, storage, session)
                    AuthResult.Success
                }
                is Reply.Failed -> AuthResult.Failed(reply.error)
                is Reply.Rejected -> reply.toResult()
            }
        }

    private suspend fun withFreshToken(password: String, action: suspend (String) -> AuthResult): AuthResult {
        val user = dao.findById(session.requireUserId()) ?: return AuthResult.InvalidCredentials
        return when (val reply = request { api.signIn(CredentialsDto(user.email, password)) }) {
            is Reply.Ok -> action(bearer(reply.data.accessToken.orEmpty()))
            is Reply.Failed -> AuthResult.Failed(reply.error)
            is Reply.Rejected -> reply.toResult()
        }
    }

    /** Серверде расталған поштаға телефондағы жолды сәйкестендіреді: деректің бәрі сол id-ге байланған. */
    private suspend fun openSession(email: String, reply: AuthReplyDto): AuthResult {
        val remoteUserId = reply.user?.id?.takeIf { it.isNotBlank() }
            ?: return AuthResult.Failed(AppError.Unknown)
        val remoteName = reply.user.metadata?.name?.trim()?.takeIf { it.isNotEmpty() }
        val existingRemote = dao.findByRemoteUserId(remoteUserId)
        val sameEmail = dao.findByEmail(email)
        if (existingRemote != null && sameEmail != null && sameEmail.id != existingRemote.id) {
            // Email-ды басқа remote identity иеленіп тұрса, оның жергілікті кітапханасын қоспаймыз.
            return AuthResult.Failed(AppError.Unknown)
        }

        val id = when {
            existingRemote != null -> {
                dao.linkRemoteIdentity(
                    existingRemote.id, email, remoteName ?: existingRemote.name, remoteUserId
                )
                existingRemote.id
            }
            sameEmail != null -> {
                if (sameEmail.remoteUserId != null) return AuthResult.Failed(AppError.Unknown)
                val linked = dao.linkRemoteIdentity(
                    sameEmail.id, email, remoteName ?: sameEmail.name, remoteUserId
                )
                if (linked != 1) return AuthResult.Failed(AppError.Unknown)
                sameEmail.id
            }
            else -> dao.register(
                UserEntity(
                    name = remoteName ?: email.substringBefore('@'),
                    email = email,
                    passwordHash = "", // құпия сөзді сервер тексереді
                    salt = "",
                    createdAt = now(),
                    remoteUserId = remoteUserId
                )
            )
        }
        if (id == -1L) return AuthResult.Failed(AppError.Unknown)
        pending = null
        session.login(id)
        return AuthResult.Success
    }

    private fun bearer(token: String) = "Bearer $token"

    // ---------- Сервер жауабы ----------

    private sealed interface Reply<out T> {
        data class Ok<T>(val data: T) : Reply<T>

        /** Сервер сұранысты түсінді, бірақ қабылдамады (error_code). */
        data class Rejected(val code: String?) : Reply<Nothing>
        data class Failed(val error: AppError) : Reply<Nothing>
    }

    private suspend fun requestUnit(call: suspend () -> Response<Unit>): Reply<Unit> = request {
        val response = call()
        if (!response.isSuccessful) throw HttpException(response)
    }

    private suspend fun <T> request(call: suspend () -> T): Reply<T> {
        val result = safeApiCall<Reply<T>> {
            try {
                Reply.Ok(call())
            } catch (e: HttpException) {
                // 429 мен 5xx-ті safeApiCall өзі AppError-ға айналдырады
                if (e.code() == 429 || e.code() >= 500) throw e
                Reply.Rejected(e.errorCode())
            }
        }
        return when (result) {
            is ApiResult.Success -> result.data
            is ApiResult.Failure -> Reply.Failed(result.error)
        }
    }

    private fun HttpException.errorCode(): String? = try {
        Gson().fromJson(response()?.errorBody()?.string(), AuthErrorDto::class.java)?.errorCode
    } catch (e: JsonParseException) {
        null
    }

    private fun Reply.Rejected.toResult(): AuthResult = when (code) {
        "invalid_credentials" -> AuthResult.InvalidCredentials
        "otp_expired" -> AuthResult.WrongCode
        "weak_password" -> AuthResult.WeakPassword
        "user_already_exists", "email_exists" -> AuthResult.EmailTaken
        else -> AuthResult.Failed(AppError.Unknown)
    }
}
