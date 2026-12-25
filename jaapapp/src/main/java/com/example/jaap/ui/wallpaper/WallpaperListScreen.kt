package com.example.jaap.ui.wallpaper

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.jaap.R
import com.example.jaap.data.wallpaper.Wallpaper
import com.example.jaap.ui.theme.AppColors
import org.koin.compose.viewmodel.koinViewModel

/** Tab Wallpaper: tab nhóm chữ ở trên, lưới 2 cột hình nền, tim ở góc để yêu thích. */
@Composable
fun WallpaperListScreen(
    /** [category] là nhóm đang chọn ("" = tất cả) để màn chi tiết vuốt trong đúng danh sách đó. */
    onOpen: (wallpaper: Wallpaper, category: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WallpaperListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val favorites by viewModel.store.favorites.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize().background(AppColors.Background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.wallpaper_title),
                color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            // Tim trên thanh tiêu đề: chỉ xem các hình đã yêu thích.
            IconButton(onClick = viewModel::toggleFavoritesOnly) {
                Icon(
                    if (state.favoritesOnly) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(R.string.wallpaper_favorites),
                    tint = if (state.favoritesOnly) FavoriteYellow else Color.White,
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item { CategoryTab(stringResource(R.string.ringtone_all), state.category == null) { viewModel.selectCategory(null) } }
            items(state.categories) { c -> CategoryTab(c.label, state.category == c.key) { viewModel.selectCategory(c.key) } }
        }

        if (state.items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.wallpaper_empty), color = AppColors.TextSecondary, fontSize = 14.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.items, key = { it.id }) { wallpaper ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(CARD_ASPECT)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppColors.Card)
                            .clickable { onOpen(wallpaper, state.category.orEmpty()) },
                    ) {
                        AsyncImage(
                            model = wallpaper.uri, contentDescription = wallpaper.title,
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                        )
                        val liked = wallpaper.id in favorites
                        Icon(
                            if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(R.string.wallpaper_favorites),
                            tint = if (liked) FavoriteYellow else Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.toggleFavorite(wallpaper.id) }
                                .padding(4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Tab chữ: đang chọn thì cam và có gạch chân. */
@Composable
private fun CategoryTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            color = if (selected) AppColors.Accent else AppColors.TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
        Box(
            Modifier.padding(top = 4.dp).height(2.dp).width(if (selected) 20.dp else 0.dp).background(AppColors.Accent),
        )
    }
}

internal val FavoriteYellow = Color(0xFFFFC107)

/** Tỉ lệ ảnh hình nền (1080x2400). */
private const val CARD_ASPECT = 1080f / 2400f
