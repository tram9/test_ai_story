package com.example.themekit.data.ringtone

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneSynthTest {

    @Test
    fun everyCatalogTone_rendersValidNonSilentWav() {
        for (r in RingtoneCatalog.all) {
            val wav = ToneSynth.renderWav(r.tone, seconds = 2)
            val buf = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)

            assertEquals("RIFF", String(wav, 0, 4))
            assertEquals("WAVE", String(wav, 8, 4))
            // 22050 Hz * 2 s * 2 bytes + 44 byte header
            assertEquals(44 + 22_050 * 2 * 2, wav.size)
            assertEquals(wav.size - 8, buf.getInt(4))

            var peak = 0
            for (i in 44 until wav.size step 2) peak = maxOf(peak, abs(buf.getShort(i).toInt()))
            assertTrue("${r.id} is silent", peak > 1_000)
            assertTrue("${r.id} clips", peak < Short.MAX_VALUE.toInt())
        }
    }
}
