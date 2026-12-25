package com.example.jaap.ui.jaap

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.jaap.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/*
 * Số đo lấy từ thiết kế Figma "Jaap play" (khung mandala 300x300 dp, hạt nằm trên đường thẳng đứng qua tâm).
 * Bảy hạt hiện ra, hạt giữa lớn nhất. Hai phần tử ở hai đầu là chỗ hạt mới vào / hạt cũ ra khi dải trượt.
 *   khe:        vào   1    2    3    4(giữa)  5    6    7    ra
 */
private const val DESIGN_SIZE = 300f
private val SlotY = floatArrayOf(-162f, -126f, -90f, -48f, 0f, 48f, 90f, 126f, 162f)
private val SlotSize = floatArrayOf(20f, 28f, 36f, 40f, 48f, 40f, 36f, 28f, 20f)
private val SlotAlpha = floatArrayOf(0f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 0f)

/**
 * Mandala + dải hạt mala (ảnh từ thiết kế). Mỗi lần **chạm** là đếm 1: dải hạt trượt xuống một hạt
 * (hạt mới vào ở trên, hạt cũ ra ở dưới) và mandala xoay thêm vài độ. Auto của ViewModel đổi [count]
 * cũng chạy cùng ảnh động đó. [onTap] được gọi đúng một lần cho mỗi lần chạm. Khung vẽ nên là hình vuông.
 */
@Composable
internal fun MalaWheel(count: Int, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val mandala = ImageBitmap.imageResource(R.drawable.mala_mandala)
    val bead = ImageBitmap.imageResource(R.drawable.mala_bead)

    // Độ trượt của dải hạt (0..1 hạt) và góc xoay của mandala, đổi theo ảnh động mỗi lần đếm.
    var shift by remember { mutableFloatStateOf(0f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val currentOnTap by rememberUpdatedState(onTap)
    val currentCount by rememberUpdatedState(count)
    var animation by remember { mutableStateOf<Job?>(null) }
    // Số đếm do chính cú chạm gây ra đã tự lo ảnh động -> LaunchedEffect bên dưới bỏ qua, chỉ chạy cho Auto.
    var skipFor by remember { mutableIntStateOf(-1) }

    fun launchAnim(block: suspend CoroutineScope.() -> Unit) {
        animation?.cancel()
        animation = scope.launch { block() }
    }

    suspend fun slideOneBead() {
        animate(shift, 1f, animationSpec = tween(180, easing = LinearEasing)) { v, _ -> shift = v }
        shift = 0f
    }

    suspend fun spin(degrees: Float) {
        animate(rotation, rotation + degrees, animationSpec = tween(320)) { v, _ -> rotation = v }
    }

    LaunchedEffect(count) {
        if (count == skipFor) return@LaunchedEffect
        launchAnim {
            launch { spin(6f) }
            slideOneBead()
        }
    }

    Canvas(
        modifier
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                skipFor = currentCount + 1
                currentOnTap()
                launchAnim {
                    launch { spin(6f) }
                    slideOneBead()
                }
            },
    ) {
        val side = size.minDimension
        val c = center
        rotate(rotation, pivot = c) { drawFitted(mandala, c, side) }
        drawBeads(bead, c, side / DESIGN_SIZE, shift)
    }
}

/** Vẽ [image] vuông, cạnh [side] px, tâm tại [c]. */
private fun DrawScope.drawFitted(image: ImageBitmap, c: Offset, side: Float, alpha: Float = 1f) {
    val s = side.roundToInt().coerceAtLeast(1)
    drawImage(
        image,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset((c.x - side / 2f).roundToInt(), (c.y - side / 2f).roundToInt()),
        dstSize = IntSize(s, s),
        alpha = alpha,
        filterQuality = FilterQuality.High,
    )
}

/**
 * Dải hạt: mỗi hạt đang ở khe i thì được nội suy sang khe i+1 theo [shift] (vị trí, cỡ, độ mờ),
 * nên ở shift = 1 hình giống hệt shift = 0 và có thể nối vòng liên tục.
 */
private fun DrawScope.drawBeads(bead: ImageBitmap, c: Offset, scale: Float, shift: Float) {
    for (i in 0 until SlotY.size - 1) {
        val size = lerp(SlotSize[i], SlotSize[i + 1], shift) * scale
        val alpha = lerp(SlotAlpha[i], SlotAlpha[i + 1], shift)
        if (alpha <= 0.01f) continue
        val p = Offset(c.x, c.y + lerp(SlotY[i], SlotY[i + 1], shift) * scale)
        // Quầng sáng cam mờ quanh hạt, như trong thiết kế.
        drawCircle(
            Brush.radialGradient(listOf(Color(0x55FF8A00).copy(alpha = 0.33f * alpha), Color.Transparent), center = p, radius = size * 0.85f),
            radius = size * 0.85f, center = p,
        )
        drawFitted(bead, p, size, alpha)
    }
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
