package com.example.jaap.data.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.jaap.data.content.ContentCatalog
import com.example.jaap.data.content.ContentCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Danh sách hình nền. Khi có server: [all] gọi API, [decode] tải ảnh về rồi giải mã. */
class WallpaperRepository(
    private val context: Context,
    private val catalog: ContentCatalog,
) {
    private val wallpapers: List<Wallpaper> by lazy {
        catalog.entries.map { Wallpaper(it.id.toString(), it.title, it.category, it.categoryLabel, it.wallpaper) }
    }

    fun all(): List<Wallpaper> = wallpapers

    fun categories(): List<ContentCategory> = catalog.categories

    fun get(id: String): Wallpaper? = wallpapers.firstOrNull { it.id == id }

    /** Giải mã nguyên kích thước ảnh gốc (dùng khi đặt hình nền). */
    suspend fun decode(wallpaper: Wallpaper): Bitmap = withContext(Dispatchers.IO) {
        context.assets.open("${ContentCatalog.ROOT}/${wallpaper.assetPath}").use { BitmapFactory.decodeStream(it) }
            ?: error("Cannot decode ${wallpaper.assetPath}")
    }

    /** Mở luồng đọc file ảnh gốc (dùng khi tải về máy). */
    fun open(wallpaper: Wallpaper) = context.assets.open("${ContentCatalog.ROOT}/${wallpaper.assetPath}")
}
