package com.example.themekit.data.ringtone

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Một nốt: [midi] < 0 là nghỉ, [beats] là độ dài theo phách. */
data class Note(val midi: Int, val beats: Float)

enum class Timbre { FLUTE, BELL, PAD }

data class ToneSpec(val bpm: Int, val timbre: Timbre, val melody: List<Note>)

/**
 * Tạo file WAV (mono, 16-bit) từ [ToneSpec] bằng cách cộng sóng sin.
 * Chỉ để demo có âm thanh thật mà không cần kèm file mp3; thay bằng file tải từ server khi có API.
 */
internal object ToneSynth {
    private const val SAMPLE_RATE = 22_050

    /** Giai điệu được lặp lại cho đủ [seconds] giây, 0.4 giây cuối giảm dần để không bị "cụp". */
    fun renderWav(spec: ToneSpec, seconds: Int): ByteArray {
        val total = seconds * SAMPLE_RATE
        val mix = FloatArray(total)
        val beatSamples = SAMPLE_RATE * 60f / spec.bpm
        val random = Random(7)

        var cursor = 0f
        var i = 0
        while (cursor < total) {
            val note = spec.melody[i % spec.melody.size]
            val start = cursor.toInt()
            val length = (note.beats * beatSamples).toInt()
            if (note.midi >= 0) renderNote(mix, start, length, note.midi, spec.timbre, random)
            cursor += note.beats * beatSamples
            i++
        }

        val fade = (0.4f * SAMPLE_RATE).toInt()
        for (k in 0 until fade) mix[total - 1 - k] *= k.toFloat() / fade

        return toWav(mix)
    }

    private fun renderNote(mix: FloatArray, start: Int, length: Int, midi: Int, timbre: Timbre, random: Random) {
        val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)
        // Chuông ngân thêm sau khi hết nốt; các loại khác chỉ nhả nhẹ.
        val tail = when (timbre) {
            Timbre.BELL -> (1.2f * SAMPLE_RATE).toInt()
            Timbre.FLUTE -> (0.1f * SAMPLE_RATE).toInt()
            Timbre.PAD -> (0.4f * SAMPLE_RATE).toInt()
        }
        val n = min(length + tail, mix.size - start)
        var phase = 0.0
        for (k in 0 until n) {
            val t = k.toDouble() / SAMPLE_RATE
            val sample: Double = when (timbre) {
                Timbre.FLUTE -> {
                    val env = envelope(k, length, attack = 0.04, release = 0.1)
                    val vibrato = 1.0 + 0.004 * sin(2 * PI * 5.5 * t)
                    phase += 2 * PI * freq * vibrato / SAMPLE_RATE
                    val tone = sin(phase) + 0.25 * sin(2 * phase) + 0.08 * sin(3 * phase)
                    (tone * 0.45 + (random.nextDouble() - 0.5) * 0.02) * env
                }
                Timbre.BELL -> {
                    val decay = exp(-t * 2.2)
                    val attack = min(1.0, k / (0.003 * SAMPLE_RATE))
                    val partials = sin(2 * PI * freq * t) +
                        0.5 * sin(2 * PI * freq * 2.76 * t) * exp(-t * 2.0) +
                        0.25 * sin(2 * PI * freq * 5.4 * t) * exp(-t * 4.0) +
                        0.12 * sin(2 * PI * freq * 8.93 * t) * exp(-t * 6.0)
                    partials * 0.4 * decay * attack
                }
                Timbre.PAD -> {
                    val env = envelope(k, length, attack = 0.25, release = 0.4)
                    (sin(2 * PI * freq * t) + 0.6 * sin(2 * PI * freq * 1.004 * t) +
                        0.3 * sin(2 * PI * freq * 2 * t)) * 0.28 * env
                }
            }
            mix[start + k] += sample.toFloat()
        }
    }

    /** Trapezoid: lên trong [attack] giây, giữ, rồi xuống trong [release] giây cuối nốt. */
    private fun envelope(k: Int, length: Int, attack: Double, release: Double): Double {
        val t = k.toDouble() / SAMPLE_RATE
        val end = length.toDouble() / SAMPLE_RATE
        val up = min(1.0, t / attack)
        val down = if (t > end) 0.0 else min(1.0, (end - t) / release)
        return up * down
    }

    private fun toWav(samples: FloatArray): ByteArray {
        val data = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) data.putShort((s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort())

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + data.capacity()); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1) // PCM
            putShort(1) // mono
            putInt(SAMPLE_RATE); putInt(SAMPLE_RATE * 2); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(data.capacity())
        }
        return ByteArrayOutputStream(44 + data.capacity()).apply {
            write(header.array()); write(data.array())
        }.toByteArray()
    }
}
