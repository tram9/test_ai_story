package com.example.jaap.data.content

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Một dòng của `assets/content/content.json` (sinh từ `mapping.json` của bộ nội dung): mỗi mục có
 * một ảnh nền 1080x2400 ([wallpaper]) cùng hai ảnh thu nhỏ và một nhạc chuông ([ringtone]) cùng nhóm. Đường dẫn tính từ `assets/content/`.
 */
@Serializable
data class ContentEntry(
    val id: Int,
    val title: String,
    /** Khoá nhóm, vd "devi_mata". */
    val category: String,
    /** Tên nhóm để hiển thị, vd "Devi Mata". */
    val categoryLabel: String,
    val wallpaper: String,
    /** Ảnh nhỏ 320x124 (banner ngang) và 328x284 (thẻ/ảnh bìa); cùng nhóm với [wallpaper]. */
    val thumbBanner: String,
    val thumbCard: String,
    val ringtone: String,
    val durationSec: Int,
)

data class ContentCategory(val key: String, val label: String)

/**
 * Nguồn dữ liệu nội dung dùng chung cho Ringtone, Wallpaper và ảnh bìa mantra. Hiện đọc từ assets trong APK;
 * khi có server chỉ cần thay [entries] bằng kết quả API (và [assetUri] bằng URL ảnh/âm thanh).
 */
class ContentCatalog(private val context: Context) {

    val entries: List<ContentEntry> by lazy {
        val text = context.assets.open("$ROOT/content.json").bufferedReader().use { it.readText() }
        Json { ignoreUnknownKeys = true }.decodeFromString(text)
    }

    /** Các nhóm theo thứ tự xuất hiện đầu tiên. */
    val categories: List<ContentCategory> by lazy {
        entries.map { ContentCategory(it.category, it.categoryLabel) }.distinct()
    }

    companion object {
        const val ROOT = "content"

        /** Uri để Coil (hoặc MediaPlayer qua asset) đọc một file trong assets. */
        fun assetUri(path: String) = "file:///android_asset/$ROOT/$path"
    }
}
