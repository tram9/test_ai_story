package com.example.themekit.widget

import java.util.Calendar
import java.util.GregorianCalendar

/** Các tuần của tháng chứa [date]; ô ngoài tháng là null. */
fun monthWeeks(date: Calendar, firstDayOfWeek: Int): List<List<Int?>> {
    val first = GregorianCalendar(date.get(Calendar.YEAR), date.get(Calendar.MONTH), 1)
    val lead = (first.get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + 7) % 7
    val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = List<Int?>(lead) { null } + (1..days).toList()
    return cells.chunked(7).map { week -> week + List<Int?>(7 - week.size) { null } }
}
