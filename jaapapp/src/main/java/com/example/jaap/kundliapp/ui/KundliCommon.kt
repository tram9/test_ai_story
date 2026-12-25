package com.example.jaap.kundliapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.kundliapp.data.BirthInput
import java.util.Calendar
import java.util.TimeZone

/* ---------- Khung màn hình ---------- */

/** Nền sao + thanh tiêu đề (nút quay lại + tên màn) dùng cho mọi màn con. */
@Composable
fun KundliScaffold(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        StarBackground()
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = KundliColors.Gold) }
                Text(
                    title, color = KundliColors.Text, fontFamily = KundliSerif,
                    fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp)
                )
            }
            content()
        }
    }
}

/* ---------- Thành phần nhỏ ---------- */

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(KundliColors.Card)
            .border(BorderStroke(1.dp, KundliColors.CardBorder), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(text, color = KundliColors.Gold, fontFamily = KundliSerif, fontSize = 17.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun GoldButton(text: String, modifier: Modifier = Modifier, loading: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(KundliColors.ButtonBrush)
            .clickable(enabled = !loading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Reading the stars…", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun KeyValueRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(label, color = KundliColors.TextDim, fontSize = 14.sp, modifier = Modifier.weight(0.9f))
        Text(
            value, color = KundliColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1.1f)
        )
    }
}

@Composable
fun ErrorNote(message: String) {
    Text(
        message, color = KundliColors.Bad, fontSize = 14.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KundliColors.Bad.copy(alpha = 0.12f))
            .padding(12.dp)
    )
}

/** Dãy nút chọn dạng viên thuốc (tab hoặc lựa chọn 1 trong n). */
@Composable
fun PillTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(KundliColors.Card)
            .border(BorderStroke(1.dp, KundliColors.CardBorder), RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) KundliColors.ButtonBrush else androidx.compose.ui.graphics.SolidColor(Color.Transparent))
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label, fontSize = 13.sp, maxLines = 1,
                    color = if (on) Color.White else KundliColors.TextDim,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

/* ---------- Form nhập ngày giờ sinh ---------- */

data class City(val name: String, val lat: Double, val lon: Double, val tzone: Double)

val CITIES = listOf(
    City("Hanoi, Vietnam", 21.0285, 105.8542, 7.0),
    City("Ho Chi Minh City, Vietnam", 10.8231, 106.6297, 7.0),
    City("Da Nang, Vietnam", 16.0544, 108.2022, 7.0),
    City("New Delhi, India", 28.6139, 77.2090, 5.5),
    City("Mumbai, India", 19.0760, 72.8777, 5.5),
    City("Bengaluru, India", 12.9716, 77.5946, 5.5),
    City("Kolkata, India", 22.5726, 88.3639, 5.5),
    City("Chennai, India", 13.0827, 80.2707, 5.5),
    City("Bangkok, Thailand", 13.7563, 100.5018, 7.0),
    City("Singapore", 1.3521, 103.8198, 8.0),
    City("Tokyo, Japan", 35.6762, 139.6503, 9.0),
    City("Dubai, UAE", 25.2048, 55.2708, 4.0),
    City("London, UK", 51.5074, -0.1278, 0.0),
    City("New York, USA", 40.7128, -74.0060, -5.0),
    City("Los Angeles, USA", 34.0522, -118.2437, -8.0),
    City("Sydney, Australia", -33.8688, 151.2093, 10.0),
)

private const val CUSTOM_PLACE = "Custom coordinates"

