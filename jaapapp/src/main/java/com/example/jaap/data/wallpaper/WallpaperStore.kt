package com.example.jaap.data.wallpaper

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Hình nền đã thả tim và đã tải về máy, lưu bằng SharedPreferences (mỗi tập là các id). */
class WallpaperStore(context: Context) {

    private val prefs = context.getSharedPreferences("wallpaper_store", Context.MODE_PRIVATE)

    private val _favorites = MutableStateFlow(read(KEY_FAVORITES))
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _downloaded = MutableStateFlow(read(KEY_DOWNLOADED))
    val downloaded: StateFlow<Set<String>> = _downloaded.asStateFlow()

    fun toggleFavorite(id: String) {
        val next = _favorites.value.let { if (id in it) it - id else it + id }
        prefs.edit().putStringSet(KEY_FAVORITES, next).apply()
        _favorites.value = next
    }

    fun markDownloaded(id: String) {
        val next = _downloaded.value + id
        prefs.edit().putStringSet(KEY_DOWNLOADED, next).apply()
        _downloaded.value = next
    }

    // Phải sao chép: StringSet của SharedPreferences không được sửa trực tiếp.
    private fun read(key: String): Set<String> = prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()

    private companion object {
        const val KEY_FAVORITES = "favorites"
        const val KEY_DOWNLOADED = "downloaded"
    }
}
