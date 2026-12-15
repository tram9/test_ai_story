package com.example.themekit.data.remote.mock

import com.example.themekit.data.model.ApiResponse
import com.example.themekit.data.model.CategoryResources
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.model.PageData
import com.example.themekit.data.model.ResourceDetail
import com.example.themekit.data.remote.ContentDataSource
import kotlinx.coroutines.delay
import javax.inject.Inject

/**
 * In-memory backend used until the real server exists (Milestone 2/3).
 *
 * Content is generated deterministically and contains no third-party assets: thumbnails
 * use the `gradient://` pseudo-scheme, which [com.example.themekit.ui.common.ContentThumb]
 * draws locally instead of fetching. Response shapes and error codes match the real API.
 */
class MockContentDataSource(
    private val latencyMs: Long,
) : ContentDataSource {

    @Inject constructor() : this(latencyMs = 400)

    override suspend fun page(
        type: String, offset: Int, fetchSize: Int, lang: String, nation: String,
    ): ApiResponse<PageData> {
        delay(latencyMs)
        val contentType = runCatching { ContentType.fromPath(type) }.getOrNull()
            ?: return ApiResponse(code = 404, msg = "unknown type")
        if (offset < 0 || fetchSize !in 1..50) return ApiResponse(code = 400, msg = "bad paging params")
        val groups = groupsFor(contentType, lang).drop(offset).take(fetchSize)
        return ApiResponse(code = 0, msg = "ok", data = PageData(groups))
    }

    override suspend fun categoryResources(
        type: String, key: String, lang: String, nation: String,
    ): ApiResponse<CategoryResources> {
        delay(latencyMs)
        val contentType = runCatching { ContentType.fromPath(type) }.getOrNull()
            ?: return ApiResponse(code = 404, msg = "unknown type")
        val groupIndex = GROUP_SLUGS.indexOf(key)
        if (groupIndex < 0) return ApiResponse(code = 404, msg = "category not found")
        val items = (0 until CATEGORY_SIZE).map { item(contentType, groupIndex, it, lang) }
        return ApiResponse(
            code = 0, msg = "ok",
            data = CategoryResources(key = key, title = groupTitle(groupIndex, lang), items = items),
        )
    }

    override suspend fun resource(
        type: String, key: String, lang: String, nation: String,
    ): ApiResponse<ResourceDetail> {
        delay(latencyMs)
        val contentType = runCatching { ContentType.fromPath(type) }.getOrNull()
            ?: return ApiResponse(code = 404, msg = "unknown type")
        // Item keys look like "<type>-<groupIndex>-<itemIndex>".
        val parts = key.split('-')
        val groupIndex = parts.getOrNull(1)?.toIntOrNull()
        val itemIndex = parts.getOrNull(2)?.toIntOrNull()
        if (parts.firstOrNull() != contentType.path || groupIndex !in GROUP_SLUGS.indices || itemIndex == null) {
            return ApiResponse(code = 404, msg = "resource not found")
        }
        val item = item(contentType, groupIndex!!, itemIndex, lang)
        val ext = if (contentType == ContentType.WIDGET) "json" else "zip"
        return ApiResponse(
            code = 0, msg = "ok",
            data = ResourceDetail(
                key = item.key,
                type = contentType.path,
                title = item.title,
                thumbUrl = item.thumbUrl,
                resourceUrl = "https://cdn.example.invalid/${contentType.path}/${item.key}.$ext",
                previewUrls = listOf(item.thumbUrl, gradient(groupIndex + 3, itemIndex + 1)),
                tags = listOf(GROUP_SLUGS[groupIndex], contentType.path),
                sizeBytes = 350_000L + (groupIndex * 7 + itemIndex) * 41_000L,
            ),
        )
    }

    private fun groupsFor(type: ContentType, lang: String): List<ContentGroup> =
        GROUP_SLUGS.indices.map { g ->
            ContentGroup(
                title = groupTitle(g, lang),
                key = GROUP_SLUGS[g],
                items = (0 until ITEMS_PER_GROUP).map { item(type, g, it, lang) },
            )
        }

    private fun item(type: ContentType, group: Int, index: Int, lang: String) = ContentItem(
        key = "${type.path}-$group-$index",
        title = "${groupTitle(group, lang)} #${index + 1}",
        thumbUrl = gradient(group, index),
    )

    private fun groupTitle(index: Int, lang: String): String =
        if (lang == "vi") GROUP_TITLES_VI[index] else GROUP_TITLES_EN[index]

    private fun gradient(group: Int, index: Int): String {
        val a = PALETTE[(group + index) % PALETTE.size]
        val b = PALETTE[(group * 3 + index * 2 + 1) % PALETTE.size]
        return "gradient://$a/$b"
    }

    companion object {
        const val ITEMS_PER_GROUP = 8
        const val CATEGORY_SIZE = 24

        val GROUP_SLUGS = listOf(
            "trending", "aesthetic", "anime-style", "minimal", "dark", "pastel",
            "nature", "neon", "retro", "cute", "gradient", "space",
        )
        private val GROUP_TITLES_EN = listOf(
            "Trending", "Aesthetic", "Anime style", "Minimal", "Dark", "Pastel",
            "Nature", "Neon", "Retro", "Cute", "Gradient", "Space",
        )
        private val GROUP_TITLES_VI = listOf(
            "Thịnh hành", "Thẩm mỹ", "Phong cách anime", "Tối giản", "Tối", "Pastel",
            "Thiên nhiên", "Neon", "Cổ điển", "Dễ thương", "Chuyển sắc", "Vũ trụ",
        )
        private val PALETTE = listOf(
            "FF6B6B", "FFD93D", "6BCB77", "4D96FF", "9B5DE5", "F15BB5",
            "00BBF9", "00F5D4", "FEE440", "22223B", "F4A261", "2A9D8F",
        )
    }
}
