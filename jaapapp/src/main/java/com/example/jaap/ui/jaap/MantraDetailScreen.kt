package com.example.jaap.ui.jaap

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.R
import com.example.jaap.data.jaap.JaapTargets
import com.example.jaap.data.jaap.Mantra
import com.example.jaap.ui.theme.AppColors

/** Chi tiết mantra: ảnh, mô tả, chọn mục tiêu (11 / 21 / 51 / 108 hoặc tự nhập) rồi "Start Jaap". */
@Composable
fun MantraDetailScreen(
    mantra: Mantra,
    onBack: () -> Unit,
    onStart: (target: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var target by rememberSaveable { mutableIntStateOf(JaapTargets.last()) }
    var showCustom by rememberSaveable { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(AppColors.Background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White)
            }
            Text(stringResource(R.string.jaap_title), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            MantraCover(mantra, modifier = Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(20.dp)))
            Spacer(Modifier.height(16.dp))
            Text(mantra.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(mantra.description, color = Color(0xFFCCCCCC), fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(16.dp))

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AppColors.Card).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.TrackChanges, null, tint = AppColors.AccentSoft, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(R.string.jaap_choose_target),
                        color = Color.White, fontSize = 14.sp,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                    IconButton(onClick = { showCustom = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Edit, stringResource(R.string.jaap_edit_target), tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JaapTargets.forEach { value ->
                        TargetChip(value, selected = target == value, modifier = Modifier.weight(1f)) { target = value }
                    }
                }
            }
        }

        Box(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(AppColors.AccentGradient)
                .clickable { onStart(target) },
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.jaap_start, target), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showCustom) {
        CustomTargetDialog(
            initial = target,
            onDismiss = { showCustom = false },
            onConfirm = { value ->
                target = value
                showCustom = false
            },
        )
    }
}

@Composable
private fun TargetChip(value: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(if (selected) AppColors.AccentGradient else SolidColor(Color(0xFF211F1D)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(value.toString(), color = if (selected) Color.White else AppColors.TextSecondary, fontSize = 12.sp)
    }
}

/** Hộp thoại "Custom": nhập số lần tự chọn (1–9999). OK chỉ nhận số hợp lệ. */
@Composable
private fun CustomTargetDialog(initial: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial.toString()) }
    val value = text.toIntOrNull()?.takeIf { it in 1..MAX_TARGET }

    JaapDialog(
        title = stringResource(R.string.jaap_custom),
        dismissLabel = stringResource(R.string.cancel),
        confirmLabel = stringResource(R.string.jaap_ok),
        onDismiss = onDismiss,
        // Số không hợp lệ: bấm OK không làm gì (giữ hộp thoại) để người dùng sửa.
        onConfirm = { value?.let(onConfirm) },
    ) {
        BasicTextField(
            value = text,
            onValueChange = { input -> if (input.length <= 4 && input.all(Char::isDigit)) text = input },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
            cursorBrush = SolidColor(AppColors.Accent),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF0E0D0C)).padding(horizontal = 16.dp, vertical = 14.dp),
        )
    }
}

private const val MAX_TARGET = 9999
