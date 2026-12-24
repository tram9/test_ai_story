package com.example.themekit.ui.apply

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.themekit.R
import com.example.themekit.data.apply.bestImageUrl
import com.example.themekit.data.apply.widgetClockStyle
import com.example.themekit.data.apply.widgetDateStyle
import com.example.themekit.data.apply.widgetFont
import com.example.themekit.data.apply.widgetPhotoOnly
import com.example.themekit.data.apply.widgetQuote
import com.example.themekit.data.model.ResourceDetail
import com.example.themekit.data.model.WidgetSpec
import com.example.themekit.ui.common.FlowHeader
import com.example.themekit.ui.common.GradientButton
import com.example.themekit.ui.common.ProcessingOverlay
import com.example.themekit.ui.common.SetAsSheet
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText
import com.example.themekit.widget.WidgetSize
import kotlinx.coroutines.delay

/** Màn "Install" theo thiết kế: tab hình nền, icon, widget (mở từ My Theme có thêm tab cả theme). */
@Composable
fun ApplyThemeScreen(
    onBack: () -> Unit,
    onExploreThemes: () -> Unit,
    viewModel: ApplyThemeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showSetAs by remember { mutableStateOf(false) }
    // Mẫu widget đang mở bảng chọn cỡ và cỡ hiện trước.
    var sizing by remember { mutableStateOf<Pair<WidgetSpec, WidgetSize>?>(null) }
    // Id icon đang chọn app, kèm việc có ghim ngay sau khi chọn không.
    var picking by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    // Hộp thoại "Thêm vào màn hình chính" của launcher che app -> pause; đóng lại -> resume.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onHostPaused() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onHostResumed() }

    var confirmLeave by remember { mutableStateOf(false) }
    val askBeforeLeaving = state.iconSet && !state.diy && state.unsavedChoices.isNotEmpty()
    // Bộ tự thiết kế: quay lại màn chỉnh thì nhớ luôn app đã gán, không cần hỏi.
    val leave = {
        if (state.diy) viewModel.keepChoices()
        onBack()
    }
    BackHandler(enabled = state.diy) { leave() }
    BackHandler(enabled = askBeforeLeaving) { confirmLeave = true }

    LaunchedEffect(state.banner?.id) {
        if (state.banner != null) {
            delay(BANNER_MS)
            viewModel.consumeBanner()
        }
    }

    Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding()) {
        FlowHeader(stringResource(if (state.iconSet) R.string.selected_icons_title else R.string.install_title)) {
            if (askBeforeLeaving) confirmLeave = true else leave()
        }
        if (!state.iconSet) TabChips(state.tabs, state.tab, viewModel::selectTab)

        Box(Modifier.weight(1f).fillMaxWidth()) {
            val detail = state.detail
            val error = state.error
            when {
                state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = HomeColors.Pink)
                error != null || detail == null -> Column(
                    Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(error.orEmpty(), color = HomeColors.Grey900, textAlign = TextAlign.Center)
                    TextButton(onClick = viewModel::load) { Text(stringResource(R.string.retry)) }
                }
                else -> when (state.tab) {
                    InstallTab.THEMES -> PreviewTab(state.themePreview)
                    InstallTab.WALLPAPERS -> PreviewTab(detail.bestImageUrl())
                    InstallTab.ICONS -> IconsTab(
                        state,
                        onToggle = { row ->
                            if (row.app == null) picking = row.id to false else viewModel.toggleIcon(row.id)
                        },
                        onToggleAll = viewModel::toggleAllIcons,
                        onChooseApp = { row -> picking = row.id to false },
                        onApply = { row ->
                            if (row.app == null) picking = row.id to true else viewModel.applyIcon(row)
                        },
                    )
                    InstallTab.WIDGET -> WidgetTab(state.widgets, detail, viewModel::widgetBackground) { spec, size ->
                        sizing = spec to size
                    }
                }
            }
            state.banner?.let { Banner(it, Modifier.align(Alignment.TopCenter)) }
        }

        if (!state.loading && state.error == null) {
            val bottom = Modifier.padding(16.dp)
            when (state.tab) {
                // Ở tab Themes, Apply đặt hình nền của theme rồi "Continue Setup" sang icon, widget.
                InstallTab.THEMES, InstallTab.WALLPAPERS -> GradientButton(
                    stringResource(R.string.install_apply),
                    { showSetAs = true },
                    bottom,
                    loading = state.busy,
                )
                InstallTab.ICONS -> {
                    val progress = state.iconProgress
                    // Bộ tự thiết kế đã có tiến độ và nút Stop trên màn chờ.
                    if (progress != null && progress.total > 1 && !state.diy) {
                        PinProgress(progress, viewModel::stopIconPinning)
                    } else {
                        GradientButton(
                            stringResource(if (state.selected.isEmpty()) R.string.install_selected_icons else R.string.install_apply),
                            viewModel::applySelectedIcons,
                            bottom,
                            enabled = state.selected.isNotEmpty() && progress == null,
                        )
                    }
                }
                InstallTab.WIDGET -> Unit
            }
        }
    }

    // Phủ màn chờ trong lúc thêm bộ tự thiết kế; hộp thoại của launcher vẫn nổi lên trên.
    state.iconProgress?.takeIf { state.diy }?.let { progress ->
        BackHandler(onBack = viewModel::stopIconPinning)
        ProcessingOverlay(
            detail = if (progress.total > 1) "${progress.current}/${progress.total} · ${progress.currentLabel}" else null,
            onStop = if (progress.total > 1) viewModel::stopIconPinning else null,
        )
    }

    if (showSetAs) {
        SetAsSheet(onDismiss = { showSetAs = false }) { flags ->
            showSetAs = false
            viewModel.applyWallpaper(flags)
        }
    }
    picking?.let { (id, applyNow) ->
        SelectAppSheet(
            state.apps,
            current = state.iconRows.firstOrNull { it.id == id }?.app?.packageName,
            onDismiss = { picking = null },
        ) { app ->
            picking = null
            viewModel.assignApp(id, app, applyNow)
        }
    }
    if (confirmLeave) {
        DiscardDialog(
            onDismiss = { confirmLeave = false },
            onLeave = {
                confirmLeave = false
                viewModel.keepChoices()
                onBack()
            },
            onDiscard = {
                confirmLeave = false
                onBack()
            },
        )
    }
    state.success?.let { success ->
        SuccessDialog(
            success,
            onDismiss = viewModel::dismissSuccess,
            onContinue = viewModel::continueSetup,
            onExplore = {
                viewModel.dismissSuccess()
                onExploreThemes()
            },
        )
    }
    val detail = state.detail
    sizing?.let { (spec, size) ->
        if (detail != null) {
            SizeSheet(spec, size, detail, viewModel::widgetBackground, onDismiss = { sizing = null }) { chosen ->
                sizing = null
                viewModel.addWidget(spec, chosen)
            }
        }
    }
}

