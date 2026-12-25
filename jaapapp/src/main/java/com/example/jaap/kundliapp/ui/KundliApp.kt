package com.example.jaap.kundliapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.jaap.R
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Điểm vào app Kundli: màn chủ (bánh xe hoàng đạo) + 3 tính năng Kundli / Numerology / Match Making. */
@Composable
fun KundliApp(modifier: Modifier = Modifier) {
    var route by rememberSaveable { mutableStateOf("home") }
    Box(modifier.fillMaxSize().background(KundliColors.Bg)) {
        when (route) {
            "kundli" -> { BackHandler { route = "home" }; KundliScreen { route = "home" } }
            "numerology" -> { BackHandler { route = "home" }; NumerologyScreen { route = "home" } }
            "match" -> { BackHandler { route = "home" }; MatchScreen { route = "home" } }
            else -> KundliHome { route = it }
        }
    }
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning,"
    in 12..17 -> "Good afternoon,"
    else -> "Good evening,"
}

@Composable
private fun KundliHome(onOpen: (String) -> Unit) {
    Box(Modifier.fillMaxSize()) {
        StarBackground()
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text("India Palm", style = KundliTitleStyle)
            Text(greeting(), color = KundliColors.Text, fontSize = 15.sp)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                ZodiacHub(onOpen)
            }
        }
    }
}

/**
 * Bánh xe hoàng đạo (Lottie) ở giữa, 3 tính năng xếp trên vòng tròn:
 * Kundli (trái-trên), Numerology (phải-trên), Match Making (dưới).
 */
@Composable
private fun ZodiacHub(onOpen: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val box: Dp = min(maxWidth.value, 360f).dp
        val ringRadius = box * 0.40f
        val wheel = box * 0.56f
        val node = 64.dp

        val infinite = rememberInfiniteTransition(label = "float")
        val bob by infinite.animateFloat(
            -3f, 3f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "bob"
        )

        Box(Modifier.size(box), contentAlignment = Alignment.Center) {
            // Vòng tròn mảnh + 3 chấm nhỏ
            Canvas(Modifier.size(box)) {
                val c = Offset(size.width / 2, size.height / 2)
                val r = ringRadius.toPx()
                drawCircle(KundliColors.Gold.copy(alpha = 0.35f), r, c, style = Stroke(1.dp.toPx()))
                listOf(270.0, 20.0, 160.0).forEach { deg ->
                    val a = Math.toRadians(deg)
                    drawCircle(
                        KundliColors.Gold, 3.dp.toPx(),
                        Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
                    )
                }
            }

            // Quầng sáng + Lottie
            Box(
                Modifier
                    .size(wheel * 1.25f)
                    .background(
                        Brush.radialGradient(listOf(KundliColors.Orange.copy(alpha = 0.30f), Color.Transparent)),
                        CircleShape
                    )
            )
            val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.zodiac_wheel))
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier.size(wheel)
            )

            HubNode("Kundli", angle = 210.0, radius = ringRadius, node = node, bob = bob) { onOpen("kundli") }
            HubNode("Numerology", angle = 330.0, radius = ringRadius, node = node, bob = -bob) { onOpen("numerology") }
            HubNode("Match Making", angle = 90.0, radius = ringRadius, node = node, bob = bob) { onOpen("match") }
        }
    }
}

@Composable
private fun HubNode(
    label: String, angle: Double, radius: Dp, node: Dp, bob: Float, onClick: () -> Unit
) {
    val a = Math.toRadians(angle)
    val dx = radius * cos(a).toFloat()
    // +13dp: bù nửa chiều cao nhãn để tâm biểu tượng nằm đúng trên vòng tròn
    val dy = radius * sin(a).toFloat() + 13.dp + bob.dp
    Column(
        Modifier
            .offset(dx, dy)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(node)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF3A1E06), Color(0xFF150C05))))
                .border(BorderStroke(1.5.dp, KundliColors.Gold), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            when (label) {
                "Kundli" -> Icon(Icons.Filled.AutoStories, null, tint = KundliColors.Gold, modifier = Modifier.size(32.dp))
                "Match Making" -> Icon(Icons.Filled.Favorite, null, tint = KundliColors.Orange, modifier = Modifier.size(34.dp))
                else -> Box(
                    Modifier.size(38.dp).clip(CircleShape).background(KundliColors.ButtonBrush),
                    contentAlignment = Alignment.Center
                ) { Text("3", color = Color.White, fontFamily = KundliSerif, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            }
        }
        Text(
            label, color = KundliColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 6.dp)
        )
    }
}
