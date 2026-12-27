package kz.student.muzkatalog.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SignUpDto(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("data") val data: UserMetadataDto
)

data class CredentialsDto(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class VerifyCodeDto(
    @SerializedName("email") val email: String,
    @SerializedName("token") val token: String,
    @SerializedName("type") val type: String = "email"
)

data class ResendDto(
    @SerializedName("email") val email: String,
    @SerializedName("type") val type: String = "signup"
)

data class NewPasswordDto(@SerializedName("password") val password: String)

data class UserMetadataDto(@SerializedName("name") val name: String?)

data class RemoteUserDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("user_metadata") val metadata: UserMetadataDto? = null
)

/**
 * Кіргенде accessToken мен user келеді. Тіркелгенде token жоқ (алдымен код керек),
 * ал identities бос тізім болса, бұл пошта бұрыннан тіркелген.
 */
data class AuthReplyDto(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("user") val user: RemoteUserDto? = null,
    @SerializedName("identities") val identities: List<Any>? = null
)

data class AuthErrorDto(@SerializedName("error_code") val errorCode: String?)
