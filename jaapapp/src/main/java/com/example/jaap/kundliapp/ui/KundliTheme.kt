package com.example.jaap.kundliapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/** Bảng màu nền tối + vàng cam của giao diện Kundli (theo mockup India Palm). */
object KundliColors {
    val Bg = Color(0xFF09090E)
    val BgGlow = Color(0xFF1C1108)
    val Gold = Color(0xFFFFB547)
    val GoldSoft = Color(0xFFE9B96E)
    val Orange = Color(0xFFFF7A00)
    val OrangeLight = Color(0xFFFFA63D)
    val Text = Color(0xFFFFFFFF)
    val TextDim = Color(0xFFB9AFA3)
    val Card = Color(0x14FFFFFF)
    val CardStrong = Color(0x26FFFFFF)
    val CardBorder = Color(0x33FFB547)
    val Good = Color(0xFF6FD08C)
    val Bad = Color(0xFFFF6B5E)
    val Warn = Color(0xFFFFC857)

    val ButtonBrush = Brush.horizontalGradient(listOf(Orange, OrangeLight))
    val TitleBrush = Brush.horizontalGradient(listOf(Orange, Gold))
}

/** Font serif cho tiêu đề (giống chữ "India Palm" trong mockup). */
val KundliSerif = FontFamily.Serif

val KundliTitleStyle = TextStyle(
    fontFamily = KundliSerif, fontWeight = FontWeight.Bold, fontSize = 32.sp,
    brush = KundliColors.TitleBrush
)

/** Nền tối có quầng sáng cam ở trên và các ngôi sao nhỏ cố định. */
@Composable
fun StarBackground(modifier: Modifier = Modifier.fillMaxSize()) {
    val stars = remember {
        val r = Random(11)
        List(80) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) }
    }
    Box(modifier.background(Brush.verticalGradient(listOf(KundliColors.BgGlow, KundliColors.Bg, KundliColors.Bg)))) {
        Canvas(Modifier.fillMaxSize()) {
            stars.forEach { (x, y, k) ->
                drawCircle(
                    Color.White.copy(alpha = 0.10f + 0.35f * k),
                    radius = (0.6f + 1.4f * k) * density,
                    center = Offset(x * size.width, y * size.height)
                )
            }
        }
    }
}
