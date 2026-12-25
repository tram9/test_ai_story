package com.example.jaap.kundliapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.kundliapp.data.ApiException
import com.example.jaap.kundliapp.data.DoshaInfo
import com.example.jaap.kundliapp.data.Koota
import com.example.jaap.kundliapp.data.MatchData
import com.example.jaap.kundliapp.data.fetchMatch
import kotlinx.coroutines.launch

/** Match Making: nhập 2 người (Boy / Girl) → điểm Ashtakoot 36 + các dosha. */
@Composable
fun MatchScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val boy = remember { BirthState(male = true) }
    val girl = remember { BirthState(male = false, day = 3, month = 2, year = 1992, hour = 8, min = 0) }
    var side by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var data by remember { mutableStateOf<MatchData?>(null) }

    val current = data
    if (current != null) {
        BackHandler { data = null }
        KundliScaffold("Match Result", onBack = { data = null }) { MatchResult(current) }
        return
    }

    KundliScaffold("Match Making", onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Compare two birth charts with the 36-point Ashtakoot Guna Milan.",
                color = KundliColors.TextDim, fontSize = 14.sp
            )
            PillTabs(listOf("Boy", "Girl"), side, { side = it })
            GlassCard {
                if (side == 0) BirthForm(boy, showGender = false, nameLabel = "Boy's name")
                else BirthForm(girl, showGender = false, nameLabel = "Girl's name")
            }
            error?.let { ErrorNote(it) }
            GoldButton("Match Kundli", loading = loading) {
                val (b, e1) = boy.toInput(requireName = false, fallbackName = "Boy")
                val (g, e2) = girl.toInput(requireName = false, fallbackName = "Girl")
                error = e1?.let { "Boy: $it" } ?: e2?.let { "Girl: $it" }
                if (b == null || g == null) {
                    if (e1 != null) side = 0 else side = 1
                    return@GoldButton
                }
                loading = true
                scope.launch {
                    try {
                        data = fetchMatch(b, g)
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

private fun verdict(total: Double, max: Double): Pair<String, Color> {
    val pct = if (max <= 0) 0.0 else total / max
    return when {
        pct >= 0.90 -> "Excellent match" to KundliColors.Good
        pct >= 0.70 -> "Very good match" to KundliColors.Good
        pct >= 0.50 -> "Average match" to KundliColors.Warn
        else -> "Low match" to KundliColors.Bad
    }
}

private fun pts(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else "%.1f".format(v)

@Composable
private fun MatchResult(d: MatchData) {
    val (label, color) = verdict(d.total, d.max)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(d.boy.name, color = KundliColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text("♥", color = KundliColors.Orange, fontSize = 18.sp)
                Text(d.girl.name, color = KundliColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
            ScoreGauge(d.total, d.max, Modifier.align(Alignment.CenterHorizontally))
            Text(
                label, color = color, fontFamily = KundliSerif, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Minimum recommended: ${pts(d.minRequired)} / ${pts(d.max)}",
                color = KundliColors.TextDim, fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (d.conclusion.isNotBlank()) {
            GlassCard {
                SectionTitle("Conclusion")
                Text(d.conclusion, color = KundliColors.Text.copy(alpha = 0.92f), fontSize = 15.sp, lineHeight = 23.sp)
                d.overall?.let {
                    HorizontalDivider(color = KundliColors.CardBorder.copy(alpha = 0.2f))
                    Text(it, color = KundliColors.TextDim, fontSize = 14.sp, lineHeight = 21.sp)
                }
            }
        }

        GlassCard {
            SectionTitle("Guna Milan (8 Kootas)")
            d.koots.forEachIndexed { i, k ->
                KootaRow(k)
                if (i < d.koots.lastIndex) HorizontalDivider(color = KundliColors.CardBorder.copy(alpha = 0.15f))
            }
        }

        if (d.doshas.isNotEmpty()) {
            GlassCard {
                SectionTitle("Dosha check")
                d.doshas.forEach { DoshaRow(it) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ScoreGauge(total: Double, max: Double, modifier: Modifier = Modifier) {
    val fraction = if (max <= 0) 0f else (total / max).toFloat().coerceIn(0f, 1f)
    Box(modifier.size(190.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                Color(0x26FFFFFF), 135f, 270f, false, Offset(inset, inset), arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                Brush.sweepGradient(listOf(KundliColors.Orange, KundliColors.Gold, KundliColors.Orange)),
                135f, 270f * fraction, false, Offset(inset, inset), arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(pts(total), color = Color.White, fontFamily = KundliSerif, fontSize = 48.sp, fontWeight = FontWeight.Bold)
            Text("out of ${pts(max)}", color = KundliColors.TextDim, fontSize = 13.sp)
        }
    }
}

private val KOOTA_TITLE = mapOf(
    "varna" to "Varna", "vashya" to "Vashya", "tara" to "Tara", "yoni" to "Yoni",
    "maitri" to "Graha Maitri", "gan" to "Gana", "bhakut" to "Bhakoot", "nadi" to "Nadi",
)

@Composable
private fun KootaRow(k: Koota) {
    val frac = if (k.maxPoints <= 0) 0f else (k.points / k.maxPoints).toFloat().coerceIn(0f, 1f)
    val bar = when {
        frac >= 0.7f -> KundliColors.Good
        frac >= 0.3f -> KundliColors.Warn
        else -> KundliColors.Bad
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                KOOTA_TITLE[k.key] ?: k.key.replaceFirstChar { it.uppercase() },
                color = KundliColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
            )
            Text("${pts(k.points)} / ${pts(k.maxPoints)}", color = bar, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x26FFFFFF))) {
            Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(bar))
        }
        Text(k.description, color = KundliColors.TextDim, fontSize = 12.sp)
        Text("${k.boyAttr}  ·  ${k.girlAttr}", color = KundliColors.GoldSoft, fontSize = 12.sp)
    }
}

@Composable
private fun DoshaRow(info: DoshaInfo) {
    val (text, color) = when (info.present) {
        true -> "Present" to KundliColors.Bad
        false -> "None" to KundliColors.Good
        null -> "—" to KundliColors.TextDim
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(info.label, color = KundliColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            info.note?.let { Text(it, color = KundliColors.TextDim, fontSize = 12.sp) }
        }
        Text(
            text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(color.copy(alpha = 0.15f))
                .border(BorderStroke(1.dp, color.copy(alpha = 0.6f)), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}
