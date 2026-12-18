package kz.student.muzkatalog.ui.playlists

/** Плейлист атауының ең үлкен ұзындығы: тізімде бір жолға сыяды. */
const val PLAYLIST_NAME_MAX = 40

enum class PlaylistNameError { EMPTY, TOO_LONG }

/** Атау дұрыс болса null, әйтпесе қатенің түрі. Бос орындар есептелмейді. */
fun validatePlaylistName(name: String): PlaylistNameError? {
    val trimmed = name.trim()
    return when {
        trimmed.isEmpty() -> PlaylistNameError.EMPTY
        trimmed.length > PLAYLIST_NAME_MAX -> PlaylistNameError.TOO_LONG
        else -> null
    }
}
