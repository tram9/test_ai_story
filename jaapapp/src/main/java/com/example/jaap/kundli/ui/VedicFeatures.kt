package com.example.jaap.kundli.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

/** Dạng input mà một tính năng cần. */
enum class InputKind {
    PERSON,          // body = person thẳng
    CITY,            // panchanga
    BOY_GIRL,        // kundli-match, daily-love
    PERSON_MUHURAT,  // person + LatCurrent/LngCurrent
    PERSON_DAYS,     // how-is-my-day, query days
    PERSON_YEAR_MONTH, // forecast/monthly
    PERSON_YEAR,     // forecast/yearly
    PERSON_WRAP,     // karaka: {Person}
    PERSON_ASK       // ask: {Person, Question}
}

/** Cách render kết quả. */
enum class RenderKind { HOROSCOPE, CHARTS, PANCHANGA, KUNDLI_MATCH, GENERIC }

data class VedicFeature(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val path: String,
    val input: InputKind,
    val render: RenderKind = RenderKind.GENERIC,
    val todayEndpoint: Boolean = true
)

data class VedicSection(val title: String, val features: List<VedicFeature>)

private const val A = "/api/v1/astro/"

val VEDIC_SECTIONS: List<VedicSection> = listOf(
    VedicSection(
        "HÔM NAY",
        listOf(
            VedicFeature("panchanga", "Panchanga", "Lịch Vệ Đà hằng ngày", Icons.Filled.CalendarMonth, A + "panchanga", InputKind.CITY, RenderKind.PANCHANGA),
            VedicFeature("how-is-my-day", "Hôm nay thế nào", "Điểm ngày theo transit", Icons.Filled.WbSunny, A + "how-is-my-day", InputKind.PERSON_DAYS),
            VedicFeature("muhurat", "Giờ hoàng đạo", "Choghadiya trong ngày", Icons.Filled.Schedule, A + "muhurat", InputKind.PERSON_MUHURAT),
            VedicFeature("daily-love", "Tình yêu hôm nay", "Tử vi cho hai người", Icons.Filled.Favorite, A + "daily-love", InputKind.BOY_GIRL)
        )
    ),
    VedicSection(
        "LÁ SỐ & KUNDLI",
        listOf(
            VedicFeature("horoscope", "Lá số tổng quan", "Birth chart đầy đủ", Icons.Filled.AutoAwesome, A + "horoscope", InputKind.PERSON, RenderKind.HOROSCOPE),
            VedicFeature("charts", "Biểu đồ lá số", "D1, D9, Moon chart", Icons.Filled.GridView, A + "charts", InputKind.PERSON, RenderKind.CHARTS),
            VedicFeature("divisional-charts", "Phân chart (Varga)", "D1 – D60", Icons.Filled.Dashboard, A + "divisional-charts", InputKind.PERSON),
            VedicFeature("kundli-match", "So đôi Kundli", "Guna Milan 36 điểm", Icons.Filled.Diversity3, A + "kundli-match", InputKind.BOY_GIRL, RenderKind.KUNDLI_MATCH),
            VedicFeature("shadbala", "Shadbala", "Sáu lực của hành tinh", Icons.Filled.BarChart, A + "shadbala", InputKind.PERSON),
            VedicFeature("ashtakavarga", "Ashtakavarga", "Bảng điểm sức mạnh", Icons.Filled.Dashboard, A + "ashtakavarga", InputKind.PERSON),
            VedicFeature("dasha", "Dasha", "Chu kỳ Vimshottari", Icons.Filled.Timeline, A + "dasha", InputKind.PERSON),
            VedicFeature("all-yogas", "Các Yoga", "Yoga cát và hung", Icons.Filled.AutoAwesome, A + "all-yogas", InputKind.PERSON),
            VedicFeature("sade-sati", "Sade Sati", "Chu kỳ Sao Thổ", Icons.Filled.Shield, A + "sade-sati", InputKind.PERSON),
            VedicFeature("career", "Sự nghiệp", "Phân tích nhà 10", Icons.Filled.Work, A + "career", InputKind.PERSON),
            VedicFeature("marriage", "Hôn nhân", "Phân tích nhà 7", Icons.Filled.Favorite, A + "marriage", InputKind.PERSON),
            VedicFeature("lucky-elements", "Yếu tố may mắn", "Số, màu, hướng", Icons.Filled.Lightbulb, A + "lucky-elements", InputKind.PERSON),
            VedicFeature("karaka", "Karaka", "Chỉ định hành tinh", Icons.Filled.Person, A + "karaka", InputKind.PERSON_WRAP),
            VedicFeature("forecast-yearly", "Dự báo năm", "Theo transit cả năm", Icons.Filled.TrendingUp, A + "forecast/yearly", InputKind.PERSON_YEAR),
            VedicFeature("forecast-monthly", "Dự báo tháng", "Theo transit trong tháng", Icons.Filled.CalendarMonth, A + "forecast/monthly", InputKind.PERSON_YEAR_MONTH),
            VedicFeature("other-lagnas", "Các Lagna khác", "Bhava & nakshatra", Icons.Filled.WbTwilight, A + "other-lagnas", InputKind.PERSON),
            VedicFeature("ask", "Hỏi chiêm tinh", "Trả lời bằng AI", Icons.Filled.Chat, A + "ask", InputKind.PERSON_ASK)
        )
    )
)

fun findFeature(id: String): VedicFeature? =
    VEDIC_SECTIONS.flatMap { it.features }.firstOrNull { it.id == id }
