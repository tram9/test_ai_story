package com.example.themekit.data.mytheme

import android.content.Context
import com.example.themekit.data.model.WidgetSpec
import com.example.themekit.widget.WidgetSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Bốn tab của màn My Theme. */
@Serializable
enum class SavedKind { THEME, ICONS, WIDGET, WALLPAPER }

/** Một mục người dùng đã cài, đủ để vẽ ô trong My Theme và mở lại màn cài của nó. */
@Serializable
data class SavedItem(
    val kind: SavedKind,
    val key: String,
    val title: String = "",
    val thumbUrl: String = "",
    /** Bộ icon: vài icon đầu để vẽ ô xem trước. */
    val icons: List<String> = emptyList(),
    /** Bộ icon tự thiết kế (mở lại bằng đường của DIY). */
    val diy: Boolean = false,
    /** Widget: mẫu và cỡ đã ghim. */
    val widget: WidgetSpec? = null,
    val widgetSize: WidgetSize? = null,
    /** Hình nền: key bộ sưu tập, để mở lại đúng màn vuốt. */
    val categoryKey: String = "",
    /** Khác rỗng khi là phần icon, widget, hình nền cài từ trong theme: mở lại thì vào màn cài theme đó. */
    val themeKey: String = "",
    val themeThumb: String = "",
)

/** Danh sách mới nhất đứng trước; [used] là key vừa cài gần nhất của mỗi loại. */
@Serializable
data class MyThemes(
    val items: List<SavedItem> = emptyList(),
    val used: Map<SavedKind, String> = emptyMap(),
) {
    fun of(kind: SavedKind): List<SavedItem> = items.filter { it.kind == kind }

    fun isUsed(item: SavedItem): Boolean = used[item.kind] == item.key

    /** Cài lại mục đã có thì đưa lên đầu chứ không nhân đôi. */
    fun with(item: SavedItem) = MyThemes(
        items = listOf(item) + items.filterNot { it.kind == item.kind && it.key == item.key },
        used = used + (item.kind to item.key),
    )

    fun without(item: SavedItem) = MyThemes(
        items = items.filterNot { it.kind == item.kind && it.key == item.key },
        used = if (isUsed(item)) used - item.kind else used,
    )

    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** Chưa lưu gì hoặc dữ liệu hỏng thì coi như trống. */
        fun decode(raw: String?): MyThemes =
            raw?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() } ?: MyThemes()
    }
}

/** Lưu My Theme trên máy (SharedPreferences). Xoá một mục chỉ bỏ khỏi danh sách, không gỡ khỏi máy. */
class MyThemeStore(
    context: Context,
) {
    private val prefs = context.getSharedPreferences("my_theme", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(MyThemes.decode(prefs.getString(KEY, null)))
    val state: StateFlow<MyThemes> = _state.asStateFlow()

    fun save(item: SavedItem) = update { it.with(item) }

    fun delete(item: SavedItem) = update { it.without(item) }

    @Synchronized
    private fun update(change: (MyThemes) -> MyThemes) {
        val next = change(_state.value)
        _state.value = next
        prefs.edit().putString(KEY, next.encode()).apply()
    }

    private companion object {
        const val KEY = "data"
    }
}
