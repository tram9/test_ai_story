package com.example.themekit.ui.apply

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.themekit.R
import com.example.themekit.ui.common.GradientButton
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText

private class SuccessContent(@DrawableRes val image: Int, @StringRes val title: Int, @StringRes val message: Int)

private fun contentOf(success: InstallSuccess) = when (success) {
    InstallSuccess.WALLPAPER ->
        SuccessContent(R.drawable.popup_wallpaper, R.string.wallpaper_set_title, R.string.wallpaper_set_message)
    InstallSuccess.ICON ->
        SuccessContent(R.drawable.popup_icon, R.string.icon_set_title, R.string.icon_set_message)
    InstallSuccess.WIDGET ->
        SuccessContent(R.drawable.popup_widget, R.string.widget_added_title, R.string.widget_added_message)
}

private val TextColor = Color(0xFF1E232E)

/** Popup báo đã cài xong hình nền, icon hoặc widget. */
@Composable
internal fun SuccessDialog(
    success: InstallSuccess,
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
    onExplore: () -> Unit,
) {
    val content = contentOf(success)
    PopupFrame(onDismiss) {
        // Phải cho đủ bề ngang thì ảnh mới phóng theo chiều cao 112dp thay vì giữ cỡ pixel gốc.
        Image(
            painterResource(content.image),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(112.dp),
        )
        PopupText(stringResource(content.title), stringResource(content.message))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GradientButton(stringResource(R.string.continue_setup), onContinue, textStyle = HomeText.Headline)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .border(1.dp, HomeColors.Pink, CircleShape)
                    .clickable(onClick = onExplore),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.explore_more_themes), style = HomeText.Headline, color = HomeColors.Pink)
            }
        }
    }
}

/** Hỏi trước khi rời màn Selected Icons còn app đã đổi mà chưa Apply. */
@Composable
internal fun DiscardDialog(onDismiss: () -> Unit, onLeave: () -> Unit, onDiscard: () -> Unit) {
    PopupFrame(onDismiss) {
        Image(
            painterResource(R.drawable.popup_discard),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(72.dp),
        )
        PopupText(stringResource(R.string.discard_title), stringResource(R.string.discard_message))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(HomeColors.Grey50)
                    .clickable(onClick = onLeave),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.leave), style = HomeText.Headline, color = Color(0xFF3F4655))
            }
            GradientButton(
                stringResource(R.string.discard),
                onDiscard,
                Modifier.weight(1f),
                textStyle = HomeText.Headline,
            )
        }
    }
}

/** Khung trắng bo góc rộng 328dp có nút X, theo thiết kế. */
@Composable
private fun PopupFrame(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    // Không theo bề ngang mặc định của hộp thoại hệ thống.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
            Box(
                Modifier.align(Alignment.TopEnd).padding(8.dp).size(40.dp).clip(CircleShape).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.ic_popup_close), contentDescription = "Close", Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun PopupText(title: String, message: String) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = HomeText.PopupTitle, color = TextColor)
        Text(message, style = HomeText.PopupBody, color = TextColor, textAlign = TextAlign.Center)
    }
}
