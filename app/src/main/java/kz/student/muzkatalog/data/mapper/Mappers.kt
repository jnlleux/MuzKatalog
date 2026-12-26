package kz.student.muzkatalog.data.mapper

import kz.student.muzkatalog.data.local.entity.AlbumEntity
import kz.student.muzkatalog.data.local.entity.PlaylistCover
import kz.student.muzkatalog.data.local.entity.PlaylistWithCount
import kz.student.muzkatalog.data.local.entity.ReviewEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.remote.dto.ItunesItemDto
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.Playlist
import kz.student.muzkatalog.domain.model.Review
import kz.student.muzkatalog.domain.model.Track

/*
 * Дерек жолы: DTO (желі) → Entity (Room) → модель (экран).
 */

// ---------- DTO → Entity ----------

/** Трек емес элемент немесе id/атауы жоқ жазба келсе → null, тізімнен түсіп қалады. */
fun ItunesItemDto.toTrackEntityOrNull(now: Long): TrackEntity? {
    if (wrapperType != "track") return null
    val id = trackId ?: return null
    val title = trackName ?: return null
    return TrackEntity(
        trackId = id,
        name = title,
        artistName = artistName.orEmpty(),
        albumId = collectionId,
        albumName = collectionName,
        artworkUrl = artworkUrl100?.toLargeArtwork(),
        previewUrl = previewUrl,
        durationMs = trackTimeMillis,
        trackNumber = trackNumber,
        cachedAt = now
    )
}

fun ItunesItemDto.toAlbumEntityOrNull(now: Long): AlbumEntity? {
    if (wrapperType != "collection") return null
    val id = collectionId ?: return null
    val title = collectionName ?: return null
    return AlbumEntity(
        albumId = id,
        name = title,
        artistName = artistName.orEmpty(),
        artworkUrl = artworkUrl100?.toLargeArtwork(),
        releaseYear = releaseDate.toReleaseYear(),
        genre = primaryGenreName,
        trackCount = trackCount,
        cachedAt = now
    )
}

// ---------- Entity → экран моделі ----------

/** Теріс id – толық трек (localTrackId), оң id – iTunes-тің 30 секундтық превьюі. */
fun TrackEntity.toTrack() = Track(
    id = trackId,
    name = name,
    artistName = artistName,
    albumId = albumId,
    albumName = albumName,
    artworkUrl = artworkUrl,
    previewUrl = previewUrl,
    durationText = durationMs.toDurationText(),
    isFullTrack = trackId < 0,
    durationMs = durationMs
)

fun AlbumEntity.toAlbum() = Album(
    id = albumId,
    name = name,
    artistName = artistName,
    artworkUrl = artworkUrl,
    releaseYear = releaseYear,
    genre = genre,
    trackCount = trackCount
)

fun PlaylistWithCount.toPlaylist(coverUrls: List<String> = emptyList()) =
    Playlist(id = id, name = name, trackCount = trackCount, coverUrls = coverUrls)

/** Әр плейлистке ең көбі 4 түрлі мұқаба: бір альбомның тректері мозаиканы қайталамасын. */
fun List<PlaylistCover>.toCoverMap(limit: Int = 4): Map<Long, List<String>> =
    groupBy { it.playlistId }
        .mapValues { (_, items) -> items.mapNotNull { it.artworkUrl }.distinct().take(limit) }

fun ReviewEntity.toReview() = Review(
    albumId = albumId,
    albumName = albumName,
    artistName = artistName,
    artworkUrl = artworkUrl,
    rating = rating,
    text = text,
    updatedAt = updatedAt
)