/** State của một form ngày giờ sinh. */
class BirthState(
    name: String = "",
    male: Boolean = true,
    day: Int = 15, month: Int = 8, year: Int = 1990,
    hour: Int = 10, min: Int = 30,
) {
    var name by mutableStateOf(name)
    var male by mutableStateOf(male)
    var day by mutableStateOf(day)
    var month by mutableStateOf(month)
    var year by mutableStateOf(year)
    var hour by mutableStateOf(hour)
    var min by mutableStateOf(min)
    var city by mutableStateOf(CITIES.first())
    var custom by mutableStateOf(false)
    var lat by mutableStateOf("")
    var lon by mutableStateOf("")
    var tzone by mutableStateOf("")

    val dateText get() = "%02d/%02d/%04d".format(day, month, year)
    val timeText get() = "%02d:%02d".format(hour, min)
    val placeText get() = if (custom) CUSTOM_PLACE else city.name

    /** Trả null nếu thiếu/ sai dữ liệu, kèm thông báo lỗi trong [error]. */
    fun toInput(requireName: Boolean, fallbackName: String = ""): Pair<BirthInput?, String?> {
        val n = name.trim()
        if (requireName && n.isEmpty()) return null to "Please enter a name."
        val la: Double; val lo: Double; val tz: Double
        if (custom) {
            la = lat.trim().toDoubleOrNull() ?: return null to "Latitude must be a number (e.g. 21.03)."
            lo = lon.trim().toDoubleOrNull() ?: return null to "Longitude must be a number (e.g. 105.85)."
            tz = tzone.trim().toDoubleOrNull() ?: return null to "Time zone must be a number (e.g. 7 or 5.5)."
            if (la !in -90.0..90.0 || lo !in -180.0..180.0) return null to "Coordinates are out of range."
        } else {
            la = city.lat; lo = city.lon; tz = city.tzone
        }
        return BirthInput(
            name = n.ifEmpty { fallbackName }, day = day, month = month, year = year, hour = hour, min = min,
            lat = la, lon = lo, tzone = tz, place = placeText, male = male
        ) to null
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = KundliColors.Text, unfocusedTextColor = KundliColors.Text,
    focusedBorderColor = KundliColors.Gold, unfocusedBorderColor = KundliColors.CardBorder,
    focusedLabelColor = KundliColors.Gold, unfocusedLabelColor = KundliColors.TextDim,
    cursorColor = KundliColors.Gold,
    focusedContainerColor = KundliColors.Card, unfocusedContainerColor = KundliColors.Card,
)

@Composable
fun KundliTextField(
    value: String, onChange: (String) -> Unit, label: String,
    modifier: Modifier = Modifier, numeric: Boolean = false
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        shape = RoundedCornerShape(16.dp), colors = fieldColors(),
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        modifier = modifier.fillMaxWidth()
    )
}

