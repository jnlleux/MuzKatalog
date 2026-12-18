package kz.student.muzkatalog.data.repository

import com.google.gson.JsonParseException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException

private const val DEFAULT_TIMEOUT_MS = 20_000L

/**
 * Желі сұранысын орап, кез келген қатені AppError-ға айналдырады.
 *
 * catch реті маңызды:
 * 1) TimeoutCancellationException – CancellationException-ның ұрпағы, сондықтан бірінші;
 * 2) CancellationException – жұтпаймыз, қайта лақтырамыз (экран жабылса, корутин тоқтауы керек);
 * 3) SocketTimeoutException – IOException-ның ұрпағы, сондықтан IOException-нан бұрын.
 */
suspend fun <T> safeApiCall(
    timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    block: suspend () -> T
): ApiResult<T> =
    try {
        ApiResult.Success(withTimeout(timeoutMs) { block() })
    } catch (e: TimeoutCancellationException) {
        ApiResult.Failure(AppError.Timeout)
    } catch (e: CancellationException) {
        throw e
    } catch (e: SocketTimeoutException) {
        ApiResult.Failure(AppError.Timeout)
    } catch (e: IOException) {
        ApiResult.Failure(AppError.NoInternet)
    } catch (e: HttpException) {
        val error = if (e.code() == 429) AppError.TooManyRequests else AppError.Server(e.code())
        ApiResult.Failure(error)
    } catch (e: JsonParseException) {
        ApiResult.Failure(AppError.Unknown)
    }
