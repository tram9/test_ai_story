package com.example.themekit.ui.pager

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.repository.ContentRepository
import com.example.themekit.ui.navigation.ThemePagerRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ThemePagerState(
    val title: String,
    /** Theme được bấm ở Home, hiện ngay trong lúc chờ cả danh sách. */
    val start: ContentItem,
    val themes: List<ContentItem>? = null,
    val startIndex: Int = 0,
)

@HiltViewModel
class ThemePagerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ContentRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ThemePagerRoute>()

    private val _state = MutableStateFlow(
        ThemePagerState(route.title, ContentItem(route.startKey, "", route.startThumb)),
    )
    val state: StateFlow<ThemePagerState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = try {
                repository.category(ContentType.THEME, route.categoryKey).items
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList() // Mất mạng: vẫn cài được theme đã bấm.
            }
            val start = _state.value.start
            val themes = if (loaded.any { it.key == start.key }) loaded else listOf(start) + loaded
            _state.value = _state.value.copy(themes = themes, startIndex = themes.indexOfFirst { it.key == start.key })
        }
    }
}
