package com.example.themekit.ui.common

import android.app.WallpaperManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.themekit.R
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText

/** Hỏi đặt hình nền vào đâu; [onPick] nhận cờ FLAG_SYSTEM và/hoặc FLAG_LOCK. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SetAsSheet(onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0) },
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.set_as),
                    style = HomeText.PopupTitle,
                    color = Color(0xFF2E2726),
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.size(24.dp).clip(CircleShape).clickable(onClick = onDismiss)) {
                    Image(painterResource(R.drawable.ic_popup_close), contentDescription = "Close")
                }
            }
            Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Option(R.drawable.ic_set_home, R.string.home_screen) { onPick(WallpaperManager.FLAG_SYSTEM) }
                HorizontalDivider(color = DividerColor)
                Option(R.drawable.ic_set_lock, R.string.lock_screen) { onPick(WallpaperManager.FLAG_LOCK) }
                HorizontalDivider(color = DividerColor)
                Option(R.drawable.ic_set_both, R.string.both_screens) {
                    onPick(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                }
            }
        }
    }
}

private val DividerColor = Color(0x1A1A1D23)

@Composable
private fun Option(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(painterResource(icon), contentDescription = null)
        Text(stringResource(label), style = HomeText.Body1, color = HomeColors.Grey900)
    }
}
