package com.example.themekit.data.diy

import android.graphics.Bitmap
import android.graphics.Color
import com.example.themekit.widget.DateStyle

// ---------------------------------------------------------------------------------------------
// DIY Widget / DIY Photo Wall: một "tấm canvas" gồm nền + các phần tử kéo thả được
// ---------------------------------------------------------------------------------------------

enum class ElementKind { TEXT, STICKER }

/**
 * Một phần tử trên canvas. Toạ độ và cỡ lưu theo TỈ LỆ của canvas, nên cùng một thiết kế
 * vẽ ra đúng bố cục ở mọi độ phân giải (preview trên màn hình và ảnh xuất cuối cùng).
 */
data class DiyElement(
    val id: Long,
    val kind: ElementKind,
    val text: String,
    val color: Int = Color.WHITE,
    /** Tâm phần tử, 0..1 theo chiều rộng / chiều cao canvas. */
    val cx: Float = 0.5f,
    val cy: Float = 0.5f,
    /** Cỡ chữ = size × chiều rộng canvas. */
    val size: Float = 0.12f,
    /** Góc xoay, độ. */
    val rotation: Float = 0f,
)

data class DiyDesign(
    val background: Int = 0xFF7C4DFF.toInt(),
    val background2: Int? = 0xFFFF6E9C.toInt(),
    /** Ảnh nền (center-crop). Khi có ảnh thì màu nền bị che. */
    val photo: Bitmap? = null,
    val elements: List<DiyElement> = emptyList(),
)

/** Kiểu hiển thị của widget tự tạo; [dateStyle] null = đồng hồ kim. */
enum class DiyWidgetStyle(val dateStyle: DateStyle?) {
    TIME_CENTER(DateStyle.CENTER),
    TIME_SIDE(DateStyle.SIDE),
    CALENDAR(DateStyle.CALENDAR),
    BIG_DAY(DateStyle.BIG_DAY),
    ANALOG(null),
}
