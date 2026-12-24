package com.example.themekit.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.themekit.R
import com.example.themekit.data.model.ContentItem
import com.example.themekit.ui.common.CategoryChip
import com.example.themekit.ui.common.ContentThumb
import kotlinx.coroutines.launch

/** Màn chính theo thiết kế Figma: header, banner, 4 lối tắt, tab mục theme và lưới 3 cột. */
@Composable
fun HomeScreen(
    /** Theme được bấm kèm tên và key của mục đang chọn. */
    onOpenTheme: (theme: ContentItem, categoryTitle: String, categoryKey: String) -> Unit,
    onOpenIcons: () -> Unit,
    onOpenDiy: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenMine: () -> Unit,
    onOpenRingtones: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize().background(Color.White)) {
        Header(onOpenMine)
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "banner") {
                HomeBanner(
                    // Banner là ảnh giới thiệu, chưa gắn theme cụ thể -> đưa xuống danh sách theme.
                    onGetTheme = { scope.launch { listState.animateScrollToItem(TABS_INDEX) } },
                )
            }
            item(key = "shortcuts") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val item = Modifier.weight(1f)
                    Shortcut(R.string.home_icons_set, R.drawable.home_cat_icons, R.drawable.home_bg_icons, onOpenIcons, item)
                    Shortcut(R.string.home_diy_icons, R.drawable.home_cat_diy, R.drawable.home_bg_diy, onOpenDiy, item)
                    Shortcut(R.string.home_widgets, R.drawable.home_cat_widgets, R.drawable.home_bg_widgets, onOpenWidgets, item)
                    Shortcut(R.string.home_wallpaper, R.drawable.home_cat_wallpaper, R.drawable.home_bg_wallpaper, onOpenWallpapers, item)
                    Shortcut(R.string.home_ringtones, R.drawable.home_cat_ringtone, R.drawable.home_bg_wallpaper, onOpenRingtones, item)
                }
            }
            item(key = "tabs") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(state.tabs, key = { _, tab -> tab.key }) { index, tab ->
                        CategoryChip(tab.title, index == state.selected) { viewModel.select(index) }
                    }
                }
            }
            val error = state.error
            val themes = state.themes
            when {
                error != null -> item(key = "error") {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.load_failed, error), color = HomeColors.Grey900)
                        TextButton(onClick = viewModel::retry) { Text(stringResource(R.string.retry)) }
                    }
                }
                themes == null -> items(2) { ThemeRow(listOf(null, null, null), onOpen = {}) }
                else -> items(themes.chunked(COLUMNS), key = { row -> row.first().key }) { row ->
                    ThemeRow(row) { theme ->
                        state.tabs.getOrNull(state.selected)?.let { tab ->
                            onOpenTheme(theme, tab.title, tab.items.first().key)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(onOpenMine: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIcon(R.drawable.ic_home_profile, R.string.home_profile, onOpenMine)
        Text(
            stringResource(R.string.home_title),
            style = HomeText.Title.copy(brush = HomeColors.Gradient),
        )
        // Nút tìm kiếm chưa có màn đích trong thiết kế.
        RoundIcon(R.drawable.ic_home_search, R.string.home_search)
    }
}

@Composable
private fun RoundIcon(@DrawableRes icon: Int, @StringRes description: Int, onClick: (() -> Unit)? = null) {
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(HomeColors.Grey50)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(icon), contentDescription = stringResource(description), Modifier.size(20.dp))
    }
}

@Composable
private fun Shortcut(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    @DrawableRes background: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.clickable(onClick = onClick), contentAlignment = Alignment.BottomStart) {
        Image(
            painterResource(background),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxWidth(0.975f).height(52.dp),
        )
        Column(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(icon), contentDescription = null, Modifier.size(44.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(label),
                style = HomeText.Body2,
                color = HomeColors.Grey900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Một hàng của lưới; phần tử null là ô đang tải. */
@Composable
private fun ThemeRow(items: List<ContentItem?>, onOpen: (ContentItem) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(COLUMNS) { column ->
            val theme = items.getOrNull(column)
            val cell = Modifier.weight(1f).aspectRatio(CARD_ASPECT)
            if (column >= items.size) {
                Spacer(cell)
            } else {
                Box(
                    cell
                        .clip(RoundedCornerShape(8.dp))
                        .background(HomeColors.Grey50)
                        .clickable(enabled = theme != null) { theme?.let(onOpen) },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(R.drawable.ic_theme_placeholder), contentDescription = null)
                    if (theme != null) {
                        ContentThumb(
                            url = theme.thumbUrl,
                            aspectRatio = CARD_ASPECT,
                            cornerRadius = 8.dp,
                            background = Color.Transparent,
                        )
                    }
                }
            }
        }
    }
}

private const val COLUMNS = 3
private const val CARD_ASPECT = 108f / 200f
private const val TABS_INDEX = 2
