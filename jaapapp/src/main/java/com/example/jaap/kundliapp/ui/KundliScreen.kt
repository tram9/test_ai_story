package com.example.jaap.kundliapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.kundliapp.data.ApiException
import com.example.jaap.kundliapp.data.KundliData
import com.example.jaap.kundliapp.data.fetchKundli
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Kundli: nhập ngày giờ nơi sinh → lá số (biểu đồ, chi tiết, hành tinh, báo cáo). */
@Composable
fun KundliScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val birth = remember { BirthState() }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var data by remember { mutableStateOf<KundliData?>(null) }

    val current = data
    if (current != null) {
        KundliScaffold("Your Kundli", onBack = { data = null }) { KundliResult(current) }
        androidx.activity.compose.BackHandler { data = null }
        return
    }

    KundliScaffold("Kundli", onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Enter your birth details to generate your Vedic birth chart.",
                color = KundliColors.TextDim, fontSize = 14.sp
            )
            GlassCard { BirthForm(birth) }
            error?.let { ErrorNote(it) }
            GoldButton("Generate Kundli", loading = loading) {
                val (input, err) = birth.toInput(requireName = false, fallbackName = "You")
                error = err
                if (input == null) return@GoldButton
                loading = true
                scope.launch {
                    try {
                        data = fetchKundli(input)
                    } catch (e: ApiException) {
                        error = e.message
                    } catch (e: Exception) {
                        error = "Something went wrong. Please try again."
                    }
                    loading = false
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private val RESULT_TABS = listOf("Basic", "Charts", "Planets", "KP", "Dasha", "Doshas", "Ashtakvarga", "Remedies", "Reports")

@Composable
private fun KundliResult(d: KundliData) {
    var tab by remember { mutableIntStateOf(0) }
    val cache = remember { TabCache() }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SummaryCard(d)
        ScrollChips(RESULT_TABS, tab, { tab = it }, large = true)
        when (tab) {
            0 -> BasicTab(d, cache)
            1 -> ChartsTab(d, cache)
            2 -> PlanetsTab(d)
            3 -> KpTab(d, cache)
            4 -> DashaTab(d, cache)
            5 -> DoshaTab(d, cache)
            6 -> AshtakTab(d, cache)
            7 -> RemediesTab(d, cache)
            else -> ReportsTab(d, cache)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SummaryCard(d: KundliData) {
    val i = d.input
    GlassCard {
        Text(i.name, color = KundliColors.Text, fontFamily = KundliSerif, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            "${i.dateText}  ·  ${i.timeText}  ·  ${i.place}",
            color = KundliColors.TextDim, fontSize = 13.sp
        )
        HorizontalDivider(color = KundliColors.CardBorder)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Stat("Ascendant", d.details.optString("ascendant"))
            Stat("Moon sign", d.details.optString("sign"))
            Stat("Nakshatra", d.details.optString("Naksahtra"))
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.ifBlank { "—" }, color = KundliColors.Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(label, color = KundliColors.TextDim, fontSize = 12.sp)
    }
}

/* ---------- Tab: Chart ---------- */

internal class HouseCell(val sign: Int, val planets: List<String>)

internal fun JSONArray.toHouses(): List<HouseCell> = (0 until length()).mapNotNull { idx ->
    val h = optJSONObject(idx) ?: return@mapNotNull null
    val p = h.optJSONArray("planet_small")
    HouseCell(
        sign = h.optInt("sign"),
        planets = (0 until (p?.length() ?: 0)).map { p!!.optString(it).trim() }.filter { it.isNotEmpty() }
    )
}

/** Biểu đồ Bắc Ấn: 12 nhà cố định, nhà 1 ở hình thoi trên cùng, đi ngược chiều kim đồng hồ. */
@Composable
internal fun NorthIndianChart(houses: List<HouseCell>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val line = KundliColors.Gold
    val signStyle = TextStyle(color = KundliColors.GoldSoft.copy(alpha = 0.85f), fontSize = 11.sp)
    val planetStyle = TextStyle(color = KundliColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    // Tâm của 12 nhà theo toạ độ đơn vị (0..1)
    val centers = listOf(
        0.50f to 0.25f, 0.25f to 0.125f, 0.125f to 0.25f, 0.25f to 0.50f,
        0.125f to 0.75f, 0.25f to 0.875f, 0.50f to 0.75f, 0.75f to 0.875f,
        0.875f to 0.75f, 0.75f to 0.50f, 0.875f to 0.25f, 0.75f to 0.125f,
    )
    Canvas(modifier) {
        val w = size.width
        val sw = 1.5.dp.toPx()
        drawRect(Color(0x14FFFFFF), Offset.Zero, Size(w, w))
        drawRect(line, Offset.Zero, Size(w, w), style = Stroke(sw * 1.4f))
        drawLine(line, Offset(0f, 0f), Offset(w, w), sw)
        drawLine(line, Offset(w, 0f), Offset(0f, w), sw)
        val diamond = Path().apply {
            moveTo(w / 2, 0f); lineTo(w, w / 2); lineTo(w / 2, w); lineTo(0f, w / 2); close()
        }
        drawPath(diamond, line, style = Stroke(sw))

        houses.forEachIndexed { i, h ->
            val (cx, cy) = centers[i]
            val center = Offset(cx * w, cy * w)
            val sign = measurer.measure((h.sign).toString(), signStyle)
            val names = (if (i == 0) listOf("Asc") + h.planets else h.planets)
            val rows = names.chunked(2).joinToString("\n") { it.joinToString(" ") }
            val planets = if (rows.isEmpty()) null else measurer.measure(rows, planetStyle)
            val total = sign.size.height + (planets?.size?.height ?: 0)
            var y = center.y - total / 2f
            drawText(sign, topLeft = Offset(center.x - sign.size.width / 2f, y))
            y += sign.size.height
            planets?.let { drawText(it, topLeft = Offset(center.x - it.size.width / 2f, y)) }
        }
    }
}

/** Biểu đồ Nam Ấn: lưới 4x4, 12 cung cố định (Song Ngư ở ô trên-trái thứ 1), nhà Lagna đánh dấu "Asc". */
@Composable
internal fun SouthIndianChart(houses: List<HouseCell>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val line = KundliColors.Gold
    val signStyle = TextStyle(color = KundliColors.GoldSoft.copy(alpha = 0.85f), fontSize = 10.sp)
    val planetStyle = TextStyle(color = KundliColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    // (hàng, cột) của từng cung 1..12 (Aries..Pisces)
    val pos = listOf(
        0 to 1, 0 to 2, 0 to 3, 1 to 3, 2 to 3, 3 to 3,
        3 to 2, 3 to 1, 3 to 0, 2 to 0, 1 to 0, 0 to 0,
    )
    val abbr = listOf("Ar", "Ta", "Ge", "Ca", "Le", "Vi", "Li", "Sc", "Sg", "Cp", "Aq", "Pi")
    val bySign = houses.associateBy { it.sign }
    val lagnaSign = houses.firstOrNull()?.sign
    Canvas(modifier) {
        val w = size.width
        val cell = w / 4f
        val sw = 1.5.dp.toPx()
        drawRect(Color(0x14FFFFFF), Offset.Zero, Size(w, w))
        // lưới: bỏ đường giữa ở 2x2 trung tâm
        for (i in 1..3) {
            val p = cell * i
            if (i == 2) {
                drawLine(line, Offset(p, 0f), Offset(p, cell), sw); drawLine(line, Offset(p, w - cell), Offset(p, w), sw)
                drawLine(line, Offset(0f, p), Offset(cell, p), sw); drawLine(line, Offset(w - cell, p), Offset(w, p), sw)
            } else {
                drawLine(line, Offset(p, 0f), Offset(p, w), sw)
                drawLine(line, Offset(0f, p), Offset(w, p), sw)
            }
        }
        drawRect(line, Offset.Zero, Size(w, w), style = Stroke(sw * 1.4f))
        drawRect(line, Offset(cell, cell), Size(cell * 2, cell * 2), style = Stroke(sw))

        pos.forEachIndexed { idx, (r, c) ->
            val sign = idx + 1
            val x = c * cell
            val y = r * cell
            val label = measurer.measure(abbr[idx], signStyle)
            drawText(label, topLeft = Offset(x + 5.dp.toPx(), y + 3.dp.toPx()))
            val h = bySign[sign]
            val names = (if (sign == lagnaSign) listOf("Asc") else emptyList()) + (h?.planets ?: emptyList())
            if (sign == lagnaSign) {
                // gạch chéo góc trên-trái đánh dấu Lagna
                drawLine(line, Offset(x, y + 16.dp.toPx()), Offset(x + 16.dp.toPx(), y), sw)
            }
            if (names.isNotEmpty()) {
                val text = measurer.measure(names.chunked(2).joinToString("\n") { it.joinToString(" ") }, planetStyle)
                drawText(
                    text,
                    topLeft = Offset(x + (cell - text.size.width) / 2f, y + (cell - text.size.height) / 2f + 6.dp.toPx())
                )
            }
        }
    }
}

/* ---------- Tab: Details ---------- */

@Composable
internal fun DetailsTab(d: KundliData) {
    val o = d.details
    fun row(label: String, key: String) = o.optString(key).takeIf { it.isNotBlank() }?.let { label to it }
    val astro = listOfNotNull(
        row("Ascendant", "ascendant"), row("Ascendant lord", "ascendant_lord"),
        row("Moon sign", "sign"), row("Moon sign lord", "SignLord"),
        row("Nakshatra", "Naksahtra"), row("Nakshatra lord", "NaksahtraLord"),
        o.opt("Charan")?.let { "Charan (pada)" to it.toString() },
        row("Tithi", "Tithi"), row("Yog", "Yog"), row("Karan", "Karan"),
        row("Varna", "Varna"), row("Vashya", "Vashya"), row("Yoni", "Yoni"),
        row("Gan", "Gan"), row("Nadi", "Nadi"), row("Tatva", "tatva"),
        row("Paya", "paya"), row("Name alphabet", "name_alphabet"),
    )
    GlassCard {
        SectionTitle("Astro details")
        astro.forEach { (k, v) -> KeyValueRow(k, v) }
    }
    d.birth?.let { b ->
        GlassCard {
            SectionTitle("Birth details")
            KeyValueRow("Date", d.input.dateText)
            KeyValueRow("Time", d.input.timeText)
            KeyValueRow("Place", d.input.place)
            b.optString("sunrise").takeIf { it.isNotBlank() }?.let { KeyValueRow("Sunrise", clock(it)) }
            b.optString("sunset").takeIf { it.isNotBlank() }?.let { KeyValueRow("Sunset", clock(it)) }
            if (b.has("ayanamsha")) KeyValueRow("Ayanamsha", "%.4f°".format(b.optDouble("ayanamsha")))
        }
    }
}

/** API trả "5:50:2" → "05:50:02". */
private fun clock(s: String): String =
    s.split(":").mapNotNull { it.toIntOrNull() }.takeIf { it.size >= 2 }
        ?.joinToString(":") { "%02d".format(it) } ?: s

/* ---------- Tab: Planets ---------- */

@Composable
internal fun PlanetsTab(d: KundliData) {
    val arr = d.planets
    GlassCard {
        SectionTitle("Planet positions")
        if (arr == null || arr.length() == 0) {
            Text("Planet data is not available right now.", color = KundliColors.TextDim, fontSize = 14.sp)
            return@GlassCard
        }
        for (i in 0 until arr.length()) {
            val p: JSONObject = arr.optJSONObject(i) ?: continue
            PlanetRow(p)
            if (i < arr.length() - 1) HorizontalDivider(color = KundliColors.CardBorder.copy(alpha = 0.15f))
        }
    }
}

@Composable
private fun PlanetRow(p: JSONObject) {
    val retro = p.optString("isRetro") == "true"
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                p.optString("name") + if (retro) " (R)" else "",
                color = KundliColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
            )
            Text(
                "${p.optString("sign")} · ${p.optString("nakshatra")}",
                color = KundliColors.TextDim, fontSize = 12.sp
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("House ${p.optInt("house")}", color = KundliColors.Gold, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text("%.2f°".format(p.optDouble("normDegree", 0.0)), color = KundliColors.TextDim, fontSize = 12.sp)
        }
    }
}

/* ---------- Tab: Report ---------- */

@Composable
internal fun ReportTab(d: KundliData) {
    GlassCard {
        SectionTitle("Ascendant: ${d.details.optString("ascendant")}")
        Box(Modifier.fillMaxWidth()) {
            Text(
                d.ascendantReport ?: "Report is not available right now.",
                color = KundliColors.Text.copy(alpha = 0.92f), fontSize = 15.sp, lineHeight = 23.sp
            )
        }
    }
}
