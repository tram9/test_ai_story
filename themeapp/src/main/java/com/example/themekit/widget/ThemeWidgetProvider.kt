package com.example.themekit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import com.example.themekit.R

/** 3 kích thước widget đồng hồ, mỗi loại một provider + layout riêng (giống app mẫu). */
enum class WidgetSize(
    val label: String,
    @LayoutRes val layout: Int,
    val provider: Class<out BaseThemeWidgetProvider>,
    /** Tỉ lệ rộng/cao để vẽ preview trong app. */
    val aspect: Float,
) {
    SMALL("Small 2×2", R.layout.widget_theme, ThemeWidgetProvider::class.java, 1f),
    MEDIUM("Medium 4×2", R.layout.widget_theme_medium, ThemeWidgetMediumProvider::class.java, 2.1f),
    LARGE("Large 4×4", R.layout.widget_theme_large, ThemeWidgetLargeProvider::class.java, 1f);

    companion object {
        fun ofProvider(className: String?): WidgetSize =
            entries.firstOrNull { it.provider.name == className } ?: SMALL
    }
}

/**
 * Widget dạng RemoteViews: ảnh nền (hoặc gradient) + lớp phủ theo độ sáng + TextClock tự chạy,
 * hoặc AnalogClock nếu mẫu là đồng hồ kim.
 * Mỗi appWidgetId có cấu hình riêng trong [WidgetConfigStore].
 */
abstract class BaseThemeWidgetProvider : AppWidgetProvider() {
    abstract val size: WidgetSize

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            manager.updateAppWidget(id, buildViews(context, size, WidgetConfigStore.forWidget(context, id)))
        }
        CalendarRefreshReceiver.scheduleIfNeeded(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        private const val SCRIM_DARK = 0x48000000   // phủ tối ~28% cho chữ sáng
        private const val SCRIM_LIGHT = 0x48FFFFFF  // phủ sáng cho chữ tối

        fun buildViews(context: Context, size: WidgetSize, config: WidgetConfig): RemoteViews {
            val clock = config.clockStyle
            val date = config.dateStyle
            val photo = config.photoName
                ?.let { WidgetConfigStore.photoFile(context, it) }
                ?.takeIf { it.exists() }
                ?.let { BitmapFactory.decodeFile(it.absolutePath) }

            if (config.photoOnly && photo != null) {
                val views = RemoteViews(context.packageName, R.layout.widget_theme_photo)
                views.setImageViewBitmap(R.id.widget_photo, photo)
                config.quote?.let {
                    views.setImageViewBitmap(
                        R.id.widget_quote,
                        QuoteArt.draw(context, it, size, config.textColor, config.font),
                    )
                    views.setContentDescription(R.id.widget_quote, it.text)
                }
                WidgetTap.pendingIntent(context, WidgetTap.Target.APP)
                    ?.let { views.setOnClickPendingIntent(R.id.widget_photo, it) }
                return views
            }

            val views = when {
                clock != null -> RemoteViews(context.packageName, R.layout.widget_theme_analog)
                date != null -> DateWidgetViews.build(context, date, size, config.textColor, config.font)
                else -> RemoteViews(context.packageName, size.layout)
            }
            // Ảnh nền phủ kín widget và các lớp phía trên không bắt chạm -> gắn ở đây là bấm đâu cũng được.
            WidgetTap.pendingIntent(context, WidgetTap.targetOf(date))
                ?.let { views.setOnClickPendingIntent(R.id.widget_photo, it) }

            if (clock != null) {
                // Nền của mẫu đồng hồ kim đã chừa chỗ cho mặt số -> không phủ mờ.
                if (photo != null) views.setImageViewBitmap(R.id.widget_photo, photo)
                views.removeAllViews(R.id.widget_clock_container)
                views.addView(R.id.widget_clock_container, clockFace(context, clock, config.textColor))
                return views
            }
            if (date != null) {
                if (photo != null) views.setImageViewBitmap(R.id.widget_photo, photo)
                return views
            }
            if (photo != null) {
                views.setImageViewBitmap(R.id.widget_photo, photo)
                // Chữ sáng -> phủ tối; chữ tối -> phủ sáng (để luôn đọc được).
                // Lọc màu trên chính ảnh (SRC_ATOP) để phần trong suốt quanh góc bo không bị viền xám.
                views.setInt(
                    R.id.widget_photo, "setColorFilter",
                    if (isLight(config.textColor)) SCRIM_DARK else SCRIM_LIGHT,
                )
            } else {
                views.setImageViewResource(R.id.widget_photo, R.drawable.widget_gradient)
                views.setInt(R.id.widget_scrim, "setBackgroundColor", Color.TRANSPARENT)
            }
            views.setTextColor(R.id.widget_time, config.textColor)
            views.setTextColor(R.id.widget_date, config.textColor)
            if (size == WidgetSize.LARGE) views.setTextColor(R.id.widget_weekday, config.textColor)
            return views
        }

        /** Mặt số + kim; tô theo màu của mẫu từ Android 12, máy cũ hơn giữ màu trắng. */
        private fun clockFace(context: Context, style: ClockStyle, color: Int): RemoteViews {
            val face = RemoteViews(context.packageName, style.face)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val tint = ColorStateList.valueOf(color)
                face.setColorStateList(R.id.widget_analog, "setDialTintList", tint)
                face.setColorStateList(R.id.widget_analog, "setHourHandTintList", tint)
                face.setColorStateList(R.id.widget_analog, "setMinuteHandTintList", tint)
            }
            return face
        }

        /** Vẽ lại một widget theo cấu hình đã lưu của nó. */
        fun refresh(context: Context, appWidgetId: Int) {
            val manager = AppWidgetManager.getInstance(context)
            val size = WidgetSize.ofProvider(manager.getAppWidgetInfo(appWidgetId)?.provider?.className)
            manager.updateAppWidget(
                appWidgetId,
                buildViews(context, size, WidgetConfigStore.forWidget(context, appWidgetId)),
            )
        }

        fun componentOf(context: Context, size: WidgetSize) = ComponentName(context, size.provider)

        private fun isLight(color: Int): Boolean =
            (Color.red(color) / 255f) * 0.2126f +
                (Color.green(color) / 255f) * 0.7152f +
                (Color.blue(color) / 255f) * 0.0722f > 0.6f
    }
}

/** Giữ nguyên tên class cũ để các widget đã ghim trước đây vẫn hoạt động. */
class ThemeWidgetProvider : BaseThemeWidgetProvider() {
    override val size = WidgetSize.SMALL
}

class ThemeWidgetMediumProvider : BaseThemeWidgetProvider() {
    override val size = WidgetSize.MEDIUM
}

class ThemeWidgetLargeProvider : BaseThemeWidgetProvider() {
    override val size = WidgetSize.LARGE
}

/** Launcher gọi về khi người dùng đồng ý thêm widget: gắn cấu hình đang chờ cho appWidgetId mới. */
class WidgetPinCallbackReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        WidgetConfigStore.claimPending(context, intent.getStringExtra(EXTRA_TOKEN), id)
        BaseThemeWidgetProvider.refresh(context, id)
        CalendarRefreshReceiver.scheduleIfNeeded(context)
        _added.tryEmit(Unit)
    }

    companion object {
        const val EXTRA_TOKEN = "com.example.themekit.widget.TOKEN"
        private val _added = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        /** Phát khi người dùng vừa đồng ý thêm một widget. */
        val added: SharedFlow<Unit> = _added.asSharedFlow()
    }
}
