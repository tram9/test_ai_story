package com.example.jaap.ui.wallpaper

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.jaap.R
import com.example.jaap.data.apply.ApplyResult
import com.example.jaap.data.content.ContentCategory
import com.example.jaap.data.wallpaper.Wallpaper
import com.example.jaap.data.wallpaper.WallpaperApplier
import com.example.jaap.data.wallpaper.WallpaperRepository
import com.example.jaap.data.wallpaper.WallpaperStore
import com.example.jaap.ui.navigation.WallpaperDetailRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WallpaperListState(
    /** null = tab "All". */
    val category: String? = null,
    /** Chỉ hiện hình đã thả tim (bấm tim ở góc phải thanh tiêu đề). */
    val favoritesOnly: Boolean = false,
    val categories: List<ContentCategory> = emptyList(),
    val items: List<Wallpaper> = emptyList(),
)

class WallpaperListViewModel(
    repository: WallpaperRepository,
    val store: WallpaperStore,
) : ViewModel() {

    private val all = repository.all()
    private val categories = repository.categories()
    private val filter = MutableStateFlow<Pair<String?, Boolean>>(null to false)

    val state: StateFlow<WallpaperListState> = combine(filter, store.favorites) { (category, favoritesOnly), favorites ->
        WallpaperListState(
            category = category,
            favoritesOnly = favoritesOnly,
            categories = categories,
            items = all.filter { (category == null || it.category == category) && (!favoritesOnly || it.id in favorites) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WallpaperListState(categories = categories, items = all))

    fun selectCategory(category: String?) = filter.update { it.copy(first = category) }

    fun toggleFavoritesOnly() = filter.update { it.copy(second = !it.second) }

    fun toggleFavorite(id: String) = store.toggleFavorite(id)
}

/** Sự kiện một lần của màn chi tiết. */
sealed interface WallpaperEvent {
    data class Message(@StringRes val text: Int) : WallpaperEvent
    /** Đặt hình nền xong -> sang màn thành công. */
    data object Applied : WallpaperEvent
}

class WallpaperDetailViewModel(
    savedStateHandle: SavedStateHandle,
    repository: WallpaperRepository,
    val store: WallpaperStore,
    private val applier: WallpaperApplier,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<WallpaperDetailRoute>()

    /** Các hình vuốt qua lại được: cùng nhóm với hình vừa bấm (rỗng = tất cả). */
    val items: List<Wallpaper> = repository.all().filter { route.category.isEmpty() || it.category == route.category }
    val startIndex: Int = items.indexOfFirst { it.id == route.id }.coerceAtLeast(0)

    private val _applying = MutableStateFlow(false)
    /** Đang đặt hình nền -> hiện vòng xoay "Loading". */
    val applying: StateFlow<Boolean> = _applying.asStateFlow()

    private val _download = MutableStateFlow<Int?>(null)
    /** Tiến độ tải 0..100; null = không tải. */
    val download: StateFlow<Int?> = _download.asStateFlow()

    private val events = Channel<WallpaperEvent>(Channel.BUFFERED)
    val eventFlow: Flow<WallpaperEvent> = events.receiveAsFlow()

    fun apply(wallpaper: Wallpaper, flags: Int) {
        if (_applying.value) return
        viewModelScope.launch {
            _applying.value = true
            val result = applier.apply(wallpaper, flags)
            _applying.value = false
            events.send(if (result is ApplyResult.Success) WallpaperEvent.Applied else WallpaperEvent.Message(R.string.wallpaper_set_failed))
        }
    }

    fun download(wallpaper: Wallpaper) {
        if (_download.value != null) return
        viewModelScope.launch {
            _download.value = 0
            val result = applier.download(wallpaper) { progress -> _download.value = progress }
            if (result is ApplyResult.Success) {
                store.markDownloaded(wallpaper.id)
                _download.value = 100
                delay(600) // để người dùng kịp thấy 100%
            } else {
                events.send(WallpaperEvent.Message(R.string.wallpaper_download_failed))
            }
            _download.value = null
        }
    }

    fun toggleFavorite(id: String) = store.toggleFavorite(id)

    fun message(@StringRes text: Int) {
        events.trySend(WallpaperEvent.Message(text))
    }
}
