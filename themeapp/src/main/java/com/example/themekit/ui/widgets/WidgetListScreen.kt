package com.example.themekit.ui.widgets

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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.themekit.R
import com.example.themekit.data.apply.widgetBackgroundUrl
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.model.ResourceDetail
import com.example.themekit.data.model.WidgetSpec
import com.example.themekit.ui.apply.SpecPreview
import com.example.themekit.ui.common.CategoryChip
import com.example.themekit.ui.common.FlowHeader
import com.example.themekit.ui.common.LoadingCard
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.widget.WidgetSize

/** Màn "Widget": chọn mục, lưới hai ô vuông xen một ô ngang. */
@Composable
fun WidgetListScreen(
    onBack: () -> Unit,
    onOpenWidget: (ContentItem) -> Unit,
    viewModel: WidgetListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding()) {
        FlowHeader(stringResource(R.string.widget_list_title), onBack)
        val categories = state.categories
        val error = state.error
        when {
            error != null -> Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.load_failed, error), color = HomeColors.Grey900)
                TextButton(onClick = viewModel::load) { Text(stringResource(R.string.retry)) }
            }
            categories == null -> LoadingList()
            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(categories, key = { _, category -> category.key }) { index, category ->
                        CategoryChip(category.title, index == state.selected) { viewModel.select(index) }
                    }
                }
                val current = categories.getOrNull(state.selected) ?: return@Column
                // key: đổi mục thì cuộn lại từ đầu.
                key(current.key) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Theo thiết kế: cứ hai ô vuông lại tới một ô ngang.
                        items(current.items.chunked(3), key = { it.first().key }) { group ->
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    group.take(2).forEach { item ->
                                        WidgetCell(item, WidgetSize.SMALL, Modifier.weight(1f), onOpenWidget)
                                    }
                                    if (group.size == 1) Spacer(Modifier.weight(1f))
                                }
                                group.getOrNull(2)?.let { item ->
                                    WidgetCell(item, WidgetSize.MEDIUM, Modifier.fillMaxWidth(), onOpenWidget)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetCell(item: ContentItem, size: WidgetSize, modifier: Modifier, onOpen: (ContentItem) -> Unit) {
    val spec = item.widget ?: return
    Box(modifier.clip(RoundedCornerShape(16.dp)).clickable { onOpen(item) }) {
        WidgetItemPreview(spec, size, Modifier.fillMaxWidth())
    }
}

/** Khung chờ cùng bố cục với danh sách: hàng tab, rồi hai ô vuông xen một ô ngang. */
@Composable
private fun LoadingList() {
    Column(
        // Cuộn (khoá tay) để thẻ cuối tràn khỏi màn không bị ép lại và đè lên hàng trên.
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState(), enabled = false)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) {
                Box(Modifier.weight(1f).height(36.dp).background(HomeColors.Grey50, CircleShape))
            }
        }
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(2) { LoadingCard(Modifier.weight(1f).aspectRatio(WidgetSize.SMALL.aspect)) }
            }
            LoadingCard(Modifier.fillMaxWidth().aspectRatio(WidgetSize.MEDIUM.aspect))
        }
    }
}

/** Xem trước đúng như widget app sẽ tạo từ mẫu [spec]; ảnh nền chưa về thì hiện thẻ đang tải. */
@Composable
internal fun WidgetItemPreview(spec: WidgetSpec, size: WidgetSize, modifier: Modifier) {
    val detail = ResourceDetail("", ContentType.WIDGET.path, "", "", "", widget = spec)
    val background = detail.widgetBackgroundUrl(size)
    var loaded by remember(background) { mutableStateOf(background == null) }
    Box(modifier) {
        SpecPreview(spec, size, detail, background, Modifier.fillMaxWidth()) { loaded = true }
        // Che cả giờ / lịch đang đè lên, tránh chữ trắng nổi trên nền trống.
        if (!loaded) LoadingCard(Modifier.matchParentSize())
    }
}
