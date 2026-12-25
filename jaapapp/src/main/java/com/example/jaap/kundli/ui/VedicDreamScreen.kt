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
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.jaap.kundli.data.CityFieldsState
import com.example.jaap.kundli.data.PersonFieldsState
import com.example.jaap.kundli.data.VD_GET_ENDPOINTS
import com.example.jaap.kundli.data.VD_PERSON_ENDPOINTS
import com.example.jaap.kundli.data.VdResult
import com.example.jaap.kundli.data.VdTodayEndpoint
import com.example.jaap.kundli.data.prettyJson
import com.example.jaap.kundli.data.toJson
import com.example.jaap.kundli.data.vdCall
import kotlinx.coroutines.launch
import org.json.JSONObject

private val VD_TABS = listOf("Lá số cá nhân", "Hôm nay & Ghép đôi", "Tra cứu công khai", "Tự do / Cần đăng nhập")

@Composable
fun VedicDreamScreen(modifier: Modifier = Modifier) {
    var tab by remember { mutableIntStateOf(0) }
    Column(modifier.fillMaxSize()) {
        Text(
            "API nội bộ của VedicDream — chỉ dùng để test, giữ nhịp gọi thấp.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )
        PrimaryTabRow(selectedTabIndex = tab) {
            VD_TABS.forEachIndexed { i, name ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(name, fontSize = 12.sp) })
            }
        }
        when (tab) {
            0 -> PersonAstroPanel()
            1 -> TodayAndMatchPanel()
            2 -> PublicGetPanel()
            else -> FreeformPanel()
        }
    }
}

/* ---------- Thành phần dùng chung ---------- */

