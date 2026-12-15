package com.example.themekit.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * Chữ ngày tháng và lưới lịch là ảnh vẽ sẵn: vẽ lại sau nửa đêm (hẹn giờ không đánh thức máy)
 * và khi người dùng đổi giờ, múi giờ hoặc ngôn ngữ.
 */
class CalendarRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        dateWidgetIds(context).forEach { BaseThemeWidgetProvider.refresh(context, it) }
        scheduleIfNeeded(context)
    }

    companion object {
        private const val ACTION_NEW_DAY = "com.example.themekit.widget.NEW_DAY"
        private const val WINDOW_MS = 10 * 60 * 1000L

        private fun dateWidgetIds(context: Context): List<Int> {
            val manager = AppWidgetManager.getInstance(context)
            return WidgetSize.entries
                .flatMap { manager.getAppWidgetIds(BaseThemeWidgetProvider.componentOf(context, it)).toList() }
                .filter { WidgetConfigStore.forWidget(context, it).dateStyle != null }
        }

        /** Hẹn lần vẽ lại kế tiếp nếu còn widget có ngày tháng trên màn hình. */
        fun scheduleIfNeeded(context: Context) {
            if (dateWidgetIds(context).isEmpty()) return
            val midnight = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 1)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, CalendarRefreshReceiver::class.java).setAction(ACTION_NEW_DAY),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            context.getSystemService(AlarmManager::class.java)
                ?.setWindow(AlarmManager.RTC, midnight.timeInMillis, WINDOW_MS, pending)
        }
    }
}
