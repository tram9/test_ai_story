package com.example.jaap.kundli.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.kundli.data.ASTRO_V1_CREDS
import com.example.jaap.kundli.data.ASTRO_V1_ENDPOINTS
import com.example.jaap.kundli.data.ASTRO_V2_ENDPOINTS
import com.example.jaap.kundli.data.ASTRO_V2_KEY
import com.example.jaap.kundli.data.AstroCred
import com.example.jaap.kundli.data.AstroProbe
import com.example.jaap.kundli.data.VdResult
import com.example.jaap.kundli.data.astroBirthFields
import com.example.jaap.kundli.data.astroV1Call
import com.example.jaap.kundli.data.astroV2Call
import com.example.jaap.kundli.data.prettyJson
import com.example.jaap.kundli.data.testAstrologyKeys
import kotlinx.coroutines.launch
import org.json.JSONObject

private val ASTRO_TABS = listOf("Kiểm tra key", "API v1 (Basic)", "API v2 (Header)", "Tự do")

/** Màn công cụ thô cho AstrologyAPI (vedicrishi), dựng theo kiểu [VedicDreamScreen]. */
@Composable
fun AstrologyScreen(modifier: Modifier = Modifier) {
    var tab by remember { mutableIntStateOf(0) }
    Column(modifier.fillMaxSize()) {
        Text(
            "AstrologyAPI khôi phục từ APK Kundli. Key đang lộ trong bản APK cũ — test xong nên đổi key " +
                "trên dashboard và đẩy ra sau proxy.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )
        PrimaryTabRow(selectedTabIndex = tab) {
            ASTRO_TABS.forEachIndexed { i, name ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(name, fontSize = 12.sp) })
            }
        }
        when (tab) {
            0 -> KeyCheckPanel()
            1 -> V1Panel()
            2 -> V2Panel()
            else -> FreeformPanel()
        }
    }
}

/* ---------- Thành phần dùng chung ---------- */

/** State 8 field ngày giờ nơi sinh cho API v1. */
private class BirthState {
    var day by mutableStateOf("15")
    var month by mutableStateOf("8")
    var year by mutableStateOf("1990")
    var hour by mutableStateOf("10")
    var min by mutableStateOf("30")
    var lat by mutableStateOf("28.6139")
    var lon by mutableStateOf("77.2090")
    var tzone by mutableStateOf("5.5")
}

private fun BirthState.toFields(): LinkedHashMap<String, String> = linkedMapOf(
    "day" to day, "month" to month, "year" to year, "hour" to hour, "min" to min,
    "lat" to lat, "lon" to lon, "tzone" to tzone
)

@Composable
private fun BirthFieldsEditor(state: BirthState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField(state.day, { state.day = it }, "day", Modifier.weight(1f))
            NumField(state.month, { state.month = it }, "month", Modifier.weight(1f))
            NumField(state.year, { state.year = it }, "year", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField(state.hour, { state.hour = it }, "hour", Modifier.weight(1f))
            NumField(state.min, { state.min = it }, "min", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField(state.lat, { state.lat = it }, "lat", Modifier.weight(1f))
            NumField(state.lon, { state.lon = it }, "lon", Modifier.weight(1f))
            NumField(state.tzone, { state.tzone = it }, "tzone", Modifier.weight(1f))
        }
    }
}

@Composable
private fun NumField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = modifier
    )
}

@Composable
private fun CredPicker(cred: AstroCred, onChange: (AstroCred) -> Unit) {
    DropdownField(
        "Bộ key v1",
        ASTRO_V1_CREDS.map { "${it.label} (${it.userId})" },
        "${cred.label} (${cred.userId})"
    ) { label -> onChange(ASTRO_V1_CREDS.first { "${it.label} (${it.userId})" == label }) }
}

@Composable
private fun SendButton(loading: Boolean, label: String = "Gửi request", onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !loading, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(if (loading) "Đang gọi…" else label)
    }
    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
}

@Composable
private fun ApiResponseViewer(result: VdResult?) {
    if (result == null) return
    val ok = result.statusCode in 200..299
    Column(Modifier.padding(top = 8.dp)) {
        Text(
            if (result.statusCode == -1) "Lỗi mạng · ${result.elapsedMs} ms"
            else "HTTP ${result.statusCode} · ${result.elapsedMs} ms",
            color = if (ok) VedicColors.Good else MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold, fontSize = 13.sp
        )
        Text(
            prettyJson(result.body),
            fontFamily = FontFamily.Monospace, fontSize = 11.sp,
            modifier = Modifier
                .fillMaxWidth().padding(top = 4.dp)
                .heightIn(max = 360.dp).verticalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(8.dp)
        )
    }
}

/* ---------- Tab 0: Kiểm tra key ---------- */

@Composable
private fun KeyCheckPanel() {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var probes by remember { mutableStateOf<List<AstroProbe>>(emptyList()) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "Thử cả ${ASTRO_V1_CREDS.size} bộ key v1 trên birth_details và key v2 trên vedic-chart. " +
                "HTTP 200 = key còn sống, 401 = sai/hết hạn.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SendButton(loading, "Thử tất cả key") {
            loading = true; probes = emptyList()
            scope.launch { probes = testAstrologyKeys(); loading = false }
        }
        probes.forEach { p ->
            HorizontalDivider()
            Text(p.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            ApiResponseViewer(p.result)
        }
    }
}

