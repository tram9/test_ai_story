package com.example.themekit.ui.ringtone

import androidx.lifecycle.ViewModel
import com.example.themekit.data.ringtone.Ringtone
import com.example.themekit.data.ringtone.RingtonePlayer
import com.example.themekit.data.ringtone.RingtoneRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RingtoneListState(
    val query: String = "",
    /** null = tab "All". */
    val category: String? = null,
    val categories: List<String> = emptyList(),
    /** Bài nổi bật ở banner. */
    val featured: Ringtone? = null,
    /** Danh sách "Popular sounds" sau khi lọc theo tab + ô tìm kiếm. */
    val items: List<Ringtone> = emptyList(),
)

class RingtoneListViewModel(
    private val repository: RingtoneRepository,
    /** Public để màn hình đọc trạng thái play/pause của từng dòng. */
    val player: RingtonePlayer,
) : ViewModel() {

    private val all = repository.all()

    private val _state = MutableStateFlow(
        RingtoneListState(categories = repository.categories(), featured = all.firstOrNull(), items = all),
    )
    val state: StateFlow<RingtoneListState> = _state.asStateFlow()

    fun onQueryChange(query: String) = _state.update { filtered(it.copy(query = query)) }

    fun onCategory(category: String?) = _state.update { filtered(it.copy(category = category)) }

    fun toggle(ringtone: Ringtone) = player.toggle(ringtone)

    private fun filtered(s: RingtoneListState): RingtoneListState {
        val q = s.query.trim()
        return s.copy(
            items = all.filter { r ->
                (s.category == null || r.category == s.category) &&
                    (q.isEmpty() || r.title.contains(q, ignoreCase = true))
            },
        )
    }

    /** Rời khỏi mục Ringtone (màn danh sách bị đóng): tắt nhạc đang phát. */
    override fun onCleared() = player.stop()
}
