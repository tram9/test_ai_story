package com.example.themekit.ui.diy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.text.format.DateFormat
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.themekit.R
import com.example.themekit.widget.BaseThemeWidgetProvider
import com.example.themekit.widget.WidgetConfig
import com.example.themekit.widget.WidgetSize
import java.util.Date
import kotlin.math.roundToInt

/**
 * Chữ ngày giờ của widget vẽ đè lên canvas. Vẽ RemoteViews ra ảnh thay vì nhúng View,
 * để lớp này không chặn thao tác kéo / chụm các phần tử bên dưới.
 */
@Composable
internal fun WidgetOverlayPreview(config: WidgetConfig, size: WidgetSize, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(config, size) { renderOverlay(context, config, size).asImageBitmap() }
    Image(bitmap, contentDescription = null, modifier = modifier.fillMaxSize(), contentScale = ContentScale.Fit)
}

/** Vẽ ở đúng cỡ dp của widget thật rồi để ảnh co giãn theo khung xem trước. */
private fun renderOverlay(context: Context, config: WidgetConfig, size: WidgetSize): Bitmap {
    val density = context.resources.displayMetrics.density
    val widthDp = if (size == WidgetSize.SMALL) 160 else 328
    val width = (widthDp * density).roundToInt()
    val height = (width / size.aspect).roundToInt()

    val parent = FrameLayout(context)
    val view = BaseThemeWidgetProvider.buildViews(context, size, config).apply(context, parent)
    view.findViewById<View>(R.id.widget_photo)?.visibility = View.INVISIBLE
    // TextClock chưa gắn vào cửa sổ thì chưa chắc đã có chữ -> điền giờ hiện tại.
    view.findViewById<TextView>(R.id.widget_time)?.text =
        DateFormat.format(if (DateFormat.is24HourFormat(context)) "HH:mm" else "hh:mm", Date())
    view.measure(
        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
    )
    view.layout(0, 0, width, height)
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
}
