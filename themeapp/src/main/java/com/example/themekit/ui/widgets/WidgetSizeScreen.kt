package com.example.themekit.ui.widgets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.themekit.R
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.model.WidgetSpec
import com.example.themekit.ui.common.FlowHeader
import com.example.themekit.ui.common.GradientButton
import com.example.themekit.ui.common.LoadingCard
import com.example.themekit.ui.common.SuccessScreen
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText
import com.example.themekit.widget.WidgetSize
import kotlin.math.abs

/** Chọn cỡ widget rồi thêm; thêm xong thì chuyển sang màn "Widget Added!". */
@Composable
fun WidgetSizeScreen(
    onBack: () -> Unit,
    onDiscover: () -> Unit,
    onOpenTheme: (theme: ContentItem, categoryTitle: String, categoryKey: String) -> Unit,
    viewModel: WidgetSizeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state.added) {
        BackHandler(onBack = viewModel::closeSuccess)
        SuccessScreen(
            art = R.drawable.popup_widget,
            artSize = DpSize(256.dp, 160.dp),
            title = R.string.widget_added_title,
            message = R.string.widget_added_message,
            topThemes = state.topThemes,
            onDiscover = onDiscover,
            onOpenTheme = onOpenTheme,
            onBack = viewModel::closeSuccess,
        )
        return
    }

    Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding()) {
        FlowHeader(stringResource(R.string.choose_widget_size), onBack)
        val spec = state.detail?.widget
        val error = state.error
        when {
            error != null -> Column(
                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(error, color = HomeColors.Grey900, textAlign = TextAlign.Center)
                TextButton(onClick = viewModel::load) { Text(stringResource(R.string.retry)) }
            }
            spec == null -> LoadingPicker(Modifier.weight(1f))
            else -> SizePicker(spec, state.busy, state.addError, viewModel::add, Modifier.weight(1f))
        }
    }
}

/** Khung chờ: thẻ cỡ nhỏ đúng vị trí của dải xem trước, nút thêm chưa bấm được. */
@Composable
private fun LoadingPicker(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(312.dp), contentAlignment = Alignment.Center) {
            LoadingCard(Modifier.size(widthOf(WidgetSize.SMALL)))
        }
        Spacer(Modifier.weight(1f))
        GradientButton(
            stringResource(R.string.add_widget),
            onClick = {},
            Modifier.padding(16.dp),
            enabled = false,
            textStyle = HomeText.Headline,
        )
    }
}

/** Dải xem trước ba cỡ (cỡ đang chọn nằm giữa), nhãn cỡ, chấm trang và nút thêm. */
@Composable
private fun SizePicker(
    spec: WidgetSpec,
    busy: Boolean,
    addError: String?,
    onAdd: (WidgetSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = WidgetSize.entries
    val listState = rememberLazyListState()
    val current by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index ?: 0
        }
    }

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            val first = widthOf(sizes.first())
            val last = widthOf(sizes.last())
            LazyRow(
                state = listState,
                flingBehavior = rememberSnapFlingBehavior(listState, CenterOnScreen),
                // Chừa lề để cỡ đầu và cỡ cuối cũng đứng được giữa màn.
                contentPadding = PaddingValues(start = (maxWidth - first) / 2, end = (maxWidth - last) / 2),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().height(312.dp),
            ) {
                items(sizes, key = { it.name }) { size ->
                    WidgetItemPreview(spec, size, Modifier.width(widthOf(size)))
                }
            }
        }
        Text(
            stringResource(labelOf(sizes[current])),
            style = HomeText.PopupBody,
            color = HomeColors.Grey900,
            modifier = Modifier.padding(top = 16.dp),
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            sizes.indices.forEach { index ->
                val active = index == current
                Box(
                    Modifier
                        .size(width = if (active) 16.dp else 6.dp, height = 6.dp)
                        .background(if (active) HomeColors.Pink else HomeColors.Grey100, CircleShape),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (addError != null) {
            Text(
                addError,
                style = HomeText.Body2,
                color = Color(0xFFDC2626),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        GradientButton(
            stringResource(R.string.add_widget),
            { onAdd(sizes[current]) },
            Modifier.padding(16.dp),
            loading = busy,
            textStyle = HomeText.Headline,
        )
    }
}

/**
 * Dừng sao cho thẻ nằm giữa màn. Mặc định là giữa phần đã trừ lề, mà lề hai bên ở đây
 * không bằng nhau nên thẻ sẽ lệch.
 */
private val CenterOnScreen = object : SnapPosition {
    override fun position(
        layoutSize: Int,
        itemSize: Int,
        beforeContentPadding: Int,
        afterContentPadding: Int,
        itemIndex: Int,
        itemCount: Int,
    ): Int = (layoutSize - itemSize) / 2 - beforeContentPadding
}

private fun widthOf(size: WidgetSize) = if (size == WidgetSize.SMALL) 156.dp else 312.dp

private fun labelOf(size: WidgetSize) = when (size) {
    WidgetSize.SMALL -> R.string.size_small
    WidgetSize.MEDIUM -> R.string.size_medium
    WidgetSize.LARGE -> R.string.size_large
}
