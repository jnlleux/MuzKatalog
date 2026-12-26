package kz.student.muzkatalog.data.audio

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Үлкен файлды әлсіз интернетте де жүктейді: байланыс үзілсе, қалған жерінен жалғастырады (Range),
 * бір адрес жауап бермесе, келесісіне көшеді.
 */
class FileDownloader(client: OkHttpClient, private val pauseMs: Long = 1_500L) {

    // API сұранысының 15 секундтық шегі бірнеше мегабайттық файлға аз
    private val client = client.newBuilder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .protocols(listOf(Protocol.HTTP_1_1))
        .build()

    /** Dispatchers.IO ішінде шақырылады. Ешбір адрестен алынбаса, соңғы қатені лақтырады. */
    suspend fun download(urls: List<String>, target: File) {
        var error = IOException("Адрес берілмеген")
        for (url in urls.distinct()) {
            target.delete() // басқа адрестің жартылай файлына жалғамаймыз
            repeat(ATTEMPTS) { attempt ->
                currentCoroutineContext().ensureActive()
                if (attempt > 0) delay(pauseMs * attempt)
                try {
                    fetch(url, target)
                    return
                } catch (e: IOException) {
                    error = e
                }
            }
        }
        target.delete()
        throw error
    }

    private fun fetch(url: String, target: File) {
        val ready = target.length()
        val request = Request.Builder().url(url)
            // Сығылмаған түрі керек: әйтпесе Range мен көлемін салыстыру дұрыс болмайды
            .header("Accept-Encoding", "identity")
            .header("User-Agent", "MuzKatalog/1.0 (Android)")
            .apply { if (ready > 0) header("Range", "bytes=$ready-") }
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == RANGE_NOT_SATISFIABLE) target.delete()
            val body = response.body
            // Кейбір сервер қатені де 200 кодымен, HTML бет етіп жібереді
            val isPage = response.header("Content-Type").orEmpty().startsWith("text/html")
            if (!response.isSuccessful || body == null || isPage) throw IOException("Сервер жауабы: ${response.code}")

            val continues = response.code == PARTIAL_CONTENT
            val expected = body.contentLength()
            FileOutputStream(target, continues).use { output -> body.byteStream().copyTo(output) }
            val total = if (continues) ready + expected else expected
            if (target.length() == 0L || expected >= 0 && target.length() != total) throw IOException("Файл толық келмеді")
        }
    }

    private companion object {
        const val ATTEMPTS = 4
        const val PARTIAL_CONTENT = 206
        const val RANGE_NOT_SATISFIABLE = 416
    }
}
