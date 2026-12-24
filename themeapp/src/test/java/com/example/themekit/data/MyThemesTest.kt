package com.example.themekit.data

import com.example.themekit.data.mytheme.MyThemes
import com.example.themekit.data.mytheme.SavedItem
import com.example.themekit.data.mytheme.SavedKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MyThemesTest {

    private val first = SavedItem(SavedKind.THEME, "a", "A")
    private val second = SavedItem(SavedKind.THEME, "b", "B")
    private val wallpaper = SavedItem(SavedKind.WALLPAPER, "a")

    @Test
    fun `newest item comes first and is the used one of its kind`() {
        val themes = MyThemes().with(first).with(wallpaper).with(second)

        assertEquals(listOf(second, first), themes.of(SavedKind.THEME))
        assertTrue(themes.isUsed(second))
        assertFalse(themes.isUsed(first))
        assertTrue(themes.isUsed(wallpaper))
    }

    @Test
    fun `installing again moves the item up without duplicating it`() {
        val themes = MyThemes().with(first).with(second).with(first)

        assertEquals(listOf(first, second), themes.of(SavedKind.THEME))
        assertTrue(themes.isUsed(first))
    }

    @Test
    fun `deleting the used item only touches its own kind`() {
        val themes = MyThemes().with(wallpaper).with(first).without(first)

        assertEquals(listOf(wallpaper), themes.items)
        assertFalse(themes.isUsed(first))
        assertTrue(themes.isUsed(wallpaper))
    }

    @Test
    fun `survives a round trip and ignores broken data`() {
        val themes = MyThemes().with(first).with(wallpaper)

        assertEquals(themes, MyThemes.decode(themes.encode()))
        assertEquals(MyThemes(), MyThemes.decode(null))
        assertEquals(MyThemes(), MyThemes.decode("not json"))
    }
}
