package com.example.jaap.kundliapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.kundliapp.data.ApiException
import com.example.jaap.kundliapp.data.KundliData
import com.example.jaap.kundliapp.data.fetchJson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject

/* ---------- Tải theo tab + cache ---------- */

/** Cache kết quả theo khoá, để chuyển qua lại giữa các tab không phải gọi lại API. */
class TabCache { val map = HashMap<String, Any>() }

/** Gọi [load] khi mở tab; hiện vòng quay lúc tải, và nút thử lại khi lỗi. */
@Composable
fun <T : Any> Remote(cache: TabCache, key: String, load: suspend () -> T, content: @Composable (T) -> Unit) {
    var attempt by remember(key) { mutableIntStateOf(0) }
    var state by remember(key, attempt) { mutableStateOf<Any?>(cache.map[key]) }
    LaunchedEffect(key, attempt) {
        if (state == null) {
            state = try {
                load().also { cache.map[key] = it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                e
            } catch (e: Exception) {
                ApiException("Something went wrong. Please try again.")
            }
        }
    }
    when (val s = state) {
        null -> Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = KundliColors.Gold, strokeWidth = 3.dp)
        }
        is Throwable -> GlassCard {
            ErrorNote(s.message ?: "Could not load this section.")
            Text(
                "Tap to retry", color = KundliColors.Gold, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { attempt++ }.padding(vertical = 4.dp)
            )
        }
        else -> {
            @Suppress("UNCHECKED_CAST")
            content(s as T)
        }
    }
}

/** Dãy lựa chọn cuộn ngang (tab chính [large] hoặc chip phụ). */
@Composable
fun ScrollChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit, large: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .clip(RoundedCornerShape(if (large) 16.dp else 12.dp))
                    .background(if (on) KundliColors.ButtonBrush else SolidColor(KundliColors.Card))
                    .border(
                        BorderStroke(1.dp, if (on) Color.Transparent else KundliColors.CardBorder),
                        RoundedCornerShape(if (large) 16.dp else 12.dp)
                    )
                    .clickable { onSelect(i) }
                    .padding(horizontal = if (large) 18.dp else 14.dp, vertical = if (large) 11.dp else 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label, maxLines = 1, fontSize = if (large) 14.sp else 13.sp,
                    color = if (on) Color.White else KundliColors.TextDim,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

/* ---------- Tiện ích hiển thị ---------- */

private fun JSONObject.s(key: String): String = optString(key).trim().takeIf { it != "null" }.orEmpty()
private fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }
private fun JSONArray.strings(): List<String> = (0 until length()).map { optString(it).trim() }.filter { it.isNotEmpty() }
private fun cap(s: String) = s.replace('_', ' ').replaceFirstChar { it.uppercase() }
private fun dateOnly(s: String) = s.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
private fun truthy(v: String) = v.equals("true", true) || v.equals("yes", true)

@Composable
private fun Body(text: String) {
    Text(text, color = KundliColors.Text.copy(alpha = 0.92f), fontSize = 14.sp, lineHeight = 21.sp)
}

@Composable
private fun Divider() = HorizontalDivider(color = KundliColors.CardBorder.copy(alpha = 0.15f))

@Composable
private fun StatusChip(text: String, color: Color) {
    Text(
        text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.15f))
            .border(BorderStroke(1.dp, color.copy(alpha = 0.6f)), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

/** Một dòng "tên — khoảng thời gian", [current] sẽ được tô vàng. */
@Composable
private fun PeriodRow(label: String?, name: String, start: String, end: String, current: Boolean = false) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (current) KundliColors.Orange.copy(alpha = 0.16f) else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            if (label != null) Text(label, color = KundliColors.TextDim, fontSize = 11.sp)
            Text(
                name, color = if (current) KundliColors.Gold else KundliColors.Text,
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold
            )
        }
        Text("${dateOnly(start)}  →  ${dateOnly(end)}", color = KundliColors.TextDim, fontSize = 13.sp)
    }
}

/* ---------- Tab: Basic ---------- */

