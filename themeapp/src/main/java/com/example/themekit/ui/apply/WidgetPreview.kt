package com.example.themekit.ui.apply

import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.example.themekit.R
import com.example.themekit.widget.ClockStyle
import com.example.themekit.widget.DateStyle
import com.example.themekit.widget.DateWidgetViews
import com.example.themekit.widget.Quote
import com.example.themekit.widget.QuoteArt
import com.example.themekit.widget.WidgetFont
import com.example.themekit.widget.WidgetSize
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Preview gần giống widget thật: ảnh nền + giờ/ngày hiện tại theo bố cục từng kích thước. */
@Composable
internal fun WidgetPreview(
    size: WidgetSize,
    background: String?,
    textColor: Color,
    clock: ClockStyle?,
    date: DateStyle?,
    font: WidgetFont,
    modifier: Modifier = Modifier,
    photoOnly: Boolean = false,
    quote: Quote? = null,
    onImageLoaded: () -> Unit = {},
) {
    val now = remember { Date() }
    fun fmt(p: String) = SimpleDateFormat(p, Locale.getDefault()).format(now)
    Box(
        modifier
            .aspectRatio(size.aspect)
            .clip(RoundedCornerShape(16.dp))
            // Như widget thật: gradient chỉ khi không có ảnh, ảnh bo góc không bị viền màu.
            .then(
                if (background == null) {
                    Modifier.background(Brush.linearGradient(listOf(Color(0xFF7B61FF), Color(0xFF20234A))))
                } else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Widget giờ số phủ một lớp mờ lên ảnh để chữ dễ đọc (giống widget thật).
        val scrim = if (date == null && clock == null && !photoOnly) {
            val base = if (textColor.luminance() > 0.3f) Color.Black else Color.White
            ColorFilter.tint(base.copy(alpha = 0.28f), BlendMode.SrcAtop)
        } else null
        background?.let {
            AsyncImage(
                model = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = scrim,
                onSuccess = { onImageLoaded() },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (photoOnly && background != null) {
            if (quote != null) QuotePreview(quote, size, textColor, font)
            return@Box
        }
        if (date != null) {
            DatePreview(date, size, textColor, font)
        } else if (clock != null) {
            AnalogPreview(clock, textColor, now)
        } else when (size) {
            WidgetSize.SMALL -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(fmt("HH:mm"), color = textColor, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Text(fmt("EEE, MMM d"), color = textColor, style = MaterialTheme.typography.bodySmall)
            }
            WidgetSize.MEDIUM -> Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(fmt("HH:mm"), color = textColor, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                Text(
                    fmt("EEEE") + "\n" + fmt("MMM d"),
                    color = textColor,
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
            }
            WidgetSize.LARGE -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(fmt("EEEE").uppercase(), color = textColor, style = MaterialTheme.typography.labelLarge)
                Text(fmt("HH:mm"), color = textColor, style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
                Text(fmt("MMMM d, yyyy"), color = textColor, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Cùng ảnh chữ với widget thật, xem [QuoteArt]. */
@Composable
private fun QuotePreview(quote: Quote, size: WidgetSize, color: Color, font: WidgetFont) {
    val context = LocalContext.current
    val art = remember(quote, size, color, font) {
        QuoteArt.draw(context, quote, size, color.toArgb(), font).asImageBitmap()
    }
    Image(art, contentDescription = quote.text, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
}

/** Mặt số + kim đặt theo giờ lúc mở màn hình. */
@Composable
internal fun AnalogPreview(style: ClockStyle, color: Color, now: Date) {
    val time = remember(now) { Calendar.getInstance().apply { this.time = now } }
    val minute = time.get(Calendar.MINUTE)
    val layers = listOf(
        style.dial to 0f,
        R.drawable.clock_hand_hour to (time.get(Calendar.HOUR) + minute / 60f) * 30f,
        R.drawable.clock_hand_minute to minute * 6f,
    )
    Box(Modifier.fillMaxSize().padding(8.dp)) {
        layers.forEach { (drawable, angle) ->
            Image(
                painter = painterResource(drawable),
                contentDescription = null,
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.fillMaxSize().rotate(angle),
            )
        }
    }
}

/** Dùng chính RemoteViews của widget để xem trước, bỏ ảnh nền của nó (Compose đã vẽ ảnh phía sau). */
@Composable
private fun DatePreview(style: DateStyle, size: WidgetSize, color: Color, font: WidgetFont) {
    key(style, size, color, font) {
        AndroidView(
            factory = { context ->
                FrameLayout(context).apply {
                    val views = DateWidgetViews.build(context, style, size, color.toArgb(), font)
                    addView(views.apply(context, this))
                    findViewById<View>(R.id.widget_photo)?.visibility = View.GONE
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
