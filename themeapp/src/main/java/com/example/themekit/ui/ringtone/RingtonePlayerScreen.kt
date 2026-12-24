package com.example.themekit.ui.ringtone

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.themekit.R
import com.example.themekit.data.ringtone.RingtoneAction
import org.koin.compose.viewmodel.koinViewModel

/** Màn "Now playing": phát thử bài, tua, chuyển bài và nút "Set as Ringtone". */
@Composable
fun RingtonePlayerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RingtonePlayerViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val ringtone by viewModel.current.collectAsStateWithLifecycle()
    val player by viewModel.player.state.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    var showSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { Toast.makeText(context, context.getString(it), Toast.LENGTH_LONG).show() }
    }

    val setRingtone = rememberRingtoneSetter(
        onReady = { action, contactUri -> viewModel.apply(action, contactUri) },
        onDenied = viewModel::showMessage,
    )

    // Thanh trượt: đang kéo thì hiện vị trí ngón tay, nhả tay mới tua thật.
    var dragging by remember { mutableStateOf<Float?>(null) }
    val duration = player.durationMs.coerceAtLeast(1)
    // Trạng thái của bài hiện tại; bài khác đang phát (vừa bấm next) thì coi như chưa phát.
    val isCurrent = player.currentId == ringtone.id
    val position = if (isCurrent) player.positionMs else 0
    val playing = isCurrent && player.isPlaying

    Column(
        modifier.fillMaxSize().background(RingtoneColors.Background).statusBarsPadding().navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White)
            }
            Text(stringResource(R.string.now_playing), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        Column(Modifier.weight(1f).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp))
            RingtoneCover(
                ringtone,
                iconSize = 96.dp,
                modifier = Modifier.fillMaxWidth().aspectRatio(1.15f).clip(RoundedCornerShape(24.dp)),
            )
            Spacer(Modifier.height(24.dp))
            Text(ringtone.title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(
                "${ringtone.subtitle} · ${stringResource(R.string.ringtone_artist)}",
                color = RingtoneColors.TextSecondary, fontSize = 14.sp,
            )
            Spacer(Modifier.height(20.dp))

            Slider(
                value = dragging ?: (position.toFloat() / duration),
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    dragging?.let { viewModel.seekTo((it * duration).toInt()) }
                    dragging = null
                },
                enabled = isCurrent && player.durationMs > 0,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = RingtoneColors.Accent,
                    inactiveTrackColor = Color(0xFF2A2A2A),
                    disabledThumbColor = Color.White,
                    disabledActiveTrackColor = RingtoneColors.Accent,
                    disabledInactiveTrackColor = Color(0xFF2A2A2A),
                ),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                val shown = dragging?.let { (it * duration).toInt() } ?: position
                Text(formatTime(shown), color = Color.White, fontSize = 12.sp)
                Text(formatTime(if (isCurrent && player.durationMs > 0) player.durationMs else ringtone.durationSec * 1000), color = Color.White, fontSize = 12.sp)
            }

            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                IconButton(onClick = viewModel::previous) {
                    Icon(Icons.Filled.SkipPrevious, stringResource(R.string.previous), tint = Color.White, modifier = Modifier.size(32.dp))
                }
                Box(
                    Modifier.size(72.dp).clip(CircleShape).background(RingtoneColors.AccentGradient).clickable(onClick = viewModel::togglePlay),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCurrent && player.preparing) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                    } else {
                        Icon(
                            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                            tint = Color.White,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                IconButton(onClick = viewModel::next) {
                    Icon(Icons.Filled.SkipNext, stringResource(R.string.next), tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
        }

        Box(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(RingtoneColors.AccentGradient)
                .clickable(enabled = !busy) { showSheet = true },
            contentAlignment = Alignment.Center,
        ) {
            if (busy) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Call, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.set_as_ringtone), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showSheet) {
        SetRingtoneSheet(
            onDismiss = { showSheet = false },
            onPick = { action ->
                showSheet = false
                setRingtone(action)
            },
        )
    }
}

/** Bottom sheet tối: chuông cuộc gọi / âm báo / chuông cho một liên hệ. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetRingtoneSheet(onDismiss: () -> Unit, onPick: (RingtoneAction) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = RingtoneColors.Card,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetOption(R.string.set_as_ringtone_option) { onPick(RingtoneAction.RINGTONE) }
            SheetOption(R.string.set_as_notification) { onPick(RingtoneAction.NOTIFICATION) }
            SheetOption(R.string.set_as_contact) { onPick(RingtoneAction.CONTACT) }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.fillMaxWidth().height(52.dp).clip(CircleShape).background(Color.White).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.cancel), color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SheetOption(label: Int, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(48.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(stringResource(label), color = Color.White, fontSize = 15.sp)
    }
}