@Composable
private fun TabChips(tabs: List<InstallTab>, selected: InstallTab, onSelect: (InstallTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tabs.forEach { tab ->
            val active = tab == selected
            Text(
                tab.label,
                style = HomeText.Body2,
                color = if (active) Color.White else HomeColors.Grey300,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (active) HomeColors.Pink else HomeColors.Grey50)
                    .clickable { onSelect(tab) }
                    .padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun PreviewTab(url: String?) {
    Box(Modifier.fillMaxSize().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .aspectRatio(WALLPAPER_ASPECT, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(16.dp))
                .background(HomeColors.Grey50),
        )
    }
}

@Composable
private fun IconsTab(
    state: InstallState,
    onToggle: (IconRow) -> Unit,
    onToggleAll: () -> Unit,
    onChooseApp: (IconRow) -> Unit,
    onApply: (IconRow) -> Unit,
) {
    val selectable = state.selectableIcons
    val allSelected = selectable.isNotEmpty() && state.selected.containsAll(selectable)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onToggleAll).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RadioMark(allSelected)
                Text(stringResource(R.string.select_all), style = HomeText.Body2, color = HomeColors.Grey900)
            }
        }
        items(state.iconRows, key = { it.id }) { row ->
            val applied = row.id in state.applied
            val idle = state.iconProgress == null
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !applied) { onToggle(row) }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioMark(row.id in state.selected, Modifier.alpha(if (applied) 0.35f else 1f))
                AsyncImage(
                    model = row.spec.url,
                    contentDescription = row.label,
                    modifier = Modifier
                        .padding(start = 16.dp)
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(HomeColors.Grey50),
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = HomeColors.Grey900,
                    modifier = Modifier.padding(horizontal = 12.dp).size(20.dp),
                )
                AppSlot(row, enabled = idle) { onChooseApp(row) }
                Spacer(Modifier.weight(1f))
                val color = if (applied) HomeColors.Grey300 else HomeColors.Pink
                Text(
                    stringResource(if (applied) R.string.applied else R.string.install_apply),
                    style = HomeText.Body2,
                    color = color,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .width(72.dp)
                        .clip(CircleShape)
                        .border(1.dp, color, CircleShape)
                        .clickable(enabled = !applied && idle) { onApply(row) }
                        .padding(vertical = 4.dp),
                )
            }
        }
    }
}

