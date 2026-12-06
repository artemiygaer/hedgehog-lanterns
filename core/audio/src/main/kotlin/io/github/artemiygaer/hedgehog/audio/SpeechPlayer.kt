package io.github.artemiygaer.hedgehog.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import java.io.IOException

/** Последовательное офлайн-воспроизведение. Повтор заменяет текущую очередь. */
class SpeechPlayer(context: Context) {
    private val assets = context.assets
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            if (change < 0 && hasFocus) stop()
        }
        .build()

    private val pending = ArrayDeque<String>()
    private var player: MediaPlayer? = null
    private var hasFocus = false

    fun play(vararg clips: String) {
        stop()
        if (clips.isEmpty()) return
        if (audioManager.requestAudioFocus(focusRequest) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        hasFocus = true
        pending.addAll(clips)
        startNext()
    }

    fun stop() {
        pending.clear()
        player?.release()
        player = null
        if (hasFocus) {
            hasFocus = false
            audioManager.abandonAudioFocusRequest(focusRequest)
        }
    }

    private fun startNext() {
        val clip = pending.removeFirstOrNull()
        if (clip == null) {
            stop()
            return
        }

        val next = MediaPlayer()
        player = next
        try {
            next.setAudioAttributes(attributes)
            assets.openFd(clip).use { asset ->
                next.setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
            }
            next.setOnPreparedListener { if (player === it) it.start() }
            next.setOnCompletionListener { finishCurrent(it) }
            next.setOnErrorListener { failed, _, _ ->
                finishCurrent(failed)
                true
            }
            next.prepareAsync()
        } catch (_: IOException) {
            finishCurrent(next)
        } catch (_: IllegalStateException) {
            finishCurrent(next)
        }
    }

    private fun finishCurrent(finished: MediaPlayer) {
        if (player !== finished) return
        player = null
        finished.release()
        startNext()
    }
}
