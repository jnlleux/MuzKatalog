package kz.student.muzkatalog.domain.model

/** Ашық лицензиялы толық трек (Jamendo). */
data class FreeTrack(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val audioUrl: String,
    /** null – автор жүктеуге рұқсат бермеген, тек онлайн тыңдауға болады. */
    val downloadUrl: String?,
    /** Мысалы, «CC BY 4.0»: лицензия авторды көрсетуді талап етеді. */
    val license: String,
    val durationMs: Long?
)

/** Тізімнің бір бөлігі. nextOffset == null болса, жалғасы жоқ. */
data class FreeMusicPage(val tracks: List<FreeTrack>, val nextOffset: Int?)

/** Телефонда сақталған трек: жүктелген немесе файлдан қосылған. */
data class SavedTrack(
    val id: Long,
    val remoteId: String,
    /** Плеерге дайын түрі: previewUrl-де телефондағы файлдың жолы тұр. */
    val track: Track,
    /** Телефоннан қосылған файлда лицензия белгісіз (null). */
    val license: String?
)

enum class DownloadStatus { IN_PROGRESS, FAILED }
