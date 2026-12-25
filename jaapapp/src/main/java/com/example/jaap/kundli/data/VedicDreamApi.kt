package com.example.jaap.kundli.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Client cho VedicDream API (server_api riêng, xem "VedicDream API — Tài liệu triển khai.md").
 * API nội bộ của app VedicDream — chỉ dùng ở đây để test thủ công, không gọi dồn dập.
 */
const val VD_BASE_URL = "https://www.vedicdream.com"
const val VD_TIMEOUT_MS = 20_000

data class VdResult(val statusCode: Int, val body: String, val elapsedMs: Long)

private fun vdBuildUrl(path: String, query: Map<String, String>): String {
    val qp = query.filterValues { it.isNotBlank() }
        .entries.joinToString("&") { (k, v) -> "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}" }
    val full = VD_BASE_URL + path
    return if (qp.isBlank()) full else "$full?$qp"
}

/**
 * Gọi thẳng VedicDream API. Không ném exception khi HTTP lỗi (400/401/...) — trả nguyên
 * statusCode + body để màn test hiển thị, vì mục đích là xem server phản hồi gì.
 */
fun vdRequest(
    method: String,
    path: String,
    query: Map<String, String> = emptyMap(),
    jsonBody: String? = null,
    token: String? = null,
    timeoutMs: Int = VD_TIMEOUT_MS
): VdResult {
    val start = System.currentTimeMillis()
    val conn = (URL(vdBuildUrl(path, query)).openConnection() as HttpURLConnection).apply {
        requestMethod = method
        connectTimeout = timeoutMs
        readTimeout = timeoutMs
        setRequestProperty("Accept", "application/json")
        if (jsonBody != null) setRequestProperty("Content-Type", "application/json")
        if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
    }
    if (jsonBody != null) {
        conn.doOutput = true
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody); it.flush() }
    }
    val code = conn.responseCode
    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
    val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    return VdResult(code, text, System.currentTimeMillis() - start)
}

/** Bản suspend của [vdRequest], chạy trên IO dispatcher; lỗi mạng gói lại thành [VdResult] thay vì ném exception. */
suspend fun vdCall(
    method: String,
    path: String,
    query: Map<String, String> = emptyMap(),
    jsonBody: String? = null,
    token: String? = null
): VdResult = withContext(Dispatchers.IO) {
    runCatching { vdRequest(method, path, query, jsonBody, token) }
        .getOrElse { VdResult(-1, "Lỗi mạng: ${it.javaClass.simpleName}: ${it.message}", 0) }
}

/** In đẹp JSON để hiển thị; chuỗi không phải JSON (vd lỗi HTML) thì trả nguyên văn. */
fun prettyJson(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "(trống)"
    return runCatching {
        when {
            trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
            trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
            else -> raw
        }
    }.getOrDefault(raw)
}

/** Nhóm A: object person gửi thẳng, dùng cho hầu hết endpoint dưới /api/v1/astro/. */
class PersonFieldsState(
    birthPlace: String = "Ho Chi Minh City",
    birthDateTime: String = "1995-08-15T10:30:00",
    lat: String = "10.8231",
    lng: String = "106.6297",
    timeOffset: String = "+07:00",
    gender: String = "Female"
) {
    var birthPlace by mutableStateOf(birthPlace)
    var birthDateTime by mutableStateOf(birthDateTime)
    var lat by mutableStateOf(lat)
    var lng by mutableStateOf(lng)
    var timeOffset by mutableStateOf(timeOffset)
    var gender by mutableStateOf(gender)
}

fun PersonFieldsState.toJson(): JSONObject = JSONObject().apply {
    put("BirthPlace", birthPlace)
    put("BirthDateTime", birthDateTime)
    put("Lat", lat.toDoubleOrNull() ?: 0.0)
    put("Lng", lng.toDoubleOrNull() ?: 0.0)
    put("TimeOffset", timeOffset)
    put("Gender", gender)
}

