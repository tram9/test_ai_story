package com.example.themekit.data.remote.kika

import android.util.Log
import com.example.themekit.data.model.ApiResponse
import com.example.themekit.data.model.CategoryResources
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.model.IconSpec
import com.example.themekit.data.model.WidgetSpec
import com.example.themekit.data.model.ResourceDetail
import com.example.themekit.data.remote.ContentDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Gọi THẲNG API Kika thật và ánh xạ JSON của họ về model nội bộ.
 *
 * Map endpoint theo [com.example.themekit.data.model.ContentType]:
 *  - page: theme -> pack/page/theme_new, icon -> icon/page/icon_new,
 *          widget -> widget/page/new/widget_new, wallpaper -> pack/page/control_center_new
 *  - category: wallpaper -> wallpaper/category/{key}/resources, còn lại -> pack/category/{key}/resources
 *  - resource: icon -> icon/resource/{key}, widget -> widget/{key}/resource, còn lại -> pack/resource/{key}
 */
@Singleton
class KikaContentDataSource @Inject constructor() : ContentDataSource {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val TAG = "KikaDS"

    override suspend fun page(
        type: String, offset: Int, fetchSize: Int, lang: String, nation: String,
    ): ApiResponse<com.example.themekit.data.model.PageData> {
        val path = pagePath(type) ?: return ApiResponse(code = 404, msg = "no page endpoint for $type")
        val root = request(path, offset, fetchSize, lang, nation)
            ?: return ApiResponse(code = -1, msg = "network error")
        errorOf(root)?.let { return ApiResponse(code = it.first, msg = it.second) }

        val groups = extractGroups(root["data"])
        Log.d(TAG, "page[$type] groups=${groups.size} g0key=${groups.firstOrNull()?.key} item0=${groups.firstOrNull()?.items?.firstOrNull()}")
        return ApiResponse(code = 0, msg = "ok", data = com.example.themekit.data.model.PageData(groups))
    }

    override suspend fun categoryResources(
        type: String, key: String, lang: String, nation: String,
    ): ApiResponse<CategoryResources> {
        // Mỗi loại có namespace drill-down khác nhau; thử lần lượt, lấy cái đầu tiên có item.
        val candidates = when (type) {
            "icon" -> listOf(
                "/v1/api/icon/category/$key/resources",
                "/v1/api/icon/resource/$key",
                "/v1/api/pack/category/$key/resources",
            )
            "widget" -> listOf(
                "/v1/api/widget/category/$key/resources",
                "/v1/api/widget/$key/resource",
                "/v1/api/pack/category/$key/resources",
            )
            "wallpaper" -> listOf(
                "/v1/api/wallpaper/category/$key/resources",
                "/v1/api/pack/category/$key/resources",
            )
            else -> listOf("/v1/api/pack/category/$key/resources")
        }

        var title = ""
        // Bộ widget trộn nhiều loại app chưa dựng được -> lấy nhiều hơn để sau khi lọc vẫn đủ.
        // Hình nền xem theo lưới 3 cột nên cũng cần nhiều hơn một trang mặc định.
        val fetchSize = if (type == "widget" || type == "wallpaper") 60 else 20
        for (path in candidates) {
            val root = request(path, 0, fetchSize, lang, nation) ?: continue
            if (errorOf(root) != null) continue
            val items = extractGroups(root["data"]).flatMap { it.items }
            val data = root["data"] as? JsonObject
            if (data != null && title.isEmpty()) title = data.str("title") ?: ""
            Log.d(TAG, "category[$type] try=$path items=${items.size}")
            if (items.isNotEmpty()) {
                return ApiResponse(code = 0, msg = "ok", data = CategoryResources(key, title, items))
            }
        }
        return ApiResponse(code = 0, msg = "ok", data = CategoryResources(key, title, emptyList()))
    }

