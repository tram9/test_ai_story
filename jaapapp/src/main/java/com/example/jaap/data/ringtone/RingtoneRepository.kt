package com.example.jaap.data.ringtone

import android.content.Context
import com.example.jaap.data.content.ContentCatalog
import com.example.jaap.data.content.ContentCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Danh sách nhạc chuông + file âm thanh cục bộ của từng bài.
 * Hiện nhạc nằm trong assets; [audioFile] chép ra cache để MediaPlayer và MediaStore đọc như file thường.
 * Khi có server: [all] gọi API, [audioFile] tải URL về cùng chỗ đó.
 */
class RingtoneRepository(
    private val context: Context,
    private val catalog: ContentCatalog,
) {
    private val ringtones: List<Ringtone> by lazy {
        catalog.entries.map { e ->
            Ringtone(
                id = e.id.toString(),
                title = e.title,
                category = e.category,
                subtitle = e.categoryLabel,
                durationSec = e.durationSec,
                audioAsset = "${ContentCatalog.ROOT}/${e.ringtone}",
                coverUri = ContentCatalog.assetUri(e.thumbCard),
                bannerUri = ContentCatalog.assetUri(e.thumbBanner),
            )
        }
    }

    fun all(): List<Ringtone> = ringtones

    fun categories(): List<ContentCategory> = catalog.categories

    fun get(id: String): Ringtone? = ringtones.firstOrNull { it.id == id }

    /** File mp3 của [ringtone] trong cache; chép từ assets nếu chưa có. Chạy trên IO. */
    suspend fun audioFile(ringtone: Ringtone): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "ringtones").apply { mkdirs() }
        val file = File(dir, "${ringtone.id}.mp3")
        if (!file.exists() || file.length() == 0L) {
            // Ghi ra file tạm rồi đổi tên: tránh để lại file dở dang nếu bị huỷ giữa chừng.
            val tmp = File(dir, "${ringtone.id}.tmp")
            context.assets.open(ringtone.audioAsset).use { input -> tmp.outputStream().use { input.copyTo(it) } }
            tmp.renameTo(file)
        }
        file
    }
}