@Composable
fun BasicTab(d: KundliData, cache: TabCache) {
    DetailsTab(d)
    Remote(cache, "panchang", { fetchJson("basic_panchang", d.input) as JSONObject }) { p ->
        GlassCard {
            SectionTitle("Panchang on birth day")
            listOf("day" to "Weekday", "tithi" to "Tithi", "nakshatra" to "Nakshatra", "yog" to "Yog", "karan" to "Karan",
                "sunrise" to "Sunrise", "sunset" to "Sunset").forEach { (k, label) ->
                p.s(k).takeIf { it.isNotEmpty() }?.let { KeyValueRow(label, it) }
            }
        }
    }
}

/* ---------- Tab: Charts ---------- */

private val CHARTS = listOf(
    "Lagna" to "D1", "Moon" to "MOON", "Chalit" to "chalit", "Sun" to "SUN",
    "Navamsa D9" to "D9", "Hora D2" to "D2", "Drekkana D3" to "D3", "Chaturthamsha D4" to "D4",
    "Saptamsha D7" to "D7", "Dashamsha D10" to "D10", "Dwadashamsha D12" to "D12",
    "Shodashamsha D16" to "D16", "Vimshamsha D20" to "D20", "Chaturvimshamsha D24" to "D24",
    "Saptavimshamsha D27" to "D27", "Trimshamsha D30" to "D30", "Khavedamsha D40" to "D40",
    "Akshavedamsha D45" to "D45", "Shashtiamsha D60" to "D60",
)

@Composable
fun ChartsTab(d: KundliData, cache: TabCache) {
    var sel by remember { mutableIntStateOf(0) }
    var south by remember { mutableStateOf(false) }
    d.chart?.let { cache.map.putIfAbsent("chart:D1", it) }
    ScrollChips(CHARTS.map { it.first }, sel, { sel = it })
    PillTabs(listOf("North Indian", "South Indian"), if (south) 1 else 0, { south = it == 1 })
    val (title, id) = CHARTS[sel]
    Remote(cache, "chart:$id", { fetchJson("horo_chart/$id", d.input) as JSONArray }) { arr ->
        val houses = arr.toHouses()
        GlassCard {
            SectionTitle("$title chart")
            if (houses.size == 12) {
                if (south) SouthIndianChart(houses, Modifier.fillMaxWidth().aspectRatio(1f))
                else NorthIndianChart(houses, Modifier.fillMaxWidth().aspectRatio(1f))
                Text(
                    if (south) "South Indian style. Signs are fixed (Pisces top-left, clockwise); the marked cell with Asc is the Ascendant."
                    else "North Indian style. Numbers are zodiac signs (1 = Aries … 12 = Pisces); the top diamond is house 1.",
                    color = KundliColors.TextDim, fontSize = 12.sp
                )
            } else Text("This chart is not available.", color = KundliColors.TextDim, fontSize = 14.sp)
        }
    }
}

/* ---------- Tab: KP ---------- */

@Composable
fun KpTab(d: KundliData, cache: TabCache) {
    var sel by remember { mutableIntStateOf(0) }
    ScrollChips(listOf("Planets", "Cusps", "Significators"), sel, { sel = it })
    when (sel) {
        0 -> Remote(cache, "kp:planets", { fetchJson("kp_planets", d.input) as JSONArray }) { arr ->
            GlassCard {
                SectionTitle("KP planets")
                arr.objects().forEachIndexed { i, p ->
                    if (i > 0) Divider()
                    KpRow(
                        p.s("planet_name") + if (truthy(p.s("is_retro"))) " (R)" else "",
                        "${p.s("sign")} · House ${p.s("house")}",
                        "Star ${p.s("nakshatra")} (${p.s("nakshatra_lord")})",
                        "Sub ${p.s("sub_lord")}"
                    )
                }
            }
        }
        1 -> Remote(cache, "kp:cusps", { fetchJson("kp_house_cusps", d.input) as JSONArray }) { arr ->
            GlassCard {
                SectionTitle("House cusps")
                arr.objects().forEachIndexed { i, c ->
                    if (i > 0) Divider()
                    KpRow(
                        "House ${c.s("house_id")}",
                        "${c.s("sign")} · ${c.s("formatted_degree")}",
                        "Star ${c.s("nakshatra_lord")} · Sub ${c.s("sub_lord")}",
                        "Sub-sub ${c.s("sub_sub_lord")}"
                    )
                }
            }
        }
        else -> Remote(cache, "kp:sig", {
            coroutineScope {
                val h = async { fetchJson("kp_house_significator", d.input) as JSONArray }
                val p = async { fetchJson("kp_planet_significator", d.input) as JSONArray }
                h.await() to p.await()
            }
        }) { (h, p) ->
            GlassCard {
                SectionTitle("House significators")
                h.objects().forEach { o ->
                    KeyValueRow("House ${o.s("house_id")}", o.optJSONArray("significators")?.strings()?.joinToString(", ").orEmpty())
                }
            }
            GlassCard {
                SectionTitle("Planet significators (houses)")
                p.objects().forEach { o ->
                    val hs = o.optJSONArray("significators")
                    KeyValueRow(o.s("planet_name"), (0 until (hs?.length() ?: 0)).joinToString(", ") { hs!!.optString(it) })
                }
            }
        }
    }
}