    override suspend fun resource(
        type: String, key: String, lang: String, nation: String,
    ): ApiResponse<ResourceDetail> {
        val path = when (type) {
            "icon" -> "/v1/api/icon/resource/$key"
            "widget" -> "/v1/api/widget/$key/resource"
            else -> "/v1/api/pack/resource/$key"
        }
        val root = request(path, 0, 20, lang, nation) ?: return ApiResponse(code = -1, msg = "network error")
        errorOf(root)?.let { return ApiResponse(code = it.first, msg = it.second) }

        val data = root["data"]?.jsonObject ?: return ApiResponse(code = 0, msg = "ok",
            data = ResourceDetail(key, type, "", "", ""))
        val item = data["item"]?.jsonObject ?: data
        Log.d(TAG, "resource[$type] itemKeys=${item.keys}")
        Log.d(TAG, "resource[$type] content=${item["content"]}")
        Log.d(TAG, "resource[$type] wallContent=${item["wallContent"]}")
        Log.d(TAG, "resource[$type] iconContent=${item["iconContent"].toString().take(800)}")
        Log.d(TAG, "resource[$type] widgetContent=${item["widgetContent"].toString().take(1600)}")
        // wallContent.imageUrl = ảnh nền TĨNH sạch (res_type "静态壁纸资源", 1080x2160 jpg).
        // content.imageUrl có thể là bản .gif/động hoặc có họa tiết; thumbUrl là ảnh preview ghép.
        // -> Ưu tiên wallContent cho việc đặt hình nền tĩnh.
        val wallContent = item["wallContent"]?.jsonObject
        val content = item["content"]?.jsonObject
        val cleanWallpaper = wallContent?.str("imageUrl") ?: content?.str("imageUrl")
        val thumb = item.str("thumbUrl") ?: ""

        // iconContent.iconConfigs[] -> bộ icon (ảnh + app đích)
        val icons = (item["iconContent"]?.jsonObject?.get("iconConfigs") as? JsonArray)
            ?.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                val u = o.str("url") ?: return@mapNotNull null
                val t = o.str("target") ?: return@mapNotNull null
                IconSpec(title = o.str("title") ?: "", url = u, target = t)
            }.orEmpty()

        val widgets = widgetSpecs(item)

