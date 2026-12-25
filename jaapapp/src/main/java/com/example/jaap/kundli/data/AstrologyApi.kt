package com.example.jaap.kundli.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Client cho AstrologyAPI (vedicrishi/Kundli), khôi phục từ APK Kundli 7.15.62 và map vào đây để test.
 * Dùng chung kiểu [VdResult]/[prettyJson] với [VedicDreamApi] — trả statusCode + body, KHÔNG ném
 * exception, để màn test hiển thị server phản hồi gì.
 *
 * Hai thế hệ API, xác thực khác nhau:
 *  - [ASTRO_BASE_V1] json.astrologyapi.com : POST form-urlencoded + HTTP Basic (userId:apiKey),
 *    response là JSON thẳng.
 *  - [ASTRO_BASE_V2] api.astrologyapi.com  : POST JSON + header `X-ASTROLOGYAPI-KEY`.
 *
 * CẢNH BÁO: 3 bộ key dưới đây đang lộ công khai trong bản APK cũ. Sau khi test, nên vào dashboard
 * astrologyapi.com THU HỒI/ĐỔI key, rồi đẩy ra sau server trung gian (như novel đi qua proxy)
 * thay vì để trong app.
 */
const val ASTRO_BASE_V1 = "https://json.astrologyapi.com/v1"
const val ASTRO_BASE_V2 = "https://api.astrologyapi.com/v1"
const val ASTRO_TIMEOUT_MS = 20_000

/** Một bộ credential cho API đời cũ (Basic auth). */
data class AstroCred(val label: String, val userId: String, val apiKey: String)

/** "main" = cặp các màn hình chính trong APK dùng; "fallback" = cặp mặc định trong code. */
val ASTRO_V1_CREDS = listOf(
    AstroCred("main", "603540", "3837390803d21111da217df9a056861d"),
    AstroCred("fallback", "4545", "088f1a236745ff081d1fc52f6a2460ca"),
)

/** Key mặc định cho API đời mới (header X-ASTROLOGYAPI-KEY). */
const val ASTRO_V2_KEY = "ak-b0aa6878f5af1a0f404765dbb97e924ad3ab5da4"

private fun basicAuth(c: AstroCred): String =
    "Basic " + Base64.encodeToString("${c.userId}:${c.apiKey}".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

private fun formBody(fields: Map<String, String>): String =
    fields.entries.joinToString("&") {
        "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}"
    }

/** POST form + Basic auth tới json.astrologyapi.com/v1/<endpoint>. Trả [VdResult] (không ném khi HTTP lỗi). */
fun astroV1Request(
    endpoint: String,
    fields: Map<String, String>,
    cred: AstroCred = ASTRO_V1_CREDS.first(),
    timeoutMs: Int = ASTRO_TIMEOUT_MS
): VdResult {
    val start = System.currentTimeMillis()
    val conn = (URL("$ASTRO_BASE_V1/$endpoint").openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = timeoutMs
        readTimeout = timeoutMs
        doOutput = true
        setRequestProperty("Authorization", basicAuth(cred))
        setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        setRequestProperty("Accept", "application/json")
    }
    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(formBody(fields)); it.flush() }
    val code = conn.responseCode
    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
    val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    return VdResult(code, text, System.currentTimeMillis() - start)
}

/** POST JSON + header X-ASTROLOGYAPI-KEY tới api.astrologyapi.com/v1/<endpoint>. Trả [VdResult]. */
fun astroV2Request(
    endpoint: String,
    body: JSONObject,
    apiKey: String = ASTRO_V2_KEY,
    timeoutMs: Int = ASTRO_TIMEOUT_MS
): VdResult {
    val start = System.currentTimeMillis()
    val conn = (URL("$ASTRO_BASE_V2/$endpoint").openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = timeoutMs
        readTimeout = timeoutMs
        doOutput = true
        setRequestProperty("X-ASTROLOGYAPI-KEY", apiKey)
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("Accept", "application/json")
    }
    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()); it.flush() }
    val code = conn.responseCode
    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
    val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    return VdResult(code, text, System.currentTimeMillis() - start)
}

