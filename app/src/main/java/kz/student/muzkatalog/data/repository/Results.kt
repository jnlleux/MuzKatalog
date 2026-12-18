package kz.student.muzkatalog.data.repository

/**
 * Желі қатесінің түрлері. Экран әр түріне өз хабарламасын көрсетеді.
 * sealed болғандықтан when-де else керек емес: жаңа түр қоссақ, компилятор ескертеді.
 */
sealed class AppError {
    data object NoInternet : AppError()
    data object Timeout : AppError()
    data object TooManyRequests : AppError()
    data class Server(val code: Int) : AppError()
    data object Unknown : AppError()
}

/** Бір желі сұранысының нәтижесі. */
sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Failure(val error: AppError) : ApiResult<Nothing>()
}

/**
 * Room-ды желіден жаңарту нәтижесі. Деректің өзі мұнда жоқ:
 * экран оны Room-ның Flow-ынан алады (single source of truth).
 */
sealed class RefreshResult {
    data object Success : RefreshResult()
    data object Empty : RefreshResult()
    data class Error(val error: AppError) : RefreshResult()
}