        return ApiResponse(
            code = 0, msg = "ok",
            data = ResourceDetail(
                key = item.str("key") ?: key,
                type = type,
                title = item.str("title") ?: "",
                thumbUrl = thumb,
                // wallpaper gốc đứng trước để Apply đặt đúng lớp nền, không phải ảnh ghép.
                resourceUrl = cleanWallpaper ?: item.str("resourceUrl") ?: item.str("url")
                    ?: item.str("zipUrl") ?: item.str("downloadUrl") ?: "",
                previewUrls = listOfNotNull(cleanWallpaper, thumb.takeIf { it.isNotBlank() }),
                icons = icons,
                widget = widgets.firstOrNull(),
                widgets = widgets,
            ),
        )
    }

    // ---- helpers ----

    private fun pagePath(type: String): String? = when (type) {
        "theme" -> "/v1/api/pack/page/theme_new"
        "icon" -> "/v1/api/icon/page/icon_new"
        "widget" -> "/v1/api/widget/page/new/widget_new"
        "wallpaper" -> "/v1/api/pack/page/control_center_new"
        "sticker" -> "/v1/api/highlight/page/sticker_new"
        else -> null
    }

    /** Trả JsonObject gốc, hoặc null nếu lỗi mạng. */
    private suspend fun request(
        path: String, offset: Int, fetchSize: Int, lang: String, nation: String,
    ): JsonObject? = withContext(Dispatchers.IO) {
        val query = KikaConfig.commonParams(offset, fetchSize, lang, nation)
            .entries.joinToString("&") { (k, v) -> "$k=${URLEncoder.encode(v, "UTF-8")}" }
        val url = URL(KikaConfig.BASE_URL + path + "?" + query)
        Log.d(TAG, "GET $url")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", KikaConfig.userAgent)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: return@withContext null
            Log.d(TAG, "HTTP $code len=${body.length} ${body.take(160)}")
            json.parseToJsonElement(body) as? JsonObject
        } catch (e: Exception) {
            Log.e(TAG, "request failed: ${e.javaClass.simpleName}: ${e.message}")
            null
        } finally {
            conn.disconnect()
        }
    }

    /** Lỗi sign (errCode chuỗi) hoặc errorCode số != 0 -> (code, message). */
    private fun errorOf(root: JsonObject): Pair<Int, String>? {
        root["errCode"]?.jsonPrimitive?.contentOrNull?.let { code ->
            return (code.toIntOrNull() ?: -1) to (root.str("errMessage") ?: "error")
        }
        val ec = root["errorCode"]?.jsonPrimitive?.intOrNull
        if (ec != null && ec != 0) return ec to (root.str("errorMsg") ?: "error")
        return null
    }

    /** data có thể là mảng nhóm, hoặc object bọc một mảng nhóm/item bên trong. */
    private fun extractGroups(data: JsonElement?): List<ContentGroup> {
        when (data) {
            is JsonArray -> {
                val g = data.mapNotNull { parseGroup(it) }
                if (g.isNotEmpty()) return g
                val items = data.mapNotNull { parseItem(it) }
                if (items.isNotEmpty()) return listOf(ContentGroup("", items.first().key, items))
            }
            is JsonObject -> {
                // object chứa items trực tiếp
                (data["items"] as? JsonArray)?.mapNotNull { parseItem(it) }?.takeIf { it.isNotEmpty() }
                    ?.let { return listOf(ContentGroup(data.str("title") ?: "", data.str("key") ?: "", it)) }
                // tìm mảng object đầu tiên bên trong
                for ((_, v) in data) {
                    val arr = v as? JsonArray ?: continue
                    if (arr.isEmpty() || arr.first() !is JsonObject) continue
                    val asGroups = arr.mapNotNull { parseGroup(it) }
                    if (asGroups.isNotEmpty()) return asGroups
                    val asItems = arr.mapNotNull { parseItem(it) }
                    if (asItems.isNotEmpty())
                        return listOf(ContentGroup(data.str("title") ?: "", data.str("key") ?: "", asItems))
                }
            }
            else -> {}
        }
        return emptyList()
    }

    private fun parseGroup(el: JsonElement): ContentGroup? {
        val obj = el as? JsonObject ?: return null
        val arrName = listOf("items", "resourceList", "resources", "list", "contentList", "packList")
            .firstOrNull { obj[it] is JsonArray }
        val items = (obj[arrName] as? JsonArray)?.mapNotNull { parseItem(it) }.orEmpty()
        if (items.isEmpty()) return null
        return ContentGroup(
            title = obj.str("localeLanguageTitle") ?: obj.str("title") ?: "",
            key = obj.str("key") ?: items.first().key,
            items = items,
        )
    }

    private fun parseItem(el: JsonElement): ContentItem? {
        val obj = el as? JsonObject ?: return null
        val key = obj.str("key") ?: return null
        val thumb = obj.str("thumbUrl") ?: obj.str("thumbnail") ?: obj.str("previewUrl")
            ?: obj.str("preview") ?: obj.str("imageUrl") ?: obj.str("coverUrl")
            ?: obj.str("iconUrl") ?: obj.str("url") ?: ""
        return ContentItem(
            key = key,
            title = obj.str("title") ?: "",
            thumbUrl = thumb,
            icons = previewIcons(obj),
            widget = widgetSpecs(obj).firstOrNull(),
            wallpaperUrl = (obj["wallContent"] as? JsonObject)?.str("imageUrl"),
        )
    }

    /** widgetContent.widgetConfigs[] -> mỗi mẫu có nền sạch theo từng cỡ + màu chữ. */
    private fun widgetSpecs(obj: JsonObject): List<WidgetSpec> =
        ((obj["widgetContent"] as? JsonObject)?.get("widgetConfigs") as? JsonArray)
            ?.mapNotNull { el ->
                val w = el as? JsonObject ?: return@mapNotNull null
                WidgetSpec(
                    backgroundSmall = w.str("bgS") ?: w.str("bg_s"),
                    backgroundMedium = w.str("bgM") ?: w.str("bg_m"),
                    backgroundLarge = w.str("bgL") ?: w.str("bg_l"),
                    textColor = w.str("textColor"),
                    type = w.str("type")?.toIntOrNull(),
                    layout = w.str("widgetLayout")?.toIntOrNull(),
                    font = w.str("font"),
                    quote = w.str("dailyQuote"),
                )
            }.orEmpty()

    /** Sáu icon đầu (mỗi app một) trong iconContent của một bộ icon. */
    private fun previewIcons(obj: JsonObject): List<String> {
        val configs = (obj["iconContent"] as? JsonObject)?.get("iconConfigs") as? JsonArray ?: return emptyList()
        return configs.mapNotNull { it as? JsonObject }
            .distinctBy { it.str("target") }
            .mapNotNull { it.str("url") }
            .take(6)
    }

    private fun JsonObject.str(name: String): String? =
        this[name]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
}
