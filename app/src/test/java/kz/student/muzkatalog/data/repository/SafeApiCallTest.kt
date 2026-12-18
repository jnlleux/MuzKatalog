package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class SafeApiCallTest {

    private fun httpError(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody()))

    @Test
    fun `сәтті жауап Success болады`() = runTest {
        assertEquals(ApiResult.Success(42), safeApiCall { 42 })
    }

    @Test
    fun `интернет жоқ болса NoInternet`() = runTest {
        val result = safeApiCall<Int> { throw IOException("no network") }
        assertEquals(ApiResult.Failure(AppError.NoInternet), result)
    }

    @Test
    fun `OkHttp таймауты Timeout болады`() = runTest {
        val result = safeApiCall<Int> { throw SocketTimeoutException() }
        assertEquals(ApiResult.Failure(AppError.Timeout), result)
    }

    @Test
    fun `withTimeout асып кетсе Timeout болады`() = runTest {
        // runTest уақыты виртуалды: 30 секунд күтпейміз
        val result = safeApiCall(timeoutMs = 1_000) { delay(30_000); 1 }
        assertEquals(ApiResult.Failure(AppError.Timeout), result)
    }

    @Test
    fun `HTTP 500 Server қатесі болады`() = runTest {
        val result = safeApiCall<Int> { throw httpError(500) }
        assertEquals(ApiResult.Failure(AppError.Server(500)), result)
    }

    @Test
    fun `HTTP 429 TooManyRequests болады`() = runTest {
        val result = safeApiCall<Int> { throw httpError(429) }
        assertEquals(ApiResult.Failure(AppError.TooManyRequests), result)
    }

    @Test(expected = CancellationException::class)
    fun `CancellationException жұтылмайды`() = runTest {
        safeApiCall<Int> { throw CancellationException("экран жабылды") }
    }
}
