package com.example.jaap.data.ringtone

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneSynthTest {

    private val melody = listOf(Note(72, 1f), Note(-1, 0.5f), Note(76, 1f), Note(79, 2f))

    @Test
    fun everyTimbre_rendersValidNonSilentWav() {
        for (timbre in Timbre.entries) {
            val wav = ToneSynth.renderWav(ToneSpec(bpm = 90, timbre = timbre, melody = melody), seconds = 2)
            val buf = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)

            assertEquals("RIFF", String(wav, 0, 4))
            assertEquals("WAVE", String(wav, 8, 4))
            // 22050 Hz * 2 s * 2 bytes + 44 byte header
            assertEquals(44 + 22_050 * 2 * 2, wav.size)
            assertEquals(wav.size - 8, buf.getInt(4))

            var peak = 0
            for (i in 44 until wav.size step 2) peak = maxOf(peak, abs(buf.getShort(i).toInt()))
            assertTrue("$timbre is silent", peak > 1_000)
            assertTrue("$timbre clips", peak < Short.MAX_VALUE.toInt())
        }
    }
}
