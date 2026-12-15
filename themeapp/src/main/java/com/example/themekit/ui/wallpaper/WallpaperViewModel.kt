package com.example.themekit.ui.wallpaper

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.themekit.data.apply.ApplyResult
import com.example.themekit.data.apply.WallpaperApplier
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.repository.ContentRepository
import com.example.themekit.data.repository.topThemes
import com.example.themekit.ui.navigation.WallpaperPagerRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WallpaperState(
    /** Hình được bấm ở lưới, hiện ngay trong lúc chờ cả danh sách. */
    val start: ContentItem,
    val wallpapers: List<ContentItem>? = null,
    val startIndex: Int = 0,
    val busy: Boolean = false,
    /** Lần đặt gần nhất bị lỗi -> hiện toast. */
    val failed: Boolean = false,
    /** Đặt xong -> màn "Wallpaper Set!". */
    val done: Boolean = false,
    /** Mục theme gợi ý ở màn thành công; null = đang tải. */
    val topThemes: ContentGroup? = null,
)

@HiltViewModel
class WallpaperViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ContentRepository,
    private val applier: WallpaperApplier,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<WallpaperPagerRoute>()

    private val _state = MutableStateFlow(WallpaperState(ContentItem(route.startKey, "", route.startUrl)))
    val state: StateFlow<WallpaperState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = try {
                repository.wallpapers(route.categoryKey)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList() // Mất mạng: vẫn còn hình đã bấm.
            }
            val start = _state.value.start
            val wallpapers = if (loaded.any { it.key == start.key }) loaded else listOf(start) + loaded
            _state.update {
                it.copy(wallpapers = wallpapers, startIndex = wallpapers.indexOfFirst { item -> item.key == start.key })
            }
        }
    }

    fun set(wallpaper: ContentItem, flags: Int) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, failed = false) }
        viewModelScope.launch {
            val ok = applier.applyUrl(wallpaper.thumbUrl, flags) == ApplyResult.Success
            _state.update { it.copy(busy = false, failed = !ok, done = ok) }
            if (ok) loadTopThemes()
        }
    }

    fun failureShown() = _state.update { it.copy(failed = false) }

    /** Quay lại màn chọn hình từ màn thành công. */
    fun closeSuccess() = _state.update { it.copy(done = false) }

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
