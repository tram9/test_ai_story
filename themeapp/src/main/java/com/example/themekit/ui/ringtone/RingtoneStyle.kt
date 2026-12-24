package com.example.themekit.ui.ringtone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.themekit.data.ringtone.Ringtone

/** Màu của mục Ringtone: nền gần đen, nhấn cam (theo file thiết kế). */
internal object RingtoneColors {
    val Background = Color(0xFF0A0A0A)
    val Card = Color(0xFF161412)
    val Accent = Color(0xFFFF8A00)
    val AccentSoft = Color(0xFFFFB340)
    val AccentGradient = Brush.linearGradient(listOf(Accent, AccentSoft))
    val TextPrimary = Color.White
    val TextSecondary = Color(0xFF9A9A9A)
    val AccentDim = Color(0x33FF8A00)
}

/** Ảnh bìa dựng bằng gradient của bài (demo chưa có ảnh từ server). */
@Composable
internal fun RingtoneCover(ringtone: Ringtone, iconSize: Dp = 72.dp, modifier: Modifier = Modifier) {
    val (from, to) = ringtone.coverColors
    Box(
        modifier.background(Brush.linearGradient(listOf(Color(from), Color(to)))),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(iconSize * 1.7f).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)))
        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(iconSize))
    }
}

internal fun formatTime(ms: Int): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(total / 60, total % 60)
}
