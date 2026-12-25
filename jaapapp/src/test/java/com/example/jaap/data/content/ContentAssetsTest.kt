package com.example.jaap.data.content

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kiểm tra bộ nội dung đóng gói trong APK: content.json khớp với các file thật trong assets. */
class ContentAssetsTest {

    private val root = File("src/main/assets/content")
    private val entries: List<ContentEntry> =
        Json { ignoreUnknownKeys = true }.decodeFromString(File(root, "content.json").readText())

    @Test
    fun hasAllItemsWithUniqueIds() {
        assertEquals(92, entries.size)
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
    }

    @Test
    fun everyEntryPointsToExistingFiles() {
        for (e in entries) {
            assertTrue("missing ${e.ringtone}", File(root, e.ringtone).length() > 0)
            assertTrue("missing ${e.wallpaper}", File(root, e.wallpaper).length() > 0)
            assertTrue("missing ${e.thumbBanner}", File(root, e.thumbBanner).length() > 0)
            assertTrue("missing ${e.thumbCard}", File(root, e.thumbCard).length() > 0)
            assertTrue("bad duration for ${e.id}", e.durationSec > 0)
        }
    }

    @Test
    fun mantraCoversExist() {
        for (m in com.example.jaap.data.jaap.MantraCatalog.all) {
            assertTrue("missing ${m.coverAsset}", File(root, m.coverAsset).length() > 0)
        }
    }

    @Test
    fun imagesHaveExpectedSizes() {
        fun size(path: String): Pair<Int, Int> {
            val img = javax.imageio.ImageIO.read(File(root, path))
            return img.width to img.height
        }
        for (e in entries) {
            assertEquals("wallpaper ${e.id}", 1080 to 2400, size(e.wallpaper))
            assertEquals("banner ${e.id}", 320 to 124, size(e.thumbBanner))
            assertEquals("card ${e.id}", 328 to 284, size(e.thumbCard))
        }
    }
}
