package com.example.themekit.ui.category

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.themekit.data.model.CategoryResources
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.repository.ContentRepository
import com.example.themekit.ui.navigation.CategoryRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CategoryUiState {
    data object Loading : CategoryUiState
    data class Error(val message: String) : CategoryUiState
    data class Success(val category: CategoryResources) : CategoryUiState
}

@HiltViewModel
class CategoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ContentRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<CategoryRoute>()
    val type: ContentType = ContentType.fromPath(route.type)
    val title: String = route.title

    private val _state = MutableStateFlow<CategoryUiState>(CategoryUiState.Loading)
    val state: StateFlow<CategoryUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = CategoryUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                CategoryUiState.Success(repository.category(type, route.key))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CategoryUiState.Error(e.message ?: e.javaClass.simpleName)
            }
        }
    }
}
