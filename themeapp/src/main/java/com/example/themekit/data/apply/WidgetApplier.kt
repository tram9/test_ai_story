package com.example.themekit.data.apply

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import com.example.themekit.data.model.ResourceDetail
import com.example.themekit.widget.BaseThemeWidgetProvider
import com.example.themekit.widget.ClockStyle
import com.example.themekit.widget.DateStyle
import com.example.themekit.widget.Quote
import com.example.themekit.widget.QuoteStyle
import com.example.themekit.widget.WidgetFont
import com.example.themekit.widget.WidgetConfig
import com.example.themekit.widget.WidgetConfigStore
import com.example.themekit.widget.WidgetPinCallbackReceiver
import com.example.themekit.widget.WidgetSize
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * "Add widget": lưu ảnh nền SẠCH (nếu có) + màu chữ thành cấu hình chờ, rồi ghim widget
 * kích thước [WidgetSize] đã chọn. Launcher trả appWidgetId qua [WidgetPinCallbackReceiver]
 * để cấu hình gắn đúng widget đó.
 */
@Singleton
class WidgetApplier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloader: ImageDownloader,
) : ContentApplier {

    override suspend fun apply(detail: ResourceDetail): ApplyResult = apply(detail, WidgetSize.SMALL)

    suspend fun apply(detail: ResourceDetail, size: WidgetSize): ApplyResult {
        val manager = AppWidgetManager.getInstance(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !manager.isRequestPinAppWidgetSupported) {
            return ApplyResult.Failure("Launcher does not support pinning widgets")
        }

        return try {
            val photoName = downloadCleanPhoto(detail, size)
            val textColor = detail.widget?.textColor
                ?.let { runCatching { Color.parseColor(it) }.getOrNull() } ?: Color.WHITE
            val config = WidgetConfig(
                textColor, photoName, detail.widgetClockStyle(), detail.widgetDateStyle(), detail.widgetFont(),
                photoOnly = detail.widgetPhotoOnly(),
                quote = detail.widgetQuote(),
            )
            val token = WidgetConfigStore.savePending(context, config)

            val extras = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Bundle().apply {
                    putParcelable(
                        AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,
                        BaseThemeWidgetProvider.buildViews(context, size, config),
                    )
                }
            } else null

            val ok = manager.requestPinAppWidget(
                BaseThemeWidgetProvider.componentOf(context, size),
                extras,
                pinCallback(token),
            )
            if (ok) ApplyResult.Success else ApplyResult.Failure("Pin widget request was rejected")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "pin widget failed", e)
            ApplyResult.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    /**
     * DIY: ghim widget đồng hồ với ảnh nền [photo] người dùng tự thiết kế (đã đúng tỉ lệ
     * [size]), màu chữ [textColor], kiểu đồng hồ kim hoặc ngày tháng và font chữ. Dùng chung cơ chế cấu hình chờ như [apply].
     */
    suspend fun applyCustom(
        photo: Bitmap?,
        textColor: Int,
        size: WidgetSize,
        clockStyle: ClockStyle? = null,
        dateStyle: DateStyle? = null,
        font: WidgetFont = WidgetFont.DEFAULT,
    ): ApplyResult {
        val manager = AppWidgetManager.getInstance(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !manager.isRequestPinAppWidgetSupported) {
            return ApplyResult.Failure("Launcher does not support pinning widgets")
        }
        return try {
            val photoName = photo?.let { bmp ->
                val name = WidgetConfigStore.newPhotoName()
                withContext(Dispatchers.IO) {
                    FileOutputStream(WidgetConfigStore.photoFile(context, name)).use {
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
                name
            }
            val config = WidgetConfig(textColor, photoName, clockStyle, dateStyle, font)
            val token = WidgetConfigStore.savePending(context, config)
            val extras = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Bundle().apply {
                    putParcelable(
                        AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,
                        BaseThemeWidgetProvider.buildViews(context, size, config),
                    )
                }
            } else null
            val ok = manager.requestPinAppWidget(
                BaseThemeWidgetProvider.componentOf(context, size),
                extras,
                pinCallback(token),
            )
            if (ok) ApplyResult.Success else ApplyResult.Failure("Pin widget request was rejected")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "pin DIY widget failed", e)
            ApplyResult.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    /** PendingIntent phải MUTABLE: launcher ghi EXTRA_APPWIDGET_ID của widget mới vào đây. */
    private fun pinCallback(token: String): PendingIntent {
        val intent = Intent(context, WidgetPinCallbackReceiver::class.java)
            .putExtra(WidgetPinCallbackReceiver.EXTRA_TOKEN, token)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        return PendingIntent.getBroadcast(context, REQUEST_PIN_WIDGET, intent, flags)
    }

    /** Tải nền của đúng cỡ widget. Trả tên file đã lưu, hoặc null nếu không có ảnh. */
    private suspend fun downloadCleanPhoto(detail: ResourceDetail, size: WidgetSize): String? {
        val url = detail.widgetBackgroundUrl(size) ?: return null
        val bmp = runCatching { downloader.download(url, PHOTO_PX, PHOTO_PX) }.getOrNull() ?: return null
        val name = WidgetConfigStore.newPhotoName()
        withContext(Dispatchers.IO) {
            FileOutputStream(WidgetConfigStore.photoFile(context, name)).use {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        return name
    }

    private companion object {
        const val TAG = "WidgetApplier"
        const val PHOTO_PX = 1000
        const val REQUEST_PIN_WIDGET = 4100
    }
}

/**
 * Ảnh nền để ghim: nền sạch đúng cỡ, thiếu thì mượn cỡ gần nhất;
 * nội dung không có nền widget thì mới dùng resourceUrl (nếu là ảnh).
 */
fun ResourceDetail.widgetBackgroundUrl(size: WidgetSize): String? {
    val s = widget?.backgroundSmall
    val m = widget?.backgroundMedium
    val l = widget?.backgroundLarge
    val background = when (size) {
        WidgetSize.SMALL -> s ?: m ?: l
        WidgetSize.MEDIUM -> m ?: l ?: s
        WidgetSize.LARGE -> l ?: m ?: s
    }
    return background ?: resourceUrl.takeIf { url ->
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        listOf(".jpg", ".jpeg", ".png", ".webp").any { path.endsWith(it) }
    }
}

/** Loại 5 của server là mẫu "Photo" / "Daily Quote": không đè giờ hay ngày. */
fun ResourceDetail.widgetPhotoOnly(): Boolean = widget?.type == 5

/** Câu trích của mẫu "Daily Quote", null với mẫu khác. */
fun ResourceDetail.widgetQuote(): Quote? {
    val spec = widget?.takeIf { it.type == 5 } ?: return null
    val text = spec.quote?.takeIf { it.isNotBlank() } ?: return null
    return Quote(text, QuoteStyle.of(spec.layout))
}

/** Kiểu đồng hồ kim của mẫu, null nếu là widget giờ số. */
fun ResourceDetail.widgetClockStyle(): ClockStyle? = ClockStyle.of(widget?.type, widget?.layout)

/** Kiểu ngày tháng năm của mẫu lịch / giờ số, null nếu mẫu loại khác. */
fun ResourceDetail.widgetDateStyle(): DateStyle? = DateStyle.of(widget?.type, widget?.layout)

/** Font chữ của mẫu theo tên server khai. */
fun ResourceDetail.widgetFont(): WidgetFont = WidgetFont.of(widget?.font)
