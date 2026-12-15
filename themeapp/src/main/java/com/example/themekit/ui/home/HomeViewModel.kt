package com.example.themekit.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.repository.ContentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    /** Mỗi tab là một mục theme của server. */
    val tabs: List<ContentGroup> = emptyList(),
    val selected: Int = 0,
    /** Theme của tab đang chọn; null = đang tải. */
    val themes: List<ContentItem>? = null,
    val error: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: ContentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val cache = mutableMapOf<String, List<ContentItem>>()
    private var themesJob: Job? = null

    init {
        loadTabs()
    }

    fun retry() {
        if (_state.value.tabs.isEmpty()) loadTabs() else select(_state.value.selected)
    }

    private fun loadTabs() {
        _state.value = HomeUiState()
        viewModelScope.launch {
            try {
                val tabs = repository.page(ContentType.THEME, offset = 0, fetchSize = TAB_COUNT)
                    .filter { it.items.isNotEmpty() }
                _state.value = HomeUiState(tabs = tabs, themes = if (tabs.isEmpty()) emptyList() else null)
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
        // Mỗi mục của trang theme chỉ có một bìa bộ sưu tập; theme thật nằm trong bộ đó.
        val key = tab.items.first().key
        themesJob?.cancel()
        _state.update { it.copy(selected = index, themes = cache[key], error = null) }
        if (key in cache) return
        themesJob = viewModelScope.launch {
            try {
                val themes = repository.category(ContentType.THEME, key).items
                cache[key] = themes
                _state.update { it.copy(themes = themes) }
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
