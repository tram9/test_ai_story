package com.example.themekit.ui.browse

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.themekit.R
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.model.ContentType
import com.example.themekit.ui.common.ContentThumb
import com.example.themekit.ui.common.ErrorView
import com.example.themekit.ui.common.LoadingView
import com.example.themekit.ui.common.thumbAspectRatio

@Composable
fun BrowseScreen(
    type: ContentType,
    onOpenItem: (ContentItem) -> Unit,
    onOpenCategory: (ContentGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    // key = type: each tab gets its own ViewModel instance.
    val viewModel = koinViewModel<BrowseViewModel>(key = type.path) { parametersOf(type) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    BrowseContent(
        type = type,
        state = state,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onOpenItem = onOpenItem,
        onOpenCategory = onOpenCategory,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowseContent(
    type: ContentType,
    state: BrowseUiState,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenItem: (ContentItem) -> Unit,
    onOpenCategory: (ContentGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.groups.isEmpty() && state.error != null ->
            ErrorView(message = state.error, onRetry = onRefresh, modifier = modifier)

        state.groups.isEmpty() -> LoadingView(modifier)

        else -> {
            val listState = rememberLazyListState()
            // Load the next page when the user is within 2 rows of the end.
            val nearEnd by remember {
                derivedStateOf {
                    val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    last >= listState.layoutInfo.totalItemsCount - 2
                }
            }
            LaunchedEffect(nearEnd, state.groups.size) {
                if (nearEnd && state.loadMoreError == null) onLoadMore()
            }

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.groups, key = { it.key }) { group ->
                        GroupRow(type, group, onOpenItem, onOpenCategory)
                    }
                    item(key = "footer") {
                        ListFooter(state, onRetry = onLoadMore)
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupRow(
    type: ContentType,
    group: ContentGroup,
    onOpenItem: (ContentItem) -> Unit,
    onOpenCategory: (ContentGroup) -> Unit,
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp),
        ) {
            Text(
                text = group.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { onOpenCategory(group) }) {
                Text(stringResource(R.string.see_all))
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(group.items, key = { it.key }) { item ->
                Column(
                    modifier = Modifier
                        .width(if (type.thumbAspectRatio() >= 1f) 140.dp else 112.dp)
                        .clickable { onOpenItem(item) },
                ) {
                    ContentThumb(url = item.thumbUrl, aspectRatio = type.thumbAspectRatio())
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ListFooter(state: BrowseUiState, onRetry: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        when {
            state.isLoadingMore -> CircularProgressIndicator()
            state.loadMoreError != null -> TextButton(onClick = onRetry) {
                Text(stringResource(R.string.load_more_failed))
            }
            state.endReached -> Text(
                text = stringResource(R.string.end_of_list),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
