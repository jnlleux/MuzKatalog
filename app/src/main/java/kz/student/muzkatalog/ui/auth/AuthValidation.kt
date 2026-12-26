package kz.student.muzkatalog.ui.auth

import androidx.annotation.StringRes
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.repository.AppError

const val NAME_MAX = 40
const val PASSWORD_MIN = 8

private val emailPattern = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}")

/* Таза функциялар: қате болса strings.xml-дегі мәтін id-і, дұрыс болса null. */

@StringRes
fun validateName(name: String): Int? = if (name.isBlank()) R.string.auth_error_name_empty else null

@StringRes
fun validateEmail(email: String): Int? =
    if (emailPattern.matches(email.trim())) null else R.string.auth_error_email

@StringRes
fun validatePassword(password: String): Int? =
    if (password.length < PASSWORD_MIN) R.string.auth_error_password_short else null

@StringRes
fun validateRepeat(password: String, repeat: String): Int? =
    if (password == repeat) null else R.string.auth_error_password_mismatch

/** Желі қатесі өріс астына сыятындай қысқа жазылады. */
@StringRes
fun AppError.authMessage(): Int = when (this) {
    AppError.NoInternet -> R.string.auth_error_no_internet
    AppError.Timeout -> R.string.auth_error_timeout
    AppError.TooManyRequests -> R.string.auth_error_too_many
    is AppError.Server, AppError.Unknown -> R.string.auth_error_server
}
