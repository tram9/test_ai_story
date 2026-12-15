package com.example.themekit.ui.diy

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.themekit.R
import com.example.themekit.data.diy.CustomIconStyle
import com.example.themekit.data.diy.DiyIconFactory
import com.example.themekit.data.diy.GlyphSize
import com.example.themekit.data.diy.GlyphStyle
import com.example.themekit.data.diy.IconBackground
import com.example.themekit.data.diy.PresetBackgrounds
import com.example.themekit.ui.common.FlowHeader
import com.example.themekit.ui.common.GradientButton
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText
import kotlin.math.roundToInt

private enum class Picking { COLOR, BACKGROUND }

private val PreviewApps = listOf("youtube" to "Youtube", "instagram" to "Instagram", "facebook" to "Facebook", "tiktok" to "Tiktok")

private val GlyphColors = listOf(
    0xFFFFFFFF, 0xFF000000, 0xFFFF4DC4, 0xFFF27ED4, 0xFFE0215E, 0xFFFF9829, 0xFFFFD43B, 0xFF24CC24, 0xFF2F72FF, 0xFF7B27FF,
).map { it.toInt() }

/** Màn "DIY Icons": chọn kiểu nét, màu, cỡ và nền, rồi sang "Selected Icons". */
@Composable
fun DiyIconScreen(
    onBack: () -> Unit,
    onContinue: (setKey: String) -> Unit,
    viewModel: DiyIconViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf<Picking?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.addPhoto(uri)
    }

    LaunchedEffect(state.createdKey) {
        state.createdKey?.let {
            viewModel.consumeCreated()
            onContinue(it)
        }
    }

    val style = state.style
    Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding()) {
        FlowHeader(stringResource(R.string.home_diy_icons), onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Preview(viewModel.factory, style)

            SectionTitle(R.string.diy_icon_style)
            ScrollRow {
                GlyphStyle.entries.forEach { glyph ->
                    StyleChip(viewModel.factory, glyph, glyph == style.glyph) {
                        viewModel.setStyle(style.copy(glyph = glyph))
                    }
                }
            }

            SectionTitle(R.string.diy_icon_color)
            ScrollRow(Alignment.CenterVertically) {
                PickerButton { picking = Picking.COLOR }
                Divider()
                val custom = state.customColor?.takeIf { it !in GlyphColors }
                (listOfNotNull(custom) + GlyphColors).forEach { color ->
                    ColorSwatch(color, color == style.color) { viewModel.setStyle(style.copy(color = color)) }
                }
            }

            SectionTitle(R.string.diy_icon_size)
            SizeSelector(style.size) { viewModel.setStyle(style.copy(size = it)) }

            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.diy_background),
                    style = HomeText.Body1,
                    color = HomeColors.Grey900,
                    modifier = Modifier.weight(1f),
                )
                AddPhotoButton {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
            ScrollRow(Alignment.CenterVertically) {
                PickerButton { picking = Picking.BACKGROUND }
                Divider()
                val own = listOfNotNull(
                    state.photo?.let { IconBackground.Photo(it) },
                    state.customBackground?.let { IconBackground.Solid(it) },
                )
                (own + PresetBackgrounds).forEach { background ->
                    BackgroundSwatch(viewModel.factory, background, background == style.background) {
                        viewModel.setStyle(style.copy(background = background))
                    }
                }
            }
        }
        state.error?.let {
            Text(
                it,
                style = HomeText.Body2,
                color = Color(0xFFDC2626),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
        GradientButton(
            stringResource(R.string.diy_continue),
            viewModel::create,
            Modifier.padding(16.dp),
            loading = state.creating,
            textStyle = HomeText.Headline,
        )
    }

    picking?.let { target ->
        val isColor = target == Picking.COLOR
        ColorPickerDialog(
            title = stringResource(if (isColor) R.string.choose_icon_color else R.string.choose_background_color),
            initial = if (isColor) style.color else state.customBackground ?: 0xFFFF4DC4.toInt(),
            onDismiss = { picking = null },
        ) { color ->
            picking = null
            if (isColor) viewModel.setCustomColor(color) else viewModel.setCustomBackground(color)
        }
    }
}

