package kz.student.muzkatalog.data.repository

import com.google.gson.Gson
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.remote.SupabaseApi
import kz.student.muzkatalog.data.remote.dto.AuthReplyDto
import kz.student.muzkatalog.data.remote.dto.CredentialsDto
import kz.student.muzkatalog.data.remote.dto.NewPasswordDto
import kz.student.muzkatalog.data.remote.dto.RemoteUserDto
import kz.student.muzkatalog.data.remote.dto.ResendDto
import kz.student.muzkatalog.data.remote.dto.SignUpDto
import kz.student.muzkatalog.data.remote.dto.UserMetadataDto
import kz.student.muzkatalog.data.remote.dto.VerifyCodeDto
import kz.student.muzkatalog.data.local.entity.UserEntity
import kz.student.muzkatalog.testutil.FakeSessionStore
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class CloudAuthRepositoryTest {

    /** Supabase сияқты: расталмаған поштамен қайта тіркелсе, бірінші құпия сөз қалады. */
    private class FakeSupabase : SupabaseApi {
        var password: String? = null
        var name: String? = null
        var remoteUserId = "11111111-1111-1111-1111-111111111111"
        var confirmed = false
        var emailsSent = 0
        var isOffline = false
        var resendLimited = false

        private fun error(code: Int, errorCode: String) =
            HttpException(Response.error<Any>(code, """{"code":$code,"error_code":"$errorCode"}""".toResponseBody()))

        private fun check() {
            if (isOffline) throw IOException("offline")
        }

        private fun signedIn() = AuthReplyDto(
            accessToken = "token",
            user = RemoteUserDto(id = remoteUserId, metadata = UserMetadataDto(name))
        )

        override suspend fun signUp(body: SignUpDto): AuthReplyDto {
            check()
            if (confirmed) return AuthReplyDto(identities = emptyList())
            if (password == null) {
                password = body.password
                name = body.data.name
            }
            emailsSent++
            return AuthReplyDto(identities = listOf("email"))
        }

        override suspend fun verifyCode(body: VerifyCodeDto): AuthReplyDto {
            check()
            if (body.token != "123456") throw error(403, "otp_expired")
            confirmed = true
            return signedIn()
        }

        override suspend fun resendCode(body: ResendDto): Response<Unit> {
            if (resendLimited) return Response.error(429, "{}".toResponseBody())
            emailsSent++
            return Response.success(Unit)
        }

        override suspend fun signIn(body: CredentialsDto): AuthReplyDto {
            check()
            if (body.password != password) throw error(400, "invalid_credentials")
            if (!confirmed) throw error(400, "email_not_confirmed")
            return signedIn()
        }

        override suspend fun changePassword(bearer: String, body: NewPasswordDto): Response<Unit> {
            assertEquals("Bearer token", bearer)
            if (body.password == password) {
                return Response.error(422, """{"error_code":"same_password"}""".toResponseBody())
            }
            password = body.password
            return Response.success(Unit)
        }

        override suspend fun deleteAccount(bearer: String): Response<Unit> {
            assertEquals("Bearer token", bearer)
            password = null
            return Response.success(Unit)
        }
    }

    private val api = FakeSupabase()
    private val session = FakeSessionStore()
    private val savedTracks = FakeSavedTrackDao()
    private val users = FakeUserDao(savedTracks)
    private val repository = CloudAuthRepository(api, users, FakeAudioStorage(), session, now = { 1L })

    @Test
    fun `тек дұрыс код енгізген соң кіреді`() = runTest {
        assertEquals(AuthResult.CodeSent, repository.register("Айгерім", " A@Mail.kz ", "12345678"))
        assertEquals(1, api.emailsSent)
        assertNull(session.currentUserId.value)

        assertEquals(AuthResult.WrongCode, repository.confirmCode("a@mail.kz", "000000"))
        assertNull(session.currentUserId.value)

        assertEquals(AuthResult.Success, repository.confirmCode("A@Mail.kz", "123456"))
        assertEquals("Айгерім", repository.currentUser.first()?.name)
        assertEquals(api.remoteUserId, users.users.value.single().remoteUserId)
        // Құпия сөз де, хэші де телефонда сақталмайды
        assertEquals("", users.users.value.single().passwordHash)
    }

    @Test
    fun `расталған поштамен қайта тіркелуге болмайды`() = runTest {
        repository.register("А", "a@mail.kz", "12345678")
        repository.confirmCode("a@mail.kz", "123456")
        assertEquals(AuthResult.EmailTaken, repository.register("Б", "a@mail.kz", "87654321"))
    }

    @Test
    fun `кодсыз кетіп, қайта тіркелгенде соңғы құпия сөз жарайды`() = runTest {
        repository.register("А", "a@mail.kz", "бірінші-1")
        repository.register("А", "a@mail.kz", "екінші-22")
        repository.confirmCode("a@mail.kz", "123456")
        val localId = session.currentUserId.value
        repository.logout()

        assertEquals(AuthResult.Success, repository.login("a@mail.kz", "екінші-22"))
        assertEquals(localId, session.currentUserId.value)
        assertEquals(api.remoteUserId, users.users.value.single().remoteUserId)
    }

    @Test
    fun `расталмаған аккаунтпен кірсе, код қайта сұралады`() = runTest {
        repository.register("А", "a@mail.kz", "12345678")
        assertEquals(AuthResult.InvalidCredentials, repository.login("a@mail.kz", "қате-сөз"))
        assertEquals(AuthResult.CodeSent, repository.login("a@mail.kz", "12345678"))
        assertEquals(2, api.emailsSent)

        // Хат шектеуіне түссе де, алдыңғы код жарайды
        api.resendLimited = true
        assertEquals(AuthResult.CodeSent, repository.login("a@mail.kz", "12345678"))
        assertEquals(AuthResult.Failed(AppError.TooManyRequests), repository.resendCode("a@mail.kz"))
    }

    @Test
    fun `басқа телефонда да сол аккаунт ашылады`() = runTest {
        api.password = "12345678"
        api.name = "Айгерім"
        api.confirmed = true

        assertEquals(AuthResult.Success, repository.login("a@mail.kz", "12345678"))
        assertEquals("Айгерім", repository.currentUser.first()?.name)
    }

    @Test
    fun `тексерілген Supabase identity бар жергілікті Room аккаунтына байланады`() = runTest {
        val localId = users.register(
            UserEntity(
                name = "Айгерім",
                email = "a@mail.kz",
                passwordHash = "old-local-hash",
                salt = "old-local-salt",
                createdAt = 1L
            )
        )
        api.password = "12345678"
        api.name = "Айгерім"
        api.confirmed = true

        assertEquals(AuthResult.Success, repository.login("a@mail.kz", "12345678"))

        val user = users.findById(localId)
        assertEquals(localId, session.currentUserId.value)
        assertEquals(api.remoteUserId, user?.remoteUserId)
        assertEquals("", user?.passwordHash)
        assertEquals("", user?.salt)
    }

    @Test
    fun `интернетсіз қате түсінікті, қайта кіргенде жол екі еселенбейді`() = runTest {
        api.isOffline = true
        assertEquals(AuthResult.Failed(AppError.NoInternet), repository.login("a@mail.kz", "12345678"))

        api.isOffline = false
        repository.register("А", "a@mail.kz", "12345678")
        repository.confirmCode("a@mail.kz", "123456")
        repository.logout()
        repository.login("a@mail.kz", "12345678")
        assertEquals(1, users.users.value.size)
    }

    @Test
    fun `құпия сөзді өзгерту мен өшіру қазіргісін талап етеді`() = runTest {
        repository.register("А", "a@mail.kz", "12345678")
        repository.confirmCode("a@mail.kz", "123456")

        assertEquals(AuthResult.InvalidCredentials, repository.changePassword("қате-сөз", "жаңа-сөз-1"))
        assertEquals(AuthResult.Success, repository.changePassword("12345678", "жаңа-сөз-1"))
        assertEquals(AuthResult.InvalidCredentials, repository.deleteAccount("12345678"))
        assertEquals(AuthResult.Success, repository.deleteAccount("жаңа-сөз-1"))
        assertNull(session.currentUserId.value)
        assertTrue(users.users.value.isEmpty())
    }

    @Test
    fun `сұраныс Supabase күткен өрістермен жіберіледі`() {
        val signUp = Gson().toJson(SignUpDto("a@mail.kz", "12345678", UserMetadataDto("А")))
        assertEquals("""{"email":"a@mail.kz","password":"12345678","data":{"name":"А"}}""", signUp)
        val verify = Gson().toJson(VerifyCodeDto("a@mail.kz", "123456"))
        assertEquals("""{"email":"a@mail.kz","token":"123456","type":"email"}""", verify)
        val reply = Gson().fromJson(
            """{"access_token":"t","user":{"id":"11111111-1111-1111-1111-111111111111","identities":[{"id":"1"}],"user_metadata":{"name":"А","sub":"1"}}}""",
            AuthReplyDto::class.java
        )
        assertEquals("А", reply.user?.metadata?.name)
        assertEquals("11111111-1111-1111-1111-111111111111", reply.user?.id)
    }
}