@Composable
private fun KpRow(title: String, a: String, b: String, c: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = KundliColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(a, color = KundliColors.TextDim, fontSize = 12.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(b, color = KundliColors.Gold, fontSize = 13.sp)
            Text(c, color = KundliColors.TextDim, fontSize = 12.sp)
        }
    }
}

/* ---------- Tab: Dasha ---------- */

@Composable
fun DashaTab(d: KundliData, cache: TabCache) {
    var sel by remember { mutableIntStateOf(0) }
    ScrollChips(listOf("Vimshottari", "Yogini", "Char"), sel, { sel = it })
    when (sel) {
        0 -> Remote(cache, "dasha:v", {
            coroutineScope {
                val cur = async { fetchJson("current_vdasha", d.input) as JSONObject }
                val all = async { fetchJson("major_vdasha", d.input) as JSONArray }
                cur.await() to all.await()
            }
        }) { (cur, all) ->
            GlassCard {
                SectionTitle("Running now")
                listOf("major" to "Mahadasha", "minor" to "Antardasha", "sub_minor" to "Pratyantardasha", "sub_sub_minor" to "Sookshma")
                    .forEach { (k, label) ->
                        cur.optJSONObject(k)?.let { PeriodRow(label, it.s("planet"), it.s("start"), it.s("end")) }
                    }
            }
            val curStart = cur.optJSONObject("major")?.s("start").orEmpty()
            GlassCard {
                SectionTitle("Mahadasha timeline")
                all.objects().forEach { PeriodRow(null, it.s("planet"), it.s("start"), it.s("end"), it.s("start") == curStart) }
            }
        }
        1 -> Remote(cache, "dasha:y", {
            coroutineScope {
                val cur = async { fetchJson("current_yogini_dasha", d.input) as JSONObject }
                val all = async { fetchJson("major_yogini_dasha", d.input) as JSONArray }
                cur.await() to all.await()
            }
        }) { (cur, all) ->
            GlassCard {
                SectionTitle("Running now")
                listOf("major_dasha" to "Major", "sub_dasha" to "Sub", "sub_sub_dasha" to "Sub-sub").forEach { (k, label) ->
                    cur.optJSONObject(k)?.let { PeriodRow(label, it.s("dasha_name"), it.s("start_date"), it.s("end_date")) }
                }
            }
            val curStart = cur.optJSONObject("major_dasha")?.s("start_date").orEmpty()
            GlassCard {
                SectionTitle("Yogini timeline")
                all.objects().forEach { PeriodRow(null, it.s("dasha_name"), it.s("start_date"), it.s("end_date"), it.s("start_date") == curStart) }
            }
        }
        else -> Remote(cache, "dasha:c", {
            coroutineScope {
                val cur = async { fetchJson("current_chardasha", d.input) as JSONObject }
                val all = async { fetchJson("major_chardasha", d.input) as JSONArray }
                cur.await() to all.await()
            }
        }) { (cur, all) ->
            GlassCard {
                SectionTitle("Running now")
                listOf("major_dasha" to "Major", "sub_dasha" to "Sub", "sub_sub_dasha" to "Sub-sub").forEach { (k, label) ->
                    cur.optJSONObject(k)?.let { PeriodRow(label, it.s("sign_name"), it.s("start_date"), it.s("end_date")) }
                }
            }
            val curStart = cur.optJSONObject("major_dasha")?.s("start_date").orEmpty()
            GlassCard {
                SectionTitle("Char dasha timeline")
                all.objects().forEach { PeriodRow(null, it.s("sign_name"), it.s("start_date"), it.s("end_date"), it.s("start_date") == curStart) }
            }
        }
    }
}

/* ---------- Tab: Doshas ---------- */

