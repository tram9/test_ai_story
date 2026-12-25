package com.example.jaap.kundli.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.kundli.data.prettyJson
import org.json.JSONArray
import org.json.JSONObject

/* ---------- Khối UI dùng chung ---------- */

@Composable
fun ResultCard(title: String? = null, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(16.dp))
            .background(VedicColors.CardBg).padding(16.dp)
    ) {
        if (title != null) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = VedicColors.Maroon)
            Box(Modifier.padding(top = 10.dp)) { Column { content() } }
        } else content()
    }
}

@Composable
fun FactRow(label: String, value: String) {
    if (value.isBlank() || value == "null") return
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(label, color = VedicColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.weight(0.42f))
        Text(value, color = VedicColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.58f))
    }
}

/** Biểu đồ SVG đặt trên nền trắng, tỉ lệ gần vuông. */
@Composable
fun ChartCard(svg: String) {
    if (svg.isBlank() || !svg.contains("<svg")) return
    Box(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(16.dp))
            .background(Color.White).border(1.dp, VedicColors.Divider, RoundedCornerShape(16.dp)).padding(6.dp)
    ) { SvgView(svg, Modifier.fillMaxWidth().aspectRatio(1f)) }
}

@Composable
fun RawJsonCard(body: String) {
    var open by remember { mutableStateOf(false) }
    ResultCard {
        androidx.compose.material3.TextButton(onClick = { open = !open }) {
            Text(if (open) "Thu gọn JSON gốc" else "Xem JSON gốc")
        }
        if (open) {
            Text(
                prettyJson(body), fontFamily = FontFamily.Monospace, fontSize = 11.sp,
                color = VedicColors.TextPrimary,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant).padding(8.dp)
            )
        }
    }
}

/* ---------- Bộ điều phối renderer ---------- */

@Composable
fun RenderResult(feature: VedicFeature, body: String) {
    val trimmed = body.trim()
    val obj = runCatching { if (trimmed.startsWith("{")) JSONObject(trimmed) else null }.getOrNull()
    val arr = runCatching { if (trimmed.startsWith("[")) JSONArray(trimmed) else null }.getOrNull()

    when {
        obj != null && feature.render == RenderKind.HOROSCOPE -> HoroscopeResult(obj)
        obj != null && feature.render == RenderKind.CHARTS -> ChartsResult(obj)
        obj != null && feature.render == RenderKind.PANCHANGA -> PanchangaResult(obj)
        obj != null && feature.render == RenderKind.KUNDLI_MATCH -> KundliMatchResult(obj)
        obj != null -> GenericObject(obj)
        arr != null -> GenericArray(arr)
        else -> ResultCard { Text(trimmed.ifBlank { "(trống)" }, fontSize = 14.sp) }
    }
    RawJsonCard(body)
}

/* ---------- Renderer riêng ---------- */

@Composable
private fun HoroscopeResult(o: JSONObject) {
    o.optString("NorthIndianHoroscope").takeIf { it.contains("<svg") }?.let { ChartCard(it) }
    ResultCard("Tổng quan") {
        FactRow("Cung mọc (Lagna)", o.optString("Ascendent"))
        FactRow("Chủ tinh Lagna", o.optString("AscendentLord"))
        FactRow("Cung Mặt Trăng", o.optString("ZodiacSign"))
        FactRow("Nakshatra", o.optString("Nakshatra"))
        FactRow("Nguyên tố", o.optString("Element"))
        FactRow("Tính chất", o.optString("Nature"))
        FactRow("Thứ trong tuần", o.optString("WeekDay"))
        FactRow("Số may mắn", o.optString("LuckeyNumber"))
        FactRow("Ngày may mắn", o.optString("LuckeyDays"))
        FactRow("Hướng may mắn", o.optString("LuckyDirection"))
    }
    val deg = o.optJSONObject("PlanetsAndDegree")
    val house = o.optJSONObject("PlanetAndHouse")
    val nak = o.optJSONObject("PlanetsNakshatra")
    val retro = o.optJSONObject("PlanetRetrograte")
    if (deg != null) {
        ResultCard("Vị trí hành tinh") {
            val order = listOf("Ascendant", "Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "Rahu", "Ketu")
            val keys = (order.filter { deg.has(it) } + deg.keys().asSequence().filter { it !in order }).distinct()
            TableHeader(listOf("Hành tinh", "Vị trí", "Nhà", "Nakshatra"))
            keys.forEach { k ->
                val r = retro?.optString(k).orEmpty()
                TableRow(listOf(
                    k + (if (r.isNotBlank()) r else ""),
                    deg.optString(k),
                    house?.optString(k).orEmpty(),
                    nak?.optString(k).orEmpty()
                ))
            }
        }
    }
    o.optJSONObject("Predictions")?.let { PredictionBlock("Dự đoán theo hành tinh", it) }
    o.optJSONObject("HousePredictions")?.let { PredictionBlock("Dự đoán theo nhà", it) }
}

@Composable
private fun ChartsResult(o: JSONObject) {
    val codes = o.keys().asSequence().toList()
    if (codes.isEmpty()) { GenericObject(o); return }
    var sel by remember { mutableIntStateOf(0) }
    var south by remember { mutableStateOf(false) }
    val code = codes[sel.coerceIn(0, codes.size - 1)]
    val chart = o.optJSONObject(code)

    ResultCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            codes.forEachIndexed { i, c ->
                Chip(text = c, selected = i == sel) { sel = i }
            }
        }
        if (chart != null) {
            Text(chart.optString("Name"), fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                color = VedicColors.TextPrimary, modifier = Modifier.padding(top = 10.dp))
            Text(chart.optString("Purpose"), fontSize = 13.sp, color = VedicColors.TextSecondary)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Bắc Ấn", !south) { south = false }
                Chip("Nam Ấn", south) { south = true }
            }
            val svg = if (south) chart.optString("SvgSouth") else chart.optString("Svg")
            ChartCard(svg)
            FactRow("Cung mọc", chart.optString("AscendantSign"))
        }
    }
}

