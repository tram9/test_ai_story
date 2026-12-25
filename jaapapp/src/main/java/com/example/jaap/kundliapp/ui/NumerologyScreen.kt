package com.example.jaap.kundliapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.kundliapp.data.ApiException
import com.example.jaap.kundliapp.data.NumerologyData
import com.example.jaap.kundliapp.data.fetchNumerology
import kotlinx.coroutines.launch

/** Numerology: tên + ngày sinh → số chủ đạo, số định mệnh, số tên và các gợi ý may mắn. */
@Composable
fun NumerologyScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val birth = remember { BirthState() }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var data by remember { mutableStateOf<NumerologyData?>(null) }

    val current = data
    if (current != null) {
        BackHandler { data = null }
        KundliScaffold("Your Numbers", onBack = { data = null }) { NumerologyResult(current) }
        return
    }

    KundliScaffold("Numerology", onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Your name and date of birth reveal your radical, destiny and name numbers.",
                color = KundliColors.TextDim, fontSize = 14.sp
            )
            GlassCard {
                // Numerology chỉ cần tên + ngày sinh.
                BirthForm(birth, showGender = false, showTime = false, showPlace = false)
            }
            error?.let { ErrorNote(it) }
            GoldButton("Reveal my numbers", loading = loading) {
                val (input, err) = birth.toInput(requireName = true)
                error = err
                if (input == null) return@GoldButton
                loading = true
                scope.launch {
                    try {
                        data = fetchNumerology(input)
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

@Composable
private fun NumerologyResult(d: NumerologyData) {
    val t = d.table
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GlassCard {
            Text(
                t.optString("name").ifBlank { d.input.name },
                color = KundliColors.Text, fontFamily = KundliSerif, fontSize = 22.sp, fontWeight = FontWeight.Bold
            )
            Text("Born ${d.input.dateText}", color = KundliColors.TextDim, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                NumberOrb(t.optInt("radical_number"), "Radical")
                NumberOrb(t.optInt("destiny_number"), "Destiny")
                NumberOrb(t.optInt("name_number"), "Name")
            }
            t.optString("radical_ruler").takeIf { it.isNotBlank() }?.let {
                Text(
                    "Ruling planet: $it", color = KundliColors.Gold, fontSize = 14.sp,
                    fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
        }

        GlassCard {
            SectionTitle("Your lucky elements")
            fun row(label: String, key: String) = t.optString(key).takeIf { it.isNotBlank() }?.let { label to it }
            listOfNotNull(
                row("Lucky colour", "fav_color"), row("Lucky days", "fav_day"),
                row("Lucky stone", "fav_stone"), row("Substitute stone", "fav_substone"),
                row("Metal", "fav_metal"), row("Deity", "fav_god"), row("Mantra", "fav_mantra"),
            ).forEach { (k, v) -> KeyValueRow(k, v) }
        }

        GlassCard {
            SectionTitle("Number compatibility")
            NumberGroup("Friendly", t.optString("friendly_num"), KundliColors.Good)
            NumberGroup("Neutral", t.optString("neutral_num"), KundliColors.Warn)
            NumberGroup("Avoid", t.optString("evil_num"), KundliColors.Bad, divider = false)
        }

        d.reports.forEach { (title, text) ->
            GlassCard {
                SectionTitle(title)
                Text(text, color = KundliColors.Text.copy(alpha = 0.92f), fontSize = 15.sp, lineHeight = 23.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun NumberOrb(number: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFFF9A2E), Color(0xFFB84A00))))
                .border(BorderStroke(2.dp, KundliColors.Gold), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(number.toString(), color = Color.White, fontFamily = KundliSerif, fontSize = 38.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = KundliColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun NumberGroup(label: String, csv: String, color: Color, divider: Boolean = true) {
    val nums = csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    if (nums.isEmpty()) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = KundliColors.TextDim, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            nums.forEach { n ->
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(color.copy(alpha = 0.18f))
                        .border(BorderStroke(1.dp, color), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text(n, color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            }
        }
    }
    if (divider) HorizontalDivider(color = KundliColors.CardBorder.copy(alpha = 0.15f))
}
