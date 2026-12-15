package com.example.themekit.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.themekit.R
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText

/** Thanh đầu của luồng chọn và cài theme: nút quay lại, tiêu đề ở giữa. */
@Composable
internal fun FlowHeader(title: String, onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp)) {
        Box(
            Modifier.align(Alignment.CenterStart).size(40.dp).clip(CircleShape).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.back),
                tint = HomeColors.Grey900,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            title,
            style = HomeText.Body1.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
            color = HomeColors.Grey900,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 48.dp),
        )
    }
}

/** Nút chính dạng viên thuốc nền chuyển màu; nền xám khi không bấm được. */
@Composable
internal fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    textStyle: TextStyle = HomeText.Body1,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .then(if (enabled) Modifier.background(HomeColors.Gradient) else Modifier.background(HomeColors.Grey50))
            .clickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Text(text, style = textStyle, color = if (enabled) Color.White else HomeColors.Grey300)
        }
    }
}

/** Viên chọn mục trên Home và màn Icons Set. */
@Composable
internal fun CategoryChip(title: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        title,
        style = HomeText.Body1,
        color = if (selected) Color.White else HomeColors.Grey300,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) HomeColors.Pink else HomeColors.Grey50)
            .clickable(onClick = onClick)
            .padding(8.dp),
    )
}

/** Thẻ đang tải: nền xám có hình loading, giống ô theme ở màn Home. */
@Composable
internal fun LoadingCard(modifier: Modifier = Modifier, cornerRadius: Dp = 16.dp) {
    Box(
        modifier.clip(RoundedCornerShape(cornerRadius)).background(HomeColors.Grey50),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.ic_theme_placeholder), contentDescription = null)
    }
}
