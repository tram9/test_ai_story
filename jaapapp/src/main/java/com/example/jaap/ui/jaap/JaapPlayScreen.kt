package com.example.jaap.ui.jaap

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jaap.R
import com.example.jaap.ui.theme.AppColors
import org.koin.compose.viewmodel.koinViewModel

/** Màn đếm: chạm vào chuỗi hạt để tăng một lần; Auto tự đếm; hết mục tiêu thì hiện hộp thoại hoàn thành. */
@Composable
fun JaapPlayScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: JaapPlayViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    // Xuống nền thì dừng Auto, tránh đếm khi người dùng không nhìn.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.stopAuto() }

    // Back (nút hệ thống hoặc mũi tên) khi đang tụng dở -> hỏi lại.
    val back = { if (viewModel.requestExit()) onBack() }
    BackHandler(onBack = back)

    Column(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AppColors.Background, Color(0xFF0E0A06), Color(0xFF2A1406))))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White)
            }
            Text(
                stringResource(R.string.jaap_title),
                color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = viewModel::toggleMute) {
                Icon(
                    if (state.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = stringResource(if (state.muted) R.string.jaap_unmute else R.string.jaap_mute),
                    tint = Color.White,
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MantraCover(state.mantra, modifier = Modifier.size(56.dp).clip(CircleShape))
            Column {
                Text(state.mantra.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text(stringResource(R.string.jaap_tagline), color = Color(0xFFCCCCCC), fontSize = 11.sp)
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Pill(R.string.jaap_auto, Icons.Filled.Autorenew, highlighted = state.auto, onClick = viewModel::toggleAuto)
            Text("${state.count}/${state.target}", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Pill(R.string.jaap_reset, Icons.Filled.Refresh, highlighted = false, onClick = viewModel::reset)
        }

        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(14.dp))
            MalaWheel(
                count = state.count,
                onTap = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.tap()
                },
                modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1f),
            )
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.jaap_tap_hint), color = Color(0xFFDDDDDD), fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }

    if (state.showComplete) {
        JaapDialog(
            title = stringResource(R.string.jaap_complete),
            dismissLabel = stringResource(R.string.jaap_chant_again),
            confirmLabel = stringResource(R.string.jaap_ok),
            onDismiss = viewModel::reset,
            onConfirm = onBack,
            onCancel = onBack,
        ) { Progress("${state.count}/${state.target}") }
    }
    if (state.showExit) {
        JaapDialog(
            title = stringResource(R.string.jaap_remaining, state.remaining),
            dismissLabel = stringResource(R.string.jaap_exit),
            confirmLabel = stringResource(R.string.jaap_resume),
            onDismiss = onBack,
            onConfirm = viewModel::dismissExit,
            onCancel = viewModel::dismissExit,
        ) { Progress("${state.count}/${state.target}") }
    }
}

@Composable
private fun Progress(text: String) {
    Text(text, color = AppColors.AccentSoft, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Pill(label: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, highlighted: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .size(width = 88.dp, height = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (highlighted) Modifier.background(AppColors.AccentGradient)
                else Modifier.background(Color(0x33FFFFFF)).border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp)),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(stringResource(label), color = Color.White, fontSize = 13.sp)
    }
}
