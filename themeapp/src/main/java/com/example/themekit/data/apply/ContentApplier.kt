package com.example.themekit.data.apply

import com.example.themekit.data.model.ContentType
import com.example.themekit.data.model.ResourceDetail
import javax.inject.Inject
import javax.inject.Singleton

/** Kết quả áp dụng một nội dung lên máy. */
sealed interface ApplyResult {
    data object Success : ApplyResult

    /** Loại nội dung này chưa hỗ trợ áp dụng (thuộc milestone sau). */
    data object NotSupported : ApplyResult

    data class Failure(val message: String) : ApplyResult
}

/** Áp dụng một [ResourceDetail] lên thiết bị (đặt hình nền, ghim icon...). */
interface ContentApplier {
    suspend fun apply(detail: ResourceDetail): ApplyResult
}

/**
 * Chọn [ContentApplier] theo [ContentType].
 *
 * - THEME: gộp wallpaper + icon + widget của một bộ -> milestone riêng.
 * - WIDGET: cần render template của widget + pin AppWidget -> milestone riêng.
 * - STICKER: không có khái niệm "áp dụng" lên hệ thống.
 */
@Singleton
class ContentApplierResolver @Inject constructor(
    private val wallpaper: WallpaperApplier,
    private val icon: IconShortcutApplier,
    private val widget: WidgetApplier,
    private val theme: ThemeApplier,
) {
    fun forType(type: ContentType): ContentApplier = when (type) {
        // THEME = bộ trọn gói: hình nền + bộ icon + widget.
        ContentType.THEME -> theme
        ContentType.WALLPAPER -> wallpaper
        ContentType.ICON -> icon
        ContentType.WIDGET -> widget
        ContentType.STICKER -> NotSupportedApplier
    }
}

private object NotSupportedApplier : ContentApplier {
    override suspend fun apply(detail: ResourceDetail) = ApplyResult.NotSupported
}

private val IMAGE_EXTENSIONS = listOf(".jpg", ".jpeg", ".png", ".webp")

/**
 * URL ảnh tốt nhất để áp dụng:
 * 1. [ResourceDetail.resourceUrl] nếu là file ảnh (bỏ qua .zip và các định dạng khác);
 * 2. preview đầu tiên — API không trả kích thước, preview đầu là ảnh chính, độ phân giải cao nhất;
 * 3. cuối cùng là thumbnail.
 */
fun ResourceDetail.bestImageUrl(): String? {
    fun String.isImage(): Boolean {
        val path = substringBefore('?').substringBefore('#').lowercase()
        return IMAGE_EXTENSIONS.any { path.endsWith(it) }
    }
    return resourceUrl.takeIf { it.isNotBlank() && it.isImage() }
        ?: previewUrls.firstOrNull { it.isNotBlank() }
        ?: thumbUrl.takeIf { it.isNotBlank() }
}
