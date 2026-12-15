package com.example.themekit.widget

/** Cách bày giờ / lịch có ngày tháng năm. Mẫu không có kiểu (null) dùng bố cục theo cỡ widget. */
enum class DateStyle {
    /** Thứ + ngày trên lưới tháng. */
    CALENDAR,
    /** Tên tháng trên lưới tháng. */
    MONTH,
    BIG_DAY, SIDE, SIDE_LOW, CENTER, RIGHT, CORNERS, BOTTOM;

    companion object {
        private const val TYPE_DIGITAL_CLOCK = 3
        private const val TYPE_CALENDAR = 4

        /** Map `type` + `widgetLayout` của server. */
        fun of(type: Int?, layout: Int?): DateStyle? = when (type) {
            TYPE_CALENDAR -> when (layout) {
                2 -> MONTH
                3 -> BIG_DAY
                else -> CALENDAR
            }
            TYPE_DIGITAL_CLOCK -> when (layout) {
                1 -> SIDE_LOW
                4 -> SIDE
                3 -> RIGHT
                5 -> CORNERS
                6 -> BOTTOM
                else -> CENTER
            }
            else -> null
        }
    }
}
