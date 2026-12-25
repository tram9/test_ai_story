package com.example.jaap.ui.ringtone

import com.example.jaap.ui.theme.AppColors
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jaap.R
import com.example.jaap.data.ringtone.Ringtone
import org.koin.compose.viewmodel.koinViewModel

/** Màn "Ringtones": tìm kiếm, lọc theo nhóm, banner nổi bật và danh sách "Popular sounds". */
@Composable
fun RingtoneListScreen(
    /** null khi màn là một tab (không có nút quay lại). */
    onBack: (() -> Unit)?,
    onOpenRingtone: (Ringtone) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RingtoneListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val player by viewModel.player.state.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize().background(AppColors.Background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White)
                }
            } else {
                Spacer(Modifier.size(16.dp))
            }
            Text(stringResource(R.string.ringtones), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Text(stringResource(R.string.ringtones_subtitle), color = AppColors.TextSecondary, fontSize = 14.sp)
            }
            item { SearchField(state.query, viewModel::onQueryChange) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Chip(stringResource(R.string.ringtone_all), state.category == null) { viewModel.onCategory(null) } }
                    items(state.categories) { c -> Chip(c.label, state.category == c.key) { viewModel.onCategory(c.key) } }
                }
            }
            state.featured?.let { featured ->
                if (state.query.isBlank() && state.category == null) {
                    item { FeaturedBanner(featured) { onOpenRingtone(featured) } }
                }
            }
            item {
                Text(
                    stringResource(R.string.popular_sounds),
                    color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            items(state.items, key = { it.id }) { ringtone ->
                RingtoneRow(
                    ringtone = ringtone,
                    selected = player.currentId == ringtone.id,
                    playing = player.currentId == ringtone.id && player.isPlaying,
                    onTogglePlay = { viewModel.toggle(ringtone) },
                    onOpen = { onOpenRingtone(ringtone) },
                )
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp)).background(AppColors.Card).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Filled.Search, null, tint = AppColors.TextSecondary, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(stringResource(R.string.search_ringtones), color = AppColors.TextSecondary, fontSize = 14.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(AppColors.Accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(if (selected) AppColors.AccentGradient else SolidColor(AppColors.Card))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) Color.White else AppColors.TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun FeaturedBanner(ringtone: Ringtone, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)) {
        RingtoneCover(ringtone, modifier = Modifier.fillMaxSize(), banner = true)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))))
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(
                stringResource(R.string.editors_pick, ringtone.durationSec),
                color = AppColors.AccentSoft, fontSize = 11.sp, fontWeight = FontWeight.Medium,
            )
            Text(ringtone.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RingtoneRow(
    ringtone: Ringtone,
    selected: Boolean,
    playing: Boolean,
    onTogglePlay: () -> Unit,
    onOpen: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.Card)
            .then(if (selected) Modifier.border(BorderStroke(1.dp, AppColors.AccentSoft), RoundedCornerShape(12.dp)) else Modifier)
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(AppColors.AccentDim).clickable(onClick = onTogglePlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                tint = AppColors.Accent,
                modifier = Modifier.size(26.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(ringtone.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(ringtone.category, color = AppColors.TextSecondary, fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = AppColors.TextSecondary)
    }
}
