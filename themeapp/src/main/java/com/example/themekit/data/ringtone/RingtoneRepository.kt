package com.example.themekit.data.ringtone

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Nguồn danh sách nhạc chuông + file âm thanh cục bộ của từng bài.
 * Bản demo: danh sách nằm trong code và file WAV được tạo lần đầu cần dùng, lưu ở cache.
 * Bản thật: [all] gọi API, [audioFile] tải `resourceUrl` về cùng chỗ đó.
 */
class RingtoneRepository(private val context: Context) {

    fun all(): List<Ringtone> = RingtoneCatalog.all

    fun categories(): List<String> = RingtoneCatalog.categories

    fun get(id: String): Ringtone? = RingtoneCatalog.all.firstOrNull { it.id == id }

    /** File âm thanh của [ringtone]; tạo nếu chưa có. Chạy trên IO. */
    suspend fun audioFile(ringtone: Ringtone): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "ringtones").apply { mkdirs() }
        val file = File(dir, "${ringtone.id}.wav")
        if (!file.exists() || file.length() == 0L) {
            // Ghi ra file tạm rồi đổi tên: tránh để lại file dở dang nếu bị huỷ giữa chừng.
            val tmp = File(dir, "${ringtone.id}.tmp")
            tmp.writeBytes(ToneSynth.renderWav(ringtone.tone, ringtone.durationSec))
            tmp.renameTo(file)
        }
        file
    }
}
