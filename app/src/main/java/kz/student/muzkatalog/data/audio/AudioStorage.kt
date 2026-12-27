package kz.student.muzkatalog.data.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID

data class ImportedAudio(
    val fileName: String,
    val title: String,
    val artist: String?,
    val durationMs: Long?,
    /** Файлдың ішіндегі мұқабаның телефондағы жолы. */
    val coverPath: String? = null
)

/** Музыка файлдарымен жұмыс. Интерфейс болғандықтан, тестте нағыз файл керек емес. */
interface AudioStorage {
    /** Желіден жүктеп, файл атауын қайтарады. urls – бір әннің бірнеше адресі. Сәтсіз болса, IOException. */
    suspend fun download(urls: List<String>): String

    /** Мұқабаны трекпен бірге сақтайды: сурет те интернетсіз көрінеді. Сәтсіз болса, null. */
    suspend fun downloadCover(url: String, fileName: String): String?

    /** Пайдаланушы таңдаған файлды көшіреді. Аудио емес болса, null. */
    suspend fun import(uri: String): ImportedAudio?
    fun path(fileName: String): String
    suspend fun delete(fileName: String)
}

/**
 * Файлдар қолданбаның ішкі files/music бумасында: рұқсат сұрау керек емес,
 * басқа қолданбалар көрмейді, ал қолданба өшсе, бірге өшеді.
 */
class DeviceAudioStorage(context: Context, private val client: OkHttpClient) : AudioStorage {

    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "music")
    private val downloader = FileDownloader(client)

    override fun path(fileName: String): String = File(dir, fileName).absolutePath

    override suspend fun delete(fileName: String) {
        withContext(Dispatchers.IO) {
            val audio = File(dir, fileName)
            val cover = coverFile(fileName)
            if (audio.exists() && !audio.delete()) throw IOException("Аудио файлды өшіру мүмкін болмады")
            if (cover.exists() && !cover.delete()) throw IOException("Мұқабаны өшіру мүмкін болмады")
        }
    }

    private fun coverFile(fileName: String) = File(dir, "$fileName.jpg")

    override suspend fun downloadCover(url: String, fileName: String): String? = withContext(Dispatchers.IO) {
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                val body = response.body
                if (!response.isSuccessful || body == null) return@use null
                val target = coverFile(fileName)
                target.outputStream().use { body.byteStream().copyTo(it) }
                target.absolutePath
            }
        } catch (e: IOException) {
            coverFile(fileName).delete()
            null
        }
    }

    override suspend fun download(urls: List<String>): String = withContext(Dispatchers.IO) {
        ensureDir()
        val fileName = UUID.randomUUID().toString()
        val temp = File(dir, "$fileName.part")
        try {
            downloader.download(urls, temp)
            if (!temp.renameTo(File(dir, fileName))) throw IOException("Файлды сақтау мүмкін болмады")
        } catch (e: IOException) {
            Log.w("MuzKatalog", "Ән жүктелмеді", e) // себебі Logcat-та көрінеді
            throw e
        } finally {
            temp.delete()
        }
        fileName
    }

    private fun ensureDir() {
        if (!dir.exists() && !dir.mkdirs()) throw IOException("Буманы жасау мүмкін болмады")
    }

    override suspend fun import(uri: String): ImportedAudio? = withContext(Dispatchers.IO) {
        val source = Uri.parse(uri)
        try {
            val fileName = appContext.contentResolver.openInputStream(source)?.use(::save)
                ?: return@withContext null
            readMetadata(fileName, displayName(source))
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null // файлға рұқсат қайтарылып алынған
        }
    }

    /** Алдымен уақытша атпен жазамыз: жүктеу үзілсе, жартылай файл дайын болып көрінбейді. */
    private fun save(input: InputStream): String {
        ensureDir()
        val fileName = UUID.randomUUID().toString()
        val temp = File(dir, "$fileName.part")
        try {
            temp.outputStream().use { input.copyTo(it) }
            if (!temp.renameTo(File(dir, fileName))) throw IOException("Файлды сақтау мүмкін болмады")
        } finally {
            temp.delete()
        }
        return fileName
    }

    private fun readMetadata(fileName: String, fallbackTitle: String): ImportedAudio? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path(fileName))
            if (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == null) {
                File(dir, fileName).delete()
                return null
            }
            ImportedAudio(
                fileName = fileName,
                title = retriever.text(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: fallbackTitle,
                artist = retriever.text(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                durationMs = retriever.text(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull(),
                coverPath = retriever.embeddedPicture?.let { bytes ->
                    coverFile(fileName).apply { writeBytes(bytes) }.absolutePath
                }
            )
        } catch (e: RuntimeException) {
            // Пішімі белгісіз файлда MediaMetadataRetriever RuntimeException лақтырады
            File(dir, fileName).delete()
            null
        } finally {
            retriever.release()
        }
    }

    private fun MediaMetadataRetriever.text(key: Int): String? =
        extractMetadata(key)?.trim()?.takeIf { it.isNotEmpty() }

    /** Файлдың атауы, кеңейтімсіз: «Менің әнім.mp3» → «Менің әнім». */
    private fun displayName(uri: Uri): String {
        val name = appContext.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        return name?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "Аудио"
    }
}
