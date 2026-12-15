package com.example.themekit.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetConfigTest {

    @Test
    fun `encode and decode keep clock style`() {
        val config = WidgetConfig(-1, "photo_a.png", ClockStyle.ROMAN)
        assertEquals(config, WidgetConfig.decode(config.encode()))
    }

    @Test
    fun `config saved before analog clocks stays digital`() {
        assertEquals(WidgetConfig(-1, "photo_a.png"), WidgetConfig.decode("-1|photo_a.png"))
        assertEquals(WidgetConfig(-1, null), WidgetConfig.decode("-1|"))
    }

    @Test
    fun `only type 1 is an analog clock`() {
        assertEquals(ClockStyle.TICKS, ClockStyle.of(type = 1, layout = 4))
        assertEquals(ClockStyle.DOTS, ClockStyle.of(type = 1, layout = 2))
        assertNull(ClockStyle.of(type = 3, layout = 2))
        assertNull(ClockStyle.of(type = null, layout = null))
    }

    @Test
    fun photoOnlySurvivesRoundTrip() {
        val config = WidgetConfig(-1, "photo_a.png", photoOnly = true)
        assertEquals(config, WidgetConfig.decode(config.encode()))
    }
}
