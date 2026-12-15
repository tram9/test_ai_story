package com.example.themekit.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock

/** Bấm vào widget: lịch mở ứng dụng lịch, widget ảnh mở ThemeKit, các widget có giờ mở đồng hồ. */
object WidgetTap {

    enum class Target { CALENDAR, CLOCK, APP }

    fun targetOf(dateStyle: DateStyle?): Target = when (dateStyle) {
        DateStyle.CALENDAR, DateStyle.MONTH, DateStyle.BIG_DAY -> Target.CALENDAR
        else -> Target.CLOCK
    }

    fun pendingIntent(context: Context, target: Target): PendingIntent? {
        val wanted = when (target) {
            Target.APP -> null
            Target.CALENDAR -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
            Target.CLOCK -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
        }
        // Máy không có ứng dụng tương ứng -> mở ThemeKit để bấm không bị "chết".
        val intent = wanted?.takeIf { it.resolveActivity(context.packageManager) != null }
            ?: context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return null
        return PendingIntent.getActivity(
            context,
            target.ordinal,
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
