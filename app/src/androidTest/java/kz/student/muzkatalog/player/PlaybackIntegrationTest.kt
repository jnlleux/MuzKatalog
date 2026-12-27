package kz.student.muzkatalog.player

import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kz.student.muzkatalog.MainActivity
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.domain.model.PlayerSettings
import kz.student.muzkatalog.domain.model.Track
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(AndroidJUnit4::class)
class PlaybackIntegrationTest {
    @Test fun localPlaybackControls() {
        val app = ApplicationProvider.getApplicationContext<MuzKatalogApp>()
        val file = File.createTempFile("silent", ".wav", app.cacheDir)
        val bytes = 16_000 * 12
        file.writeBytes(ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN)
            .put("RIFF".toByteArray()).putInt(36 + bytes).put("WAVEfmt ".toByteArray())
            .putInt(16).putShort(1).putShort(1).putInt(8000).putInt(16000)
            .putShort(2).putShort(16).put("data".toByteArray()).putInt(bytes).array())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val settings = MutableStateFlow(PlayerSettings())
        val tracks = (1L..3L).map { Track(it, "Test", "", null, null, null, file.path, "0:12", true) }
        try {
            ActivityScenario.launch(MainActivity::class.java).use {
                runBlocking(Dispatchers.Main) {
                    val player = MediaPreviewPlayer(app, scope, settings)
                    try {
                        withTimeout(30_000L) {
                            player.playQueue(tracks[1], tracks)
                            player.state.first { it.isPlaying }
                            player.togglePause()
                            player.seekTo(-5000)
                            assertEquals(0L, player.state.value.positionMs)
                            player.seekTo(5000)
                            assertEquals(5000L, player.state.value.positionMs)
                            assertFalse(player.state.value.isPlaying)
                            settings.value = settings.value.copy(shuffle = true)
                            player.state.first { it.upNext.size == 2 }
                            settings.value = settings.value.copy(shuffle = false, repeatOne = true)
                            player.state.first { it.upNext == listOf(tracks.last()) }
                            player.seekTo(10_000)
                            player.togglePause()
                            player.state.first { it.positionMs >= 10_000L && it.isPlaying }
                            val repeated = player.state.first { it.positionMs < 3000 && it.isPlaying }
                            assertEquals(tracks[1], repeated.track)
                            settings.value = settings.value.copy(repeatOne = false)
                            player.seekTo(10_000)
                            player.state.first { it.track == tracks.last() && it.isPlaying }
                        }
                    } finally {
                        player.stop()
                    }
                }
            }
        } finally {
            scope.cancel()
            file.delete()
        }
    }
}
