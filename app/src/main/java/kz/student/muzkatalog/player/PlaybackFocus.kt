package kz.student.muzkatalog.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.core.content.ContextCompat

/** Тек ойнату кезінде фокус пен құлаққап күйін бақылайды. */
internal class PlaybackFocus(context: Context, private val pause: () -> Unit) {
    private val app = context.applicationContext
    private val audio = requireNotNull(app.getSystemService(AudioManager::class.java))
    private var active = false
    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build())
        .setWillPauseWhenDucked(true)
        .setOnAudioFocusChangeListener { change ->
            if (active && change < 0) pause()
        }.build()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (active && intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) pause()
        }
    }

    fun acquire(): Boolean {
        if (active) return true
        if (audio.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
        ContextCompat.registerReceiver(
            app, receiver, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        active = true
        return true
    }

    fun release() {
        if (!active) return
        active = false
        app.unregisterReceiver(receiver)
        audio.abandonAudioFocusRequest(request)
    }
}