/** Nhóm B: lịch Vệ Đà theo thành phố + ngày hiện tại (panchanga). */
class CityFieldsState(
    cityName: String = "Ho Chi Minh City",
    lat: String = "10.8231",
    lng: String = "106.6297",
    timeOffset: String = "+07:00",
    dateLocal: String = "2026-12-04"
) {
    var cityName by mutableStateOf(cityName)
    var lat by mutableStateOf(lat)
    var lng by mutableStateOf(lng)
    var timeOffset by mutableStateOf(timeOffset)
    var dateLocal by mutableStateOf(dateLocal)
}

fun CityFieldsState.toJson(): JSONObject = JSONObject().apply {
    put("CityName", cityName)
    put("Lat", lat.toDoubleOrNull() ?: 0.0)
    put("Lng", lng.toDoubleOrNull() ?: 0.0)
    put("TimeOffset", timeOffset)
    put("DateLocal", dateLocal)
}

/** Danh sách endpoint POST nhóm A (body = person thẳng), path gốc /api/v1/astro/. */
val VD_PERSON_ENDPOINTS = listOf(
    "horoscope", "charts", "divisional-charts", "dasha", "chara-dasha",
    "yogini-dasha", "ashtakavarga", "shadbala", "all-yogas", "career",
    "marriage", "sade-sati", "lucky-elements", "other-lagnas", "panchadha-maitri"
)

/** Endpoint GET công khai, path có thể chứa {slug}/{id} cần điền. */
data class VdGetEndpoint(
    val label: String,
    val path: String,
    val queryKeys: List<String> = emptyList(),
    val needsLang: Boolean = true
)

val VD_GET_ENDPOINTS = listOf(
    VdGetEndpoint("app-version", "/api/v1/app-version", listOf("platform", "version"), needsLang = false),
    VdGetEndpoint("banners", "/api/v1/banners", listOf("platform")),
    VdGetEndpoint("city/suggest", "/api/v1/city/suggest", listOf("query")),
    VdGetEndpoint("reference/planets", "/api/v1/reference/planets"),
    VdGetEndpoint("reference/planets/{slug}", "/api/v1/reference/planets/{slug}"),
    VdGetEndpoint("reference/yogas", "/api/v1/reference/yogas"),
    VdGetEndpoint("reference/resources", "/api/v1/reference/resources"),
    VdGetEndpoint("learn/articles", "/api/v1/learn/articles"),
    VdGetEndpoint("learn/articles/{slug}", "/api/v1/learn/articles/{slug}"),
    VdGetEndpoint("transit/planets", "/api/v1/transit/planets"),
    VdGetEndpoint("transit/planet/{id}", "/api/v1/transit/planet/{id}", listOf("year")),
    VdGetEndpoint("transit/nakshatra/{id}", "/api/v1/transit/nakshatra/{id}", listOf("year")),
    VdGetEndpoint("transit/retrograde", "/api/v1/transit/retrograde", listOf("year")),
    VdGetEndpoint("forum/posts", "/api/v1/forum/posts", listOf("page"), needsLang = false),
    VdGetEndpoint("forum/posts/{id}", "/api/v1/forum/posts/{id}", needsLang = false)
)

/** Endpoint "hôm nay" + ghép đôi (nhóm B & C), đều POST, không cần token. */
enum class VdTodayEndpoint(val label: String, val path: String) {
    PANCHANGA("panchanga (city)", "/api/v1/astro/panchanga"),
    MUHURAT("muhurat (person + vị trí hiện tại)", "/api/v1/astro/muhurat"),
    HOW_IS_MY_DAY("how-is-my-day (person)", "/api/v1/astro/how-is-my-day"),
    DAILY_LOVE("daily-love (boy + girl)", "/api/v1/astro/daily-love"),
    KUNDLI_MATCH("kundli-match (boy + girl)", "/api/v1/astro/kundli-match"),
    FORECAST_MONTHLY("forecast/monthly (person + year/month)", "/api/v1/astro/forecast/monthly"),
    FORECAST_YEARLY("forecast/yearly (person + year)", "/api/v1/astro/forecast/yearly"),
    KARAKA("karaka (person)", "/api/v1/astro/karaka"),
    ASK("ask (person + câu hỏi — tốn AI, hạn chế gọi)", "/api/v1/astro/ask")
}
