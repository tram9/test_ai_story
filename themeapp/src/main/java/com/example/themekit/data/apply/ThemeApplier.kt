package com.example.themekit.data.apply

import android.util.Log
import com.example.themekit.data.model.ResourceDetail
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Áp dụng cả một THEME như app mẫu: đặt hình nền, ghim bộ icon, và thêm widget (nếu có).
 * Kết quả tính theo bước hình nền (bước chắc chắn làm được); icon/widget là best-effort,
 * launcher sẽ hỏi xác nhận cho từng shortcut/widget.
 */
@Singleton
class ThemeApplier @Inject constructor(
    private val wallpaper: WallpaperApplier,
    private val icon: IconShortcutApplier,
    private val widget: WidgetApplier,
) : ContentApplier {

    override suspend fun apply(detail: ResourceDetail): ApplyResult {
        val wallpaperResult = wallpaper.apply(detail)

        if (detail.icons.isNotEmpty()) {
            runCatching { icon.apply(detail) }
                .onFailure { Log.e(TAG, "apply icons failed", it) }
        }
        if (detail.widget != null) {
            runCatching { widget.apply(detail) }
                .onFailure { Log.e(TAG, "apply widget failed", it) }
        }
        return wallpaperResult
    }

    private companion object {
        const val TAG = "ThemeApplier"
    }
}
