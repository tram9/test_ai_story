package com.example.jaap.ui.jaap

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.jaap.data.jaap.JaapSound
import com.example.jaap.data.jaap.JaapStats
import com.example.jaap.data.jaap.JaapStatsStore
import com.example.jaap.data.jaap.Mantra
import com.example.jaap.data.jaap.MantraCatalog
import com.example.jaap.ui.navigation.JaapPlayRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class JaapHomeViewModel(store: JaapStatsStore) : ViewModel() {
    val stats: StateFlow<JaapStats> = store.stats
    val mantras: List<Mantra> = MantraCatalog.all
}

data class JaapPlayState(
    val mantra: Mantra,
    val target: Int,
    val count: Int = 0,
    val muted: Boolean = false,
    /** Tự đếm mỗi [AUTO_INTERVAL_MS] ms. */
    val auto: Boolean = false,
    /** Hộp thoại "Jaap Complete". */
    val showComplete: Boolean = false,
    /** Hộp thoại "N Jaap remaining" khi bấm thoát giữa chừng. */
    val showExit: Boolean = false,
) {
    val remaining: Int get() = target - count
}

class JaapPlayViewModel(
    savedStateHandle: SavedStateHandle,
    private val stats: JaapStatsStore,
    private val sound: JaapSound,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<JaapPlayRoute>()

    private val _state = MutableStateFlow(
        JaapPlayState(MantraCatalog.get(route.mantraId) ?: MantraCatalog.all.first(), route.target.coerceAtLeast(1)),
    )
    val state: StateFlow<JaapPlayState> = _state.asStateFlow()

    private var autoJob: Job? = null

    init {
        viewModelScope.launch { sound.prepare() }
    }

    /** Một lần chạm hạt. Đang mở hộp thoại hoặc đã đủ mục tiêu thì bỏ qua. */
    fun tap() {
        val s = _state.value
        if (s.showComplete || s.showExit || s.count >= s.target) return
        val count = s.count + 1
        stats.record()
        if (!s.muted) sound.playBead()
        val done = count >= s.target
        if (done) autoJob?.cancel()
        _state.update { it.copy(count = count, auto = it.auto && !done, showComplete = done) }
    }

    fun toggleAuto() {
        if (_state.value.auto) stopAuto() else startAuto()
    }

    private fun startAuto() {
        val s = _state.value
        if (s.count >= s.target) return
        _state.update { it.copy(auto = true) }
        autoJob?.cancel()
        autoJob = viewModelScope.launch {
            while (isActive) {
                delay(AUTO_INTERVAL_MS)
                tap()
            }
        }
    }

    /** Dừng tự đếm (cũng gọi khi app xuống nền để không đếm lúc người dùng không nhìn). */
    fun stopAuto() {
        autoJob?.cancel()
        _state.update { it.copy(auto = false) }
    }

    fun toggleMute() = _state.update { it.copy(muted = !it.muted) }

    fun reset() {
        stopAuto()
        _state.update { it.copy(count = 0, showComplete = false) }
    }

    /** true = thoát được ngay; false = đã mở hộp thoại hỏi lại (đang tụng dở). */
    fun requestExit(): Boolean {
        val s = _state.value
        if (s.count in 1 until s.target) {
            stopAuto()
            _state.update { it.copy(showExit = true) }
            return false
        }
        return true
    }

    fun dismissExit() = _state.update { it.copy(showExit = false) }

    private companion object {
        const val AUTO_INTERVAL_MS = 1500L
    }
}
