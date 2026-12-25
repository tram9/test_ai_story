package com.example.jaap.ui.jaap

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.example.jaap.data.content.ContentCatalog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.jaap.data.jaap.Mantra
import com.example.jaap.ui.theme.AppColors

/** Ảnh bìa mantra (ảnh trong assets), nền tối trong lúc đang tải. */
@Composable
internal fun MantraCover(mantra: Mantra, modifier: Modifier = Modifier) {
    AsyncImage(
        model = ContentCatalog.assetUri(mantra.coverAsset),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(AppColors.Card),
    )
}

/**
 * Hộp thoại tối dùng chung: tiêu đề, nội dung tuỳ ý, hai nút. Nút trái chìm, nút phải màu cam
 * (đúng kiểu hộp thoại Custom / Jaap Complete / Exit trong thiết kế).
 */
@Composable
internal fun JaapDialog(
    title: String,
    dismissLabel: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    /** Dismiss bằng nút Back / chạm ngoài hộp thoại; thường trùng [onDismiss]. */
    onCancel: () -> Unit = onDismiss,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onCancel) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AppColors.Card).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            content()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.weight(1f).height(44.dp).clip(CircleShape).background(Color(0xFF1F1D1B)).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Text(dismissLabel, color = Color.White, fontSize = 15.sp) }
                Box(
                    Modifier.weight(1f).height(44.dp).clip(CircleShape).background(AppColors.AccentGradient).clickable(onClick = onConfirm),
                    contentAlignment = Alignment.Center,
                ) { Text(confirmLabel, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