/** Bản suspend chạy trên IO; lỗi mạng gói lại thành [VdResult] thay vì ném. */
suspend fun astroV1Call(endpoint: String, fields: Map<String, String>, cred: AstroCred = ASTRO_V1_CREDS.first()): VdResult =
    withContext(Dispatchers.IO) {
        runCatching { astroV1Request(endpoint, fields, cred) }
            .getOrElse { VdResult(-1, "Lỗi mạng: ${it.javaClass.simpleName}: ${it.message}", 0) }
    }

suspend fun astroV2Call(endpoint: String, body: JSONObject, apiKey: String = ASTRO_V2_KEY): VdResult =
    withContext(Dispatchers.IO) {
        runCatching { astroV2Request(endpoint, body, apiKey) }
            .getOrElse { VdResult(-1, "Lỗi mạng: ${it.javaClass.simpleName}: ${it.message}", 0) }
    }

/** Payload ngày giờ nơi sinh cho endpoint v1 (day/month/year/hour/min/lat/lon/tzone). */
fun astroBirthFields(
    day: Int = 15, month: Int = 8, year: Int = 1990, hour: Int = 10, min: Int = 30,
    lat: Double = 28.6139, lon: Double = 77.2090, tzone: Double = 5.5
): LinkedHashMap<String, String> = linkedMapOf(
    "day" to "$day", "month" to "$month", "year" to "$year",
    "hour" to "$hour", "min" to "$min",
    "lat" to "$lat", "lon" to "$lon", "tzone" to "$tzone"
)

/** Endpoint v1 hay dùng, để chọn nhanh trong màn test. */
val ASTRO_V1_ENDPOINTS = listOf(
    "birth_details", "astro_details", "planets/extended", "horo_chart/D1",
    "advanced_panchang", "kp_horoscope", "numerology_details",
    "match_ashtakoot_points", "major_vdasha"
)

/**
 * Endpoint THẬT trên api.astrologyapi.com/v1 (header X-ASTROLOGYAPI-KEY).
 * LƯU Ý: vedic-chart / shadbala / bhavabala / vedic-matching (mọi endpoint con) / vedic/tithi-pravesha KHÔNG ở đây —
 * chúng nằm trên backend riêng của VedicRishi (app-services.vedicrishi.in), cần Bearer token, không
 * dùng key này. Đừng test chúng bằng tab v2 (sẽ ra 404).
 */
val ASTRO_V2_ENDPOINTS = listOf(
    "vedic/kp/ruling-planets", "vedic/kp/significators", "vedic/kp/horary", "vedic/kp/timing",
    "vedic/jaimini/karakas", "vedic/jaimini/arudhas", "vedic/jaimini/analysis",
    "vedic/dasha/ashtottari", "vedic/dasha/narayana", "vedic/dasha/kalachakra",
    "lalkitab/report", "lalkitab/debts", "iyer/chart",
    "vedic/prashna", "chart-life/vedic/profile", "vedic/gemstone-suggestions/preview"
)

/** Kết quả thử 1 bộ key: [result].statusCode == 200 nghĩa là key còn sống. */
data class AstroProbe(val label: String, val result: VdResult)

/**
 * TEST: thử cả [ASTRO_V1_CREDS] trên `birth_details` và key v2 trên `vedic-chart`.
 * Gọi từ coroutine (vd nút debug) rồi in `prettyJson(probe.result.body)`.
 */
suspend fun testAstrologyKeys(): List<AstroProbe> = withContext(Dispatchers.IO) {
    val fields = astroBirthFields()
    val probes = ASTRO_V1_CREDS.map { c ->
        AstroProbe("v1:${c.label} (${c.userId})", astroV1Call("birth_details", fields, c))
    }.toMutableList()
    probes += AstroProbe(
        "v2 (X-ASTROLOGYAPI-KEY)",
        astroV2Call(ASTRO_V2_ENDPOINTS.first(), JSONObject(fields as Map<*, *>))
    )
    probes
}