@Composable
private fun PersonFieldsEditor(state: PersonFieldsState, title: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        title?.let { Text(it, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
        OutlinedTextField(state.birthPlace, { state.birthPlace = it },
            label = { Text("BirthPlace") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.birthDateTime, { state.birthDateTime = it },
            label = { Text("BirthDateTime (yyyy-MM-ddTHH:mm:ss)") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(state.lat, { state.lat = it }, label = { Text("Lat") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            OutlinedTextField(state.lng, { state.lng = it }, label = { Text("Lng") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(state.timeOffset, { state.timeOffset = it }, label = { Text("TimeOffset") },
                modifier = Modifier.weight(1f))
            DropdownField("Gender", listOf("Female", "Male"), state.gender, { state.gender = it })
        }
    }
}

@Composable
private fun CityFieldsEditor(state: CityFieldsState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(state.cityName, { state.cityName = it },
            label = { Text("CityName") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(state.lat, { state.lat = it }, label = { Text("Lat") }, modifier = Modifier.weight(1f))
            OutlinedTextField(state.lng, { state.lng = it }, label = { Text("Lng") }, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(state.timeOffset, { state.timeOffset = it }, label = { Text("TimeOffset") }, modifier = Modifier.weight(1f))
            OutlinedTextField(state.dateLocal, { state.dateLocal = it }, label = { Text("DateLocal (yyyy-MM-dd)") }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ApiResponseViewer(result: VdResult?) {
    if (result == null) return
    val ok = result.statusCode in 200..299
    Column(Modifier.padding(top = 8.dp)) {
        Text(
            if (result.statusCode == -1) "Lỗi mạng · ${result.elapsedMs} ms" else "HTTP ${result.statusCode} · ${result.elapsedMs} ms",
            color = if (ok) androidx.compose.ui.graphics.Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        Text(
            prettyJson(result.body),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(8.dp)
        )
    }
}

@Composable
private fun QueryKeyFields(keys: List<String>, values: MutableMap<String, String>) {
    keys.forEach { k ->
        OutlinedTextField(
            value = values[k] ?: "",
            onValueChange = { values[k] = it },
            label = { Text(k) },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        )
    }
}

@Composable
private fun LangPicker(lang: String, onChange: (String) -> Unit) {
    DropdownField("lang", listOf("en", "hi"), lang, onChange)
}

@Composable
private fun SendButton(loading: Boolean, label: String = "Gửi request", onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !loading, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(if (loading) "Đang gọi…" else label)
    }
    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
}

/* ---------- Panel A: Lá số cá nhân (nhóm A) ---------- */

@Composable
private fun PersonAstroPanel() {
    val scope = rememberCoroutineScope()
    val person = remember { PersonFieldsState() }
    var endpoint by remember { mutableStateOf(VD_PERSON_ENDPOINTS.first()) }
    var lang by remember { mutableStateOf("en") }
    var useDashaChildren by remember { mutableStateOf(false) }
    var lord by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("") }
    var end by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<VdResult?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Checkbox(checked = useDashaChildren, onCheckedChange = { useDashaChildren = it })
            Text("dasha-children (GET, query lord/start/end thay vì person)", fontSize = 12.sp)
        }
        if (useDashaChildren) {
            OutlinedTextField(lord, { lord = it }, label = { Text("lord") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(start, { start = it }, label = { Text("start") }, modifier = Modifier.weight(1f))
                OutlinedTextField(end, { end = it }, label = { Text("end") }, modifier = Modifier.weight(1f))
            }
        } else {
            DropdownField("Endpoint (/api/v1/astro/…)", VD_PERSON_ENDPOINTS, endpoint, { endpoint = it })
            PersonFieldsEditor(person)
        }
        LangPicker(lang) { lang = it }

        SendButton(loading) {
            loading = true; result = null
            scope.launch {
                result = if (useDashaChildren) {
                    vdCall("GET", "/api/v1/astro/dasha-children", mapOf("lord" to lord, "start" to start, "end" to end, "lang" to lang))
                } else {
                    vdCall("POST", "/api/v1/astro/$endpoint", mapOf("lang" to lang), person.toJson().toString())
                }
                loading = false
            }
        }
        ApiResponseViewer(result)
    }
}

/* ---------- Panel B: Hôm nay & ghép đôi (nhóm B & C) ---------- */

@Composable
private fun TodayAndMatchPanel() {
    val scope = rememberCoroutineScope()
    var endpoint by remember { mutableStateOf(VdTodayEndpoint.PANCHANGA) }
    var lang by remember { mutableStateOf("en") }

    val person = remember { PersonFieldsState() }
    val boy = remember { PersonFieldsState(gender = "Male") }
    val girl = remember { PersonFieldsState(gender = "Female") }
    val city = remember { CityFieldsState() }

    var latCurrent by remember { mutableStateOf("10.8231") }
    var lngCurrent by remember { mutableStateOf("106.6297") }
    var timeOffsetCurrent by remember { mutableStateOf("+07:00") }
    var days by remember { mutableStateOf("7") }
    var year by remember { mutableStateOf("2026") }
    var month by remember { mutableStateOf("12") }
    var question by remember { mutableStateOf("Tuần này sự nghiệp của tôi thế nào?") }

    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<VdResult?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DropdownField("Endpoint", VdTodayEndpoint.entries.map { it.label }, endpoint.label) { label ->
            endpoint = VdTodayEndpoint.entries.first { it.label == label }
        }

        when (endpoint) {
            VdTodayEndpoint.PANCHANGA -> CityFieldsEditor(city)
            VdTodayEndpoint.DAILY_LOVE, VdTodayEndpoint.KUNDLI_MATCH -> {
                PersonFieldsEditor(boy, "Boy")
                HorizontalDivider()
                PersonFieldsEditor(girl, "Girl")
            }
            else -> {
                PersonFieldsEditor(person)
                when (endpoint) {
                    VdTodayEndpoint.MUHURAT -> {
                        Text("Vị trí hiện tại (LatCurrent/LngCurrent/TimeOffsetCurrent)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(latCurrent, { latCurrent = it }, label = { Text("LatCurrent") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(lngCurrent, { lngCurrent = it }, label = { Text("LngCurrent") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(timeOffsetCurrent, { timeOffsetCurrent = it }, label = { Text("TimeOffsetCurrent") }, modifier = Modifier.fillMaxWidth())
                    }
                    VdTodayEndpoint.HOW_IS_MY_DAY -> OutlinedTextField(days, { days = it }, label = { Text("days") }, modifier = Modifier.fillMaxWidth())
                    VdTodayEndpoint.FORECAST_MONTHLY -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(year, { year = it }, label = { Text("Year") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(month, { month = it }, label = { Text("Month") }, modifier = Modifier.weight(1f))
                    }
                    VdTodayEndpoint.FORECAST_YEARLY -> OutlinedTextField(year, { year = it }, label = { Text("Year") }, modifier = Modifier.fillMaxWidth())
                    VdTodayEndpoint.ASK -> OutlinedTextField(question, { question = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    else -> {}
                }
            }
        }
        LangPicker(lang) { lang = it }

        SendButton(loading) {
            loading = true; result = null
            scope.launch {
                val query = mapOf("lang" to lang) + if (endpoint == VdTodayEndpoint.HOW_IS_MY_DAY) mapOf("days" to days) else emptyMap()
                val body: JSONObject = when (endpoint) {
                    VdTodayEndpoint.PANCHANGA -> city.toJson()
                    VdTodayEndpoint.HOW_IS_MY_DAY -> person.toJson()
                    VdTodayEndpoint.DAILY_LOVE, VdTodayEndpoint.KUNDLI_MATCH ->
                        JSONObject().put("Boy", boy.toJson()).put("Girl", girl.toJson())
                    VdTodayEndpoint.MUHURAT -> {
                        val p = person.toJson()
                        p.put("LatCurrent", latCurrent.toDoubleOrNull() ?: 0.0)
                        p.put("LngCurrent", lngCurrent.toDoubleOrNull() ?: 0.0)
                        p.put("TimeOffsetCurrent", timeOffsetCurrent)
                        JSONObject().put("Person", p)
                    }
                    VdTodayEndpoint.FORECAST_MONTHLY -> JSONObject().put("Person", person.toJson())
                        .put("Year", year.toIntOrNull() ?: 0).put("Month", month.toIntOrNull() ?: 0)
                    VdTodayEndpoint.FORECAST_YEARLY -> JSONObject().put("Person", person.toJson()).put("Year", year.toIntOrNull() ?: 0)
                    VdTodayEndpoint.KARAKA -> JSONObject().put("Person", person.toJson())
                    VdTodayEndpoint.ASK -> JSONObject().put("Person", person.toJson()).put("Question", question)
                }
                result = vdCall("POST", endpoint.path, query, body.toString())
                loading = false
            }
        }
        ApiResponseViewer(result)
    }
}

/* ---------- Panel C: Tra cứu công khai (GET) ---------- */

@Composable
private fun PublicGetPanel() {
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(VD_GET_ENDPOINTS.first()) }
    var pathParam by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf("en") }
    val queryValues = remember(selected) { mutableStateMapOf<String, String>() }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<VdResult?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DropdownField("Endpoint", VD_GET_ENDPOINTS.map { it.label }, selected.label) { label ->
            selected = VD_GET_ENDPOINTS.first { it.label == label }
            pathParam = ""
        }
        if (selected.path.contains("{")) {
            OutlinedTextField(pathParam, { pathParam = it },
                label = { Text("Giá trị điền vào ${Regex("\\{[^}]+}").find(selected.path)?.value}") },
                modifier = Modifier.fillMaxWidth())
        }
        QueryKeyFields(selected.queryKeys, queryValues)
        if (selected.needsLang) LangPicker(lang) { lang = it }

        SendButton(loading, "Gửi GET") {
            loading = true; result = null
            val path = if (selected.path.contains("{")) selected.path.replace(Regex("\\{[^}]+}"), pathParam) else selected.path
            val query = queryValues.toMap().toMutableMap().apply { if (selected.needsLang) put("lang", lang) }
            scope.launch {
                result = vdCall("GET", path, query)
                loading = false
            }
        }
        ApiResponseViewer(result)
    }
}

/* ---------- Panel D: Tự do / cần đăng nhập ---------- */

@Composable
private fun FreeformPanel() {
    val scope = rememberCoroutineScope()
    var method by remember { mutableStateOf("POST") }
    var path by remember { mutableStateOf("/api/v1/auth/login") }
    var queryText by remember { mutableStateOf("") }
    var bodyText by remember { mutableStateOf("{\n  \"Email\": \"you@example.com\",\n  \"Password\": \"...\"\n}") }
    var token by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<VdResult?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "Dùng cho endpoint cần đăng nhập (auth, profiles, saved-horoscopes, forum viết, contact, trading…) " +
                "và mọi path khác chưa có form riêng. Tự ghi path + body JSON. " +
                "Lưu ý: tránh gọi delete-account, hạn chế gọi ask (tốn AI).",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownField("Method", listOf("GET", "POST", "PUT", "PATCH", "DELETE"), method, { method = it })
        }
        OutlinedTextField(path, { path = it }, label = { Text("Path (vd /api/v1/auth/login)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(queryText, { queryText = it },
            label = { Text("Query (mỗi dòng key=value)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        if (method != "GET" && method != "DELETE") {
            OutlinedTextField(bodyText, { bodyText = it },
                label = { Text("Body JSON (để trống nếu không gửi body)") }, modifier = Modifier.fillMaxWidth(), minLines = 5)
        }
        OutlinedTextField(token, { token = it },
            label = { Text("Bearer token (dán Token từ kết quả /auth/login)") }, modifier = Modifier.fillMaxWidth())

        SendButton(loading) {
            loading = true; result = null
            val query = queryText.lines()
                .mapNotNull { line -> line.trim().takeIf { it.isNotBlank() && it.contains("=") } }
                .associate { line -> val (k, v) = line.split("=", limit = 2); k.trim() to v.trim() }
            val body = bodyText.trim().takeIf { it.isNotBlank() && method != "GET" && method != "DELETE" }
            scope.launch {
                result = vdCall(method, path, query, body, token.trim().takeIf { it.isNotBlank() })
                loading = false
            }
        }
        ApiResponseViewer(result)
    }
}
