package com.example.themekit.ui.mine

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.themekit.R
import com.example.themekit.data.mytheme.SavedItem
import com.example.themekit.data.mytheme.SavedKind
import com.example.themekit.ui.common.LoadingCard
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText
import com.example.themekit.ui.widgets.WidgetItemPreview
import com.example.themekit.widget.WidgetSize

private val NameColor = Color(0xFF2E2726)
private val SubtitleColor = Color(0xFF636E85)
private val DialogTextColor = Color(0xFF1E232E)
private val DeleteRed = Color(0xFFEB282B)

/** Màn "My Theme": những gì đã cài, chia bốn tab. Theo luồng Figma "UC 7.1". */
@Composable
fun MyThemeScreen(
    onBack: () -> Unit,
    onOpen: (SavedItem) -> Unit,
    onAddNew: (SavedKind) -> Unit,
    viewModel: MyThemeViewModel = koinViewModel(),
) {
    val themes by viewModel.themes.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(SavedKind.THEME) }
    var deleting by remember { mutableStateOf<SavedItem?>(null) }
    val items = themes.of(tab)

    Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding()) {
        MineHeader(stringResource(R.string.mine_my_theme), onBack)
        Tabs(tab) { tab = it }
        if (items.isEmpty()) {
            EmptyState(tab) { onAddNew(tab) }
        } else {
            val columns = if (tab == SavedKind.WALLPAPER) 3 else 2
            val gap = if (tab == SavedKind.WALLPAPER) 8.dp else 16.dp
            val side = if (tab == SavedKind.WALLPAPER) 10.dp else 16.dp
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = side, end = side, top = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                items(
                    items,
                    key = { "${it.kind}/${it.key}" },
                    // Widget cỡ vừa và lớn chiếm cả hàng.
                    span = { item ->
                        val wide = item.kind == SavedKind.WIDGET && item.widgetSize != WidgetSize.SMALL
                        GridItemSpan(if (wide) maxLineSpan else 1)
                    },
                ) { item ->
                    val open = { onOpen(item) }
                    val delete = { deleting = item }
                    when (item.kind) {
                        SavedKind.THEME -> ThemeCell(item, themes.isUsed(item), open, delete)
                        SavedKind.ICONS -> IconsCell(item, themes.isUsed(item), open, delete)
                        SavedKind.WIDGET -> WidgetCell(item, open, delete)
                        SavedKind.WALLPAPER -> WallpaperCell(item, open, delete)
                    }
                }
            }
        }
    }

    deleting?.let { item ->
        DeleteDialog(onDismiss = { deleting = null }) {
            viewModel.delete(item)
            deleting = null
        }
    }
}

@StringRes
private fun tabLabel(kind: SavedKind) = when (kind) {
    SavedKind.THEME -> R.string.my_theme_tab_themes
    SavedKind.ICONS -> R.string.my_theme_tab_icons
    SavedKind.WIDGET -> R.string.my_theme_tab_widget
    SavedKind.WALLPAPER -> R.string.my_theme_tab_wallpaper
}

@Composable
private fun Tabs(selected: SavedKind, onSelect: (SavedKind) -> Unit) {
    val scroll = rememberScrollState()
    // Màn hẹp không đủ bốn viên: cuộn tới phía viên đang chọn.
    LaunchedEffect(selected) {
        scroll.animateScrollTo(if (selected.ordinal >= SavedKind.WIDGET.ordinal) scroll.maxValue else 0)
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SavedKind.entries.forEach { kind ->
            val active = kind == selected
            Text(
                stringResource(tabLabel(kind)),
                style = HomeText.Body1,
                color = if (active) Color.White else HomeColors.Grey300,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .widthIn(min = 80.dp)
                    .clip(CircleShape)
                    .background(if (active) HomeColors.Pink else HomeColors.Grey50)
                    .clickable { onSelect(kind) }
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun EmptyState(kind: SavedKind, onAddNew: () -> Unit) {
    val (title, message) = when (kind) {
        SavedKind.THEME -> R.string.my_theme_empty_themes_title to R.string.my_theme_empty_themes
        SavedKind.ICONS -> R.string.my_theme_empty_icons_title to R.string.my_theme_empty_icons
        SavedKind.WIDGET -> R.string.my_theme_empty_widgets_title to R.string.my_theme_empty_widgets
        SavedKind.WALLPAPER -> R.string.my_theme_empty_wallpaper_title to R.string.my_theme_empty_wallpaper
    }
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.mytheme_empty),
                contentDescription = null,
                modifier = Modifier.size(102.dp, 88.dp),
            )
            Text(stringResource(title), style = HomeText.PopupBody, color = HomeColors.Grey900)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(message),
                style = HomeText.Body2.copy(fontWeight = FontWeight.Normal),
                color = SubtitleColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(224.dp),
            )
        }
        Box(
            Modifier
                .size(200.dp, 48.dp)
                .clip(CircleShape)
                .background(HomeColors.Gradient)
                .clickable(onClick = onAddNew),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(painterResource(R.drawable.ic_mytheme_add), contentDescription = null, Modifier.size(24.dp))
                Text(stringResource(R.string.my_theme_add_new), style = HomeText.Headline, color = Color.White)
            }
        }
    }
}

