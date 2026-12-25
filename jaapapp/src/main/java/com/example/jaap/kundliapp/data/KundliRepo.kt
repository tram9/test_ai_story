package com.example.jaap.kundliapp.data

import com.example.jaap.kundli.data.ASTRO_V1_CREDS
import com.example.jaap.kundli.data.VdResult
import com.example.jaap.kundli.data.astroV1Call
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject

/** Thông tin một người: ngày giờ sinh + toạ độ nơi sinh (đúng các field của AstrologyAPI v1). */
data class BirthInput(
    val name: String,
    val day: Int, val month: Int, val year: Int,
    val hour: Int, val min: Int,
    val lat: Double, val lon: Double, val tzone: Double,
    val place: String = "",
    val male: Boolean = true,
) {
    fun fields(): LinkedHashMap<String, String> = linkedMapOf(
        "name" to name,
        "day" to "$day", "month" to "$month", "year" to "$year",
        "hour" to "$hour", "min" to "$min",
        "lat" to "$lat", "lon" to "$lon", "tzone" to "$tzone"
    )

    val dateText get() = "%02d/%02d/%04d".format(day, month, year)
    val timeText get() = "%02d:%02d".format(hour, min)
}

class ApiException(message: String) : Exception(message)

private suspend fun call(endpoint: String, fields: Map<String, String>): VdResult =
    astroV1Call(endpoint, fields, ASTRO_V1_CREDS.first())

private fun VdResult.requireOk(what: String): String {
    if (statusCode == -1) throw ApiException("No network connection. Please check your internet and try again.")
    if (statusCode !in 200..299) throw ApiException("Could not load $what (error $statusCode).")
    return body
}

private fun String.obj(): JSONObject = runCatching { JSONObject(this) }.getOrNull() ?: throw ApiException("Unexpected server response.")
private fun String.arr(): JSONArray = runCatching { JSONArray(this) }.getOrNull() ?: throw ApiException("Unexpected server response.")

/** Gọi một endpoint bất kỳ của AstrologyAPI, trả JSONObject hoặc JSONArray (dùng cho các tab tải theo yêu cầu). */
suspend fun fetchJson(endpoint: String, input: BirthInput): Any {
    val body = call(endpoint, input.fields()).requireOk(endpoint.substringBefore('/').replace('_', ' '))
    val t = body.trimStart()
    return runCatching { if (t.startsWith("[")) JSONArray(body) else JSONObject(body) }.getOrNull()
        ?: throw ApiException("Unexpected server response.")
}

/* ---------- Kundli ---------- */

data class KundliData(
    val input: BirthInput,
    val details: JSONObject,
    val birth: JSONObject?,
    val planets: JSONArray?,
    val chart: JSONArray?,
    val ascendantReport: String?,
)

suspend fun fetchKundli(input: BirthInput): KundliData = coroutineScope {
    val f = input.fields()
    val details = async { call("astro_details", f) }
    val birth = async { call("birth_details", f) }
    val planets = async { call("planets", f) }
    val chart = async { call("horo_chart/D1", f) }
    val asc = async { call("general_ascendant_report", f) }

    val detailsObj = details.await().requireOk("your Kundli").obj()
    KundliData(
        input = input,
        details = detailsObj,
        birth = runCatching { birth.await().requireOk("birth details").obj() }.getOrNull(),
        planets = runCatching { planets.await().requireOk("planets").arr() }.getOrNull(),
        chart = runCatching { chart.await().requireOk("chart").arr() }.getOrNull(),
        ascendantReport = runCatching {
            asc.await().requireOk("report").obj().optJSONObject("asc_report")?.optString("report")?.trim()
        }.getOrNull()?.takeIf { it.isNotBlank() },
    )
}

/* ---------- Numerology ---------- */

class NumerologyData(
    val input: BirthInput,
    val table: JSONObject,
    /** Các đoạn báo cáo (tiêu đề, nội dung) theo thứ tự hiển thị. */
    val reports: List<Pair<String, String>>,
)

