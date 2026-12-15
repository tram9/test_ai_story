package com.example.themekit.ui.wallpaper

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.themekit.R
import com.example.themekit.data.model.ContentItem
import com.example.themekit.ui.common.CategoryChip
import com.example.themekit.ui.common.FlowHeader
import com.example.themekit.ui.common.LoadingCard
import com.example.themekit.ui.home.HomeColors

/** Màn "Wallpaper": chọn mục, lưới ba cột hình nền. */
@Composable
fun WallpaperListScreen(
    onBack: () -> Unit,
    onOpenWallpaper: (categoryKey: String, wallpaper: ContentItem) -> Unit,
    viewModel: WallpaperListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding()) {
        FlowHeader(stringResource(R.string.home_wallpaper), onBack)
        if (state.tabs.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(state.tabs, key = { _, tab -> tab.key }) { index, tab ->
                    CategoryChip(tab.title, index == state.selected) { viewModel.select(index) }
                }
            }
        }
        val error = state.error
        val wallpapers = state.wallpapers
        val categoryKey = state.categoryKey
        when {
            error != null -> Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.load_failed, error), color = HomeColors.Grey900)
                TextButton(onClick = viewModel::retry) { Text(stringResource(R.string.retry)) }
            }
            // Lúc chưa có mục nào thì chừa chỗ cho hàng chip bằng vài ô xám.
            wallpapers == null -> LoadingGrid(showChips = state.tabs.isEmpty())
            // key: đổi mục thì cuộn lại từ đầu.
            else -> key(state.selected) {
                WallpaperGrid {
                    items(wallpapers, key = { it.key }) { wallpaper ->
                        Cell(Modifier.clickable { if (categoryKey != null) onOpenWallpaper(categoryKey, wallpaper) }) {
                            AsyncImage(
                                wallpaper.thumbUrl,
                                contentDescription = wallpaper.title,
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

@Composable
private fun WallpaperGrid(
    scrollable: Boolean = true,
    content: androidx.compose.foundation.lazy.grid.LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = scrollable,
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** Ô lưới: thẻ đang tải nằm dưới, ảnh về thì che lên. */
@Composable
private fun Cell(modifier: Modifier = Modifier, image: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxWidth().aspectRatio(CARD_ASPECT).clip(RoundedCornerShape(8.dp)).then(modifier),
    ) {
        LoadingCard(Modifier.matchParentSize(), cornerRadius = 8.dp)
        image()
    }
}

@Composable
private fun LoadingGrid(showChips: Boolean) {
    Column {
        if (showChips) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(4) { CategoryChip("          ", selected = false) {} }
            }
        }
        WallpaperGrid(scrollable = false) {
            items(List(12) { it }) { Cell {} }
        }
    }
}

private const val CARD_ASPECT = 108f / 200f
