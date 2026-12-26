package kz.student.muzkatalog.data.mapper

import kz.student.muzkatalog.data.remote.dto.LrclibLyricsDto
import kz.student.muzkatalog.domain.model.LyricLine
import kz.student.muzkatalog.domain.model.Lyrics
import kz.student.muzkatalog.domain.model.Track
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/*
 * Базада мәтін бір жолдық өріс болып сақталады. Уақыты бар мәтін LRC пішімінде тұрады:
 *   [length:3:20]
 *   [00:12.50]Бірінші жол
 */

private val timeTag = Regex("""\[(\d{1,3}):(\d{2}(?:[.:]\d{1,3})?)]""")
private val infoTag = Regex("""\[(ar|ti|al|au|by|re|ve|offset|length|la|id|#):.*]""", RegexOption.IGNORE_CASE)
private val lengthTag = Regex("""\[length:\s*(\d+):(\d{2}(?:\.\d+)?)]""")
private val wordTag = Regex("""<\d+:\d{2}(?:\.\d+)?>""")

private fun toMillis(minutes: String, seconds: String): Long =
    minutes.toLong() * 60_000 + (seconds.replace(':', '.').toDouble() * 1000).roundToLong()

/** null – мәтіні жоқ. */
fun String.toLyrics(): Lyrics? {
    val length = lengthTag.find(this)?.destructured?.let { (minutes, seconds) -> toMillis(minutes, seconds) }
    val lines = lines().filterNot { infoTag.matches(it.trim()) }.flatMap { raw ->
        val line = raw.trim()
        // Қайталанатын жолдың алдында бірнеше уақыт тұруы мүмкін
        var end = 0
        val times = mutableListOf<Long>()
        while (true) {
            val tag = timeTag.find(line, end)?.takeIf { it.range.first == end } ?: break
            times += toMillis(tag.groupValues[1], tag.groupValues[2])
            end = tag.range.last + 1
        }
        val text = line.substring(end).replace(wordTag, "").trim()
        if (times.isEmpty()) listOf(LyricLine(null, text)) else times.map { LyricLine(it, text) }
    }
    if (lines.all { it.text.isEmpty() }) return null
    val isSynced = lines.any { it.timeMs != null }
    return Lyrics(if (isSynced) lines.filter { it.timeMs != null }.sortedBy { it.timeMs } else lines, length)
}

/**
 * Іздеу нәтижесінен осы әннің мәтінін таңдайды: атауы мен орындаушысы сәйкес, ұзақтығы ең жақын,
 * мүмкін болса жолдарының уақыты бар. null – лайықтысы жоқ.
 */
fun List<LrclibLyricsDto>.bestLyrics(track: Track): String? {
    val title = track.name.withoutExtras().matchKey()
    val artist = track.mainArtist().matchKey()
    fun gap(item: LrclibLyricsDto): Long =
        track.durationMs?.let { abs(it - ((item.duration ?: 0.0) * 1000).toLong()) } ?: 0

    val best = filter { item ->
        val foundTitle = item.trackName.orEmpty().withoutExtras().matchKey()
        val foundArtist = item.artistName.orEmpty().matchKey()
        title.isNotEmpty() && foundTitle == title &&
            foundArtist.isNotEmpty() && (artist in foundArtist || foundArtist in artist) &&
            !(item.syncedLyrics.isNullOrBlank() && item.plainLyrics.isNullOrBlank())
    }.minWithOrNull(compareBy({ it.syncedLyrics.isNullOrBlank() || gap(it) > SAME_VERSION_MS }, ::gap)) ?: return null

    val synced = best.syncedLyrics?.takeIf { it.isNotBlank() } ?: return best.plainLyrics?.trim()
    val seconds = best.duration ?: return synced
    return String.format(Locale.US, "[length:%d:%02d]\n%s", seconds.toInt() / 60, seconds.toInt() % 60, synced.trim())
}

/** «Маскүнем (feat. Argonya)» → «Маскүнем». */
fun String.withoutExtras(): String = substringBefore(" (").substringBefore(" [").substringBefore(" - ").substringBefore(" feat").trim()

fun Track.mainArtist(): String = artistName.split(",", "&", " feat").first().trim()

private const val SAME_VERSION_MS = 4_000L
