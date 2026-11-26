package com.yuzoyunu.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

enum class Sound { TAP, SELECT, TICK, HOLD, WIN, FAIL, FANFARE }

/** Dosya gerektirmeyen, kodla üretilen basit ses efektleri. */
object Sfx {
    @Volatile
    var enabled = true

    private const val SR = 22050
    private val cache = HashMap<Sound, ShortArray>()

    private fun synth(notes: List<Pair<Double, Int>>, volume: Double = 0.45): ShortArray {
        val total = notes.sumOf { it.second } * SR / 1000
        val out = ShortArray(total)
        var pos = 0
        for ((freq, ms) in notes) {
            val n = ms * SR / 1000
            for (i in 0 until n) {
                val t = i.toDouble() / SR
                val env = min(1.0, min(i / (SR * 0.01), (n - i) / (SR * 0.03)))
                val v = if (freq <= 0.0) 0.0
                else sin(2 * PI * freq * t) * 0.8 + sin(4 * PI * freq * t) * 0.2
                out[pos + i] = (v * env * volume * Short.MAX_VALUE).toInt().toShort()
            }
            pos += n
        }
        return out
    }

    private fun build(s: Sound): ShortArray = when (s) {
        Sound.TAP -> synth(listOf(880.0 to 50))
        Sound.SELECT -> synth(listOf(660.0 to 70, 880.0 to 90))
        Sound.TICK -> synth(listOf(1200.0 to 40), 0.35)
        Sound.HOLD -> synth(listOf(988.0 to 60), 0.35)
        Sound.WIN -> synth(listOf(523.0 to 110, 659.0 to 110, 784.0 to 110, 1047.0 to 260))
        Sound.FAIL -> synth(listOf(330.0 to 180, 262.0 to 320))
        Sound.FANFARE -> synth(
            listOf(
                523.0 to 120, 659.0 to 120, 784.0 to 120, 1047.0 to 250,
                0.0 to 60, 784.0 to 100, 1047.0 to 450
            )
        )
    }

    fun play(s: Sound) {
        if (!enabled) return
        val data = cache.getOrPut(s) { build(s) }
        Thread {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SR)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(data, 0, data.size)
                track.play()
                Thread.sleep(data.size * 1000L / SR + 150)
                track.release()
            } catch (_: Exception) {
            }
        }.start()
    }
}