/** App mà icon theme sẽ mở, kèm bút chì để đổi; "+" khi chưa gán. */
@Composable
private fun AppSlot(row: IconRow, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(HomeColors.Grey50)
            .clickable(enabled = enabled, onClickLabel = stringResource(R.string.choose_app), onClick = onClick)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val app = row.app
        if (app != null) {
            Image(app.icon, contentDescription = app.label, modifier = Modifier.size(36.dp))
        } else {
            Box(Modifier.size(36.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = HomeColors.Grey900)
            }
        }
        Icon(Icons.Filled.Edit, contentDescription = null, tint = HomeColors.Grey900, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun RadioMark(checked: Boolean, modifier: Modifier = Modifier) {
    val shape = if (checked) {
        Modifier.background(HomeColors.Pink, CircleShape)
    } else {
        Modifier.border(1.5.dp, HomeColors.Grey300, CircleShape)
    }
    Box(modifier.size(18.dp).then(shape), contentAlignment = Alignment.Center) {
        if (checked) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun PinProgress(progress: IconPinProgress, onStop: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "Adding ${progress.current}/${progress.total} · ${progress.currentLabel}",
                style = HomeText.Body1,
                color = HomeColors.Grey900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text("Confirm each shortcut in the system dialog", style = HomeText.Body2, color = HomeColors.Grey300)
        }
        TextButton(onClick = onStop) { Text("Stop", color = HomeColors.Pink) }
    }
}

@Composable
private fun Banner(banner: InstallBanner, modifier: Modifier = Modifier) {
    val color = Color(0xFFDC2626)
    Row(
        modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFFEE2E2))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Filled.Close, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(banner.text, style = HomeText.Body2, color = color)
    }
}

/** Mẫu đầu chiếm cả hàng (cỡ vừa), các mẫu sau xếp hai cột (cỡ nhỏ). */
@Composable
private fun WidgetTab(
    widgets: List<WidgetSpec>,
    detail: ResourceDetail,
    background: (WidgetSpec, WidgetSize) -> String?,
    onPick: (WidgetSpec, WidgetSize) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        widgets.firstOrNull()?.let { first ->
            item {
                WidgetCard(first, WidgetSize.MEDIUM, detail, background, Modifier.fillMaxWidth(), onPick)
            }
        }
        items(widgets.drop(1).chunked(2)) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { spec ->
                    WidgetCard(spec, WidgetSize.SMALL, detail, background, Modifier.weight(1f), onPick)
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun WidgetCard(
    spec: WidgetSpec,
    size: WidgetSize,
    detail: ResourceDetail,
    background: (WidgetSpec, WidgetSize) -> String?,
    modifier: Modifier,
    onPick: (WidgetSpec, WidgetSize) -> Unit,
) {
    Box(modifier.clip(RoundedCornerShape(16.dp)).clickable { onPick(spec, size) }) {
        SpecPreview(spec, size, detail, background(spec, size), Modifier.fillMaxWidth())
    }
}

@Composable
internal fun SpecPreview(
    spec: WidgetSpec,
    size: WidgetSize,
    detail: ResourceDetail,
    background: String?,
    modifier: Modifier,
    onImageLoaded: () -> Unit = {},
) {
    val one = detail.copy(widget = spec)
    val textColor = spec.textColor
        ?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
        ?: Color.White
    WidgetPreview(
        size, background, textColor, one.widgetClockStyle(), one.widgetDateStyle(), one.widgetFont(),
        modifier, one.widgetPhotoOnly(), one.widgetQuote(), onImageLoaded,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlowSheet(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = HomeText.Body1.copy(fontWeight = FontWeight.Bold),
                color = HomeColors.Grey900,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = HomeColors.Grey900)
            }
        }
        content()
    }
}

@Composable
private fun SizeSheet(
    spec: WidgetSpec,
    initial: WidgetSize,
    detail: ResourceDetail,
    background: (WidgetSpec, WidgetSize) -> String?,
    onDismiss: () -> Unit,
    onAdd: (WidgetSize) -> Unit,
) {
    val sizes = WidgetSize.entries
    val pager = rememberPagerState(initialPage = sizes.indexOf(initial)) { sizes.size }
    FlowSheet(stringResource(R.string.choose_widget_size), onDismiss) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 56.dp),
            pageSpacing = 16.dp,
            modifier = Modifier.fillMaxWidth().height(220.dp),
        ) { page ->
            val size = sizes[page]
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val width = when (size) {
                    WidgetSize.SMALL -> Modifier.width(150.dp)
                    WidgetSize.MEDIUM -> Modifier.fillMaxWidth()
                    WidgetSize.LARGE -> Modifier.width(200.dp)
                }
                SpecPreview(spec, size, detail, background(spec, size), width)
            }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(sizes[pager.currentPage].label, style = HomeText.Body2, color = HomeColors.Grey900)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                sizes.indices.forEach { index ->
                    val active = index == pager.currentPage
                    Box(
                        Modifier
                            .width(if (active) 16.dp else 6.dp)
                            .height(6.dp)
                            .background(if (active) HomeColors.Pink else HomeColors.Grey100, CircleShape),
                    )
                }
            }
        }
        GradientButton(
            stringResource(R.string.add_widget),
            { onAdd(sizes[pager.currentPage]) },
            Modifier.padding(16.dp),
        )
    }
}

private const val BANNER_MS = 2500L
private const val WALLPAPER_ASPECT = 9f / 17f
