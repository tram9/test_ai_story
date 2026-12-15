package com.example.themekit.ui.widgets

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.themekit.data.apply.ApplyResult
import com.example.themekit.data.apply.WidgetApplier
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.model.ResourceDetail
import com.example.themekit.data.repository.ContentRepository
import com.example.themekit.data.repository.topThemes
import com.example.themekit.ui.navigation.WidgetSizeRoute
import com.example.themekit.widget.WidgetPinCallbackReceiver
import com.example.themekit.widget.WidgetSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

data class WidgetSizeState(
    val detail: ResourceDetail? = null,
    val error: String? = null,
    val busy: Boolean = false,
    /** Lỗi khi thêm widget. */
    val addError: String? = null,
    /** Launcher đã báo thêm xong -> hiện màn thành công. */
    val added: Boolean = false,
    /** Mục theme gợi ý ở màn thành công; null = đang tải. */
    val topThemes: ContentGroup? = null,
)

@HiltViewModel
class WidgetSizeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ContentRepository,
    private val applier: WidgetApplier,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<WidgetSizeRoute>()
    private val _state = MutableStateFlow(WidgetSizeState())
    val state: StateFlow<WidgetSizeState> = _state.asStateFlow()

    private var requested = false

    init {
        load()
        viewModelScope.launch {
            WidgetPinCallbackReceiver.added.collect {
                if (requested) {
                    requested = false
                    _state.update { it.copy(added = true) }
                    loadTopThemes()
                }
            }
        }
    }

    fun load() {
        _state.update { it.copy(error = null) }
        viewModelScope.launch {
            try {
                val detail = repository.resource(ContentType.WIDGET, route.key)
                _state.update {
                    it.copy(detail = detail, error = if (detail.widget == null) "This widget is not available" else null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    fun add(size: WidgetSize) {
        val detail = _state.value.detail ?: return
        if (_state.value.busy) return
        requested = true
        _state.update { it.copy(busy = true, addError = null) }
        viewModelScope.launch {
            val failure = when (val result = applier.apply(detail, size)) {
                ApplyResult.Success -> null
                ApplyResult.NotSupported -> "Not supported on this device"
                is ApplyResult.Failure -> result.message
            }
            _state.update { it.copy(busy = false, addError = failure) }
        }
    }

    /** Quay lại màn chọn cỡ từ màn thành công. */
    fun closeSuccess() = _state.update { it.copy(added = false) }

    private fun loadTopThemes() {
        if (_state.value.topThemes != null) return
        viewModelScope.launch {
            try {
                val themes = repository.topThemes()
                _state.update { it.copy(topThemes = themes) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Chỉ là gợi ý thêm: lỗi thì để ô trống.
            }
        }
    }
}
