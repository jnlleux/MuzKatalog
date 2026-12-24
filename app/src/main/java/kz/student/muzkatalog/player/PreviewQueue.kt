package kz.student.muzkatalog.player

import kz.student.muzkatalog.domain.model.Track

/** Таңдалған сәттегі тізім. Превьюі жоқ тректер өткізілмейді. */
internal class PreviewQueue private constructor(
    private val tracks: List<Track>,
    private val index: Int
) {
    val current get() = tracks[index]
    val hasPrevious get() = index > 0
    val hasNext get() = index < tracks.lastIndex
    fun previous() = if (hasPrevious) PreviewQueue(tracks, index - 1) else null
    fun next() = if (hasNext) PreviewQueue(tracks, index + 1) else null

    companion object {
        fun select(track: Track, source: List<Track>): PreviewQueue? {
            if (track.previewUrl.isNullOrBlank()) return null
            val playable = source.filterNot { it.previewUrl.isNullOrBlank() }.distinctBy { it.id }
            val index = playable.indexOfFirst { it.id == track.id }
            return if (index < 0) PreviewQueue(listOf(track), 0) else PreviewQueue(playable, index)
        }
    }
}
