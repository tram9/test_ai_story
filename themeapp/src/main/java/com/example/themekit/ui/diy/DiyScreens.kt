package com.example.themekit.ui.diy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.themekit.R
import com.example.themekit.data.diy.DiyWidgetStyle
import com.example.themekit.ui.apply.AnalogPreview
import com.example.themekit.widget.ClockStyle
import com.example.themekit.widget.WidgetConfig
import com.example.themekit.widget.WidgetFont
import com.example.themekit.widget.WidgetSize
import java.util.Date

// =============================================================================================
// Tab DIY
// =============================================================================================

@Composable
fun DiyHomeScreen(
    onOpenIcon: () -> Unit,
    onOpenWidget: () -> Unit,
    onOpenPhotoWall: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DiyEntryCard(
            icon = Icons.Filled.Apps,
            title = stringResource(R.string.diy_title_icon),
            description = stringResource(R.string.diy_desc_icon),
            colors = listOf(Color(0xFF7C4DFF), Color(0xFFFF6E9C)),
            onClick = onOpenIcon,
        )
        DiyEntryCard(
            icon = Icons.Filled.Widgets,
            title = stringResource(R.string.diy_title_widget),
            description = stringResource(R.string.diy_desc_widget),
            colors = listOf(Color(0xFF00C6FF), Color(0xFF0072FF)),
            onClick = onOpenWidget,
        )
        DiyEntryCard(
            icon = Icons.Filled.Wallpaper,
            title = stringResource(R.string.diy_title_photowall),
            description = stringResource(R.string.diy_desc_photowall),
            colors = listOf(Color(0xFFF7971E), Color(0xFFFFD200)),
            onClick = onOpenPhotoWall,
        )
    }
}

@Composable
private fun DiyEntryCard(
    icon: ImageVector,
    title: String,
    description: String,
    colors: List<Color>,
    onClick: () -> Unit,
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// =============================================================================================
// Khung chung cho màn con: top bar + nút hành động ở đáy
// =============================================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiyScaffold(
    title: String,
    onBack: () -> Unit,
    snackbar: SnackbarHostState,
    actionLabel: String?,
    actionEnabled: Boolean,
    busy: Boolean,
    onAction: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (actionLabel != null) {
                Button(
                    onClick = onAction,
                    enabled = actionEnabled && !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(52.dp),
                ) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Text(actionLabel)
                    }
                }
            }
        },
    ) { padding ->
        content(Modifier.padding(padding))
    }
}

// =============================================================================================
// DIY Widget
// =============================================================================================

@Composable
fun DiyWidgetScreen(onBack: () -> Unit, vm: DiyCanvasViewModel = hiltViewModel()) {
    val design by vm.design.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val size by vm.widgetSize.collectAsStateWithLifecycle()
    val clockColor by vm.clockColor.collectAsStateWithLifecycle()
    val style by vm.widgetStyle.collectAsStateWithLifecycle()
    val font by vm.widgetFont.collectAsStateWithLifecycle()
    val face by vm.clockFace.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    DiyResultEffect(result, snackbar, vm::consumeResult)

    DiyScaffold(
        title = stringResource(R.string.diy_title_widget),
        onBack = onBack,
        snackbar = snackbar,
        actionLabel = stringResource(R.string.diy_add_widget),
        actionEnabled = true,
        busy = busy,
        onAction = vm::pinWidget,
    ) { modifier ->
        Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WidgetSize.entries.forEach { s ->
                    FilterChip(
                        selected = s == size,
                        onClick = { vm.widgetSize.value = s },
                        label = { Text(stringResource(s.labelRes())) },
                    )
                }
            }

            // Khung preview đúng tỉ lệ widget; đồng hồ vẽ đè lên (giống layout RemoteViews).
            val widthFraction = if (size == WidgetSize.MEDIUM) 1f else 0.72f
            Box(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth(widthFraction)
                    .align(Alignment.CenterHorizontally)
                    .aspectRatio(size.aspect)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                DiyCanvas(
                    design = design,
                    selectedId = selected,
                    onSelect = vm::select,
                    onTransform = vm::transform,
                    modifier = Modifier.fillMaxSize(),
                )
                if (style == DiyWidgetStyle.ANALOG) {
                    val now = remember { Date() }
                    AnalogPreview(face, Color(clockColor), now)
                } else {
                    WidgetOverlayPreview(
                        WidgetConfig(clockColor, photoName = null, dateStyle = style.dateStyle, font = font),
                        size,
                    )
                }
            }

            SectionLabel(stringResource(R.string.diy_widget_style))
            ChipRow(DiyWidgetStyle.entries, style, { vm.widgetStyle.value = it }) { stringResource(it.labelRes()) }
            if (style == DiyWidgetStyle.ANALOG) {
                SectionLabel(stringResource(R.string.diy_clock_face))
                ChipRow(ClockStyle.entries, face, { vm.clockFace.value = it }) { stringResource(it.labelRes()) }
            } else {
                SectionLabel(stringResource(R.string.diy_font))
                ChipRow(WidgetFont.entries, font, { vm.widgetFont.value = it }) { it.label() }
                if (style == DiyWidgetStyle.TIME_CENTER || style == DiyWidgetStyle.TIME_SIDE) {
                    Text(
                        stringResource(R.string.diy_font_time_hint),
                        modifier = Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            SectionLabel(stringResource(R.string.diy_clock_color))
            SwatchRow(SolidSwatches, Swatch(clockColor), onPick = { vm.clockColor.value = it.c1 })

            DiyEditorPanel(vm, design, selected)
        }
    }
}

private fun WidgetSize.labelRes(): Int = when (this) {
    WidgetSize.SMALL -> R.string.widget_small
    WidgetSize.MEDIUM -> R.string.widget_medium
    WidgetSize.LARGE -> R.string.widget_large
}

@Composable
private fun <T> ChipRow(items: List<T>, selected: T, onSelect: (T) -> Unit, label: @Composable (T) -> String) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(label(item)) },
            )
        }
    }
}

