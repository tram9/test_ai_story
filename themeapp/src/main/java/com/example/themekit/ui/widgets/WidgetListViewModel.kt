package com.example.themekit.ui.widgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.model.WidgetSpec
import com.example.themekit.data.repository.ContentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** Một mục widget và các mẫu app dựng được trong đó. */
data class WidgetCategory(val key: String, val title: String, val items: List<ContentItem>)

data class WidgetListState(
    /** null = đang tải. */
    val categories: List<WidgetCategory>? = null,
    val selected: Int = 0,
    val error: String? = null,
)

/**
 * App tự vẽ được đồng hồ kim (1), giờ số (3), lịch (4) và ảnh / câu trích (5). Pin, thời tiết,
 * bảng điều khiển, GIF... cần dữ liệu hoặc hiệu ứng chưa có nên không đưa ra, tránh thêm
 * widget khác với hình đã chọn.
 */
internal fun WidgetSpec.isSupported(): Boolean =
    type in setOf(1, 3, 4, 5) &&
        (backgroundSmall != null || backgroundMedium != null || backgroundLarge != null)

@HiltViewModel
class WidgetListViewModel @Inject constructor(
    private val repository: ContentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WidgetListState())
    val state: StateFlow<WidgetListState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = WidgetListState()
        viewModelScope.launch {
            try {
                val groups = repository.page(ContentType.WIDGET, offset = 0, fetchSize = TAB_COUNT)
                    .filter { it.items.isNotEmpty() }
                // Phải đọc từng mục mới biết mục nào có mẫu dùng được; đọc song song cho nhanh.
                var failure: Exception? = null
                val categories = coroutineScope {
                    groups.map { group ->
                        async {
                            val key = group.items.first().key
                            val items = try {
                                repository.category(ContentType.WIDGET, key).items
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                failure = e
                                emptyList()
                            }
                            WidgetCategory(key, group.title, items.filter { it.widget?.isSupported() == true })
                        }
                    }.awaitAll()
                }.filter { it.items.isNotEmpty() }
                if (categories.isEmpty()) failure?.let { throw it }
                _state.value = WidgetListState(categories = categories)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    fun select(index: Int) = _state.update { it.copy(selected = index) }

    private companion object {
        const val TAB_COUNT = 30
    }
}