@Composable
private fun PanchangaResult(o: JSONObject) {
    ResultCard("Panchanga — ${o.optString("Date")}") {
        FactRow("Thành phố", o.optString("CityName"))
        FactRow("Tithi", o.optString("Tithi"))
        FactRow("Paksha", o.optString("Paksha"))
        FactRow("Nakshatra", o.optString("Nakshatra"))
        FactRow("Yoga", o.optString("Yoga"))
        FactRow("Karana", o.optString("Karana"))
        FactRow("Vara (thứ)", o.optString("Vara"))
        FactRow("Tháng âm", o.optString("LunarMonth"))
        FactRow("Amanta", o.optString("AmantaMonth"))
        FactRow("Purnimanta", o.optString("PurnimantaMonth"))
    }
    // Bất kỳ trường chuỗi nào còn lại hiển thị nốt
    GenericObject(o, skip = setOf("Date","CityName","Tithi","Paksha","Nakshatra","Yoga","Karana","Vara","LunarMonth","AmantaMonth","PurnimantaMonth","LocalNow"))
}

@Composable
private fun KundliMatchResult(o: JSONObject) {
    val total = o.optDouble("TotalScore", -1.0)
    val max = o.optDouble("MaxScore", 36.0)
    val verdict = o.optString("OverallVerdict")
    ResultCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Guna Milan", fontSize = 14.sp, color = VedicColors.TextSecondary)
                Text(if (total >= 0) "${trimNum(total)} / ${trimNum(max)}" else "—",
                    fontSize = 26.sp, fontWeight = FontWeight.Bold, color = VedicColors.Maroon)
                if (verdict.isNotBlank()) Text(verdict, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    color = verdictColor(o.optString("OverallColor")))
            }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FlagText("Nadi", o.optBoolean("NadiDosha"))
            FlagText("Bhakoot", o.optBoolean("BhakootDosha"))
            FlagText("Gana", o.optBoolean("GanaDosha"))
        }
    }
    ResultCard("Hai lá số") {
        FactRow("Nam — cung Trăng", o.optString("BoyMoonSign") + " / " + o.optString("BoyNakshatra"))
        FactRow("Nữ — cung Trăng", o.optString("GirlMoonSign") + " / " + o.optString("GirlNakshatra"))
    }
    o.optJSONArray("Kootas")?.let { kootas ->
        ResultCard("Chi tiết 8 Koota") {
            TableHeader(listOf("Koota", "Điểm", "Đánh giá"))
            for (i in 0 until kootas.length()) {
                val k = kootas.getJSONObject(i)
                TableRow(listOf(
                    k.optString("Name"),
                    "${trimNum(k.optDouble("Score"))}/${trimNum(k.optDouble("Max"))}",
                    k.optString("Verdict")
                ))
            }
        }
    }
    o.optString("Summary").takeIf { it.isNotBlank() }?.let {
        ResultCard("Tóm tắt") { Text(it, fontSize = 14.sp, color = VedicColors.TextPrimary, lineHeight = 20.sp) }
    }
}

