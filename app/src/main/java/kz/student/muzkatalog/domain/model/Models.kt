package kz.student.muzkatalog.domain.model

/** Экранда көрсетілетін модельдер: Room мен Retrofit туралы ештеңе білмейді. */

data class Track(
    val id: Long,
    val name: String,
    val artistName: String,
    val albumId: Long?,
    val albumName: String?,
    val artworkUrl: String?,
    val previewUrl: String?,
    val durationText: String,
    /** true – толық трек (Музыкам бөлімі), false – iTunes-тің 30 секундтық превьюі. */
    val isFullTrack: Boolean = false,
    val durationMs: Long? = null
) {
    /** Аудиосы жоқ, тек YouTube-тан ойнайтын туынды (күйлер мен термелер). */
    val isVideoOnly: Boolean get() = id >= VIDEO_ONLY_ID_BASE

    val canPlay: Boolean get() = previewUrl != null || isVideoOnly
}

/** iTunes id-лері бұдан әлдеқайда кіші, Jamendo мен телефондағы файлдардікі – теріс сан. */
const val VIDEO_ONLY_ID_BASE = 9_000_000_000_000_000L

data class Album(
    val id: Long,
    val name: String,
    val artistName: String,
    val artworkUrl: String?,
    val releaseYear: Int?,
    val genre: String?,
    val trackCount: Int?
)

data class Playlist(
    val id: Long,
    val name: String,
    val trackCount: Int,
    /** Алғашқы төрт тректің мұқабасы (2×2 мозаика). */
    val coverUrls: List<String> = emptyList()
)

data class Review(
    val albumId: Long,
    val albumName: String,
    val artistName: String,
    val artworkUrl: String?,
    val rating: Int,
    val text: String,
    val updatedAt: Long
)

/** Ән мәтінінің бір жолы. timeMs – жолдың басталуы; null – уақыты белгісіз. */
data class LyricLine(val timeMs: Long?, val text: String)

data class Lyrics(
    val lines: List<LyricLine>,
    /** Мәтін жазылған нұсқаның ұзақтығы: ойнап тұрған нұсқа басқаша болса, жолдар сәйкес келмейді. */
    val lengthMs: Long? = null
) {
    val text: String get() = lines.joinToString("\n") { it.text }

    fun isSyncedWith(durationMs: Long): Boolean =
        lines.any { it.timeMs != null } && lengthMs != null && kotlin.math.abs(lengthMs - durationMs) <= MAX_GAP_MS

    /** Қазір айтылып жатқан жол; ән әлі басталмаса, -1. */
    fun lineAt(positionMs: Long): Int = lines.indexOfLast { it.timeMs != null && it.timeMs <= positionMs }

    private companion object {
        const val MAX_GAP_MS = 4_000L
    }
}
