package com.example.themekit.ui.common

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Movie
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.themekit.R
import com.example.themekit.ui.home.HomeText

/** Lớp phủ "Processing..." toàn màn hình; [detail] và [onStop] cho việc làm nhiều bước. */
@Composable
internal fun ProcessingOverlay(detail: String? = null, onStop: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).consumeTouches(),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spinner(Modifier.size(120.dp))
        Text(stringResource(R.string.processing), style = HomeText.PopupBody, color = Color.White)
        if (detail != null) Text(detail, style = HomeText.Body2, color = Color.White.copy(alpha = 0.8f))
        if (onStop != null) {
            TextButton(onClick = onStop) { Text(stringResource(R.string.stop), style = HomeText.Body1, color = Color.White) }
        }
    }
}

/** Phát res/raw/processing_spinner.gif (ảnh động của thiết kế). */
@Suppress("DEPRECATION") // Movie đọc được GIF từ API 24, không cần thêm thư viện.
@Composable
private fun Spinner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val movie = remember {
        context.resources.openRawResource(R.raw.processing_spinner).use { stream ->
            val bytes = stream.readBytes()
            Movie.decodeByteArray(bytes, 0, bytes.size)
        }
    } ?: return
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(movie) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { elapsed = it - start }
    }
    val frame = remember(movie) { Bitmap.createBitmap(movie.width(), movie.height(), Bitmap.Config.ARGB_8888) }
    // Vẽ khung hình hiện tại ra bitmap; đọc elapsed ở đây để mỗi nhịp vẽ lại.
    val image = remember(elapsed) {
        frame.eraseColor(android.graphics.Color.TRANSPARENT)
        movie.setTime((elapsed % movie.duration().coerceAtLeast(1)).toInt())
        movie.draw(Canvas(frame), 0f, 0f)
        frame.copy(Bitmap.Config.ARGB_8888, false).asImageBitmap()
    }
    Image(image, contentDescription = null, modifier = modifier)
}

/** Lớp phủ không cho chạm lọt xuống màn bên dưới. */
internal fun Modifier.consumeTouches() = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent().changes.forEach { if (!it.isConsumed) it.consume() }
    }
}
