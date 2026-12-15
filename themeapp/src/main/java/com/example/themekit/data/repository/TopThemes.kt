package com.example.themekit.data.repository

import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentType

/** Mục theme đầu tiên của Home, để gợi ý ở các màn thành công; null nếu server không có mục nào. */
suspend fun ContentRepository.topThemes(): ContentGroup? {
    val tab = page(ContentType.THEME, offset = 0, fetchSize = 1)
        .firstOrNull { it.items.isNotEmpty() } ?: return null
    // Mỗi mục chỉ có một bìa bộ sưu tập; các theme thật nằm trong đó.
    val key = tab.items.first().key
    return ContentGroup(tab.title, key, category(ContentType.THEME, key).items)
}