/* ---------- Renderer tổng quát ---------- */

@Composable
fun GenericObject(o: JSONObject, skip: Set<String> = emptySet()) {
    val keys = o.keys().asSequence().filter { it !in skip }.toList()
    val facts = mutableListOf<Pair<String, String>>()
    keys.forEach { k ->
        val v = o.opt(k)
        when (v) {
            is JSONObject -> {}
            is JSONArray -> {}
            else -> {
                val s = v?.toString().orEmpty()
                if (s.contains("<svg")) return@forEach
                if (s.isNotBlank() && s != "null") facts += k to s
            }
        }
    }
    // SVG ẩn trong trường chuỗi bất kỳ
    keys.forEach { k -> o.optString(k).takeIf { it.contains("<svg") }?.let { ChartCard(it) } }
    if (facts.isNotEmpty()) ResultCard { facts.forEach { (l, v) -> FactRow(prettyLabel(l), v) } }
    // Object và array con
    keys.forEach { k ->
        when (val v = o.opt(k)) {
            is JSONObject -> ResultCard(prettyLabel(k)) { NestedObject(v) }
            is JSONArray -> if (v.length() > 0) ResultCard(prettyLabel(k)) { GenericArrayInner(v) }
        }
    }
}

@Composable
private fun NestedObject(o: JSONObject) {
    o.keys().forEach { k ->
        when (val v = o.opt(k)) {
            is JSONObject -> { Text(prettyLabel(k), fontWeight = FontWeight.Medium, fontSize = 14.sp, color = VedicColors.TextPrimary); NestedObject(v) }
            is JSONArray -> { Text(prettyLabel(k), fontWeight = FontWeight.Medium, fontSize = 14.sp); GenericArrayInner(v) }
            else -> {
                val s = v?.toString().orEmpty()
                if (s.contains("<svg")) ChartCard(s)
                else FactRow(prettyLabel(k), s)
            }
        }
    }
}

@Composable
fun GenericArray(a: JSONArray) { ResultCard { GenericArrayInner(a) } }

@Composable
private fun GenericArrayInner(a: JSONArray) {
    for (i in 0 until a.length()) {
        when (val v = a.opt(i)) {
            is JSONObject -> { if (i > 0) androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 6.dp), color = VedicColors.Divider); NestedObject(v) }
            is JSONArray -> GenericArrayInner(v)
            else -> Text("• ${v?.toString().orEmpty()}", fontSize = 14.sp, color = VedicColors.TextPrimary, modifier = Modifier.padding(vertical = 2.dp))
        }
    }
}

@Composable
private fun PredictionBlock(title: String, o: JSONObject) {
    ResultCard(title) {
        o.keys().forEach { k ->
            val txt = o.optString(k)
            if (txt.isNotBlank()) {
                Text(prettyLabel(k), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = VedicColors.Maroon, modifier = Modifier.padding(top = 6.dp))
                Text(txt, fontSize = 13.sp, color = VedicColors.TextPrimary, lineHeight = 19.sp)
            }
        }
    }
}

/* ---------- Bảng & chip nhỏ ---------- */

@Composable
private fun TableHeader(cols: List<String>) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        cols.forEach { Text(it, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = VedicColors.TextSecondary, modifier = Modifier.weight(1f)) }
    }
}

@Composable
private fun TableRow(cols: List<String>) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        cols.forEach { Text(it, fontSize = 13.sp, color = VedicColors.TextPrimary, modifier = Modifier.weight(1f)) }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) VedicColors.Maroon else VedicColors.IconBg)
            .clickableNoRipple(onClick).padding(horizontal = 14.dp, vertical = 6.dp)
    ) { Text(text, color = if (selected) Color.White else VedicColors.Maroon, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun FlagText(label: String, present: Boolean) {
    Text(
        "$label: ${if (present) "có dosha" else "ổn"}",
        fontSize = 13.sp,
        color = if (present) VedicColors.Alert else VedicColors.Good,
        fontWeight = FontWeight.Medium
    )
}

private fun verdictColor(c: String): Color = when (c.lowercase()) {
    "good", "excellent" -> VedicColors.Good
    "alert", "poor" -> VedicColors.Alert
    else -> VedicColors.Mixed
}

private fun trimNum(d: Double): String = if (d == d.toLong().toDouble()) d.toLong().toString() else d.toString()

private fun prettyLabel(k: String): String =
    k.replace(Regex("([a-z])([A-Z])"), "$1 $2").replace("_", " ").replaceFirstChar { it.uppercase() }

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
}
