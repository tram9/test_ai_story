package com.example.themekit.ui.ringtone

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.themekit.R
import com.example.themekit.data.apply.ApplyResult
import com.example.themekit.data.ringtone.Ringtone
import com.example.themekit.data.ringtone.RingtoneAction
import com.example.themekit.data.ringtone.RingtoneApplier
import com.example.themekit.data.ringtone.RingtonePlayer
import com.example.themekit.data.ringtone.RingtoneRepository
import com.example.themekit.ui.navigation.RingtonePlayerRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RingtonePlayerViewModel(
    savedStateHandle: SavedStateHandle,
    repository: RingtoneRepository,
    val player: RingtonePlayer,
    private val applier: RingtoneApplier,
) : ViewModel() {

    private val all = repository.all()

    private val _current = MutableStateFlow(
        all.first { it.id == savedStateHandle.toRoute<RingtonePlayerRoute>().id },
    )
    /** Bài đang hiển thị ở màn Now playing (đổi khi bấm bài trước/sau). */
    val current: StateFlow<Ringtone> = _current.asStateFlow()

    private val _busy = MutableStateFlow(false)
    /** Đang ghi file vào hệ thống -> khoá nút để khỏi bấm lặp. */
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val messages = Channel<Int>(Channel.BUFFERED)
    /** Thông báo một lần (id string) để hiện Toast. */
    val events: Flow<Int> = messages.receiveAsFlow()

    init {
        // Mở từ danh sách đúng bài đang phát thì giữ nguyên tiến độ; ngược lại phát bài này từ đầu.
        if (player.state.value.currentId != _current.value.id) player.play(_current.value)
    }

    fun togglePlay() = player.toggle(_current.value)

    fun seekTo(positionMs: Int) = player.seekTo(positionMs)

    fun next() = step(+1)

    fun previous() = step(-1)

    private fun step(delta: Int) {
        val index = all.indexOfFirst { it.id == _current.value.id }
        val target = all[(index + delta).mod(all.size)]
        _current.update { target }
        player.play(target)
    }

    /**
     * Gọi khi mọi quyền đã đủ. [contactUri] chỉ dùng cho [RingtoneAction.CONTACT].
     * Kết quả báo qua [events].
     */
    fun apply(action: RingtoneAction, contactUri: Uri? = null) {
        if (_busy.value) return
        val ringtone = _current.value
        viewModelScope.launch {
            _busy.value = true
            val result = when (action) {
                RingtoneAction.RINGTONE, RingtoneAction.NOTIFICATION -> applier.setDefault(ringtone, action)
                RingtoneAction.CONTACT ->
                    if (contactUri == null) ApplyResult.Failure("No contact") else applier.setForContact(ringtone, contactUri)
            }
            _busy.value = false
            messages.send(messageFor(action, result))
        }
    }

    @StringRes
    private fun messageFor(action: RingtoneAction, result: ApplyResult): Int =
        if (result !is ApplyResult.Success) {
            R.string.ringtone_set_failed
        } else {
            when (action) {
                RingtoneAction.RINGTONE -> R.string.ringtone_set_ringtone_ok
                RingtoneAction.NOTIFICATION -> R.string.ringtone_set_notification_ok
                RingtoneAction.CONTACT -> R.string.ringtone_set_contact_ok
            }
        }

    fun showMessage(@StringRes message: Int) {
        messages.trySend(message)
    }
}
