package io.github.artemiygaer.hedgehog.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Последовательное офлайн-воспроизведение с защитой от повторного запуска того же клипа. */
class SpeechPlayer(context: Context) {
    private data class Clip(val path: String, val spoken: Boolean)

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

    private val pending = ArrayDeque<Clip>()
    private val talking = MutableStateFlow(false)
    val speaking = talking.asStateFlow()
    private var player: MediaPlayer? = null
    private var current: Clip? = null
    private var request = emptyList<Clip>()
    private var hasFocus = false

    fun play(vararg clips: String) {
        start(clips.map { Clip(it, spoken = true) })
    }

    fun celebrate(effect: String?, line: String, afterPlaying: String? = null) {
        val clips = buildList {
            if (effect != null) add(Clip(effect, spoken = false))
            add(Clip(line, spoken = true))
        }
        val active = current
        if (active != null && active.path == afterPlaying) {
            pending.clear()
            pending.addAll(clips)
            request = listOf(active) + clips
        } else {
            start(clips)
        }
    }

    private fun start(clips: List<Clip>) {
        if (clips == request) return
        if (current != null && clips.firstOrNull() == current) {
            pending.clear()
            pending.addAll(clips.drop(1))
            request = clips
            return
        }
        stop()
        if (clips.isEmpty()) return
        if (audioManager.requestAudioFocus(focusRequest) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        hasFocus = true
        request = clips
        pending.addAll(clips)
        startNext()
    }

    fun stop() {
        pending.clear()
        request = emptyList()
        current = null
        talking.value = false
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
        current = clip
        try {
            next.setAudioAttributes(attributes)
            assets.openFd(clip.path).use { asset ->
                next.setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
            }
            next.setOnPreparedListener {
                if (player === it) {
                    it.start()
                    talking.value = clip.spoken
                }
            }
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
        talking.value = false
        finished.release()
        startNext()
    }
}