/** Ô chỉ-đọc, bấm để mở dialog chọn (ngày / giờ / nơi sinh). */
@Composable
private fun PickerField(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(KundliColors.Card)
            .border(BorderStroke(1.dp, KundliColors.CardBorder), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = KundliColors.Gold, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = KundliColors.TextDim, fontSize = 12.sp)
            Text(value, color = KundliColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthForm(
    state: BirthState,
    showName: Boolean = true,
    showGender: Boolean = true,
    showTime: Boolean = true,
    showPlace: Boolean = true,
    nameLabel: String = "Full name",
) {
    var dialog by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (showName) KundliTextField(state.name, { state.name = it }, nameLabel)
        if (showGender) {
            PillTabs(listOf("Male", "Female"), if (state.male) 0 else 1, { state.male = it == 0 })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PickerField("Date of birth", state.dateText, Icons.Filled.CalendarMonth, Modifier.weight(1.2f)) { dialog = "date" }
            if (showTime) {
                PickerField("Time of birth", state.timeText, Icons.Filled.Schedule, Modifier.weight(1f)) { dialog = "time" }
            }
        }
        if (showPlace) {
            PickerField("Place of birth", state.placeText, Icons.Filled.Place, Modifier.fillMaxWidth()) { dialog = "place" }
        }
        if (showPlace && state.custom) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KundliTextField(state.lat, { state.lat = it }, "Latitude", Modifier.weight(1f), numeric = true)
                KundliTextField(state.lon, { state.lon = it }, "Longitude", Modifier.weight(1f), numeric = true)
                KundliTextField(state.tzone, { state.tzone = it }, "UTC±", Modifier.weight(0.8f), numeric = true)
            }
        }
    }

    when (dialog) {
        "date" -> {
            val utc = TimeZone.getTimeZone("UTC")
            val initial = Calendar.getInstance(utc).apply {
                clear(); set(state.year, state.month - 1, state.day)
            }.timeInMillis
            val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial, yearRange = 1900..2100)
            DatePickerDialog(
                onDismissRequest = { dialog = null },
                confirmButton = {
                    TextButton(onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            val c = Calendar.getInstance(utc).apply { timeInMillis = ms }
                            state.day = c.get(Calendar.DAY_OF_MONTH)
                            state.month = c.get(Calendar.MONTH) + 1
                            state.year = c.get(Calendar.YEAR)
                        }
                        dialog = null
                    }) { Text("OK", color = KundliColors.Gold) }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancel", color = KundliColors.TextDim) } },
                colors = DatePickerDefaults.colors(containerColor = Color(0xFF1B1710))
            ) {
                DatePicker(
                    pickerState,
                    colors = DatePickerDefaults.colors(
                        containerColor = Color(0xFF1B1710),
                        titleContentColor = KundliColors.TextDim, headlineContentColor = KundliColors.Text,
                        weekdayContentColor = KundliColors.TextDim, subheadContentColor = KundliColors.TextDim,
                        yearContentColor = KundliColors.Text, currentYearContentColor = KundliColors.Gold,
                        selectedYearContainerColor = KundliColors.Orange, selectedYearContentColor = Color.White,
                        dayContentColor = KundliColors.Text, selectedDayContainerColor = KundliColors.Orange,
                        selectedDayContentColor = Color.White, todayContentColor = KundliColors.Gold,
                        todayDateBorderColor = KundliColors.Gold,
                        navigationContentColor = KundliColors.Gold,
                    )
                )
            }
        }

        "time" -> {
            val tp = rememberTimePickerState(initialHour = state.hour, initialMinute = state.min, is24Hour = true)
            AlertDialog(
                onDismissRequest = { dialog = null },
                containerColor = Color(0xFF1B1710),
                confirmButton = {
                    TextButton(onClick = { state.hour = tp.hour; state.min = tp.minute; dialog = null }) {
                        Text("OK", color = KundliColors.Gold)
                    }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancel", color = KundliColors.TextDim) } },
                title = { Text("Time of birth", color = KundliColors.Text, fontFamily = KundliSerif) },
                text = {
                    TimePicker(
                        tp,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = KundliColors.CardStrong,
                            clockDialSelectedContentColor = Color.White,
                            clockDialUnselectedContentColor = KundliColors.Text,
                            selectorColor = KundliColors.Orange,
                            timeSelectorSelectedContainerColor = KundliColors.Orange.copy(alpha = 0.35f),
                            timeSelectorUnselectedContainerColor = KundliColors.CardStrong,
                            timeSelectorSelectedContentColor = KundliColors.Text,
                            timeSelectorUnselectedContentColor = KundliColors.Text,
                        )
                    )
                }
            )
        }

        "place" -> AlertDialog(
            onDismissRequest = { dialog = null },
            containerColor = Color(0xFF1B1710),
            confirmButton = {},
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("Close", color = KundliColors.TextDim) } },
            title = { Text("Place of birth", color = KundliColors.Text, fontFamily = KundliSerif) },
            text = {
                LazyColumn(Modifier.height(360.dp)) {
                    items(CITIES) { c ->
                        PlaceRow(c.name, selected = !state.custom && state.city == c) {
                            state.city = c; state.custom = false; dialog = null
                        }
                    }
                    item {
                        PlaceRow(CUSTOM_PLACE, selected = state.custom) { state.custom = true; dialog = null }
                    }
                }
            }
        )
    }
}

@Composable
private fun PlaceRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text,
        color = if (selected) KundliColors.Gold else KundliColors.Text,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        fontSize = 16.sp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp, horizontal = 4.dp)
    )
}
