package io.github.artemiygaer.hedgehog.audio

import kotlin.math.sqrt

/** Учебные WAV записаны в PCM16 моно, 48 кГц. Одно измерение на 25 мс. */
class VoiceEnvelope private constructor(private val levels: FloatArray) {
    fun opening(ms: Long): Float {
        if (ms < 0 || ms >= levels.size * 25L) return 0f
        val i = (ms / 25).toInt()
        val a = levels[i]
        return a + ((levels.getOrNull(i + 1) ?: 0f) - a) * (ms % 25) / 25f
    }

    companion object {
        fun decode(wav: ByteArray): VoiceEnvelope {
            val chunk = 2400
            val bins = FloatArray((wav.size - 44).coerceAtLeast(0) / chunk)
            for (i in bins.indices) {
                val start = 44 + i * chunk
                var power = 0.0
                for (offset in start until start + chunk step 2) {
                    val value = (wav[offset].toInt() and 255) or (wav[offset + 1].toInt() shl 8)
                    power += value.toDouble() * value
                }
                val rms = sqrt(power / (chunk / 2)) / 32768
                bins[i] = ((sqrt(rms) - .073) * 2.85).toFloat().coerceIn(0f, 1f)
            }
            // Движение губ немного предваряет слог, короткие пики сглаживаются.
            return VoiceEnvelope(
                FloatArray(bins.size) { i ->
                    (.16f * (bins.getOrNull(i - 1) ?: 0f) +
                        .36f * bins[i] +
                        .30f * (bins.getOrNull(i + 1) ?: 0f) +
                        .18f * (bins.getOrNull(i + 2) ?: 0f))
                }
            )
        }
    }
}
