package com.example.themekit.ui.common

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.themekit.R
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentItem
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText

/**
 * Màn báo đã cài xong: hình minh hoạ, lời nhắn, "Discover more" và dải theme gợi ý.
 *
 * @param topThemes mục theme gợi ý; null = đang tải.
 * @param onBack có nút quay lại ở đầu màn; null thì chỉ chừa khoảng trống.
 */
@Composable
internal fun SuccessScreen(
    @DrawableRes art: Int,
    artSize: DpSize,
    @StringRes title: Int,
    @StringRes message: Int,
    topThemes: ContentGroup?,
    onDiscover: () -> Unit,
    onOpenTheme: (theme: ContentItem, categoryTitle: String, categoryKey: String) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val textColor = Color(0xFF1E232E)
    Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding()) {
        if (onBack != null) FlowHeader("", onBack) else Spacer(Modifier.height(40.dp))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(art), contentDescription = null, modifier = Modifier.size(artSize))
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(title), style = HomeText.PopupTitle, color = textColor)
                Text(
                    stringResource(message),
                    style = HomeText.PopupBody,
                    color = textColor,
                    textAlign = TextAlign.Center,
                )
            }
            GradientButton(
                stringResource(R.string.discover_more),
                onDiscover,
                Modifier.padding(horizontal = 16.dp),
                textStyle = HomeText.Headline,
            )
            Text(
                stringResource(R.string.top_themes),
                style = HomeText.Body1,
                color = HomeColors.Grey900,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val cell = Modifier.size(108.dp, 200.dp)
                if (topThemes == null) {
                    items(listOf(0, 1, 2), key = { it }) { LoadingCard(cell, cornerRadius = 8.dp) }
                } else {
                    items(topThemes.items, key = { it.key }) { theme ->
                        Box(
                            cell
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenTheme(theme, topThemes.title, topThemes.key) },
                        ) {
                            // Thẻ đang tải nằm dưới, ảnh về thì che lên.
                            LoadingCard(Modifier.matchParentSize(), cornerRadius = 8.dp)
                            AsyncImage(
                                theme.thumbUrl,
                                contentDescription = theme.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}
