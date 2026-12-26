package kz.student.muzkatalog.data.audio

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketException
import kotlin.concurrent.thread

class FileDownloaderTest {

    private val song = ByteArray(300_000) { (it % 251).toByte() }
    private val target = File.createTempFile("song", ".part")

    /** Байланысты әр сайын 100 000 байттан кейін үзетін сервер. */
    private val server = ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))
    private val requests = mutableListOf<String>()

    init {
        thread(isDaemon = true) {
            try {
                while (true) {
                    server.accept().use { socket ->
                        val lines = generateSequence(socket.getInputStream().bufferedReader()::readLine).takeWhile { it.isNotEmpty() }.toList()
                        val path = lines.first().split(" ")[1]
                        val from = lines.firstOrNull { it.startsWith("Range", ignoreCase = true) }?.substringAfter("bytes=")?.substringBefore("-")?.toInt()
                        synchronized(requests) { requests += "$path@${from ?: 0}" }
                        val out = socket.getOutputStream()
                        when (path) {
                            "/page" -> out.write("HTTP/1.1 200 OK\r\nContent-Type: text/html\r\nContent-Length: 5\r\nConnection: close\r\n\r\nerror".toByteArray())
                            else -> {
                                val start = from ?: 0
                                val status = if (from == null) "200 OK" else "206 Partial Content"
                                out.write("HTTP/1.1 $status\r\nContent-Type: audio/mpeg\r\nContent-Length: ${song.size - start}\r\nConnection: close\r\n\r\n".toByteArray())
                                out.write(song, start, minOf(100_000, song.size - start))
                            }
                        }
                        out.flush()
                    }
                }
            } catch (e: SocketException) {
                // тест аяқталды
            }
        }
    }

    private fun url(path: String) = "http://127.0.0.1:${server.localPort}$path"
    private val downloader = FileDownloader(OkHttpClient(), pauseMs = 1)

    @After
    fun close() {
        server.close()
        target.delete()
    }

    @Test
    fun `байланыс үзілсе, файл қалған жерінен жалғасады`() = runTest {
        downloader.download(listOf(url("/song")), target)
        assertArrayEquals(song, target.readBytes())
        assertEquals(listOf("/song@0", "/song@100000", "/song@200000"), requests)
    }

    @Test
    fun `бірінші адрес қате бет берсе, екіншісінен алынады`() = runTest {
        downloader.download(listOf(url("/page"), url("/song")), target)
        assertArrayEquals(song, target.readBytes())
    }

    @Test
    fun `ешқайдан алынбаса, жартылай файл қалмайды`() = runTest {
        val error = runCatching { downloader.download(listOf(url("/page")), target) }.exceptionOrNull()
        assertTrue(error is IOException)
        assertFalse(target.exists())
    }
}
