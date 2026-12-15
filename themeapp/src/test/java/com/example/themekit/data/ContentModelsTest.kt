package com.example.themekit.data

import com.example.themekit.data.model.ApiException
import com.example.themekit.data.model.ApiResponse
import com.example.themekit.data.model.PageData
import com.example.themekit.data.model.requireData
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ContentModelsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun decodesPageEnvelopeFromApiContract() {
        val body = """
            {"code":0,"msg":"ok","data":{"groups":[
              {"title":"Trending","key":"trending","extra":1,
               "items":[{"key":"theme-0-0","title":"Neon","thumbUrl":"https://cdn/x.webp"}]}
            ]}}
        """.trimIndent()
        val page = json.decodeFromString<ApiResponse<PageData>>(body).requireData()
        assertEquals("trending", page.groups.single().key)
        assertEquals("theme-0-0", page.groups.single().items.single().key)
    }

    @Test
    fun nonZeroCodeBecomesApiException() {
        val body = """{"code":401,"msg":"bad sign"}"""
        val response = json.decodeFromString<ApiResponse<PageData>>(body)
        val error = assertThrows(ApiException::class.java) { response.requireData() }
        assertEquals(401, error.code)
    }
}