private class DoshaBundle(val manglik: JSONObject?, val kalsarpa: JSONObject?, val sade: JSONObject?, val pitra: JSONObject?)

@Composable
fun DoshaTab(d: KundliData, cache: TabCache) {
    Remote(cache, "dosha", {
        coroutineScope {
            suspend fun get(ep: String) = runCatching { fetchJson(ep, d.input) as JSONObject }.getOrNull()
            val m = async { get("manglik") }
            val k = async { get("kalsarpa_details") }
            val s = async { get("sadhesati_current_status") }
            val p = async { get("pitra_dosha_report") }
            DoshaBundle(m.await(), k.await(), s.await(), p.await())
        }
    }) { b ->
        b.manglik?.let { m ->
            val status = m.s("manglik_status")
            val present = truthy(m.s("is_present"))
            val pct = m.s("percentage_manglik_present").toDoubleOrNull() ?: 0.0
            val (chip, chipColor) = when {
                present -> "Present" to KundliColors.Bad
                pct > 0 -> "Low effect" to KundliColors.Warn
                else -> "Not present" to KundliColors.Good
            }
            DoshaCard("Manglik Dosha", chip, chipColor) {
                if (status.isNotEmpty()) KeyValueRow("Strength", cap(status.lowercase()))
                m.s("percentage_manglik_present").takeIf { it.isNotEmpty() }?.let { KeyValueRow("Manglik level", "$it%") }
                m.s("percentage_manglik_after_cancellation").takeIf { it.isNotEmpty() }?.let { KeyValueRow("After cancellation", "$it%") }
                m.s("manglik_report").takeIf { it.isNotEmpty() }?.let { Body(it) }
                m.optJSONArray("manglik_cancel_rule")?.strings()?.forEach { Body("• $it") }
            }
        }
        b.kalsarpa?.let { k ->
            val present = truthy(k.s("present"))
            DoshaCard("Kaal Sarp Dosha", if (present) "Present" else "Not present", if (present) KundliColors.Bad else KundliColors.Good) {
                k.s("one_line").takeIf { it.isNotEmpty() }?.let { Body(it) }
            }
        }
        b.sade?.let { s ->
            val present = truthy(s.s("sadhesati_status"))
            DoshaCard("Sade Sati", if (present) "Running" else "Not running", if (present) KundliColors.Warn else KundliColors.Good) {
                KeyValueRow("Moon sign", s.s("moon_sign"))
                KeyValueRow("Saturn now in", s.s("saturn_sign"))
                s.s("is_undergoing_sadhesati").takeIf { it.isNotEmpty() }?.let { Body(it) }
            }
        }
        b.pitra?.let { p ->
            val present = truthy(p.s("is_pitri_dosha_present"))
            DoshaCard("Pitra Dosha", if (present) "Present" else "Not present", if (present) KundliColors.Bad else KundliColors.Good) {
                p.optJSONArray("rules_matched")?.strings()?.forEach { Body("• $it") }
                p.s("conclusion").takeIf { it.isNotEmpty() }?.let { Body(it) }
                if (present) {
                    p.s("effects").takeIf { it.isNotEmpty() && it != "None" }?.let { KeyValueRow("Effects", it) }
                    p.s("remedies").takeIf { it.isNotEmpty() && it != "None" }?.let { KeyValueRow("Remedies", it) }
                }
            }
        }
        if (b.manglik == null && b.kalsarpa == null && b.sade == null && b.pitra == null) {
            GlassCard { ErrorNote("Dosha data is not available right now.") }
        }
    }
}

@Composable
private fun DoshaCard(title: String, status: String, color: Color, content: @Composable () -> Unit) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SectionTitle(title) }
            StatusChip(status, color)
        }
        content()
    }
}

/* ---------- Tab: Ashtakvarga ---------- */

private val ASHTAK_PLANETS = listOf("Sarvashtak", "Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn")
private val ABBR = mapOf(
    "sun" to "Su", "moon" to "Mo", "mars" to "Ma", "mercury" to "Me", "jupiter" to "Ju",
    "venus" to "Ve", "saturn" to "Sa", "ascendant" to "As", "total" to "Tot"
)

