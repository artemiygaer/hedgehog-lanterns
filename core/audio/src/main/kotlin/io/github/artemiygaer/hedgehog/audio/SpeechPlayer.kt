package io.github.artemiygaer.hedgehog.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Последовательное офлайн-воспроизведение с защитой от повторного запуска того же клипа. */
class SpeechPlayer(context: Context) {
    private data class Clip(
        val path: String,
        val spoken: Boolean,
        val sample: Boolean = false,
        val example: Boolean = false,
        val onHeard: (() -> Unit)? = null,
    )

    private val assets = context.assets
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            if (change < 0 && hasFocus) interrupt()
        }
        .build()

    private val pending = ArrayDeque<Clip>()
    private val talking = MutableStateFlow(false)
    val speaking = talking.asStateFlow()
    private val activeClip = MutableStateFlow<Pair<String, Int>?>(null)
    val playing = activeClip.asStateFlow()
    private val interrupted = MutableStateFlow(false)
    val needsRetry = interrupted.asStateFlow()
    private var retryClips = emptyList<Clip>()
    private var player: MediaPlayer? = null
    private var current: Clip? = null
    private var request = emptyList<Clip>()
    private var hasFocus = false
    private val envelopes = mutableMapOf<String, VoiceEnvelope>()
    private var started = 0L

    suspend fun trackSpeech() {
        playing.collectLatest { active ->
            val path = active?.first ?: return@collectLatest
            if (!speaking.value || path in envelopes) return@collectLatest
            try {
                envelopes[path] = withContext(Dispatchers.IO) {
                    VoiceEnvelope.decode(assets.open(path).use { it.readBytes() })
                }
            } catch (_: IOException) {
                // Сбой чтения для анимации не влияет на воспроизведение звука.
            }
        }
    }

    fun mouthOpening(): Float {
        if (!speaking.value) return 0f
        val clip = current ?: return 0f
        return envelopes[clip.path]?.opening(SystemClock.elapsedRealtime() - started) ?: 0f
    }

    fun play(vararg clips: String) {
        start(clips.map { Clip(it, spoken = true) })
    }

    fun playEffectIfIdle(path: String) {
        if (current == null && pending.isEmpty() && !interrupted.value) {
            start(listOf(Clip(path, spoken = false)))
        }
    }

    fun introduce(before: String, examples: List<Pair<String, String>>, after: String) {
        start(buildList {
            add(Clip(before, spoken = true))
            for ((sound, word) in examples) {
                add(Clip(sound, spoken = true, sample = true))
                add(Clip(word, spoken = true, sample = true, example = true))
            }
            add(Clip(after, spoken = true))
        })
    }

    fun playSample(
        path: String,
        before: String? = null,
        after: String? = null,
        example: String? = null,
        onHeard: (() -> Unit)? = null,
    ) {
        start(buildList {
            if (before != null) add(Clip(before, spoken = true))
            // Звук и его слово — один образец. Зачёт только после последней записи.
            add(Clip(path, spoken = true, sample = true, onHeard = if (example == null) onHeard else null))
            if (example != null) {
                add(Clip(example, spoken = true, sample = true, example = true, onHeard = onHeard))
            }
            if (after != null) add(Clip(after, spoken = true))
        })
    }

    fun celebrate(effect: String?, line: String, afterPlaying: String? = null, onFinished: (() -> Unit)? = null) {
        val clips = buildList {
            if (effect != null) add(Clip(effect, spoken = false))
            add(Clip(line, spoken = true, onHeard = onFinished))
        }
        val active = current
        if (active != null && active.path == afterPlaying && pending.firstOrNull()?.example != true) {
            pending.clear()
            pending.addAll(clips)
            request = listOf(active) + clips
        } else {
            start(clips)
        }
    }

    private fun start(clips: List<Clip>) {
        val active = current
        val first = clips.firstOrNull()
        if (clips == request && active?.path == first?.path) return
        if (active != null && first != null && active.path == first.path) {
            // Касание во время подсказки тоже засчитываем только в конце звука.
            if (first.onHeard != null || clips.getOrNull(1)?.example == true) current = first
            val word = pending.firstOrNull()?.takeIf { it.example && it.onHeard != null }
            pending.clear()
            pending.addAll(clips.drop(1))
            if (word != null && pending.firstOrNull()?.path == word.path) {
                pending[0] = word
            }
            request = clips
            return
        }
        if (active?.sample == true && first != null) {
            // Дослушиваем короткий образец. Из быстрых нажатий ждёт только последнее.
            val word = pending.firstOrNull()?.takeIf { it.example }
            pending.clear()
            if (word != null) pending.addLast(word)
            // Если ребёнок сам нажал на это слово, не произносим его дважды.
            if (word?.path != first.path) pending.addAll(clips)
            request = clips
            return
        }
        stop()
        if (clips.isEmpty()) return
        request = clips
        pending.addAll(clips)
        if (audioManager.requestAudioFocus(focusRequest) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            interrupt()
            return
        }
        hasFocus = true
        startNext()
    }

    fun interrupt() {
        if (request.isEmpty()) return
        val remaining = listOfNotNull(current) + pending
        stop()
        if (remaining.none { it.spoken }) return
        retryClips = remaining
        interrupted.value = remaining.isNotEmpty()
    }

    fun retry() = start(retryClips)

    fun stop() {
        interrupted.value = false
        retryClips = emptyList()
        pending.clear()
        request = emptyList()
        current = null
        talking.value = false
        activeClip.value = null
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
                    try {
                        it.start()
                        started = SystemClock.elapsedRealtime()
                        talking.value = clip.spoken
                        activeClip.value = clip.path to it.duration
                    } catch (_: IllegalStateException) {
                        interrupt()
                    }
                }
            }
            next.setOnCompletionListener { finishCurrent(it, completed = true) }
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

    private fun finishCurrent(finished: MediaPlayer, completed: Boolean = false) {
        if (player !== finished) return
        if (!completed) {
            interrupt()
            return
        }
        val onHeard = current?.onHeard
        player = null
        current = null
        talking.value = false
        activeClip.value = null
        finished.release()
        startNext()
        onHeard?.invoke()
    }
}