/* ---------- Tab 1: API v1 (json.astrologyapi.com, Basic auth) ---------- */

@Composable
private fun V1Panel() {
    val scope = rememberCoroutineScope()
    var endpoint by remember { mutableStateOf(ASTRO_V1_ENDPOINTS.first()) }
    var cred by remember { mutableStateOf(ASTRO_V1_CREDS.first()) }
    val birth = remember { BirthState() }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<VdResult?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DropdownField("Endpoint (/v1/…)", ASTRO_V1_ENDPOINTS, endpoint) { endpoint = it }
        OutlinedTextField(endpoint, { endpoint = it }, label = { Text("…hoặc gõ endpoint khác") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        CredPicker(cred) { cred = it }
        BirthFieldsEditor(birth)
        SendButton(loading) {
            loading = true; result = null
            scope.launch { result = astroV1Call(endpoint.trim(), birth.toFields(), cred); loading = false }
        }
        ApiResponseViewer(result)
    }
}

/* ---------- Tab 2: API v2 (api.astrologyapi.com, header key) ---------- */

@Composable
private fun V2Panel() {
    val scope = rememberCoroutineScope()
    var endpoint by remember { mutableStateOf(ASTRO_V2_ENDPOINTS.first()) }
    var apiKey by remember { mutableStateOf(ASTRO_V2_KEY) }
    var bodyText by remember { mutableStateOf(JSONObject(astroBirthFields() as Map<*, *>).toString(2)) }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<VdResult?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "Chỉ endpoint trên api.astrologyapi.com. vedic-chart/shadbala/vedic-matching nằm ở backend " +
                "VedicRishi (cần Bearer), test ở đây sẽ ra 404.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DropdownField("Endpoint (/v1/…)", ASTRO_V2_ENDPOINTS, endpoint) { endpoint = it }
        OutlinedTextField(endpoint, { endpoint = it }, label = { Text("…hoặc gõ endpoint khác") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(apiKey, { apiKey = it }, label = { Text("X-ASTROLOGYAPI-KEY") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(bodyText, { bodyText = it }, label = { Text("Body JSON") },
            minLines = 6, modifier = Modifier.fillMaxWidth())
        SendButton(loading) {
            loading = true; result = null
            scope.launch {
                val body = runCatching { JSONObject(bodyText) }.getOrNull()
                result = if (body == null) VdResult(-1, "Body JSON không hợp lệ", 0)
                else astroV2Call(endpoint.trim(), body, apiKey.trim())
                loading = false
            }
        }
        ApiResponseViewer(result)
    }
}

/* ---------- Tab 3: Tự do (chọn v1/v2, tự ghi) ---------- */

@Composable
private fun FreeformPanel() {
    val scope = rememberCoroutineScope()
    var gen by remember { mutableStateOf("v1 (Basic)") }
    var endpoint by remember { mutableStateOf("astro_details") }
    var cred by remember { mutableStateOf(ASTRO_V1_CREDS.first()) }
    var apiKey by remember { mutableStateOf(ASTRO_V2_KEY) }
    var fieldsText by remember { mutableStateOf("day=15\nmonth=8\nyear=1990\nhour=10\nmin=30\nlat=28.6139\nlon=77.2090\ntzone=5.5") }
    var bodyText by remember { mutableStateOf("{\n  \"day\": 15, \"month\": 8, \"year\": 1990\n}") }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<VdResult?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DropdownField("Thế hệ API", listOf("v1 (Basic)", "v2 (Header)"), gen) { gen = it }
        OutlinedTextField(endpoint, { endpoint = it }, label = { Text("Endpoint") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        if (gen.startsWith("v1")) {
            CredPicker(cred) { cred = it }
            OutlinedTextField(fieldsText, { fieldsText = it },
                label = { Text("Form fields (mỗi dòng key=value)") }, minLines = 4, modifier = Modifier.fillMaxWidth())
        } else {
            OutlinedTextField(apiKey, { apiKey = it }, label = { Text("X-ASTROLOGYAPI-KEY") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(bodyText, { bodyText = it }, label = { Text("Body JSON") },
                minLines = 5, modifier = Modifier.fillMaxWidth())
        }
        SendButton(loading) {
            loading = true; result = null
            scope.launch {
                result = if (gen.startsWith("v1")) {
                    val fields = fieldsText.lines()
                        .mapNotNull { it.trim().takeIf { l -> l.contains("=") } }
                        .associate { val (k, v) = it.split("=", limit = 2); k.trim() to v.trim() }
                    astroV1Call(endpoint.trim(), fields, cred)
                } else {
                    val body = runCatching { JSONObject(bodyText) }.getOrNull()
                    if (body == null) VdResult(-1, "Body JSON không hợp lệ", 0)
                    else astroV2Call(endpoint.trim(), body, apiKey.trim())
                }
                loading = false
            }
        }
        ApiResponseViewer(result)
    }
}
