package com.example.themekit.ui.wallpaper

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

data class WallpaperListState(
    /** Mỗi tab là một mục hình nền của server. */
    val tabs: List<ContentGroup> = emptyList(),
    val selected: Int = 0,
    /** Hình nền của tab đang chọn; null = đang tải. */
    val wallpapers: List<ContentItem>? = null,
    val error: String? = null,
) {
    /** Key bộ sưu tập của tab đang chọn. */
    val categoryKey: String? get() = tabs.getOrNull(selected)?.items?.first()?.key
}

@HiltViewModel
class WallpaperListViewModel @Inject constructor(
    private val repository: ContentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WallpaperListState())
    val state: StateFlow<WallpaperListState> = _state.asStateFlow()

    private val cache = mutableMapOf<String, List<ContentItem>>()
    private var wallpapersJob: Job? = null

    init {
        loadTabs()
    }

    fun retry() {
        if (_state.value.tabs.isEmpty()) loadTabs() else select(_state.value.selected)
    }

    private fun loadTabs() {
        _state.value = WallpaperListState()
        viewModelScope.launch {
            try {
                val tabs = repository.page(ContentType.WALLPAPER, offset = 0, fetchSize = TAB_COUNT)
                    // "Test" là mục thử của server, không phải nội dung cho người dùng.
                    .filter { it.items.isNotEmpty() && !it.title.equals("Test", ignoreCase = true) }
                _state.value = WallpaperListState(tabs = tabs, wallpapers = if (tabs.isEmpty()) emptyList() else null)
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
        val key = tab.items.first().key
        wallpapersJob?.cancel()
        _state.update { it.copy(selected = index, wallpapers = cache[key], error = null) }
        if (key in cache) return
        wallpapersJob = viewModelScope.launch {
            try {
                val wallpapers = repository.wallpapers(key)
                cache[key] = wallpapers
                _state.update { it.copy(wallpapers = wallpapers) }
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

/** Hình nền trong một mục, với ảnh là hình nền sạch thay cho ảnh xem trước ghép của server. */
internal suspend fun ContentRepository.wallpapers(categoryKey: String): List<ContentItem> =
    category(ContentType.WALLPAPER, categoryKey).items.map { it.copy(thumbUrl = it.wallpaperUrl ?: it.thumbUrl) }
