package com.example.jaap.ui.ringtone

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.Modifier
import com.example.jaap.data.ringtone.Ringtone
import com.example.jaap.ui.theme.AppColors

/** Ảnh bìa của bài: ảnh thu nhỏ cùng mục (banner 320x124 hoặc thẻ 328x284), nền tối trong lúc đang tải. */
@Composable
internal fun RingtoneCover(ringtone: Ringtone, modifier: Modifier = Modifier, banner: Boolean = false) {
    AsyncImage(
        model = if (banner) ringtone.bannerUri else ringtone.coverUri,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(AppColors.Card),
    )
}

internal fun formatTime(ms: Int): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(total / 60, total % 60)
}
