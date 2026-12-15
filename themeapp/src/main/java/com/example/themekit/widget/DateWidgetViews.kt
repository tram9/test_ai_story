package com.example.themekit.widget

import android.content.Context
import android.graphics.Paint
import android.util.TypedValue
import android.widget.RemoteViews
import com.example.themekit.R
import java.util.Calendar

/** RemoteViews cho widget có ngày tháng năm. Ảnh nền do người gọi đặt vào `widget_photo`. */
object DateWidgetViews {

    /** Cỡ chữ của widget giờ số theo cỡ widget. */
    private data class Sizes(val time: Float, val weekday: Float, val date: Float)

    private fun sizesOf(size: WidgetSize) = when (size) {
        WidgetSize.SMALL -> Sizes(time = 36f, weekday = 17f, date = 11f)
        WidgetSize.MEDIUM -> Sizes(time = 48f, weekday = 22f, date = 12f)
        WidgetSize.LARGE -> Sizes(time = 72f, weekday = 34f, date = 18f)
    }

    fun build(
        context: Context,
        style: DateStyle,
        size: WidgetSize,
        color: Int,
        font: WidgetFont = WidgetFont.DEFAULT,
        today: Calendar = Calendar.getInstance(),
    ): RemoteViews {
        val art = DateArt(context, font, color, today)
        return when (style) {
            DateStyle.CALENDAR, DateStyle.MONTH -> canvas(context).apply {
                setImageViewBitmap(R.id.widget_date_art, art.calendar(size, style == DateStyle.MONTH))
                setContentDescription(R.id.widget_date_art, art.fullDate)
            }
            DateStyle.BIG_DAY -> canvas(context).apply {
                setImageViewBitmap(R.id.widget_date_art, art.bigDay(size))
                setContentDescription(R.id.widget_date_art, art.fullDate)
            }
            else -> digital(context, style, size, color, art)
        }
    }

    private fun canvas(context: Context) = RemoteViews(context.packageName, R.layout.widget_date_canvas)

    /** Giờ phải tự chạy nên là TextClock (font hệ thống); thứ + ngày vẽ bằng font của mẫu. */
    private fun digital(
        context: Context,
        style: DateStyle,
        size: WidgetSize,
        color: Int,
        art: DateArt,
    ): RemoteViews {
        // Widget nhỏ không đủ ngang để chia cột -> luôn xếp giữa.
        val arrangement = if (size == WidgetSize.SMALL) DateStyle.CENTER else style
        val (layout, align) = when (arrangement) {
            DateStyle.SIDE -> R.layout.widget_date_side to Paint.Align.LEFT
            DateStyle.SIDE_LOW -> R.layout.widget_date_side_low to Paint.Align.LEFT
            DateStyle.RIGHT -> R.layout.widget_date_right to Paint.Align.RIGHT
            DateStyle.CORNERS -> R.layout.widget_date_corners to Paint.Align.RIGHT
            DateStyle.BOTTOM -> R.layout.widget_date_bottom to Paint.Align.RIGHT
            else -> R.layout.widget_date_center to Paint.Align.CENTER
        }
        val sizes = sizesOf(size)
        return RemoteViews(context.packageName, layout).apply {
            setTextColor(R.id.widget_time, color)
            setTextViewTextSize(R.id.widget_time, TypedValue.COMPLEX_UNIT_SP, sizes.time)
            setImageViewBitmap(R.id.widget_date_art, art.dateBlock(sizes.weekday, sizes.date, align))
            setContentDescription(R.id.widget_date_art, "${art.weekday}, ${art.fullDate}")
        }
    }
}
