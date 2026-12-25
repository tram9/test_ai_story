package com.example.jaap.kundli.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.kundli.data.CityFieldsState
import com.example.jaap.kundli.data.PersonFieldsState
import com.example.jaap.kundli.data.vdCall
import kotlinx.coroutines.launch
import org.json.JSONArray

/** Ô chọn kiểu dropdown dùng lại trong màn Vedic. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VdDropdown(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = selected, onValueChange = {}, readOnly = true, label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt -> DropdownMenuItem(text = { Text(opt) }, onClick = { onSelect(opt); expanded = false }) }
        }
    }
}

/**
 * Nhập thông tin sinh, kèm tìm thành phố (gọi /city/suggest) để tự điền Lat/Lng/TimeOffset
 * giống luồng thật trong app mẫu.
 */
@Composable
fun BirthDetailsCard(state: PersonFieldsState, title: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        title?.let { Text(it, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = VedicColors.Maroon) }
        CitySearchField(
            query = state.birthPlace,
            onQueryChange = { state.birthPlace = it },
            onPick = { c ->
                state.birthPlace = c.name
                state.lat = c.lat
                state.lng = c.lng
                state.timeOffset = c.timeOffset
            }
        )
        OutlinedTextField(state.birthDateTime, { state.birthDateTime = it },
            label = { Text("Ngày giờ sinh (yyyy-MM-ddTHH:mm:ss)") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(state.lat, { state.lat = it }, label = { Text("Lat") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            OutlinedTextField(state.lng, { state.lng = it }, label = { Text("Lng") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(state.timeOffset, { state.timeOffset = it }, label = { Text("TimeOffset") }, modifier = Modifier.weight(1f))
            VdDropdown("Giới tính", listOf("Female", "Male"), state.gender, { state.gender = it }, Modifier.weight(1f))
        }
    }
}

@Composable
fun CityDetailsCard(state: CityFieldsState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CitySearchField(
            query = state.cityName,
            onQueryChange = { state.cityName = it },
            onPick = { c -> state.cityName = c.name; state.lat = c.lat; state.lng = c.lng; state.timeOffset = c.timeOffset }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(state.lat, { state.lat = it }, label = { Text("Lat") }, modifier = Modifier.weight(1f))
            OutlinedTextField(state.lng, { state.lng = it }, label = { Text("Lng") }, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(state.timeOffset, { state.timeOffset = it }, label = { Text("TimeOffset") }, modifier = Modifier.weight(1f))
            OutlinedTextField(state.dateLocal, { state.dateLocal = it }, label = { Text("Ngày (yyyy-MM-dd)") }, modifier = Modifier.weight(1f))
        }
    }
}

private data class CityHit(val name: String, val lat: String, val lng: String, val timeOffset: String, val label: String)

@Composable
private fun CitySearchField(query: String, onQueryChange: (String) -> Unit, onPick: (CityHit) -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var hits by remember { mutableStateOf<List<CityHit>>(emptyList()) }
    var menuOpen by remember { mutableStateOf(false) }

    fun search() {
        if (query.isBlank()) return
        loading = true; menuOpen = false
        scope.launch {
            val res = vdCall("GET", "/api/v1/city/suggest", mapOf("query" to query, "lang" to "en"))
            hits = runCatching {
                val arr = JSONArray(res.body)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val nm = o.optString("CityName")
                    val st = o.optString("State")
                    val co = o.optString("Country")
                    CityHit(
                        name = nm,
                        lat = o.optDouble("Lat", 0.0).toString(),
                        lng = o.optDouble("Lng", 0.0).toString(),
                        timeOffset = o.optString("timeoffset", "+00:00"),
                        label = listOf(nm, st, co).filter { it.isNotBlank() }.joinToString(", ")
                    )
                }
            }.getOrDefault(emptyList())
            loading = false
            menuOpen = hits.isNotEmpty()
        }
    }

    Column {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("Nơi sinh / thành phố") },
            singleLine = true,
            trailingIcon = {
                if (loading) CircularProgressIndicator(Modifier.padding(8.dp), strokeWidth = 2.dp)
                else IconButton(onClick = { search() }) { Icon(Icons.Filled.Search, "Tìm") }
            },
            modifier = Modifier.fillMaxWidth()
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            hits.forEach { h ->
                DropdownMenuItem(
                    text = { Text("${h.label}  ·  ${h.timeOffset}", fontSize = 13.sp) },
                    onClick = { onPick(h); menuOpen = false }
                )
            }
        }
    }
}