private val NUMERO_REPORT_KEYS = listOf(
    "numero_report", "numero_fav_time", "numero_place_vastu",
    "numero_fasts_report", "numero_fav_lord", "numero_fav_mantra"
)

suspend fun fetchNumerology(input: BirthInput): NumerologyData {
    val body = call("numerology_details", input.fields()).requireOk("numerology").obj()
    val table = body.optJSONObject("numero_table") ?: throw ApiException("Unexpected server response.")
    val reports = NUMERO_REPORT_KEYS.mapNotNull { k ->
        val o = body.optJSONObject(k) ?: return@mapNotNull null
        val text = o.optString("description").trim()
        if (text.isBlank()) null else o.optString("title").ifBlank { k } to text
    }
    return NumerologyData(input, table, reports)
}

/* ---------- Match making ---------- */

class Koota(
    val key: String,
    val description: String,
    val boyAttr: String,
    val girlAttr: String,
    val maxPoints: Double,
    val points: Double,
)

class DoshaInfo(val label: String, val present: Boolean?, val note: String? = null)

class MatchData(
    val boy: BirthInput,
    val girl: BirthInput,
    val koots: List<Koota>,
    val total: Double,
    val max: Double,
    val minRequired: Double,
    val conclusion: String,
    val doshas: List<DoshaInfo>,
    val overall: String?,
)

private val KOOTA_ORDER = listOf("varna", "vashya", "tara", "yoni", "maitri", "gan", "bhakut", "nadi")

suspend fun fetchMatch(boy: BirthInput, girl: BirthInput): MatchData = coroutineScope {
    fun side(prefix: String, p: BirthInput) =
        p.fields().filterKeys { it != "name" }.mapKeys { "${prefix}_${it.key}" }
    val fields = side("m", boy) + side("f", girl)
    val points = async { call("match_ashtakoot_points", fields) }
    val report = async { call("match_making_report", fields) }

    val o = points.await().requireOk("match result").obj()
    val koots = KOOTA_ORDER.mapNotNull { k ->
        val x = o.optJSONObject(k) ?: return@mapNotNull null
        Koota(
            key = k, description = x.optString("description").replace(Regex("\\s+"), " ").trim(),
            boyAttr = x.optString("male_koot_attribute"), girlAttr = x.optString("female_koot_attribute"),
            maxPoints = x.optDouble("total_points", 0.0), points = x.optDouble("received_points", 0.0)
        )
    }
    val total = o.optJSONObject("total")
    val conclusion = o.optJSONObject("conclusion")?.optString("report").orEmpty().trim()

    val rep = runCatching { report.await().requireOk("report").obj() }.getOrNull()
    val doshas = buildList {
        rep?.optJSONObject("manglik")?.let {
            val boyPct = it.optDouble("male_percentage", Double.NaN)
            val girlPct = it.optDouble("female_percentage", Double.NaN)
            add(
                DoshaInfo(
                    "Manglik", if (it.has("status")) it.optBoolean("status") else null,
                    if (boyPct.isNaN() || girlPct.isNaN()) null else "Boy %.1f%% · Girl %.1f%%".format(boyPct, girlPct)
                )
            )
        }
        rep?.optJSONObject("rajju_dosha")?.let { add(DoshaInfo("Rajju Dosha", if (it.has("status")) it.optBoolean("status") else null)) }
        rep?.optJSONObject("vedha_dosha")?.let { add(DoshaInfo("Vedha Dosha", if (it.has("status")) it.optBoolean("status") else null)) }
    }
    MatchData(
        boy = boy, girl = girl, koots = koots,
        total = total?.optDouble("received_points", 0.0) ?: koots.sumOf { it.points },
        max = total?.optDouble("total_points", 36.0) ?: 36.0,
        minRequired = total?.optDouble("minimum_required", 18.0) ?: 18.0,
        conclusion = conclusion,
        doshas = doshas,
        overall = rep?.optJSONObject("conclusion")?.optString("match_report")?.trim()?.takeIf { it.isNotBlank() },
    )
}
