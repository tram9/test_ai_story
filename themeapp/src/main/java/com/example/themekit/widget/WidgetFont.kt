package com.example.themekit.widget

import android.content.Context
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.core.content.res.ResourcesCompat
import com.example.themekit.R

/** Font chữ server khai cho mẫu. Chỉ dùng được khi tự vẽ chữ, xem [DateArt]. */
enum class WidgetFont(@FontRes private val resource: Int?, private val family: String = "sans-serif") {
    DEFAULT(null),
    RIGHTEOUS(R.font.righteous),
    DM_SERIF(R.font.dm_serif_display),
    QUICKSAND(R.font.quicksand),

    /** Thay cho "bebas": chữ hẹp của hệ thống. */
    CONDENSED(null, "sans-serif-condensed");

    fun typeface(context: Context): Typeface =
        resource?.let { ResourcesCompat.getFont(context, it) } ?: Typeface.create(family, Typeface.NORMAL)

    companion object {
        fun of(name: String?): WidgetFont = when (name?.trim()?.lowercase()) {
            "righteous" -> RIGHTEOUS
            "dm serif display", "dm" -> DM_SERIF
            "quicksand" -> QUICKSAND
            "bebas" -> CONDENSED
            else -> DEFAULT
        }
    }
}