/** Bốn icon mẫu vẽ theo lựa chọn hiện tại. */
@Composable
private fun Preview(factory: DiyIconFactory, style: CustomIconStyle) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(HomeColors.Grey50, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        PreviewApps.forEach { (app, label) ->
            val image = remember(style) { factory.render(app, style, 192).asImageBitmap() }
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Image(image, contentDescription = null, modifier = Modifier.size(52.dp))
                Text(
                    label,
                    style = HomeText.Body2.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal),
                    color = HomeColors.Grey900,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: Int) {
    Text(
        stringResource(title),
        style = HomeText.Body1,
        color = HomeColors.Grey900,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun ScrollRow(
    alignment: Alignment.Vertical = Alignment.Top,
    content: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = alignment,
    ) { content() }
}

@Composable
private fun StyleChip(factory: DiyIconFactory, glyph: GlyphStyle, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .size(52.dp)
            .clip(shape)
            .background(if (selected) HomeColors.Pink.copy(alpha = 0.1f) else HomeColors.Grey50)
            .then(if (selected) Modifier.border(1.dp, HomeColors.Pink, shape) else Modifier)
            .clickable(onClickLabel = glyph.name, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (selected) HomeColors.Pink else Color(0xFF78849C)
        // Biểu tượng tin nhắn vẽ theo từng kiểu nét để so sánh.
        val image = remember(glyph) { factory.glyph(glyph, "sms")?.asImageBitmap() }
        if (image != null) {
            Image(image, contentDescription = glyph.name, Modifier.size(24.dp), colorFilter = ColorFilter.tint(tint))
        } else {
            Icon(painterResource(R.drawable.ic_diy_none), contentDescription = glyph.name, tint = tint)
        }
    }
}

/** Nút vòng cầu vồng mở bảng màu. */
@Composable
private fun PickerButton(onClick: () -> Unit) {
    val rainbow = remember {
        Brush.sweepGradient(
            listOf(0xFFFF0090, 0xFFFF8400, 0xFFFFE000, 0xFF6AFF00, 0xFF00CBFF, 0xFF8900FF, 0xFFFF0090).map { Color(it) },
        )
    }
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(rainbow).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_diy_picker),
            contentDescription = stringResource(R.string.pick_color),
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun Divider() {
    Box(Modifier.width(1.dp).height(40.dp).background(HomeColors.Grey100))
}

@Composable
private fun ColorSwatch(color: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .then(if (selected) Modifier.border(1.5.dp, HomeColors.Pink, CircleShape) else Modifier)
            .padding(3.dp)
            .clip(CircleShape)
            .background(Color(color))
            .border(1.dp, Color.Black.copy(alpha = 0.05f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            val light = android.graphics.Color.luminance(color) > 0.7f
            Icon(
                painterResource(R.drawable.ic_diy_check),
                contentDescription = null,
                tint = if (light) HomeColors.Pink else Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun BackgroundSwatch(factory: DiyIconFactory, background: IconBackground, selected: Boolean, onClick: () -> Unit) {
    val image = remember(background) { factory.background(background, 102).asImageBitmap() }
    Box(
        Modifier
            .size(40.dp)
            .then(if (selected) Modifier.border(1.5.dp, Color(0xFFE0215E), CircleShape) else Modifier)
            .padding(3.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Image(image, contentDescription = null, modifier = Modifier.size(34.dp))
    }
}

/** Thanh ba nấc Small / Medium / Large: chạm hoặc kéo. */
@Composable
private fun SizeSelector(selected: GlyphSize, onSelect: (GlyphSize) -> Unit) {
    val latest = rememberUpdatedState(onSelect)
    // Ba nấc nằm giữa ba phần bằng nhau, thẳng hàng với ba nhãn bên dưới.
    fun at(x: Float, width: Int) =
        GlyphSize.entries[((x / width) * 2f).roundToInt().coerceIn(0, 2)]

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(24.dp)
                .pointerInput(Unit) { detectTapGestures { latest.value(at(it.x, size.width)) } }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ -> latest.value(at(change.position.x, size.width)) }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(HomeColors.Grey100))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlyphSize.entries.forEach { size ->
                    // Mọi nấc cùng bề ngang để tâm không lệch khi nấc được chọn to ra.
                    Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                        val on = size == selected
                        Box(
                            Modifier
                                .size(if (on) 16.dp else 10.dp)
                                .background(if (on) HomeColors.Pink else HomeColors.Grey300, CircleShape),
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(R.string.glyph_small, R.string.glyph_medium, R.string.glyph_large).forEachIndexed { index, label ->
                Text(
                    stringResource(label),
                    style = HomeText.Body2.copy(fontWeight = FontWeight.Normal),
                    color = HomeColors.Grey900,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(64.dp).clickable { onSelect(GlyphSize.entries[index]) },
                )
            }
        }
    }
}

@Composable
private fun AddPhotoButton(onClick: () -> Unit) {
    Row(
        Modifier
            .height(32.dp)
            .clip(CircleShape)
            .border(1.dp, HomeColors.Pink, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painterResource(R.drawable.ic_diy_add), contentDescription = null, tint = HomeColors.Pink)
        Text(stringResource(R.string.add_photo), style = HomeText.Body2, color = HomeColors.Pink)
    }
}
