package com.example.themekit.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.createBitmap

/** Vị trí câu trích theo `widgetLayout` của server, để chữ né hình vẽ trên nền. */
enum class QuoteStyle {
    /** Canh trái, giữa theo chiều dọc. */
    LEFT,
    /** Nửa bên phải, chừa hình ở bên trái. */
    SIDE,
    CENTER;

    companion object {
        fun of(layout: Int?): QuoteStyle = when (layout) {
            1 -> LEFT
            2 -> SIDE
            else -> CENTER
        }
    }
}

/** Câu trích in trên widget "Daily Quote". */
data class Quote(val text: String, val style: QuoteStyle)

/**
 * Vẽ câu trích ra ảnh trong suốt đúng tỉ lệ widget. Vẽ ảnh vì RemoteViews không đặt được font
 * lúc chạy; app và widget dùng chung ảnh này nên xem trước giống widget thật.
 */
object QuoteArt {

    fun draw(context: Context, quote: Quote, size: WidgetSize, color: Int, font: WidgetFont): Bitmap {
        val width = if (size == WidgetSize.SMALL) 480 else 840
        val height = (width / size.aspect).toInt()
        val bitmap = createBitmap(width, height)
        val box = boxOf(quote.style, size).let {
            RectF(it.left * width, it.top * height, it.right * width, it.bottom * height)
        }
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            typeface = font.typeface(context)
        }
        val alignment =
            if (quote.style == QuoteStyle.LEFT) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER
        // Server ngắt dòng cho một cỡ cố định; bỏ đi để tự xuống dòng theo ô.
        val text = quote.text.replace(Regex("\\s+"), " ").trim()
        val longestWord = text.split(' ').maxBy { paint.measureText(it) }

        // Thu nhỏ chữ dần tới khi cả câu nằm gọn trong ô.
        var textSize = width * (if (size == WidgetSize.SMALL) 0.095f else 0.062f)
        var layout: StaticLayout
        while (true) {
            paint.textSize = textSize
            layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, box.width().toInt())
                .setAlignment(alignment)
                .build()
            val fits = layout.height <= box.height() && paint.measureText(longestWord) <= box.width()
            if (fits || textSize <= MIN_TEXT_PX) break
            textSize -= 2f
        }

        Canvas(bitmap).apply {
            translate(box.left, box.top + (box.height() - layout.height) / 2f)
            layout.draw(this)
        }
        return bitmap
    }

    /** Ô chữ theo tỉ lệ chiều rộng / cao của widget. */
    private fun boxOf(style: QuoteStyle, size: WidgetSize): RectF = when (style) {
        QuoteStyle.LEFT -> RectF(0.1f, 0.15f, 0.92f, 0.85f)
        QuoteStyle.SIDE ->
            if (size == WidgetSize.MEDIUM) RectF(0.48f, 0.12f, 0.94f, 0.88f) else RectF(0.36f, 0.2f, 0.94f, 0.76f)
        QuoteStyle.CENTER -> RectF(0.1f, 0.18f, 0.9f, 0.84f)
    }

    private const val MIN_TEXT_PX = 18f
}
