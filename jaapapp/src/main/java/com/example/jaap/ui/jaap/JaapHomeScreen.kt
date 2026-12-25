package com.example.jaap.ui.jaap

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jaap.R
import com.example.jaap.data.jaap.JaapStats
import com.example.jaap.data.jaap.Mantra
import com.example.jaap.ui.theme.AppColors
import org.koin.compose.viewmodel.koinViewModel

/** Tab Jaap: ba số thống kê và danh sách mantra. */
@Composable
fun JaapHomeScreen(
    onOpenMantra: (Mantra) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: JaapHomeViewModel = koinViewModel(),
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize().background(AppColors.Background).statusBarsPadding()) {
        Text(
            stringResource(R.string.jaap_title),
            color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
        )
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item { StatsBanner(stats) }
            item { Box(Modifier.size(4.dp)) }
            items(viewModel.mantras, key = { it.id }) { mantra ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppColors.Card)
                        .clickable { onOpenMantra(mantra) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MantraCover(mantra, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                    Text(mantra.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(AppColors.AccentGradient),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

/** Dải thống kê: Today / Total Jaap (ở giữa, to hơn) / Day streak. */
@Composable
private fun StatsBanner(stats: JaapStats) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF2A1458), Color(0xFF3F1A72), Color(0xFF2A1458))))
            .border(1.5.dp, Brush.horizontalGradient(listOf(Color(0xFFFF6CD0), Color(0xFFFFB340), Color(0xFFB45CFF))), RoundedCornerShape(24.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Stat(stats.today, stringResource(R.string.jaap_today), 64.dp, listOf(Color(0xFFFFB340), Color(0xFFFF6C3A)))
        Stat(stats.total, stringResource(R.string.jaap_total), 76.dp, listOf(Color(0xFFB45CFF), Color(0xFF4DA3FF)))
        Stat(stats.streak, stringResource(R.string.jaap_streak), 64.dp, listOf(Color(0xFFFF6CD0), Color(0xFFB45CFF)))
    }
}

@Composable
private fun Stat(value: Int, label: String, size: Dp, ring: List<Color>) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 4.dp.toPx()
                drawCircle(Color.Black.copy(alpha = 0.35f))
                drawArc(
                    brush = Brush.sweepGradient(ring + ring.first()),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(this.size.width - stroke, this.size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            Text(value.toString(), color = Color.White, fontSize = if (size > 70.dp) 26.sp else 22.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}
