package com.example.jaap.data.wallpaper

import com.example.jaap.data.content.ContentCatalog

/** Một hình nền lấy từ [ContentCatalog]. */
data class Wallpaper(
    val id: String,
    val title: String,
    /** Khoá nhóm dùng để lọc, vd "krishna". */
    val category: String,
    val categoryLabel: String,
    /** Đường dẫn ảnh tính từ `assets/content/`. */
    val assetPath: String,
) {
    val uri: String get() = ContentCatalog.assetUri(assetPath)
}
