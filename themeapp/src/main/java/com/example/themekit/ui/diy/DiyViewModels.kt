package com.example.themekit.ui.diy

import android.app.WallpaperManager
import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.themekit.R
import com.example.themekit.data.apply.ApplyResult
import com.example.themekit.data.apply.WallpaperApplier
import com.example.themekit.data.apply.WidgetApplier
import com.example.themekit.data.diy.DiyBitmaps
import com.example.themekit.data.diy.DiyDesign
import com.example.themekit.data.diy.DiyElement
import com.example.themekit.data.diy.DiyRenderer
import com.example.themekit.data.diy.DiyWidgetStyle
import com.example.themekit.data.diy.ElementKind
import com.example.themekit.widget.ClockStyle
import com.example.themekit.widget.WidgetFont
import com.example.themekit.widget.WidgetSize
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.roundToInt

/** Kết quả hiển thị bằng Snackbar. */
sealed interface DiyResult {
    data class Message(@StringRes val res: Int) : DiyResult
    data class Error(val text: String) : DiyResult
}

private fun ApplyResult.toDiyResult(@StringRes success: Int): DiyResult = when (this) {
    ApplyResult.Success -> DiyResult.Message(success)
    ApplyResult.NotSupported -> DiyResult.Message(R.string.apply_coming_soon)
    is ApplyResult.Failure -> DiyResult.Error(message)
}

enum class WallpaperTarget(val flags: Int, @StringRes val label: Int) {
    HOME(WallpaperManager.FLAG_SYSTEM, R.string.diy_wallpaper_home),
    LOCK(WallpaperManager.FLAG_LOCK, R.string.diy_wallpaper_lock),
    BOTH(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK, R.string.diy_wallpaper_both),
}

// =============================================================================================
// DIY Widget + DIY Photo Wall: cùng một trình chỉnh canvas
// =============================================================================================

@HiltViewModel
class DiyCanvasViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val widgetApplier: WidgetApplier,
    private val wallpaperApplier: WallpaperApplier,
) : ViewModel() {

    private val _design = MutableStateFlow(DiyDesign())
    val design: StateFlow<DiyDesign> = _design.asStateFlow()

    private val _selected = MutableStateFlow<Long?>(null)
    val selected: StateFlow<Long?> = _selected.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _result = MutableStateFlow<DiyResult?>(null)
    val result: StateFlow<DiyResult?> = _result.asStateFlow()

    /** Chỉ dùng cho DIY Widget. */
    val widgetSize = MutableStateFlow(WidgetSize.SMALL)
    val clockColor = MutableStateFlow(android.graphics.Color.WHITE)
    val widgetStyle = MutableStateFlow(DiyWidgetStyle.TIME_CENTER)
    val widgetFont = MutableStateFlow(WidgetFont.DEFAULT)
    /** Mặt số khi chọn đồng hồ kim. */
    val clockFace = MutableStateFlow(ClockStyle.ROMAN)

    private var nextId = 1L

    // ---- nền
    fun setBackground(c1: Int, c2: Int?) = _design.update { it.copy(background = c1, background2 = c2, photo = null) }

    fun setPhoto(uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) { DiyBitmaps.decode(context, uri, PHOTO_MAX_DIM) }
            if (bmp != null) _design.update { it.copy(photo = bmp) }
            else _result.value = DiyResult.Message(R.string.diy_photo_failed)
        }
    }

    fun clearPhoto() = _design.update { it.copy(photo = null) }

    // ---- phần tử
    fun addText(text: String) = addElement(ElementKind.TEXT, text, 0.11f)

    fun addSticker(emoji: String) = addElement(ElementKind.STICKER, emoji, 0.2f)

    private fun addElement(kind: ElementKind, text: String, size: Float) {
        if (text.isBlank()) return
        val id = nextId++
        // Lệch nhẹ để các phần tử thêm liên tiếp không chồng khít lên nhau.
        val jitter = ((id % 5) - 2) * 0.05f
        _design.update { it.copy(elements = it.elements + DiyElement(id, kind, text, cx = 0.5f + jitter, cy = 0.5f + jitter, size = size)) }
        _selected.value = id
    }

    fun select(id: Long?) {
        _selected.value = id
    }

    /** Kéo / chụm / xoay: [dx], [dy] theo tỉ lệ canvas. */
    fun transform(id: Long, dx: Float, dy: Float, zoom: Float, rotation: Float) = updateElement(id) {
        it.copy(
            cx = (it.cx + dx).coerceIn(0f, 1f),
            cy = (it.cy + dy).coerceIn(0f, 1f),
            size = (it.size * zoom).coerceIn(MIN_SIZE, MAX_SIZE),
            rotation = it.rotation + rotation,
        )
    }

    fun setSelectedColor(color: Int) {
        val id = _selected.value ?: return
        updateElement(id) { it.copy(color = color) }
    }

    fun setSelectedSize(size: Float) {
        val id = _selected.value ?: return
        updateElement(id) { it.copy(size = size.coerceIn(MIN_SIZE, MAX_SIZE)) }
    }

    fun setSelectedText(text: String) {
        if (text.isBlank()) return
        val id = _selected.value ?: return
        updateElement(id) { it.copy(text = text) }
    }

    fun deleteSelected() {
        val id = _selected.value ?: return
        _design.update { d -> d.copy(elements = d.elements.filterNot { it.id == id }) }
        _selected.value = null
    }

    private fun updateElement(id: Long, block: (DiyElement) -> DiyElement) =
        _design.update { d -> d.copy(elements = d.elements.map { if (it.id == id) block(it) else it }) }

    // ---- áp dụng
    fun pinWidget() = runApply(R.string.apply_widget_success) {
        val size = widgetSize.value
        val w = WIDGET_EXPORT_W
        val h = (w / size.aspect).roundToInt()
        val bmp = withContext(Dispatchers.Default) { DiyRenderer.export(_design.value, w, h) }
        val style = widgetStyle.value
        widgetApplier.applyCustom(
            photo = bmp,
            textColor = clockColor.value,
            size = size,
            clockStyle = clockFace.value.takeIf { style == DiyWidgetStyle.ANALOG },
            dateStyle = style.dateStyle,
            font = widgetFont.value,
        )
    }

    fun setWallpaper(target: WallpaperTarget) = runApply(R.string.apply_wallpaper_success) {
        val (w, h) = wallpaperSize()
        val bmp = withContext(Dispatchers.Default) { DiyRenderer.export(_design.value, w, h) }
        wallpaperApplier.setBitmap(bmp, target.flags)
    }

    /** Kích thước màn hình (dọc) — dùng cho cả tỉ lệ khung preview và ảnh xuất. */
    fun wallpaperSize(): Pair<Int, Int> {
        val m = context.resources.displayMetrics
        return minOf(m.widthPixels, m.heightPixels) to maxOf(m.widthPixels, m.heightPixels)
    }

    private fun runApply(@StringRes success: Int, block: suspend () -> ApplyResult) {
        if (_busy.value) return
        _selected.value = null
        viewModelScope.launch {
            _busy.value = true
            _result.value = try {
                block().toDiyResult(success)
            } catch (e: OutOfMemoryError) {
                DiyResult.Error("Out of memory")
            } finally {
                _busy.value = false
            }
        }
    }

    fun consumeResult() {
        _result.value = null
    }

    private companion object {
        const val PHOTO_MAX_DIM = 2048
        const val WIDGET_EXPORT_W = 900
        const val MIN_SIZE = 0.03f
        const val MAX_SIZE = 0.6f
    }
}
