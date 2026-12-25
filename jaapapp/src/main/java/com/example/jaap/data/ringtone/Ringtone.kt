package com.example.jaap.data.ringtone

/** Một nhạc chuông lấy từ [com.example.jaap.data.content.ContentCatalog]. */
data class Ringtone(
    val id: String,
    val title: String,
    /** Khoá nhóm dùng để lọc, vd "shiva". */
    val category: String,
    /** Tên nhóm hiển thị, vd "Devi Mata". */
    val subtitle: String,
    val durationSec: Int,
    /** Đường dẫn file mp3 trong assets (từ thư mục gốc assets). */
    val audioAsset: String,
    /** Uri ảnh bìa 328x284 (thẻ, màn phát). */
    val coverUri: String,
    /** Uri ảnh banner 320x124 (bài nổi bật). */
    val bannerUri: String,
) {
    /** Tên file khi lưu vào MediaStore: bỏ ký tự lạ để hệ thống không từ chối. */
    val fileName: String get() = title.replace(Regex("[^A-Za-z0-9 _-]"), " ").trim().replace(Regex("\\s+"), " ") + ".mp3"
}

/** Hành động người dùng chọn ở bottom sheet "Set as ...". */
enum class RingtoneAction { RINGTONE, NOTIFICATION, CONTACT }
