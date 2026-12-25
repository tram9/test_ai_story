package com.example.jaap.ui.navigation

import kotlinx.serialization.Serializable

// Type-safe Navigation routes.

/** Các tab chính (có thanh điều hướng dưới). */
@Serializable data object JaapHomeRoute
@Serializable data object RingtonesRoute
@Serializable data object WallpapersRoute
@Serializable data object KundliRoute

/** Chi tiết một mantra + chọn mục tiêu. */
@Serializable data class MantraRoute(val id: String)

/** Màn đếm Jaap với mục tiêu [target] lần. */
@Serializable data class JaapPlayRoute(val mantraId: String, val target: Int)

/** Màn Now playing của một nhạc chuông. */
@Serializable data class RingtonePlayerRoute(val id: String)

/** Chi tiết hình nền; [category] ("" = tất cả) quyết định tập hình vuốt qua lại được. */
@Serializable data class WallpaperDetailRoute(val category: String, val id: String)

/** "Congratulations!" sau khi đặt hình nền xong. */
@Serializable data object WallpaperSuccessRoute
