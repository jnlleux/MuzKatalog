package kz.student.muzkatalog.data.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class HashedPassword(val hash: String, val salt: String)

/**
 * Құпия сөзді PBKDF2 арқылы хэштейді. Salt әр пайдаланушыға бөлек,
 * сондықтан бірдей екі құпия сөздің хэші де әртүрлі болады.
 * Есептеу әдейі баяу, сол себепті Dispatchers.Default-та жүреді.
 */
class PasswordHasher(private val iterations: Int = 120_000) {

    suspend fun hash(password: String): HashedPassword = withContext(Dispatchers.Default) {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val encoder = Base64.getEncoder()
        HashedPassword(
            hash = encoder.encodeToString(derive(password, salt)),
            salt = encoder.encodeToString(salt)
        )
    }

    suspend fun verify(password: String, saved: HashedPassword): Boolean = withContext(Dispatchers.Default) {
        val decoder = Base64.getDecoder()
        val actual = derive(password, decoder.decode(saved.salt))
        // isEqual уақыт бойынша тұрақты: хэштің қай жері сәйкес келгенін білдірмейді
        MessageDigest.isEqual(actual, decoder.decode(saved.hash))
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private companion object {
        const val SALT_BYTES = 16
        const val KEY_BITS = 256
    }
}
