package com.example.themekit.data.repository

import com.example.themekit.data.model.CategoryResources
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.model.ResourceDetail
import com.example.themekit.data.model.requireData
import com.example.themekit.data.remote.ContentDataSource
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single entry point for content. Milestone 3 adds a Room cache here (network-first,
 * fall back to cache when offline); callers will not change.
 */
@Singleton
class ContentRepository @Inject constructor(
    private val source: ContentDataSource,
    private val locale: LocaleProvider,
) {
    /** One page of groups. A page shorter than [fetchSize] means the end was reached. */
    suspend fun page(type: ContentType, offset: Int, fetchSize: Int): List<ContentGroup> =
        source.page(type.path, offset, fetchSize, locale.lang, locale.nation).requireData().groups

    suspend fun category(type: ContentType, key: String): CategoryResources =
        source.categoryResources(type.path, key, locale.lang, locale.nation).requireData()

    suspend fun resource(type: ContentType, key: String): ResourceDetail =
        source.resource(type.path, key, locale.lang, locale.nation).requireData()
}
