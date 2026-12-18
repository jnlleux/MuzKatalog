package kz.student.muzkatalog.ui.playlists

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistNameTest {

    @Test
    fun `бос атау қабылданбайды`() {
        assertEquals(PlaylistNameError.EMPTY, validatePlaylistName("   "))
    }

    @Test
    fun `тым ұзын атау қабылданбайды`() {
        assertEquals(PlaylistNameError.TOO_LONG, validatePlaylistName("а".repeat(PLAYLIST_NAME_MAX + 1)))
    }

    @Test
    fun `шеттегі бос орындар есептелмейді`() {
        assertNull(validatePlaylistName("  " + "а".repeat(PLAYLIST_NAME_MAX) + "  "))
    }
}
