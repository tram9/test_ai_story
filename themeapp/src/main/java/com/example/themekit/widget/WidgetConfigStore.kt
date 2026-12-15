package com.example.themekit.widget

import android.content.Context
import android.graphics.Color
import java.io.File
import java.util.UUID

/**
 * Cấu hình của MỘT widget: màu chữ + ảnh nền (tên file trong thư mục widget/, null = gradient)
 * + kiểu đồng hồ kim (null = giờ số) + kiểu ngày tháng (null = bố cục theo cỡ).
 */
data class WidgetConfig(
    val textColor: Int,
    val photoName: String?,
    val clockStyle: ClockStyle? = null,
    val dateStyle: DateStyle? = null,
    val font: WidgetFont = WidgetFont.DEFAULT,
    /** Mẫu ảnh: chỉ hiện ảnh, không đè giờ hay ngày. */
    val photoOnly: Boolean = false,
    /** Câu trích đè lên ảnh của mẫu "Daily Quote". */
    val quote: Quote? = null,
) {
    fun encode(): String =
        // Câu trích để cuối: bản thân nó có thể chứa dấu '|'.
        "$textColor|${photoName.orEmpty()}|${clockStyle?.name.orEmpty()}|${dateStyle?.name.orEmpty()}|${font.name}|" +
            "${if (photoOnly) 1 else 0}|${quote?.style?.name.orEmpty()}|${quote?.text.orEmpty()}"

    companion object {
        val DEFAULT = WidgetConfig(Color.WHITE, null)

        fun decode(raw: String?): WidgetConfig? {
            if (raw.isNullOrBlank()) return null
            // Bản lưu cũ có ít phần hơn -> các kiểu còn thiếu là null.
            val parts = raw.split('|', limit = 8)
            val color = parts[0].toIntOrNull() ?: return null
            val photo = parts.getOrNull(1)?.ifBlank { null }
            val style = ClockStyle.entries.firstOrNull { it.name == parts.getOrNull(2) }
            val date = DateStyle.entries.firstOrNull { it.name == parts.getOrNull(3) }
            val font = WidgetFont.entries.firstOrNull { it.name == parts.getOrNull(4) } ?: WidgetFont.DEFAULT
            val quote = QuoteStyle.entries.firstOrNull { it.name == parts.getOrNull(6) }
                ?.let { Quote(parts.getOrNull(7).orEmpty(), it) }
            return WidgetConfig(color, photo, style, date, font, photoOnly = parts.getOrNull(5) == "1", quote = quote)
        }
    }
}

/**
 * Lưu cấu hình theo từng appWidgetId, để thêm widget theme B không làm đổi widget theme A.
 *
 * Luồng ghim:
 * 1. [savePending] trước khi gọi requestPinAppWidget -> nhận token.
 * 2. Launcher thêm widget -> [WidgetPinCallbackReceiver] nhận appWidgetId -> [claimPending].
 * 3. Nếu launcher gọi onUpdate cho id mới TRƯỚC callback, [forWidget] dùng cấu hình mới nhất
 *    và gắn luôn cho id đó.
 */
object WidgetConfigStore {
    private const val PREFS = "theme_widget_v2"
    private const val KEY_LAST = "last"
    private const val KEY_PENDING_TOKEN = "pending_token"
    private const val KEY_PENDING_CFG = "pending_cfg"
    private fun keyFor(id: Int) = "cfg_$id"

    // Bản cũ (một config chung cho mọi widget) — chỉ đọc để chuyển đổi.
    private const val LEGACY_PREFS = "theme_widget"
    private const val LEGACY_PHOTO = "photo.png"

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun photoDir(c: Context): File = File(c.filesDir, "widget").apply { mkdirs() }

    fun photoFile(c: Context, name: String): File = File(photoDir(c), name)

    /** Tên file ảnh mới, duy nhất — mỗi lần ghim có ảnh riêng. */
    fun newPhotoName(): String = "photo_${UUID.randomUUID()}.png"

    /** Lưu cấu hình chờ gắn vào widget sắp ghim; trả token để đưa vào callback. */
    @Synchronized
    fun savePending(c: Context, config: WidgetConfig): String {
        val p = prefs(c)
        val oldPending = WidgetConfig.decode(p.getString(KEY_PENDING_CFG, null))
        val token = UUID.randomUUID().toString()
        p.edit()
            .putString(KEY_PENDING_TOKEN, token)
            .putString(KEY_PENDING_CFG, config.encode())
            .putString(KEY_LAST, config.encode())
            .commit()
        // Lần ghim trước bị huỷ -> ảnh của nó không còn ai dùng.
        oldPending?.photoName?.let { deletePhotoIfUnused(c, it) }
        return token
    }

    /** Gắn cấu hình đang chờ (đúng token) cho [appWidgetId]. */
    @Synchronized
    fun claimPending(c: Context, token: String?, appWidgetId: Int): Boolean {
        val p = prefs(c)
        if (token == null || token != p.getString(KEY_PENDING_TOKEN, null)) return false
        val cfg = p.getString(KEY_PENDING_CFG, null) ?: return false
        p.edit()
            .putString(keyFor(appWidgetId), cfg)
            .remove(KEY_PENDING_TOKEN)
            .remove(KEY_PENDING_CFG)
            .commit()
        return true
    }

    /** Cấu hình của widget; widget chưa có (thêm từ bảng widget của launcher) nhận cấu hình mới nhất. */
    @Synchronized
    fun forWidget(c: Context, appWidgetId: Int): WidgetConfig {
        val p = prefs(c)
        WidgetConfig.decode(p.getString(keyFor(appWidgetId), null))?.let { return it }
        val fallback = WidgetConfig.decode(p.getString(KEY_LAST, null)) ?: legacyConfig(c) ?: WidgetConfig.DEFAULT
        p.edit().putString(keyFor(appWidgetId), fallback.encode()).commit()
        return fallback
    }

    /** Cấu hình dùng cho ảnh preview khi đang hỏi ghim. */
    fun pending(c: Context): WidgetConfig =
        WidgetConfig.decode(prefs(c).getString(KEY_PENDING_CFG, null)) ?: WidgetConfig.DEFAULT

    @Synchronized
    fun delete(c: Context, appWidgetIds: IntArray) {
        val p = prefs(c)
        val photos = appWidgetIds.toList().mapNotNull { WidgetConfig.decode(p.getString(keyFor(it), null))?.photoName }
        p.edit().apply { appWidgetIds.forEach { remove(keyFor(it)) } }.commit()
        photos.distinct().forEach { deletePhotoIfUnused(c, it) }
    }

    private fun deletePhotoIfUnused(c: Context, name: String) {
        val stillUsed = prefs(c).all.values.any { (it as? String)?.let(WidgetConfig::decode)?.photoName == name }
        if (!stillUsed) photoFile(c, name).delete()
    }

    private fun legacyConfig(c: Context): WidgetConfig? {
        val lp = c.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
        if (!lp.contains("text_color")) return null
        val hasPhoto = lp.getBoolean("has_photo", false) && photoFile(c, LEGACY_PHOTO).exists()
        return WidgetConfig(lp.getInt("text_color", Color.WHITE), if (hasPhoto) LEGACY_PHOTO else null)
    }
}
