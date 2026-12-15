package com.example.themekit.ui.home

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.themekit.R

/** Màu và chữ của màn Home, theo file Figma "Theme Pack". */
internal object HomeColors {
    val Pink = Color(0xFFFF4DC4)
    val Grey50 = Color(0xFFF3F4F6)
    val Grey100 = Color(0xFFDADDE4)
    val Grey300 = Color(0xFFAAB1C0)
    val Grey900 = Color(0xFF2C313C)
    val Gradient = Brush.horizontalGradient(listOf(Color(0xFFCF56FF), Color(0xFFFF6C9A)))
}

@OptIn(ExperimentalTextApi::class)
private fun fredoka(weight: Int) = Font(
    R.font.fredoka,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private val Fredoka = FontFamily(fredoka(400), fredoka(500), fredoka(600), fredoka(700))

internal object HomeText {
    private fun style(size: TextUnit, line: TextUnit, weight: FontWeight = FontWeight.Medium) =
        TextStyle(fontFamily = Fredoka, fontWeight = weight, fontSize = size, lineHeight = line)

    val Title = style(28.sp, 36.sp, FontWeight.Bold)
    val Body1 = style(16.sp, 22.sp)
    val Body2 = style(14.sp, 20.sp)
    val PopupTitle = style(20.sp, 28.sp, FontWeight.SemiBold)
    val PopupBody = style(16.sp, 22.sp, FontWeight.Normal)
    val Headline = style(18.sp, 24.sp)
}
