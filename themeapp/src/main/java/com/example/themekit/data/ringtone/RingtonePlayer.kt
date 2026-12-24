package com.example.themekit.data.ringtone

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerState(
    /** Bài đang được nạp/phát/tạm dừng; null = chưa phát gì. */
    val currentId: String? = null,
    val isPlaying: Boolean = false,
    /** Đang chuẩn bị file (lần đầu phải tạo file WAV). */
    val preparing: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
)

/**
 * Bộ phát dùng chung cho cả danh sách lẫn màn Now playing (singleton trong Koin), nên bấm play ở
 * danh sách rồi mở player vẫn nghe liền mạch, và icon play/pause ở hai màn luôn khớp nhau.
 */
class RingtonePlayer(private val repository: RingtoneRepository) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var media: MediaPlayer? = null
    private var loadJob: Job? = null
    private var tickJob: Job? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    /** Bấm play/pause: cùng bài thì đảo trạng thái, khác bài thì chuyển sang bài đó. */
    fun toggle(ringtone: Ringtone) {
        val s = _state.value
        when {
            s.currentId != ringtone.id -> play(ringtone)
            s.isPlaying -> pause()
            media != null -> resume()
            else -> play(ringtone)
        }
    }

    /** Phát [ringtone] từ đầu (bỏ bài đang phát nếu có). */
    fun play(ringtone: Ringtone) {
        release()
        _state.value = PlayerState(currentId = ringtone.id, preparing = true)
        loadJob = scope.launch {
            try {
                val file = repository.audioFile(ringtone)
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    setDataSource(file.path)
                    setOnPreparedListener { mp ->
                        _state.update { it.copy(preparing = false, durationMs = mp.duration) }
                        mp.start()
                        _state.update { it.copy(isPlaying = true) }
                        startTicking()
                    }
                    setOnCompletionListener {
                        // Hết bài: về đầu và dừng, bấm play sẽ phát lại.
                        stopTicking()
                        _state.update { it.copy(isPlaying = false, positionMs = 0) }
                    }
                    setOnErrorListener { _, what, extra ->
                        Log.e(TAG, "MediaPlayer error $what/$extra")
                        release()
                        true
                    }
                }
                media = player
                player.prepareAsync()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "play failed for ${ringtone.id}", e)
                release()
            }
        }
    }

    fun pause() {
        val player = media ?: return
        if (player.isPlaying) player.pause()
        stopTicking()
        _state.update { it.copy(isPlaying = false, positionMs = player.currentPosition) }
    }

    private fun resume() {
        val player = media ?: return
        player.start()
        _state.update { it.copy(isPlaying = true) }
        startTicking()
    }

    fun seekTo(positionMs: Int) {
        val player = media ?: return
        player.seekTo(positionMs)
        _state.update { it.copy(positionMs = positionMs) }
    }

    /** Dừng hẳn và nhả MediaPlayer (khi rời khỏi mục nhạc chuông). */
    fun stop() = release()

    private fun release() {
        loadJob?.cancel()
        stopTicking()
        media?.run {
            setOnPreparedListener(null)
            setOnCompletionListener(null)
            setOnErrorListener(null)
            release()
        }
        media = null
        _state.value = PlayerState()
    }

    /** Hỏi vị trí phát 5 lần/giây để thanh trượt chạy mượt. */
    private fun startTicking() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val player = media ?: break
                _state.update { it.copy(positionMs = player.currentPosition) }
                delay(200)
            }
        }
    }

    private fun stopTicking() {
        tickJob?.cancel()
        tickJob = null
    }

    private companion object {
        const val TAG = "RingtonePlayer"
    }
}
