package com.example.themekit.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.themekit.data.apply.ApplyResult
import com.example.themekit.data.apply.ContentApplierResolver
import com.example.themekit.data.apply.WidgetApplier
import com.example.themekit.data.apply.bestImageUrl
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.model.ResourceDetail
import com.example.themekit.data.repository.ContentRepository
import com.example.themekit.ui.navigation.DetailRoute
import com.example.themekit.widget.WidgetSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Error(val message: String) : DetailUiState
    data class Success(val detail: ResourceDetail) : DetailUiState
}

/** Trạng thái của nút Apply. Success/NotSupported/Error là kết quả một lần, UI gọi [DetailViewModel.consumeApplyResult]. */
sealed interface ApplyUiState {
    data object Idle : ApplyUiState
    data object Applying : ApplyUiState
    data class Success(val type: ContentType) : ApplyUiState
    data object NotSupported : ApplyUiState
    data class Error(val message: String) : ApplyUiState
}

/** Fetches `resource/{key}` — the step that yields the downloadable asset URL. */
@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ContentRepository,
    private val appliers: ContentApplierResolver,
    private val widgetApplier: WidgetApplier,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<DetailRoute>()
    val type: ContentType = ContentType.fromPath(route.type)

    private val _state = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    private val _applyState = MutableStateFlow<ApplyUiState>(ApplyUiState.Idle)
    val applyState: StateFlow<ApplyUiState> = _applyState.asStateFlow()

    /** Cỡ widget sẽ ghim; mặc định Vừa vì ảnh mẫu của server là khổ ngang. */
    private val _widgetSize = MutableStateFlow(WidgetSize.MEDIUM)
    val widgetSize: StateFlow<WidgetSize> = _widgetSize.asStateFlow()

    fun selectWidgetSize(size: WidgetSize) {
        _widgetSize.value = size
    }

    init {
        load()
    }

    fun load() {
        _state.value = DetailUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val detail = repository.resource(type, route.key)
                // resource/{key} không trả ảnh nào -> dùng ảnh thumb truyền kèm.
                val filled = if (detail.bestImageUrl() == null && route.thumb.isNotBlank()) {
                    detail.copy(thumbUrl = route.thumb, previewUrls = listOf(route.thumb))
                } else detail
                DetailUiState.Success(filled)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DetailUiState.Error(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    /** Áp dụng nội dung đang xem (đặt hình nền, ghim icon...). Bỏ qua nếu đang chạy. */
    fun apply() {
        val detail = (_state.value as? DetailUiState.Success)?.detail ?: return
        if (_applyState.value == ApplyUiState.Applying) return
        _applyState.value = ApplyUiState.Applying
        viewModelScope.launch {
            val result = if (type == ContentType.WIDGET) {
                widgetApplier.apply(detail, _widgetSize.value)
            } else {
                appliers.forType(type).apply(detail)
            }
            _applyState.value = when (result) {
                ApplyResult.Success -> ApplyUiState.Success(type)
                ApplyResult.NotSupported -> ApplyUiState.NotSupported
                is ApplyResult.Failure -> ApplyUiState.Error(result.message)
            }
        }
    }

    /** UI đã hiển thị kết quả -> về Idle. */
    fun consumeApplyResult() {
        if (_applyState.value != ApplyUiState.Applying) _applyState.value = ApplyUiState.Idle
    }
}
