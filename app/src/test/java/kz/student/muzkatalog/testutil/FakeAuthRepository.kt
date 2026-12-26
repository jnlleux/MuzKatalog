package kz.student.muzkatalog.testutil

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kz.student.muzkatalog.data.repository.AuthRepository
import kz.student.muzkatalog.data.repository.AuthResult
import kz.student.muzkatalog.domain.model.User

/** Нағыз хэштеу сияқты сәл кідіреді, сондықтан isLoading күйін тексеруге болады. */
class FakeAuthRepository(private val password: String = "12345678") : AuthRepository {
    override val currentUser: Flow<User?> = MutableStateFlow(User(1, "Айгерім", "aigerim@example.com"))
    var registerResult: AuthResult = AuthResult.Success
    var loginCalls = 0

    override suspend fun register(name: String, email: String, password: String): AuthResult {
        delay(100)
        return registerResult
    }

    override suspend fun login(email: String, password: String): AuthResult {
        loginCalls++
        delay(100)
        return if (password == this.password) AuthResult.Success else AuthResult.InvalidCredentials
    }

    /** Дұрыс код – 123456. */
    override suspend fun confirmCode(email: String, code: String): AuthResult {
        delay(100)
        return if (code == "123456") AuthResult.Success else AuthResult.WrongCode
    }

    var resendCalls = 0
    override suspend fun resendCode(email: String): AuthResult {
        resendCalls++
        return AuthResult.CodeSent
    }

    override fun logout() = Unit
    override suspend fun rename(name: String) = Unit
    override suspend fun changePassword(current: String, new: String): AuthResult =
        if (current == password) AuthResult.Success else AuthResult.InvalidCredentials
    override suspend fun deleteAccount(password: String): AuthResult =
        if (password == this.password) AuthResult.Success else AuthResult.InvalidCredentials
}
