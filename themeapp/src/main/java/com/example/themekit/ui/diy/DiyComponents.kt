package com.example.themekit.ui.diy

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.themekit.R
import com.example.themekit.data.diy.DiyDesign
import com.example.themekit.data.diy.DiyRenderer
import com.example.themekit.data.diy.ElementKind

// ---------------------------------------------------------------------------------------------
// Bảng màu
// ---------------------------------------------------------------------------------------------

/** Một ô màu: một màu, hoặc gradient khi có [c2]. */
data class Swatch(val c1: Int, val c2: Int? = null)

private fun argb(hex: Long) = hex.toInt()

val BackgroundSwatches = listOf(
    Swatch(argb(0xFF7C4DFF), argb(0xFFFF6E9C)),
    Swatch(argb(0xFF00C6FF), argb(0xFF0072FF)),
    Swatch(argb(0xFFF7971E), argb(0xFFFFD200)),
    Swatch(argb(0xFF11998E), argb(0xFF38EF7D)),
    Swatch(argb(0xFFFC466B), argb(0xFF3F5EFB)),
    Swatch(argb(0xFF232526), argb(0xFF414345)),
    Swatch(argb(0xFFFFDDE1), argb(0xFFEE9CA7)),
    Swatch(argb(0xFFE0EAFC), argb(0xFFCFDEF3)),
    Swatch(argb(0xFF000000)),
    Swatch(argb(0xFFFFFFFF)),
    Swatch(argb(0xFFFF5252)),
    Swatch(argb(0xFFFFB300)),
    Swatch(argb(0xFF43A047)),
    Swatch(argb(0xFF1E88E5)),
    Swatch(argb(0xFF8E24AA)),
    Swatch(argb(0xFFF8BBD0)),
)

val SolidSwatches = listOf(
    Swatch(argb(0xFFFFFFFF)),
    Swatch(argb(0xFF000000)),
    Swatch(argb(0xFFFF5252)),
    Swatch(argb(0xFFFF9800)),
    Swatch(argb(0xFFFFEB3B)),
    Swatch(argb(0xFF4CAF50)),
    Swatch(argb(0xFF00BCD4)),
    Swatch(argb(0xFF2196F3)),
    Swatch(argb(0xFF9C27B0)),
    Swatch(argb(0xFFFF80AB)),
    Swatch(argb(0xFF795548)),
    Swatch(argb(0xFF9E9E9E)),
)

val Stickers = listOf(
    "❤️", "💖", "⭐", "✨", "🌙", "☀️", "☁️", "🌈",
    "🌸", "🌷", "🌻", "🍀", "🦋", "🐱", "🐶", "🐰",
    "🍓", "🍒", "🍭", "🧁", "🎀", "🎁", "🎄", "🎵",
    "💎", "👑", "🔥", "💫", "😊", "😍", "🥰", "😎",
)

fun Swatch.brush(): Brush =
    if (c2 == null) Brush.linearGradient(listOf(Color(c1), Color(c1)))
    else Brush.linearGradient(listOf(Color(c1), Color(c2)))

@Composable
fun SwatchRow(
    swatches: List<Swatch>,
    selected: Swatch?,
    onPick: (Swatch) -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) item { leading() }
        items(swatches) { s ->
            val isSelected = s == selected
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(s.brush())
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                    .clickable { onPick(s) },
            )
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
    )
}

// ---------------------------------------------------------------------------------------------
// Canvas kéo thả
// ---------------------------------------------------------------------------------------------

/**
 * Canvas chỉnh sửa: chạm để chọn phần tử, kéo để di chuyển, chụm 2 ngón để đổi cỡ / xoay.
 * Chạm vào chỗ trống để bỏ chọn. Vẽ bằng [DiyRenderer] nên giống hệt ảnh xuất.
 */
