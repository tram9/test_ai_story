package com.example.themekit.data.model

import kotlinx.serialization.Serializable

/** Content types served by `/v1/content/{type}/...`. [path] is the `{type}` URL segment. */
enum class ContentType(val path: String) {
    THEME("theme"),
    ICON("icon"),
    WIDGET("widget"),
    WALLPAPER("wallpaper"),
    STICKER("sticker");

    companion object {
        fun fromPath(path: String): ContentType =
            entries.firstOrNull { it.path == path } ?: error("Unknown content type: $path")
    }
}

/** Envelope shared by every endpoint: `{ "code": 0, "msg": "ok", "data": ... }`. */
@Serializable
data class ApiResponse<T>(
    val code: Int,
    val msg: String,
    val data: T? = null,
)

/** `GET /v1/content/{type}/page` */
@Serializable
data class PageData(val groups: List<ContentGroup>)

@Serializable
data class ContentGroup(
    val title: String,
    val key: String,
    val items: List<ContentItem>,
)

@Serializable
data class ContentItem(
    val key: String,
    val title: String,
    val thumbUrl: String,
    /** Vài icon đầu của bộ icon, để vẽ ô xem trước; rỗng với loại khác. */
    val icons: List<String> = emptyList(),
    /** Mẫu widget của mục này, để vẽ xem trước; null với loại khác. */
    val widget: WidgetSpec? = null,
    /** Ảnh hình nền sạch (không ghép icon/widget); null nếu mục không có. */
    val wallpaperUrl: String? = null,
)

/** `GET /v1/content/{type}/category/{key}/resources` */
@Serializable
data class CategoryResources(
    val key: String,
    val title: String,
    val items: List<ContentItem>,
)

/** Một icon trong bộ icon của theme: ảnh [url] gắn cho app [target] (package name). */
@Serializable
data class IconSpec(
    val title: String,
    val url: String,
    val target: String,
)

/** Ảnh/nội dung của một widget trong theme. */
@Serializable
data class WidgetSpec(
    /** Ảnh nền sạch (không in sẵn chữ) cho từng cỡ widget: bgS / bgM / bgL. */
    val backgroundSmall: String? = null,
    val backgroundMedium: String? = null,
    val backgroundLarge: String? = null,
    val textColor: String? = null,
    /** Loại widget và kiểu bố cục của server (type / widgetLayout). */
    val type: Int? = null,
    val layout: Int? = null,
    val font: String? = null,
    /** Câu trích của mẫu "Daily Quote" (dailyQuote). */
    val quote: String? = null,
)

/** `GET /v1/content/{type}/resource/{key}` — full detail incl. the downloadable asset. */
@Serializable
data class ResourceDetail(
    val key: String,
    val type: String,
    val title: String,
    val thumbUrl: String,
    val resourceUrl: String,
    val previewUrls: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val sizeBytes: Long = 0,
    /** Bộ icon kèm theo (từ iconContent.iconConfigs). */
    val icons: List<IconSpec> = emptyList(),
    /** Widget kèm theo (từ widgetContent.widgetConfigs). */
    val widget: WidgetSpec? = null,
    /** Mọi widget của theme (một theme thường kèm 4-5 mẫu). */
    val widgets: List<WidgetSpec> = emptyList(),
)

class ApiException(val code: Int, message: String) : Exception(message)

/** Unwraps the envelope: non-zero code or missing data becomes an [ApiException]. */
fun <T> ApiResponse<T>.requireData(): T {
    if (code != 0) throw ApiException(code, msg)
    return data ?: throw ApiException(code, "Empty data")
}