@Composable
fun AshtakTab(d: KundliData, cache: TabCache) {
    var sel by remember { mutableIntStateOf(0) }
    ScrollChips(ASHTAK_PLANETS, sel, { sel = it })
    val name = ASHTAK_PLANETS[sel]
    val endpoint = if (sel == 0) "sarvashtak" else "planet_ashtak/$name"
    Remote(cache, "ashtak:$name", { fetchJson(endpoint, d.input) as JSONObject }) { o ->
        val points = o.optJSONObject("ashtak_points")
        GlassCard {
            SectionTitle(if (sel == 0) "Sarvashtakvarga" else "$name Bhinnashtakvarga")
            if (points == null) {
                Body("No data.")
            } else {
                val signs = points.keys().asSequence().toList()
                val cols = signs.firstOrNull()?.let { points.optJSONObject(it)?.keys()?.asSequence()?.toList() }.orEmpty()
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text("Sign", Modifier.weight(2.5f), color = KundliColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    cols.forEach {
                        Text(
                            ABBR[it] ?: cap(it).take(3), Modifier.weight(1f), color = KundliColors.TextDim, fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
                Divider()
                signs.forEach { sign ->
                    val row = points.optJSONObject(sign) ?: return@forEach
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(cap(sign), Modifier.weight(2.5f), color = KundliColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        cols.forEach { c ->
                            val total = c == "total"
                            Text(
                                row.optString(c), Modifier.weight(1f),
                                color = if (total) KundliColors.Gold else KundliColors.Text.copy(alpha = 0.85f),
                                fontSize = 13.sp, fontWeight = if (total) FontWeight.Bold else FontWeight.Normal,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ---------- Tab: Remedies ---------- */

private val GEM_TITLES = listOf("LIFE" to "Life stone", "BENEFIC" to "Benefic stone", "LUCKY" to "Lucky stone")

@Composable
fun RemediesTab(d: KundliData, cache: TabCache) {
    Remote(cache, "remedy:gem", { fetchJson("basic_gem_suggestion", d.input) as JSONObject }) { g ->
        GEM_TITLES.forEach { (k, title) ->
            val o = g.optJSONObject(k) ?: return@forEach
            GlassCard {
                SectionTitle("$title: ${o.s("name")}")
                KeyValueRow("Semi-precious", o.s("semi_gem"))
                KeyValueRow("Finger", o.s("wear_finger"))
                KeyValueRow("Weight (carat)", o.s("weight_caret"))
                KeyValueRow("Metal", o.s("wear_metal"))
                KeyValueRow("Day to wear", o.s("wear_day"))
                KeyValueRow("Planet", o.s("gem_deity"))
            }
        }
    }
    Remote(cache, "remedy:rudraksha", { fetchJson("rudraksha_suggestion", d.input) as JSONObject }) { r ->
        GlassCard {
            SectionTitle("Rudraksha")
            Text(r.s("name"), color = KundliColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            r.s("recommend").takeIf { it.isNotEmpty() }?.let { Body(it) }
            r.s("detail").takeIf { it.isNotEmpty() }?.let { Text(it, color = KundliColors.TextDim, fontSize = 13.sp, lineHeight = 19.sp) }
        }
    }
    Remote(cache, "remedy:puja", { fetchJson("puja_suggestion", d.input) as JSONObject }) { p ->
        GlassCard {
            SectionTitle("Puja")
            Body(p.s("summary").ifEmpty { "No puja is recommended for this chart." })
            val list = p.optJSONArray("suggestions")?.objects().orEmpty()
            list.forEach { o ->
                Divider()
                o.s("title").ifEmpty { o.s("name") }.takeIf { it.isNotEmpty() }?.let {
                    Text(it, color = KundliColors.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                o.s("summary").ifEmpty { o.s("one_line") }.takeIf { it.isNotEmpty() }?.let { Body(it) }
            }
        }
    }
}

/* ---------- Tab: Report ---------- */

@Composable
fun ReportsTab(d: KundliData, cache: TabCache) {
    ReportTab(d)
    Remote(cache, "report:nak", { fetchJson("general_nakshatra_report", d.input) as JSONObject }) { n ->
        GlassCard {
            SectionTitle("Nakshatra: ${d.details.optString("Naksahtra")}")
            n.keys().asSequence().toList().forEach { k ->
                val parts = n.optJSONArray(k)?.strings().orEmpty()
                if (parts.isNotEmpty()) {
                    Text(cap(k), color = KundliColors.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Body(parts.joinToString(" "))
                }
            }
        }
    }
}
