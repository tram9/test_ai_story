package com.example.themekit.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.repository.ContentRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BrowseUiState(
    val groups: List<ContentGroup> = emptyList(),
    /** First page / pull-to-refresh in progress. */
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    /** Set when the first page failed; the list is empty and shows a retry view. */
    val error: String? = null,
    /** Set when a later page failed; existing groups stay visible. */
    val loadMoreError: String? = null,
)

/** Lists groups of one [ContentType], paging with offset + fetch_size. */
@HiltViewModel(assistedFactory = BrowseViewModel.Factory::class)
class BrowseViewModel @AssistedInject constructor(
    @Assisted val type: ContentType,
    private val repository: ContentRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(type: ContentType): BrowseViewModel
    }

    private val _state = MutableStateFlow(BrowseUiState())
    val state: StateFlow<BrowseUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        loadJob?.cancel()
        _state.update { it.copy(isRefreshing = true, error = null, loadMoreError = null) }
        loadJob = viewModelScope.launch {
            try {
                val groups = repository.page(type, offset = 0, fetchSize = PAGE_SIZE)
                _state.value = BrowseUiState(groups = groups, endReached = groups.size < PAGE_SIZE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isRefreshing = false, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.isRefreshing || current.isLoadingMore || current.endReached || current.groups.isEmpty()) return
        _state.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        loadJob = viewModelScope.launch {
            try {
                val next = repository.page(type, offset = current.groups.size, fetchSize = PAGE_SIZE)
                _state.update {
                    it.copy(
                        groups = it.groups + next,
                        isLoadingMore = false,
                        endReached = next.size < PAGE_SIZE,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoadingMore = false, loadMoreError = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    companion object {
        /** Groups per request (`fetch_size`). */
        const val PAGE_SIZE = 4
    }
}
