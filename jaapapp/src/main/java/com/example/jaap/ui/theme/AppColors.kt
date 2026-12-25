package com.example.jaap.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Màu chung của app: nền gần đen, nhấn cam (theo file thiết kế). */
internal object AppColors {
    val Background = Color(0xFF0A0A0A)
    val Card = Color(0xFF161412)
    val Accent = Color(0xFFFF8A00)
    val AccentSoft = Color(0xFFFFB340)
    val AccentGradient = Brush.linearGradient(listOf(Accent, AccentSoft))
    val TextPrimary = Color.White
    val TextSecondary = Color(0xFF9A9A9A)
    val AccentDim = Color(0x33FF8A00)
}
