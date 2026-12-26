package kz.student.muzkatalog.data.repository

import android.content.Context
import kz.student.muzkatalog.data.mapper.decodeHtml
import kz.student.muzkatalog.data.mapper.matchKey
import kz.student.muzkatalog.data.remote.YoutubeApi
import kz.student.muzkatalog.domain.model.Track
import java.time.Duration
import java.time.format.DateTimeParseException
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/** iTunes тек 30 секунд береді, сондықтан әннің толық нұсқасын YouTube-тан табамыз. */
interface FullTrackRepository {
    /** Видео id-лері, ең лайықтысы бірінші. Бірінші видео ашылмаса, келесісі қолданылады. */
    suspend fun findVideos(track: Track): ApiResult<List<String>>
}

/** Табылған видео. channel – арна атауы: «Billie Eilish - Topic» сияқты. */
data class FoundVideo(val id: String, val title: String, val channel: String, val durationMs: Long = 0)

/**
 * Күніне 100 іздеу ғана тегін, сондықтан әр жауап сақталады: бір іздеу 50 видео әкеледі де,
 * сол орындаушының басқа әндері де соның ішінен табылады.
 */
interface VideoIdStore {
    fun load(trackId: Long): List<String>?
    fun save(trackId: Long, videoIds: List<String>)
    fun loadArtist(artist: String): List<FoundVideo>
    fun saveArtist(artist: String, videos: List<FoundVideo>)
}

class YoutubeFullTrackRepository(
    private val api: YoutubeApi,
    private val apiKey: String,
    private val store: VideoIdStore
) : FullTrackRepository {

    override suspend fun findVideos(track: Track): ApiResult<List<String>> {
        store.load(track.id)?.let { return ApiResult.Success(it) }
        val known = store.loadArtist(track.artistName)
        val ready = known.filter { VideoMatch(it, track).isExact }.map { it.id }
        if (ready.isNotEmpty()) {
            store.save(track.id, ready)
            return ApiResult.Success(ready)
        }
        val result = safeApiCall { api.search(apiKey, "${track.artistName} ${track.name}") }
        return when (result) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> {
                val videos = withDurations(
                    result.data.items.orEmpty().mapNotNull { item ->
                        val id = item.id?.videoId?.takeIf(VIDEO_ID::matches) ?: return@mapNotNull null
                        FoundVideo(id, item.snippet?.title.orEmpty().decodeHtml(), item.snippet?.channelTitle.orEmpty().decodeHtml())
                    }
                )
                store.saveArtist(track.artistName, (known + videos).distinctBy { it.id })
                // sortedBy тұрақты: ұпайы тең болса, YouTube-тың өз реті сақталады
                val ids = videos.map { it to VideoMatch(it, track) }
                    .filter { (_, match) -> match.isAcceptable }
                    .sortedBy { (_, match) -> match.penalty }
                    .map { (video, _) -> video.id }
                    .take(MAX_CANDIDATES)
                if (ids.isNotEmpty()) store.save(track.id, ids)
                ApiResult.Success(ids)
            }
        }
    }

    /** Ұзақтығы келмесе де болады: онда атауы мен орындаушысына қараймыз. */
    private suspend fun withDurations(videos: List<FoundVideo>): List<FoundVideo> {
        if (videos.isEmpty()) return videos
        val result = safeApiCall { api.videos(apiKey, videos.joinToString(",") { it.id }) }
        val durations = (result as? ApiResult.Success)?.data?.items.orEmpty().associate { it.id to it.contentDetails?.duration.toMillis() }
        return videos.map { it.copy(durationMs = durations[it.id] ?: 0) }
    }

    private fun String?.toMillis(): Long =
        try {
            Duration.parse(this.orEmpty()).toMillis()
        } catch (e: DateTimeParseException) {
            0
        }

    private companion object {
        const val MAX_CANDIDATES = 8
        val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")
    }
}

/**
 * Видео мен әнді салыстыру: атауы, орындаушысы және ұзақтығы. Кирилл мен латын жазуы бірдей саналады:
 * «Қайрат Нұртас» = «Kairat Nurtas».
 */
