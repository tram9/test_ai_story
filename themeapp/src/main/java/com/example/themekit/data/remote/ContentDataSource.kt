package com.example.themekit.data.remote

import com.example.themekit.data.model.ApiResponse
import com.example.themekit.data.model.CategoryResources
import com.example.themekit.data.model.PageData
import com.example.themekit.data.model.ResourceDetail

/**
 * One function per backend endpoint, mirroring the HTTP contract 1:1 so the mock
 * (Milestone 1) and the Retrofit implementation (Milestone 3) are interchangeable.
 */
interface ContentDataSource {
    /** `GET /v1/content/{type}/page?offset=&fetch_size=&lang=&nation=` — paginates over groups. */
    suspend fun page(type: String, offset: Int, fetchSize: Int, lang: String, nation: String): ApiResponse<PageData>

    /** `GET /v1/content/{type}/category/{key}/resources` */
    suspend fun categoryResources(type: String, key: String, lang: String, nation: String): ApiResponse<CategoryResources>

    /** `GET /v1/content/{type}/resource/{key}` */
    suspend fun resource(type: String, key: String, lang: String, nation: String): ApiResponse<ResourceDetail>
}
