package com.example.themekit.ui.iconsets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.repository.ContentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

data class IconSetsUiState(
    /** Mỗi tab là một mục bộ icon của server. */
    val tabs: List<ContentGroup> = emptyList(),
    val selected: Int = 0,
    /** Bộ icon của tab đang chọn; null = đang tải. */
    val sets: List<ContentItem>? = null,
    val error: String? = null,
)

@HiltViewModel
class IconSetsViewModel @Inject constructor(
    private val repository: ContentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(IconSetsUiState())
    val state: StateFlow<IconSetsUiState> = _state.asStateFlow()

    private val cache = mutableMapOf<String, List<ContentItem>>()
    private var setsJob: Job? = null

    init {
        loadTabs()
    }

    fun retry() {
        if (_state.value.tabs.isEmpty()) loadTabs() else select(_state.value.selected)
    }

    private fun loadTabs() {
        _state.value = IconSetsUiState()
        viewModelScope.launch {
            try {
                val tabs = repository.page(ContentType.ICON, offset = 0, fetchSize = TAB_COUNT)
                    .filter { it.items.isNotEmpty() }
                _state.value = IconSetsUiState(tabs = tabs, sets = if (tabs.isEmpty()) emptyList() else null)
                if (tabs.isNotEmpty()) select(0)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    fun select(index: Int) {
        val tab = _state.value.tabs.getOrNull(index) ?: return
        // Mỗi mục chỉ có một bìa bộ sưu tập; các bộ icon thật nằm trong đó.
        val key = tab.items.first().key
        setsJob?.cancel()
        _state.update { it.copy(selected = index, sets = cache[key], error = null) }
        if (key in cache) return
        setsJob = viewModelScope.launch {
            try {
                val sets = repository.category(ContentType.ICON, key).items
                cache[key] = sets
                _state.update { it.copy(sets = sets) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    private companion object {
        const val TAB_COUNT = 30
    }
}
