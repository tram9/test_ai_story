package com.example.jaap.kundli.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.kundli.data.CityFieldsState
import com.example.jaap.kundli.data.PersonFieldsState
import com.example.jaap.kundli.data.VdResult
import com.example.jaap.kundli.data.toJson
import com.example.jaap.kundli.data.vdCall
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun VedicDetailScreen(feature: VedicFeature, modifier: Modifier = Modifier, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()

    val person = remember { PersonFieldsState() }
    val boy = remember { PersonFieldsState(gender = "Male") }
    val girl = remember { PersonFieldsState(gender = "Female") }
    val city = remember { CityFieldsState() }

    var lang by remember { mutableStateOf("en") }
    var latCurrent by remember { mutableStateOf("10.8231") }
    var lngCurrent by remember { mutableStateOf("106.6297") }
    var timeOffsetCurrent by remember { mutableStateOf("+07:00") }
    var days by remember { mutableStateOf("7") }
    var year by remember { mutableStateOf("2026") }
    var month by remember { mutableStateOf("12") }
    var question by remember { mutableStateOf("Tuần này sự nghiệp của tôi thế nào?") }

    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<VdResult?>(null) }

    Column(modifier.fillMaxSize().background(VedicColors.Cream)) {
        VedicTopBar(feature.title, onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(feature.subtitle, fontSize = 14.sp, color = VedicColors.TextSecondary)

            // ----- Form nhập theo loại -----
            when (feature.input) {
                InputKind.CITY -> CityDetailsCard(city)
                InputKind.BOY_GIRL -> {
                    BirthDetailsCard(boy, "Nam (Boy)")
                    BirthDetailsCard(girl, "Nữ (Girl)")
                }
                else -> {
                    BirthDetailsCard(person)
                    when (feature.input) {
                        InputKind.PERSON_MUHURAT -> {
                            Text("Vị trí hiện tại", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = VedicColors.Maroon)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(latCurrent, { latCurrent = it }, label = { Text("LatCurrent") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(lngCurrent, { lngCurrent = it }, label = { Text("LngCurrent") }, modifier = Modifier.weight(1f))
                            }
                            OutlinedTextField(timeOffsetCurrent, { timeOffsetCurrent = it }, label = { Text("TimeOffsetCurrent") }, modifier = Modifier.fillMaxWidth())
                        }
                        InputKind.PERSON_DAYS -> OutlinedTextField(days, { days = it }, label = { Text("Số ngày (days)") }, modifier = Modifier.fillMaxWidth())
                        InputKind.PERSON_YEAR_MONTH -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(year, { year = it }, label = { Text("Năm") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(month, { month = it }, label = { Text("Tháng") }, modifier = Modifier.weight(1f))
                        }
                        InputKind.PERSON_YEAR -> OutlinedTextField(year, { year = it }, label = { Text("Năm") }, modifier = Modifier.fillMaxWidth())
                        InputKind.PERSON_ASK -> OutlinedTextField(question, { question = it }, label = { Text("Câu hỏi") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        else -> {}
                    }
                }
            }

            VdDropdown("Ngôn ngữ kết quả", listOf("en", "hi"), lang, { lang = it })

            Button(
                onClick = {
                    loading = true; result = null
                    val query = buildMap {
                        put("lang", lang)
                        if (feature.input == InputKind.PERSON_DAYS) put("days", days)
                    }
                    val body: JSONObject = when (feature.input) {
                        InputKind.CITY -> city.toJson()
                        InputKind.PERSON, InputKind.PERSON_DAYS -> person.toJson()
                        InputKind.BOY_GIRL -> JSONObject().put("Boy", boy.toJson()).put("Girl", girl.toJson())
                        InputKind.PERSON_WRAP -> JSONObject().put("Person", person.toJson())
                        InputKind.PERSON_MUHURAT -> {
                            val p = person.toJson()
                            p.put("LatCurrent", latCurrent.toDoubleOrNull() ?: 0.0)
                            p.put("LngCurrent", lngCurrent.toDoubleOrNull() ?: 0.0)
                            p.put("TimeOffsetCurrent", timeOffsetCurrent)
                            JSONObject().put("Person", p)
                        }
                        InputKind.PERSON_YEAR_MONTH -> JSONObject().put("Person", person.toJson())
                            .put("Year", year.toIntOrNull() ?: 0).put("Month", month.toIntOrNull() ?: 0)
                        InputKind.PERSON_YEAR -> JSONObject().put("Person", person.toJson()).put("Year", year.toIntOrNull() ?: 0)
                        InputKind.PERSON_ASK -> JSONObject().put("Person", person.toJson()).put("Question", question)
                    }
                    scope.launch {
                        result = vdCall("POST", feature.path, query, body.toString())
                        loading = false
                    }
                },
                enabled = !loading,
                colors = ButtonDefaults.buttonColors(containerColor = VedicColors.Maroon),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (loading) "Đang xem…" else "Xem kết quả") }

            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = VedicColors.Maroon)

            result?.let { r ->
                val ok = r.statusCode in 200..299
                Text(
                    if (r.statusCode == -1) "Lỗi mạng · ${r.elapsedMs} ms" else "HTTP ${r.statusCode} · ${r.elapsedMs} ms",
                    color = if (ok) VedicColors.Good else Color(0xFFC62828),
                    fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
                if (ok) RenderResult(feature, r.body)
                else RawJsonCard(r.body)
            }
        }
    }
}
