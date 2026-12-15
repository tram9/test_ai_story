package com.example.themekit.ui.iconsets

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.themekit.R
import com.example.themekit.data.model.ContentItem
import com.example.themekit.ui.common.CategoryChip
import com.example.themekit.ui.common.FlowHeader
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText

/** Màn "Icons Set": chọn mục, lưới hai cột các bộ icon. */
@Composable
fun IconSetsScreen(
    onBack: () -> Unit,
    onOpenSet: (ContentItem) -> Unit,
    viewModel: IconSetsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding()) {
        FlowHeader(stringResource(R.string.icon_sets_title), onBack)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(state.tabs, key = { _, tab -> tab.key }) { index, tab ->
                CategoryChip(tab.title, index == state.selected) { viewModel.select(index) }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val error = state.error
            val sets = state.sets
            when {
                error != null -> Column(
                    Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.load_failed, error), color = HomeColors.Grey900)
                    TextButton(onClick = viewModel::retry) { Text(stringResource(R.string.retry)) }
                }
                sets == null -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = HomeColors.Pink)
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(sets, key = { it.key }) { set -> IconSetCard(set) { onOpenSet(set) } }
                }
            }
        }
    }
}

@Composable
private fun IconSetCard(set: ContentItem, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(HomeColors.Grey50)
            .clickable(onClick = onClick)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(15.dp))
                .padding(horizontal = 17.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(2) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) { column ->
                        val url = set.icons.getOrNull(row * 3 + column)
                        val cell = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(9.dp))
                        if (url == null) {
                            Spacer(cell)
                        } else {
                            AsyncImage(url, contentDescription = null, modifier = cell.background(HomeColors.Grey50))
                        }
                    }
                }
            }
        }
        Text(
            set.title,
            style = HomeText.Body2,
            color = HomeColors.Grey900,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
