package com.example.themekit.data.diy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.example.themekit.data.model.IconSpec
import com.example.themekit.data.model.ResourceDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/** Một app trong bộ icon của thiết kế. [id] là tên file glyph, [packages] là các app tương ứng. */
data class SetApp(val id: String, val label: String, val packages: List<String>)

/** Thứ tự cũng là thứ tự dòng ở màn "Selected Icons". */
val DiySetApps = listOf(
    SetApp("facebook", "Facebook", listOf("com.facebook.katana", "com.facebook.lite")),
    SetApp("youtube", "Youtube", listOf("com.google.android.youtube")),
    SetApp("instagram", "Instagram", listOf("com.instagram.android")),
    SetApp("telegram", "Telegram", listOf("org.telegram.messenger")),
    SetApp("spotify", "Spotify", listOf("com.spotify.music")),
    SetApp("tiktok", "Tiktok", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
    SetApp("whatsapp", "WhatsApp", listOf("com.whatsapp")),
    SetApp("messenger", "Messenger", listOf("com.facebook.orca")),
    SetApp("zalo", "Zalo", listOf("com.zing.zalo")),
    SetApp("chrome", "Chrome", listOf("com.android.chrome")),
    SetApp("gallery", "Gallery", listOf("com.google.android.apps.photos", "com.sec.android.gallery3d", "com.miui.gallery", "com.android.gallery3d")),
    SetApp("camera", "Camera", listOf("com.android.camera2", "com.google.android.GoogleCamera", "com.sec.android.app.camera", "com.android.camera")),
    SetApp("phone", "Phone", listOf("com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer")),
    SetApp("sms", "Messages", listOf("com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms")),
    SetApp("clock", "Clock", listOf("com.google.android.deskclock", "com.sec.android.app.clockpackage", "com.android.deskclock")),
    SetApp("calendar", "Calendar", listOf("com.google.android.calendar", "com.samsung.android.calendar", "com.android.calendar")),
    SetApp("calculator", "Calculator", listOf("com.google.android.calculator", "com.sec.android.app.popupcalculator", "com.miui.calculator", "com.android.calculator2")),
    SetApp("files", "My Files", listOf("com.google.android.apps.nbu.files", "com.sec.android.app.myfiles", "com.android.documentsui", "com.google.android.documentsui")),
    SetApp("weather", "Weather", listOf("com.google.android.apps.weather", "com.sec.android.daemonapp", "com.miui.weather2")),
    SetApp("mail", "Gmail", listOf("com.google.android.gm")),
    SetApp("outlook", "Outlook", listOf("com.microsoft.office.outlook")),
    SetApp("drive", "Drive", listOf("com.google.android.apps.docs")),
    SetApp("threads", "Threads", listOf("com.instagram.barcelona")),
    SetApp("discord", "Discord", listOf("com.discord")),
    SetApp("sound", "Music", listOf("com.google.android.apps.youtube.music", "com.sec.android.app.music", "com.miui.player", "com.android.music")),
)

/** Kiểu nét của glyph; [folder] null = không có glyph. */
enum class GlyphStyle(val folder: String?) {
    NONE(null),
    BOLD("bold"),
    LINEAR("linear"),
    BOLD_LINE("bold_line"),
    BROKEN("broken"),
    HANDRAW("handraw"),
}

/** Cỡ glyph so với ô icon (18, 24, 32 trên ô 52 của thiết kế). */
enum class GlyphSize(val fraction: Float) { SMALL(18f / 52), MEDIUM(24f / 52), LARGE(32f / 52) }

sealed interface IconBackground {
    /** Nền sóng có sẵn (assets/diy_icons/bg). */
    data class Wave(val name: String) : IconBackground
    data class Gradient(val start: Int, val end: Int) : IconBackground
    data class Solid(val color: Int) : IconBackground
    data class Photo(val bitmap: Bitmap) : IconBackground
}

/** Các nền có sẵn, theo thứ tự ở hàng "Background". */
val PresetBackgrounds = listOf(
    IconBackground.Wave("pink"),
    IconBackground.Wave("blue"),
    IconBackground.Wave("orange"),
    IconBackground.Wave("green"),
    IconBackground.Gradient(0xFF485563.toInt(), 0xFF29323C.toInt()),
    IconBackground.Gradient(0xFF2D4EF4.toInt(), 0xFF7B27FF.toInt()),
)

data class CustomIconStyle(
    val glyph: GlyphStyle = GlyphStyle.BOLD,
    val color: Int = 0xFFFFFFFF.toInt(),
    val size: GlyphSize = GlyphSize.MEDIUM,
    val background: IconBackground = PresetBackgrounds.first(),
)

/** Vẽ icon tự thiết kế và giữ bộ icon vừa tạo để màn "Selected Icons" đọc lại. */
class DiyIconFactory(
    private val context: Context,
) {
    private val assetCache = ConcurrentHashMap<String, Bitmap>()

    private fun asset(path: String): Bitmap = assetCache.getOrPut(path) {
        context.assets.open("diy_icons/$path.webp").use(BitmapFactory::decodeStream)
    }

    /** Glyph trắng trên nền trong, để nhuộm màu khi vẽ; null với [GlyphStyle.NONE]. */
    fun glyph(style: GlyphStyle, app: String): Bitmap? = style.folder?.let { asset("$it/$app") }

    /** Riêng phần nền, hình vuông cạnh [sizePx]. */
    fun background(background: IconBackground, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        drawBackground(Canvas(bitmap), background, sizePx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return bitmap
    }

    /** Ô icon bo góc (12 trên 52) gồm nền và glyph. */
    fun render(app: String, style: CustomIconStyle, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val size = sizePx.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val radius = size * 12f / 52f
        val shape = Path().apply { addRoundRect(RectF(0f, 0f, size, size), radius, radius, Path.Direction.CW) }
        canvas.drawPath(shape, paint)
        // Nền chỉ hiện bên trong hình bo góc, viền vẫn mượt.
        val layer = background(style.background, sizePx)
        canvas.drawBitmap(layer, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN) })

        glyph(style.glyph, app)?.let { glyph ->
            val side = size * style.size.fraction
            val start = (size - side) / 2f
            paint.colorFilter = PorterDuffColorFilter(style.color, PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(glyph, null, RectF(start, start, start + side, start + side), paint)
        }
        return bitmap
    }

    private fun drawBackground(canvas: Canvas, background: IconBackground, size: Float, paint: Paint) {
        val rect = RectF(0f, 0f, size, size)
        when (background) {
            is IconBackground.Wave -> canvas.drawBitmap(asset("bg/${background.name}"), null, rect, paint)
            is IconBackground.Gradient -> {
                paint.shader = LinearGradient(0f, 0f, size, 0f, background.start, background.end, Shader.TileMode.CLAMP)
                canvas.drawRect(rect, paint)
            }
            is IconBackground.Solid -> canvas.drawColor(background.color)
            is IconBackground.Photo -> {
                val photo = background.bitmap
                val side = min(photo.width, photo.height)
                val left = (photo.width - side) / 2
                val top = (photo.height - side) / 2
                canvas.drawBitmap(photo, Rect(left, top, left + side, top + side), rect, paint)
            }
        }
    }

    /** Vẽ cả bộ icon ra file; trả về khoá để [load] đọc lại. */
    suspend fun export(style: CustomIconStyle): String = withContext(Dispatchers.IO) {
        val root = File(context.cacheDir, DIR)
        // Chỉ giữ bộ mới nhất. Tên thư mục đổi mỗi lần để ảnh đã cache theo đường dẫn không bị dùng lại.
        root.deleteRecursively()
        val key = System.currentTimeMillis().toString()
        val dir = File(root, key).apply { mkdirs() }
        DiySetApps.forEach { app ->
            File(dir, "${app.id}.png").outputStream().use {
                render(app.id, style, EXPORT_PX).compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        key
    }

    /**
     * Bộ icon đã [export] dưới dạng một "theme" chỉ có icon. [installed] là tên app theo package,
     * để mỗi icon trỏ tới đúng app đang có trên máy.
     */
    fun load(key: String, installed: Map<String, String>): ResourceDetail {
        val dir = kept(key).takeIf { it.isDirectory } ?: File(File(context.cacheDir, DIR), key)
        val icons = DiySetApps.mapNotNull { app ->
            val file = File(dir, "${app.id}.png").takeIf { it.exists() } ?: return@mapNotNull null
            val target = app.packages.firstOrNull { it in installed } ?: app.packages.first()
            IconSpec(title = installed[target] ?: app.label, url = file.toURI().toString(), target = target)
        }
        return ResourceDetail(key, "icon", "DIY Icons", "", "", icons = icons)
    }

    /** Chép bộ [key] ra chỗ lâu dài cho My Theme; [export] chỉ giữ bộ mới nhất trong cache. */
    suspend fun keep(key: String) = withContext(Dispatchers.IO) {
        val source = File(File(context.cacheDir, DIR), key)
        if (source.isDirectory) source.copyRecursively(kept(key), overwrite = true)
    }

    /** Bỏ bản đã giữ, khi người dùng xoá bộ khỏi My Theme. */
    fun discard(key: String) {
        kept(key).deleteRecursively()
    }

    private fun kept(key: String) = File(File(context.filesDir, DIR), key)

    private companion object {
        const val DIR = "diy_set"
        const val EXPORT_PX = 192
    }
}