private fun DiyWidgetStyle.labelRes(): Int = when (this) {
    DiyWidgetStyle.TIME_CENTER -> R.string.diy_style_time_center
    DiyWidgetStyle.TIME_SIDE -> R.string.diy_style_time_side
    DiyWidgetStyle.CALENDAR -> R.string.diy_style_calendar
    DiyWidgetStyle.BIG_DAY -> R.string.diy_style_big_day
    DiyWidgetStyle.ANALOG -> R.string.diy_style_analog
}

private fun ClockStyle.labelRes(): Int = when (this) {
    ClockStyle.ROMAN -> R.string.diy_face_roman
    ClockStyle.DOTS -> R.string.diy_face_dots
    ClockStyle.TICKS -> R.string.diy_face_ticks
    ClockStyle.MINIMAL -> R.string.diy_face_minimal
}

@Composable
private fun WidgetFont.label(): String = when (this) {
    WidgetFont.DEFAULT -> stringResource(R.string.diy_font_default)
    WidgetFont.RIGHTEOUS -> "Righteous"
    WidgetFont.DM_SERIF -> "DM Serif"
    WidgetFont.QUICKSAND -> "Quicksand"
    WidgetFont.CONDENSED -> stringResource(R.string.diy_font_condensed)
}

// =============================================================================================
// DIY Photo Wall (hình nền)
// =============================================================================================

@Composable
fun DiyPhotoWallScreen(onBack: () -> Unit, vm: DiyCanvasViewModel = hiltViewModel()) {
    val design by vm.design.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var chooseTarget by remember { mutableStateOf(false) }
    DiyResultEffect(result, snackbar, vm::consumeResult)

    val (screenW, screenH) = remember { vm.wallpaperSize() }

    DiyScaffold(
        title = stringResource(R.string.diy_title_photowall),
        onBack = onBack,
        snackbar = snackbar,
        actionLabel = stringResource(R.string.diy_set_wallpaper),
        actionEnabled = true,
        busy = busy,
        onAction = { chooseTarget = true },
    ) { modifier ->
        Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(
                Modifier
                    .padding(vertical = 12.dp)
                    .fillMaxWidth(0.62f)
                    .align(Alignment.CenterHorizontally)
                    .aspectRatio(screenW.toFloat() / screenH)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                DiyCanvas(
                    design = design,
                    selectedId = selected,
                    onSelect = vm::select,
                    onTransform = vm::transform,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            DiyEditorPanel(vm, design, selected)
        }
    }

    if (chooseTarget) {
        AlertDialog(
            onDismissRequest = { chooseTarget = false },
            title = { Text(stringResource(R.string.diy_set_wallpaper)) },
            text = {
                Column {
                    WallpaperTarget.entries.forEach { target ->
                        TextButton(
                            onClick = {
                                chooseTarget = false
                                vm.setWallpaper(target)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(target.label)) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { chooseTarget = false }) { Text(stringResource(R.string.diy_cancel)) }
            },
        )
    }
}