class VideoMatch(video: FoundVideo, track: Track) {
    private val hasTitle = video.title.matchKey().contains(track.name.substringBefore('(').matchKey())
    private val hasArtist = (video.title + video.channel).matchKey()
        .contains(track.artistName.split(",", "&", " feat").first().matchKey())
    private val isOtherVersion = OTHER_VERSIONS.any {
        video.title.contains(it, ignoreCase = true) && !track.name.contains(it, ignoreCase = true)
    }

    /** null – ұзақтығы белгісіз. */
    private val gapMs: Long? = track.durationMs?.takeIf { video.durationMs > 0 }?.let { abs(it - video.durationMs) }
    private val isSameLength = gapMs != null && gapMs <= CLOSE_MS

    /** Аты ұқсас бөгде ән ойнап кетпеуі үшін екі белгісі сәйкес келуі керек. Күй мен терменің авторы видеода жиі жазылмайды. */
    val isAcceptable: Boolean =
        track.isVideoOnly || hasTitle && (hasArtist || gapMs == null || gapMs <= NEAR_MS) || hasArtist && isSameLength

    /** Бұрынғы іздеуден қайта сұрамай алуға болатындай дәл. */
    val isExact: Boolean = hasTitle && hasArtist && !isOtherVersion && (gapMs == null || gapMs <= NEAR_MS)

    val penalty: Int = (if (hasTitle) 0 else 3) + (if (hasArtist) 0 else 3) + (if (isOtherVersion) 2 else 0) + when {
        gapMs == null -> 1
        gapMs <= CLOSE_MS -> 0
        gapMs <= NEAR_MS -> 1
        else -> 3
    }

    private companion object {
        const val CLOSE_MS = 4_000L
        const val NEAR_MS = 25_000L
        val OTHER_VERSIONS = listOf(
            "karaoke", "караоке", "cover", "кавер", "remix", "ремикс", "sped up", "slowed", "reaction", "nightcore", "(live"
        )
    }
}

class PrefsVideoIdStore(context: Context) : VideoIdStore {
    private val prefs = context.applicationContext.getSharedPreferences("full_videos_2", Context.MODE_PRIVATE)

    override fun load(trackId: Long): List<String>? {
        val parts = prefs.getString(trackId.toString(), null)?.split(',') ?: return null
        val savedAt = parts.first().toLongOrNull() ?: return null
        // YouTube ережесі: дерек 30 күннен артық сақталмайды
        if (System.currentTimeMillis() - savedAt > MAX_AGE_MS) {
            prefs.edit().remove(trackId.toString()).apply()
            return null
        }
        return parts.drop(1)
    }

    override fun save(trackId: Long, videoIds: List<String>) {
        val value = (listOf(System.currentTimeMillis().toString()) + videoIds).joinToString(",")
        prefs.edit().putString(trackId.toString(), value).apply()
    }

    override fun loadArtist(artist: String): List<FoundVideo> {
        val lines = prefs.getString(artistKey(artist), null)?.split('\n') ?: return emptyList()
        val savedAt = lines.first().toLongOrNull() ?: return emptyList()
        if (System.currentTimeMillis() - savedAt > MAX_AGE_MS) return emptyList()
        return lines.drop(1).map { it.split('\t') }.filter { it.size == 4 }
            .map { (id, title, channel, duration) -> FoundVideo(id, title, channel, duration.toLongOrNull() ?: 0) }
    }

    override fun saveArtist(artist: String, videos: List<FoundVideo>) {
        fun String.clean() = replace('\t', ' ').replace('\n', ' ')
        val lines = videos.map { "${it.id}\t${it.title.clean()}\t${it.channel.clean()}\t${it.durationMs}" }
        // Мерзім алғашқы іздеуден есептеледі: ескі дерек жаңасымен бірге ұзарып кетпейді
        val savedAt = prefs.getString(artistKey(artist), null)?.substringBefore('\n')?.toLongOrNull()
            ?.takeIf { System.currentTimeMillis() - it <= MAX_AGE_MS } ?: System.currentTimeMillis()
        prefs.edit().putString(artistKey(artist), (listOf(savedAt.toString()) + lines).joinToString("\n")).apply()
    }

    private fun artistKey(artist: String) = "artist:${artist.lowercase()}"

    private companion object {
        val MAX_AGE_MS = TimeUnit.DAYS.toMillis(30)
    }
}
