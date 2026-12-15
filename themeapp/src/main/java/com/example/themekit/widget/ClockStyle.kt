package com.example.themekit.widget

import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import com.example.themekit.R

/** Kiểu mặt đồng hồ kim. Mẫu không có kiểu (null) thì widget hiện giờ số. */
enum class ClockStyle(@LayoutRes val face: Int, @DrawableRes val dial: Int) {
    ROMAN(R.layout.widget_clock_face_roman, R.drawable.clock_dial_roman),
    DOTS(R.layout.widget_clock_face_dots, R.drawable.clock_dial_dots),
    TICKS(R.layout.widget_clock_face_ticks, R.drawable.clock_dial_ticks),
    MINIMAL(R.layout.widget_clock_face_minimal, R.drawable.clock_dial_minimal);

    companion object {
        private const val TYPE_ANALOG_CLOCK = 1

        /** Map `type` + `widgetLayout` của server. Số layout chưa vẽ riêng dùng mặt vạch. */
        fun of(type: Int?, layout: Int?): ClockStyle? {
            if (type != TYPE_ANALOG_CLOCK) return null
            return when (layout) {
                1 -> ROMAN
                2 -> DOTS
                6 -> MINIMAL
                else -> TICKS
            }
        }
    }
}
