package com.example.themekit.ui.diy

import android.graphics.Bitmap
import android.graphics.Color.HSVToColor
import android.graphics.Color.colorToHSV
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.themekit.R
import com.example.themekit.ui.common.GradientButton
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Bảng màu: vòng màu (sắc độ và độ đậm), thanh độ sáng, thanh độ trong. */
@Composable
internal fun ColorPickerDialog(title: String, initial: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val hsv = remember { FloatArray(3).also { colorToHSV(initial, it) } }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var saturation by remember { mutableFloatStateOf(hsv[1]) }
    var brightness by remember { mutableFloatStateOf(hsv[2]) }
    var opacity by remember { mutableFloatStateOf((initial ushr 24) / 255f) }

    val full = Color(HSVToColor(floatArrayOf(hue, saturation, 1f)))
    val solid = Color(HSVToColor(floatArrayOf(hue, saturation, brightness)))

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(16.dp).width(328.dp).background(Color.White, RoundedCornerShape(21.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = HomeText.PopupTitle, color = Color(0xFF2E2726))
            Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorWheel(hue, saturation, solid) { h, s ->
                    hue = h
                    saturation = s
                    // Đang đen mà chạm vòng màu thì tăng sáng, nếu không chọn màu nào cũng vẫn đen.
                    if (brightness < 0.2f) brightness = 1f
                }
                Track(brightness, Brush.horizontalGradient(listOf(Color.Black, full)), solid) { brightness = it }
                Track(
                    opacity,
                    Brush.horizontalGradient(listOf(solid.copy(alpha = 0f), solid)),
                    solid.copy(alpha = opacity),
                ) { opacity = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(HomeColors.Grey50)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.cancel), style = HomeText.Headline, color = Color(0xFF3F4655))
                }
                GradientButton(
                    stringResource(R.string.diy_save),
                    { onSave(solid.copy(alpha = opacity).toArgbInt()) },
                    Modifier.weight(1f),
                    textStyle = HomeText.Headline,
                )
            }
        }
    }
}

private fun Color.toArgbInt(): Int = android.graphics.Color.argb(
    (alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt(),
)

/** Đỏ ở đỉnh, sắc độ tăng theo chiều kim đồng hồ; càng ra mép càng đậm. */
@Composable
private fun ColorWheel(hue: Float, saturation: Float, color: Color, onChange: (Float, Float) -> Unit) {
    val wheel = remember { wheelBitmap(512).asImageBitmap() }
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(1f).pointerDrag { position, width, height ->
            val radius = min(width, height) / 2f
            val dx = position.x - width / 2f
            val dy = position.y - height / 2f
            val angle = atan2(dy, dx) * 180f / PI.toFloat()
            onChange((angle + 90f + 360f) % 360f, (hypot(dx, dy) / radius).coerceAtMost(1f))
        },
    ) {
        val radius = size.minDimension / 2f
        val side = (radius * 2).toInt()
        drawImage(
            wheel,
            dstOffset = IntOffset((center.x - radius).toInt(), (center.y - radius).toInt()),
            dstSize = IntSize(side, side),
        )
        val angle = (hue - 90f) * PI.toFloat() / 180f
        val at = center + Offset(cos(angle), sin(angle)) * (saturation * radius)
        thumb(at, 14.dp.toPx(), color)
    }
}

/** Vẽ sẵn bằng bộ vẽ phần mềm: vòng quét trên GPU có thể để lại một đường kẻ ngang giữa. */
private fun wheelBitmap(size: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val half = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Vòng quét bắt đầu ở hướng 3 giờ, tức là sắc độ 90°.
    val hues = IntArray(7) { HSVToColor(floatArrayOf((it * 60 + 90) % 360f, 1f, 1f)) }
    paint.shader = SweepGradient(half, half, hues, null)
    canvas.drawCircle(half, half, half, paint)
    paint.shader = RadialGradient(half, half, half, -1, 0x00FFFFFF, Shader.TileMode.CLAMP)
    canvas.drawCircle(half, half, half, paint)
    return bitmap
}

@Composable
private fun Track(value: Float, brush: Brush, thumbColor: Color, onChange: (Float) -> Unit) {
    Canvas(
        Modifier.fillMaxWidth().height(32.dp).pointerDrag { position, width, _ ->
            onChange((position.x / width).coerceIn(0f, 1f))
        },
    ) {
        val thumb = 12.dp.toPx()
        drawLine(
            brush,
            Offset(0f, center.y),
            Offset(size.width, center.y),
            strokeWidth = 8.dp.toPx(),
            cap = StrokeCap.Round,
        )
        thumb(Offset((value * size.width).coerceIn(thumb, size.width - thumb), center.y), thumb, thumbColor)
    }
}

private fun DrawScope.thumb(at: Offset, radius: Float, color: Color) {
    drawCircle(Color.Black.copy(alpha = 0.15f), radius + 1.dp.toPx(), at)
    drawCircle(color, radius, at)
    drawCircle(Color.White, radius - 1.dp.toPx(), at, style = Stroke(2.dp.toPx()))
}

/** Chạm hoặc kéo: báo vị trí ngón tay cùng cỡ của vùng. */
@Composable
private fun Modifier.pointerDrag(onPosition: (Offset, Float, Float) -> Unit): Modifier {
    val latest = rememberUpdatedState(onPosition)
    return pointerInput(Unit) {
        awaitEachGesture {
            var change = awaitFirstDown()
            while (change.pressed) {
                latest.value(change.position, size.width.toFloat(), size.height.toFloat())
                change.consume()
                change = awaitPointerEvent().changes.firstOrNull { it.id == change.id } ?: break
            }
        }
    }
}
