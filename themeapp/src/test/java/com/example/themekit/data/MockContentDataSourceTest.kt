package com.example.themekit.data

import com.example.themekit.data.model.ContentType
import com.example.themekit.data.model.requireData
import com.example.themekit.data.remote.mock.MockContentDataSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MockContentDataSourceTest {
    private val source = MockContentDataSource(latencyMs = 0)
    private val theme = ContentType.THEME.path

    @Test
    fun pagesWithOffsetAndFetchSizeUntilExhausted() = runTest {
        val keys = mutableListOf<String>()
        var offset = 0
        while (true) {
            val groups = source.page(theme, offset, 5, "en", "US").requireData().groups
            keys += groups.map { it.key }
            offset += groups.size
            if (groups.size < 5) break
        }
        assertEquals(MockContentDataSource.GROUP_SLUGS, keys)
    }

    @Test
    fun pageKeyLeadsToResourceDetail() = runTest {
        val item = source.page(theme, 0, 1, "en", "US").requireData().groups.first().items.first()
        val detail = source.resource(theme, item.key, "en", "US").requireData()
        assertEquals(item.key, detail.key)
        assertTrue(detail.resourceUrl.isNotBlank())
    }

    @Test
    fun localizesTitlesAndRejectsBadInput() = runTest {
        val vi = source.page(theme, 0, 1, "vi", "VN").requireData().groups.first().title
        assertEquals("Thịnh hành", vi)
        assertNotEquals(0, source.page("nope", 0, 1, "en", "US").code)
        assertNotEquals(0, source.page(theme, 0, 0, "en", "US").code)
        assertNotEquals(0, source.resource(theme, "theme-99-0", "en", "US").code)
    }
}
