package com.example.jaap.data.jaap

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.jaap.data.ringtone.Note
import com.example.jaap.data.ringtone.Timbre
import com.example.jaap.data.ringtone.ToneSpec
import com.example.jaap.data.ringtone.ToneSynth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Tiếng "ting" mỗi lần chạm hạt. Dùng [SoundPool] (độ trễ thấp, phát chồng được khi chạm nhanh)
 * thay cho MediaPlayer. Âm được tạo bằng [ToneSynth] nên không cần file kèm theo.
 */
class JaapSound(private val context: Context) {

    private var pool: SoundPool? = null
    private var soundId = 0
    @Volatile private var loaded = false

    /** Tạo file + nạp vào SoundPool; gọi nhiều lần cũng chỉ làm một lần. */
    suspend fun prepare() = withContext(Dispatchers.IO) {
        if (pool != null) return@withContext
        val file = File(context.cacheDir, "jaap_bead.wav")
        if (!file.exists()) {
            file.writeBytes(ToneSynth.renderWav(ToneSpec(bpm = 60, timbre = Timbre.BELL, melody = listOf(Note(81, 1f))), seconds = 1))
        }
        val soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        soundPool.setOnLoadCompleteListener { _, _, status -> loaded = status == 0 }
        soundId = soundPool.load(file.path, 1)
        pool = soundPool
    }

    fun playBead() {
        if (loaded) pool?.play(soundId, 1f, 1f, 1, 0, 1f)
    }
}
