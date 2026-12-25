package com.example.jaap.data.jaap

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

/** Ba số ở đầu màn Jaap. */
data class JaapStats(val today: Int = 0, val total: Int = 0, val streak: Int = 0)

/**
 * Lưu thống kê vào SharedPreferences. Mỗi lần chạm hạt gọi [record] một lần:
 *  - today: số lần trong ngày hiện tại (qua ngày thì tính lại từ 0 lúc đọc).
 *  - streak: số ngày liên tiếp có tụng; bỏ lỡ một ngày thì về 0 lúc đọc, và về 1 ở lần tụng kế tiếp.
 */
class JaapStatsStore(context: Context) {

    private val prefs = context.getSharedPreferences("jaap_stats", Context.MODE_PRIVATE)

    private val _stats = MutableStateFlow(read())
    val stats: StateFlow<JaapStats> = _stats.asStateFlow()

    fun record(count: Int = 1) {
        val today = dayKey(0)
        val last = prefs.getString(KEY_LAST_DAY, null)
        val todayCount = (if (prefs.getString(KEY_TODAY_DAY, null) == today) prefs.getInt(KEY_TODAY, 0) else 0) + count
        var streak = prefs.getInt(KEY_STREAK, 0)
        if (last != today) streak = if (last == dayKey(-1)) streak + 1 else 1

        prefs.edit()
            .putInt(KEY_TOTAL, prefs.getInt(KEY_TOTAL, 0) + count)
            .putString(KEY_TODAY_DAY, today)
            .putInt(KEY_TODAY, todayCount)
            .putString(KEY_LAST_DAY, today)
            .putInt(KEY_STREAK, streak)
            .apply()
        _stats.value = read()
    }

    private fun read(): JaapStats {
        val today = dayKey(0)
        val last = prefs.getString(KEY_LAST_DAY, null)
        val streak = if (last == today || last == dayKey(-1)) prefs.getInt(KEY_STREAK, 0) else 0
        val todayCount = if (prefs.getString(KEY_TODAY_DAY, null) == today) prefs.getInt(KEY_TODAY, 0) else 0
        return JaapStats(todayCount, prefs.getInt(KEY_TOTAL, 0), streak)
    }

    /** "yyyy-MM-dd" của hôm nay cộng [offsetDays] ngày. */
    private fun dayKey(offsetDays: Int): String {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offsetDays) }
        return "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    private companion object {
        const val KEY_TOTAL = "total"
        const val KEY_TODAY = "today"
        const val KEY_TODAY_DAY = "today_day"
        const val KEY_LAST_DAY = "last_day"
        const val KEY_STREAK = "streak"
    }
}
