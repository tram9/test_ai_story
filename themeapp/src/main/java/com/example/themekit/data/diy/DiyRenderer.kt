package com.example.themekit.data.diy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Vẽ mọi thứ của phần DIY bằng android.graphics.Canvas. Cùng một hàm được dùng cho preview
 * trong Compose (qua nativeCanvas) và cho ảnh xuất ra (icon / widget / hình nền), nên thứ
 * người dùng thấy khi chỉnh chính là thứ được áp dụng.
 */
object DiyRenderer {

    // ----------------------------------------------------------------------------- canvas

    /** Vẽ [design] lên [canvas] kích thước [w]×[h]; [selectedId] được đóng khung nét đứt. */
    fun renderDesign(canvas: Canvas, w: Float, h: Float, design: DiyDesign, selectedId: Long? = null) {
        val rect = RectF(0f, 0f, w, h)
        val photo = design.photo
        if (photo != null) {
            drawCenterCrop(canvas, photo, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawRect(rect, Paint().apply { fill(design.background, design.background2, w, h) })
        }

        for (e in design.elements) {
            val paint = elementPaint(e, w)
            val lines = e.text.split('\n')
            val spacing = paint.fontSpacing
            val fm = paint.fontMetrics
            canvas.save()
            canvas.translate(e.cx * w, e.cy * h)
            canvas.rotate(e.rotation)
            var y = -spacing * lines.size / 2f - fm.ascent
            for (line in lines) {
                canvas.drawText(line, 0f, y, paint)
                y += spacing
            }
            if (e.id == selectedId) {
                val (hx, hy) = halfExtents(e, w)
                val pad = w * 0.02f
                val frame = RectF(-hx - pad, -hy - pad, hx + pad, hy + pad)
                val stroke = w * 0.006f
                canvas.drawRect(frame, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = stroke * 2.2f; color = 0x55000000
                })
                canvas.drawRect(frame, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = stroke; color = 0xFFFFFFFF.toInt()
                    pathEffect = DashPathEffect(floatArrayOf(w * 0.025f, w * 0.015f), 0f)
                })
            }
            canvas.restore()
        }
    }

    /** Xuất [design] thành ảnh [w]×[h] (không có khung chọn). */
    fun export(design: DiyDesign, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        renderDesign(Canvas(bmp), w.toFloat(), h.toFloat(), design, selectedId = null)
        return bmp
    }

    /** Phần tử trên cùng nằm dưới điểm ([x], [y]) — tính cả góc xoay. */
    fun hitTest(design: DiyDesign, x: Float, y: Float, w: Float, h: Float): Long? {
        for (e in design.elements.asReversed()) {
            val dx = x - e.cx * w
            val dy = y - e.cy * h
            val rad = Math.toRadians(-e.rotation.toDouble())
            val lx = (dx * cos(rad) - dy * sin(rad)).toFloat()
            val ly = (dx * sin(rad) + dy * cos(rad)).toFloat()
            val (hx, hy) = halfExtents(e, w)
            val pad = w * 0.04f
            if (abs(lx) <= hx + pad && abs(ly) <= hy + pad) return e.id
        }
        return null
    }

    private fun halfExtents(e: DiyElement, w: Float): Pair<Float, Float> {
        val p = elementPaint(e, w)
        val lines = e.text.split('\n')
        val lineW = lines.maxOf { p.measureText(it) }
        return lineW / 2f to p.fontSpacing * lines.size / 2f
    }

    private fun elementPaint(e: DiyElement, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = e.size * w
        textAlign = Paint.Align.CENTER
        color = e.color
        if (e.kind == ElementKind.TEXT) {
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(textSize * 0.08f, 0f, textSize * 0.03f, 0x66000000)
        }
    }

    // ----------------------------------------------------------------------------- helpers

    private fun Paint.fill(c1: Int, c2: Int?, w: Float, h: Float) {
        if (c2 == null) {
            color = c1
        } else {
            shader = LinearGradient(0f, 0f, w, h, c1, c2, Shader.TileMode.CLAMP)
        }
    }

    private fun drawCenterCrop(canvas: Canvas, bmp: Bitmap, dst: RectF, paint: Paint) {
        val scale = max(dst.width() / bmp.width, dst.height() / bmp.height)
        val sw = dst.width() / scale
        val sh = dst.height() / scale
        val sx = (bmp.width - sw) / 2f
        val sy = (bmp.height - sh) / 2f
        canvas.drawBitmap(bmp, Rect(sx.toInt(), sy.toInt(), (sx + sw).toInt(), (sy + sh).toInt()), dst, paint)
    }
}

object DiyBitmaps {

    /** Đọc ảnh người dùng chọn, giảm cỡ để cạnh dài nhất ≤ [maxDim]. Trả null nếu lỗi. */
    fun decode(context: Context, uri: Uri, maxDim: Int): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                // Bitmap phần cứng không vẽ được lên Canvas phần mềm -> ép cấp phát phần mềm.
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val scale = maxDim.toFloat() / max(w, h)
                if (scale < 1f) {
                    decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }
    }.getOrNull()

    fun drawableToBitmap(drawable: Drawable, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bmp
    }
}