/** Ảnh trên nền thẻ đang tải (ảnh về thì che mất). */
@Composable
private fun Thumb(url: String, modifier: Modifier, radius: Int) {
    Box(modifier) {
        LoadingCard(Modifier.matchParentSize(), radius.dp)
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize().clip(RoundedCornerShape(radius.dp)),
        )
    }
}

@Composable
private fun ThemeCell(item: SavedItem, used: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .aspectRatio(156f / 320f)
            .clip(shape)
            .then(if (used) Modifier.border(1.5.dp, HomeColors.Pink, shape) else Modifier)
            .clickable(onClick = onOpen),
    ) {
        Thumb(item.thumbUrl, Modifier.fillMaxSize(), 16)
        if (used) {
            // Viền vẽ lại trên ảnh để không bị ảnh che.
            Box(Modifier.matchParentSize().border(1.5.dp, HomeColors.Pink, shape))
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(40.dp).background(HomeColors.Pink),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(R.drawable.ic_mytheme_used), contentDescription = null, Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.my_theme_used),
                    style = HomeText.Body2.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }
        }
        // Vùng bấm 40dp, hình tròn 24dp nằm giữa nên cách mép 8dp.
        Box(
            Modifier.align(Alignment.TopEnd).size(40.dp).clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(24.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                Image(
                    painterResource(R.drawable.ic_mytheme_trash_small),
                    contentDescription = stringResource(R.string.my_theme_delete),
                    Modifier.size(16.dp),
                )
            }
        }
    }
}

/** Góc xoá nền hồng nhạt ở trên bên phải ô. */
@Composable
private fun DeleteTab(onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(36.dp, 28.dp)
            .clip(RoundedCornerShape(topEnd = 12.dp, bottomStart = 20.dp))
            .background(Color(0xFFFFEBEC))
            .clickable(onClick = onDelete),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(R.drawable.ic_mytheme_trash),
            contentDescription = stringResource(R.string.my_theme_delete),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconsCell(item: SavedItem, used: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .clip(shape)
            .background(HomeColors.Grey50)
            .border(1.dp, if (used) HomeColors.Pink else HomeColors.Grey50, shape)
            .clickable(onClick = onOpen),
    ) {
        Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(
                Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                maxItemsInEachRow = 3,
            ) {
                item.icons.forEach { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(HomeColors.Grey50),
                    )
                }
            }
            Row(
                Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    item.title,
                    style = HomeText.Body2,
                    color = NameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (used) {
                    Image(
                        painterResource(R.drawable.ic_mytheme_checked),
                        contentDescription = stringResource(R.string.my_theme_used),
                        Modifier.size(16.dp),
                    )
                }
            }
        }
        DeleteTab(onDelete, Modifier.align(Alignment.TopEnd).padding(3.dp))
    }
}

@Composable
private fun WidgetCell(item: SavedItem, onOpen: () -> Unit, onDelete: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val size = item.widgetSize ?: WidgetSize.SMALL
    Box(Modifier.clip(shape).clickable(onClick = onOpen)) {
        val spec = item.widget
        if (spec != null) {
            WidgetItemPreview(spec, size, Modifier.fillMaxWidth())
        } else {
            Thumb(item.thumbUrl, Modifier.fillMaxWidth().aspectRatio(size.aspect), 12)
        }
        Box(Modifier.matchParentSize().border(1.dp, Color(0x0D000000), shape))
        DeleteTab(onDelete, Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun WallpaperCell(item: SavedItem, onOpen: () -> Unit, onDelete: () -> Unit) {
    Box(Modifier.aspectRatio(108f / 200f).clip(RoundedCornerShape(8.dp)).clickable(onClick = onOpen)) {
        Thumb(item.thumbUrl, Modifier.fillMaxSize(), 8)
        DeleteTab(onDelete, Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun DeleteDialog(onDismiss: () -> Unit, onDelete: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // Thiết kế làm tối nền đậm hơn mặc định.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0.8f) }
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(
                    painterResource(R.drawable.mytheme_delete),
                    contentDescription = null,
                    modifier = Modifier.size(100.dp, 72.dp),
                )
                Text(stringResource(R.string.my_theme_delete), style = HomeText.PopupTitle, color = DialogTextColor)
                Text(
                    stringResource(R.string.my_theme_delete_message),
                    style = HomeText.PopupBody,
                    color = DialogTextColor,
                    textAlign = TextAlign.Center,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DialogButton(R.string.my_theme_cancel, HomeColors.Grey50, Color(0xFF3F4655), Modifier.weight(1f), onDismiss)
                DialogButton(R.string.my_theme_delete, DeleteRed, Color.White, Modifier.weight(1f), onDelete)
            }
        }
    }
}

@Composable
private fun DialogButton(
    @StringRes label: Int,
    background: Color,
    textColor: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier.height(48.dp).clip(CircleShape).background(background).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(label), style = HomeText.Headline, color = textColor)
    }
}
