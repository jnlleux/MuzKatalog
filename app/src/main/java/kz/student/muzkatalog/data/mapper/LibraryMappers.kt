package kz.student.muzkatalog.data.mapper

import kz.student.muzkatalog.data.local.entity.SavedTrackEntity
import kz.student.muzkatalog.data.remote.dto.JamendoTrackDto
import kz.student.muzkatalog.domain.model.FreeTrack
import kz.student.muzkatalog.domain.model.SavedTrack
import kz.student.muzkatalog.domain.model.Track
import java.util.UUID

/** id-і, атауы не аудиосы жоқ жазба тізімнен түсіп қалады. */
fun JamendoTrackDto.toFreeTrackOrNull(): FreeTrack? {
    val trackId = id ?: return null
    val audioUrl = audio?.takeIf { it.isNotBlank() } ?: return null
    val title = name?.decodeHtml()?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return FreeTrack(
        id = trackId,
        title = title,
        artist = artistName.orEmpty().decodeHtml(),
        artworkUrl = image?.takeIf { it.isNotBlank() },
        audioUrl = audioUrl,
        // Автор жүктеуге рұқсат бермесе, тек тыңдауға болады
        downloadUrl = audioDownload?.takeIf { downloadAllowed == true && it.isNotBlank() },
        license = licenseText(licenseUrl),
        durationMs = duration?.let { it * 1000 }
    )
}

/** Jamendo атауларды HTML түрінде жібереді: «Bessonn&amp;sa» → «Bessonn&sa». */
fun String.decodeHtml(): String =
    replace("&quot;", "\"").replace("&#039;", "'").replace("&#39;", "'")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")

/** «http://creativecommons.org/licenses/by-nc-nd/3.0/» → «CC BY-NC-ND 3.0». */
fun licenseText(url: String?): String {
    val parts = url?.substringAfter("/licenses/", "")?.split("/")?.filter { it.isNotEmpty() }.orEmpty()
    val code = parts.firstOrNull() ?: return "Creative Commons"
    return "CC ${code.uppercase()} ${parts.getOrNull(1).orEmpty()}".trim()
}

/**
 * Плеер тректі Long id арқылы ажыратады. iTunes id-лері оң сан,
 * сондықтан мәтіндік id-ден әрқашан бірдей теріс сан шығарамыз: қақтығыс болмайды.
 */
fun localTrackId(remoteId: String): Long =
    UUID.nameUUIDFromBytes(remoteId.toByteArray()).mostSignificantBits or Long.MIN_VALUE

fun FreeTrack.toTrack() = Track(
    id = localTrackId(id),
    name = title,
    artistName = artist,
    albumId = null,
    albumName = null,
    artworkUrl = artworkUrl,
    previewUrl = audioUrl,
    durationText = durationMs.toDurationText(),
    isFullTrack = true,
    durationMs = durationMs
)

fun SavedTrackEntity.toSavedTrack(filePath: String) = SavedTrack(
    id = id,
    remoteId = remoteId,
    license = license,
    track = Track(
        id = localTrackId(remoteId),
        name = title,
        artistName = artist,
        albumId = null,
        albumName = null,
        artworkUrl = artworkUrl,
        previewUrl = filePath,
        durationText = durationMs.toDurationText(),
        isFullTrack = true,
        durationMs = durationMs
    )
)
