package com.example.themekit.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.themekit.R
import com.example.themekit.data.model.ContentType
import kotlinx.serialization.Serializable

// Type-safe Navigation routes. Each tab is its own destination so it keeps its own
// back stack entry, ViewModel and scroll position when switching tabs.

@Serializable data object ThemesRoute
@Serializable data object IconsRoute
@Serializable data object WidgetsRoute
@Serializable data object WallpapersRoute
@Serializable data object DiyRoute

/** Màn "Mine" (cài đặt), mở từ icon người ở Home. */
@Serializable data object MineRoute
@Serializable data object MyThemeRoute

// Màn con của tab DIY
@Serializable data object DiyIconRoute
@Serializable data object DiyWidgetRoute
@Serializable data object DiyPhotoWallRoute

/** Vuốt chọn theme trong một mục của Home. */
@Serializable data class ThemePagerRoute(
    val categoryKey: String,
    val title: String,
    val startKey: String,
    val startThumb: String = "",
)

/** Vuốt chọn hình nền trong một mục. */
@Serializable data class WallpaperPagerRoute(
    val categoryKey: String,
    val startKey: String,
    val startUrl: String = "",
)

/** Danh sách nhạc chuông và màn Now playing của một bài. */
@Serializable data object RingtonesRoute
@Serializable data class RingtonePlayerRoute(val id: String)

/** Chọn cỡ cho một mẫu widget. */
@Serializable data class WidgetSizeRoute(val key: String)

/** `type` is [ContentType.path]. */
@Serializable data class CategoryRoute(val type: String, val key: String, val title: String)
@Serializable data class DetailRoute(val type: String, val key: String, val thumb: String = "")
@Serializable data class ApplyRoute(
    val type: String,
    val key: String,
    val thumb: String = "",
    /** Mở từ My Theme: thêm tab xem trước cả theme. */
    val fromMyTheme: Boolean = false,
    /** Tên tab của màn Install cần mở sẵn; rỗng = tab đầu. */
    val tab: String = "",
)

enum class TopLevelTab(
    val route: Any,
    /** null với tab không duyệt nội dung (DIY). */
    val type: ContentType?,
    @StringRes val label: Int,
    val icon: ImageVector,
) {
    THEMES(ThemesRoute, ContentType.THEME, R.string.tab_themes, Icons.Filled.Palette),
    ICONS(IconsRoute, ContentType.ICON, R.string.tab_icons, Icons.Filled.Apps),
    WIDGETS(WidgetsRoute, ContentType.WIDGET, R.string.tab_widgets, Icons.Filled.Widgets),
    WALLPAPERS(WallpapersRoute, ContentType.WALLPAPER, R.string.tab_wallpapers, Icons.Filled.Wallpaper),
    DIY(DiyRoute, null, R.string.tab_diy, Icons.Filled.Brush),
}
