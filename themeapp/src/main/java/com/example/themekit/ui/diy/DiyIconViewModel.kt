package com.example.themekit.ui.diy

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.themekit.data.diy.CustomIconStyle
import com.example.themekit.data.diy.DiyBitmaps
import com.example.themekit.data.diy.DiyIconFactory
import com.example.themekit.data.diy.IconBackground
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class DiyIconState(
    val style: CustomIconStyle = CustomIconStyle(),
    /** Màu glyph chọn từ bảng màu, đứng đầu hàng "Icon Color". */
    val customColor: Int? = null,
    /** Ảnh người dùng thêm và màu nền tự chọn, đứng đầu hàng "Background". */
    val photo: Bitmap? = null,
    val customBackground: Int? = null,
    /** Đang vẽ cả bộ icon sau khi bấm "Continue". */
    val creating: Boolean = false,
    /** Khoá bộ icon vừa vẽ xong, chờ màn hình chuyển sang "Selected Icons". */
    val createdKey: String? = null,
    val error: String? = null,
)

@HiltViewModel
class DiyIconViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    val factory: DiyIconFactory,
) : ViewModel() {

    private val _state = MutableStateFlow(DiyIconState())
    val state: StateFlow<DiyIconState> = _state.asStateFlow()

    fun setStyle(style: CustomIconStyle) = _state.update { it.copy(style = style) }

    fun setCustomColor(color: Int) = _state.update {
        it.copy(customColor = color, style = it.style.copy(color = color))
    }

    fun setCustomBackground(color: Int) = _state.update {
        it.copy(customBackground = color, style = it.style.copy(background = IconBackground.Solid(color)))
    }

    fun addPhoto(uri: Uri) {
        viewModelScope.launch {
            val photo = withContext(Dispatchers.IO) { DiyBitmaps.decode(context, uri, PHOTO_PX) }
            _state.update {
                if (photo == null) it.copy(error = "Couldn't read this photo")
                else it.copy(photo = photo, style = it.style.copy(background = IconBackground.Photo(photo)))
            }
        }
    }

    fun create() {
        if (_state.value.creating) return
        _state.update { it.copy(creating = true, error = null) }
        viewModelScope.launch {
            try {
                val key = factory.export(_state.value.style)
                _state.update { it.copy(creating = false, createdKey = key) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(creating = false, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    fun consumeCreated() = _state.update { it.copy(createdKey = null) }

    private companion object {
        const val PHOTO_PX = 512
    }
}