@Composable
fun DiyCanvas(
    design: DiyDesign,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onTransform: (id: Long, dx: Float, dy: Float, zoom: Float, rotation: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentDesign by rememberUpdatedState(design)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnTransform by rememberUpdatedState(onTransform)

    Canvas(
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                val hit = DiyRenderer.hitTest(currentDesign, down.position.x, down.position.y, w, h)
                currentOnSelect(hit)
                if (hit == null) return@awaitEachGesture
                down.consume()
                do {
                    val event = awaitPointerEvent()
                    val pan = event.calculatePan()
                    val zoom = event.calculateZoom()
                    val rotation = event.calculateRotation()
                    if (pan != Offset.Zero || zoom != 1f || rotation != 0f) {
                        currentOnTransform(hit, pan.x / w, pan.y / h, zoom, rotation)
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                } while (event.changes.any { it.pressed })
            }
        },
    ) {
        drawIntoCanvas { canvas ->
            DiyRenderer.renderDesign(canvas.nativeCanvas, size.width, size.height, design, selectedId)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Bảng công cụ: nền, thêm chữ / sticker, chỉnh phần tử đang chọn
// ---------------------------------------------------------------------------------------------

@Composable
fun DiyEditorPanel(vm: DiyCanvasViewModel, design: DiyDesign, selectedId: Long?) {
    var showSticker by remember { mutableStateOf(false) }
    // null = đóng; "" = thêm chữ mới; khác = sửa chữ của phần tử đang chọn.
    var textDialog by remember { mutableStateOf<String?>(null) }
    var editingExisting by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setPhoto(uri)
    }
    val selected = design.elements.firstOrNull { it.id == selectedId }

    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        // Thêm phần tử
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AssistChip(
                onClick = { editingExisting = false; textDialog = "" },
                label = { Text(stringResource(R.string.diy_add_text)) },
                leadingIcon = { Icon(Icons.Filled.TextFields, null, Modifier.size(AssistChipDefaults.IconSize)) },
            )
            AssistChip(
                onClick = { showSticker = true },
                label = { Text(stringResource(R.string.diy_add_sticker)) },
                leadingIcon = { Icon(Icons.Filled.EmojiEmotions, null, Modifier.size(AssistChipDefaults.IconSize)) },
            )
        }

        if (selected != null) {
            // Chỉnh phần tử đang chọn
            Text(
                stringResource(R.string.diy_selected_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.diy_size), style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = selected.size,
                    onValueChange = vm::setSelectedSize,
                    valueRange = 0.03f..0.6f,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                )
                if (selected.kind == ElementKind.TEXT) {
                    IconButton(onClick = { editingExisting = true; textDialog = selected.text }) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.diy_edit_text))
                    }
                }
                IconButton(onClick = vm::deleteSelected) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.diy_delete))
                }
            }
            if (selected.kind == ElementKind.TEXT) {
                SectionLabel(stringResource(R.string.diy_color))
                SwatchRow(SolidSwatches, Swatch(selected.color), onPick = { vm.setSelectedColor(it.c1) })
            }
        } else {
            // Nền
            SectionLabel(stringResource(R.string.diy_background))
            SwatchRow(
                swatches = BackgroundSwatches,
                selected = if (design.photo == null) Swatch(design.background, design.background2) else null,
                onPick = { vm.setBackground(it.c1, it.c2) },
                leading = {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .border(
                                width = if (design.photo != null) 3.dp else 0.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                            )
                            .clickable {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Image,
                            contentDescription = stringResource(R.string.diy_content_photo),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
            )
        }
    }

    if (showSticker) {
        StickerDialog(onDismiss = { showSticker = false }, onPick = { vm.addSticker(it); showSticker = false })
    }
    textDialog?.let { initial ->
        TextInputDialog(
            initial = initial,
            onDismiss = { textDialog = null },
            onConfirm = { text ->
                if (editingExisting) vm.setSelectedText(text) else vm.addText(text)
                textDialog = null
            },
        )
    }
}

@Composable
private fun StickerDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.diy_cancel)) } },
        title = { Text(stringResource(R.string.diy_add_sticker)) },
        text = {
            // Không dùng Lazy grid trong AlertDialog (tránh lỗi đo intrinsic).
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                Stickers.chunked(6).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { emoji ->
                            Text(
                                emoji,
                                fontSize = 28.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .clickable { onPick(emoji) }
                                    .padding(6.dp),
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun TextInputDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial.isEmpty()) R.string.diy_add_text else R.string.diy_edit_text)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(60) },
                placeholder = { Text(stringResource(R.string.diy_text_placeholder)) },
                maxLines = 3,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }, enabled = text.isNotBlank()) {
                Text(stringResource(R.string.diy_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.diy_cancel)) } },
    )
}

/** Hiện [result] lên Snackbar rồi báo ViewModel đã xử lý. */
@Composable
fun DiyResultEffect(result: DiyResult?, snackbar: SnackbarHostState, onConsumed: () -> Unit) {
    val resources = LocalResources.current
    LaunchedEffect(result) {
        val message = when (result) {
            null -> return@LaunchedEffect
            is DiyResult.Message -> resources.getString(result.res)
            is DiyResult.Error -> resources.getString(R.string.apply_failed, result.text)
        }
        // Consume sau khi hiện (đổi hình nền có thể tạo lại Activity giữa chừng — xem DetailScreen).
        snackbar.showSnackbar(message)
        onConsumed()
    }
}
