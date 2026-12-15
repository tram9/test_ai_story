package com.example.themekit.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.text.TextPaint
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Vẽ chữ ngày tháng thành ảnh trong suốt, vì launcher không nạp được font riêng của app.
 * Đơn vị khi vẽ là dp; ảnh phải vẽ lại khi sang ngày.
 */
internal class DateArt(
    context: Context,
    font: WidgetFont,
    private val color: Int,
    private val today: Calendar,
) {
    private val metrics = context.resources.displayMetrics
    private val face = font.typeface(context)
    private val locale = Locale.getDefault()

    val weekday: String = format("EEEE")
    val fullDate: String = format(DateFormat.getBestDateTimePattern(locale, "dMMMMyyyy"))
    val month: String = format(DateFormat.getBestDateTimePattern(locale, "MMMMyyyy"))

    private fun format(pattern: String): String = SimpleDateFormat(pattern, locale)
        .apply { timeZone = today.timeZone }
        .format(today.time)

    private fun paint(size: Float, align: Paint.Align) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = face
        textSize = size
        textAlign = align
        color = this@DateArt.color
    }

    /** Vẽ một dòng có mép trên tại [top] (thu nhỏ nếu rộng quá [maxWidth]); trả về mép dưới. */
    private fun Canvas.line(text: String, x: Float, top: Float, paint: TextPaint, maxWidth: Float): Float {
        val width = paint.measureText(text)
        if (width > maxWidth) paint.textSize *= maxWidth / width
        val baseline = top - paint.fontMetrics.ascent
        drawText(text, x, baseline, paint)
        return baseline + paint.fontMetrics.descent
    }

    private fun bitmap(width: Float, height: Float, scale: Float, draw: Canvas.() -> Unit): Bitmap {
        val bitmap = Bitmap.createBitmap(
            (width * scale).toInt().coerceAtLeast(1),
            (height * scale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        Canvas(bitmap).apply { scale(scale, scale) }.draw()
        return bitmap
    }

    /** Thứ + ngày tháng năm cho widget giờ số; ảnh vừa khít chữ. */
    fun dateBlock(weekdaySize: Float, dateSize: Float, align: Paint.Align): Bitmap {
        val top = paint(weekdaySize, align)
        val bottom = paint(dateSize, align)
        val width = maxOf(top.measureText(weekday), bottom.measureText(fullDate)) + 4f
        val height = top.fontMetrics.run { descent - ascent } + bottom.fontMetrics.run { descent - ascent }
        val x = when (align) {
            Paint.Align.LEFT -> 2f
            Paint.Align.CENTER -> width / 2
            Paint.Align.RIGHT -> width - 2f
        }
        // Đúng mật độ màn hình để ImageView wrap_content hiện đúng cỡ.
        return bitmap(width, height, metrics.density) {
            val next = line(weekday, x, 0f, top, width)
            line(fullDate, x, next, bottom, width)
        }.also { it.density = metrics.densityDpi }
    }

    /** Lưới tháng; [onlyMonth] = tiêu đề là tên tháng, ngược lại là thứ + ngày. */
    fun calendar(size: WidgetSize, onlyMonth: Boolean): Bitmap {
        val spec = when (size) {
            WidgetSize.SMALL -> CalendarSpec(160f, 170f, 10f, 140f, 17f, 11f, 10f)
            WidgetSize.MEDIUM -> CalendarSpec(320f, 170f, 60f, 200f, 22f, 12f, 11f)
            WidgetSize.LARGE -> CalendarSpec(320f, 340f, 16f, 288f, 34f, 18f, 17f)
        }
        val cellWidth = spec.columnWidth / 7
        return bitmap(spec.width, spec.height, scale()) {
            val gridTop = if (onlyMonth) {
                val title = paint(spec.weekday * 0.8f, Paint.Align.CENTER)
                line(month, spec.width / 2, 6f, title, spec.columnWidth)
            } else {
                val x = spec.columnLeft + cellWidth * 0.2f
                val next = line(weekday, x, 4f, paint(spec.weekday, Paint.Align.LEFT), spec.columnWidth)
                line(fullDate, x, next, paint(spec.date, Paint.Align.LEFT), spec.columnWidth)
            } + 4f

            val weeks = monthWeeks(today, today.firstDayOfWeek)
            val rowHeight = (spec.height - gridTop - 4f) / weeks.size
            val number = paint(spec.cell, Paint.Align.CENTER)
            val circle = paint(spec.cell, Paint.Align.CENTER).apply { alpha = TODAY_ALPHA }
            val todayNumber = today.get(Calendar.DAY_OF_MONTH)
            weeks.forEachIndexed { row, week ->
                val centerY = gridTop + rowHeight * (row + 0.5f)
                week.forEachIndexed { column, day ->
                    if (day == null) return@forEachIndexed
                    val centerX = spec.columnLeft + cellWidth * (column + 0.5f)
                    if (day == todayNumber) {
                        drawCircle(centerX, centerY, minOf(cellWidth, rowHeight) / 2, circle)
                    }
                    drawText(day.toString(), centerX, centerY - (number.ascent() + number.descent()) / 2, number)
                }
            }
        }
    }

    /** Số ngày thật lớn, dưới là thứ và tháng năm; dồn bên phải. */
    fun bigDay(size: WidgetSize): Bitmap {
        val (width, height, daySize, weekdaySize, monthSize) = when (size) {
            WidgetSize.SMALL -> BigDaySpec(160f, 170f, 68f, 22f, 12f)
            WidgetSize.MEDIUM -> BigDaySpec(320f, 170f, 76f, 28f, 14f)
            WidgetSize.LARGE -> BigDaySpec(320f, 340f, 150f, 52f, 24f)
        }
        val paints = listOf(daySize, weekdaySize, monthSize).map { paint(it, Paint.Align.RIGHT) }
        val texts = listOf(today.get(Calendar.DAY_OF_MONTH).toString(), weekday, month)
        val total = paints.sumOf { it.fontMetrics.run { descent - ascent }.toDouble() }.toFloat()
        return bitmap(width, height, scale()) {
            var top = (height - total) / 2
            texts.zip(paints).forEach { (text, paint) -> top = line(text, width - 14f, top, paint, width - 28f) }
        }
    }

    /** Giới hạn 2x để ảnh chữ + ảnh nền không vượt hạn mức bộ nhớ của RemoteViews. */
    private fun scale(): Float = metrics.density.coerceAtMost(2f)

    private data class CalendarSpec(
        val width: Float, val height: Float,
        val columnLeft: Float, val columnWidth: Float,
        val weekday: Float, val date: Float, val cell: Float,
    )

    private data class BigDaySpec(
        val width: Float, val height: Float,
        val day: Float, val weekday: Float, val month: Float,
    )

    private companion object {
        const val TODAY_ALPHA = 110
    }
}
