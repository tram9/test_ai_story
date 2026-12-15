package com.example.themekit.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar

class DateWidgetTest {

    @Test
    fun `december 2026 starts on tuesday when weeks start on monday`() {
        val weeks = monthWeeks(GregorianCalendar(2026, Calendar.DECEMBER, 10), Calendar.MONDAY)
        assertEquals(listOf(null, 1, 2, 3, 4, 5, 6), weeks.first())
        assertEquals(listOf(28, 29, 30, 31, null, null, null), weeks.last())
        assertEquals(5, weeks.size)
    }

    @Test
    fun `month can need six weeks`() {
        val weeks = monthWeeks(GregorianCalendar(2026, Calendar.AUGUST, 1), Calendar.MONDAY)
        assertEquals(6, weeks.size)
        assertEquals(31, weeks.last().first())
    }

    @Test
    fun `calendar and digital types get a date style`() {
        assertEquals(DateStyle.CALENDAR, DateStyle.of(type = 4, layout = 1))
        assertEquals(DateStyle.MONTH, DateStyle.of(type = 4, layout = 2))
        assertEquals(DateStyle.BIG_DAY, DateStyle.of(type = 4, layout = 3))
        assertEquals(DateStyle.SIDE, DateStyle.of(type = 3, layout = 4))
        assertEquals(DateStyle.SIDE_LOW, DateStyle.of(type = 3, layout = 1))
        assertNull(DateStyle.of(type = 1, layout = 4))
        assertNull(DateStyle.of(type = null, layout = null))
    }

    @Test
    fun `date style survives encode and decode`() {
        val config = WidgetConfig(-1, "photo_a.png", dateStyle = DateStyle.CALENDAR)
        assertEquals(config, WidgetConfig.decode(config.encode()))
    }

    @Test
    fun `server font names map to bundled fonts`() {
        assertEquals(WidgetFont.DM_SERIF, WidgetFont.of("DM serif display"))
        assertEquals(WidgetFont.CONDENSED, WidgetFont.of("bebas"))
        assertEquals(WidgetFont.DEFAULT, WidgetFont.of(""))
        assertEquals(WidgetFont.DEFAULT, WidgetFont.of(null))
    }

    @Test
    fun `font survives encode and decode and old values fall back`() {
        val config = WidgetConfig(-1, "photo_a.png", font = WidgetFont.RIGHTEOUS)
        assertEquals(config, WidgetConfig.decode(config.encode()))
        assertEquals(WidgetFont.DEFAULT, WidgetConfig.decode("-1|photo_a.png||CALENDAR")?.font)
    }

    @Test
    fun `calendar widgets open the calendar and clock widgets open the clock`() {
        assertEquals(WidgetTap.Target.CALENDAR, WidgetTap.targetOf(DateStyle.MONTH))
        assertEquals(WidgetTap.Target.CALENDAR, WidgetTap.targetOf(DateStyle.BIG_DAY))
        assertEquals(WidgetTap.Target.CLOCK, WidgetTap.targetOf(DateStyle.CENTER))
        assertEquals(WidgetTap.Target.CLOCK, WidgetTap.targetOf(null))
    }
}
