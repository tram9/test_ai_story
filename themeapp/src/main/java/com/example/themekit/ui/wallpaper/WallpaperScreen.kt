package com.example.themekit.ui.wallpaper

import android.app.Activity
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.themekit.R
import com.example.themekit.data.model.ContentItem
import com.example.themekit.ui.common.GradientButton
import com.example.themekit.ui.common.ProcessingOverlay
import com.example.themekit.ui.common.consumeTouches
import com.example.themekit.ui.common.SetAsSheet
import com.example.themekit.ui.common.SuccessScreen
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText
import com.example.themekit.ui.pager.ThemeCards
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Vuốt chọn hình nền, xem thử, đặt vào màn hình, rồi màn "Wallpaper Set!". */
@Composable
fun WallpaperScreen(
    onBack: () -> Unit,
    onDiscover: () -> Unit,
    onOpenTheme: (theme: ContentItem, categoryTitle: String, categoryKey: String) -> Unit,
    viewModel: WallpaperViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state.done) {
        BackHandler(onBack = viewModel::closeSuccess)
        SuccessScreen(
            art = R.drawable.success_wallpaper,
            artSize = DpSize(190.dp, 160.dp),
            title = R.string.wallpaper_set_title,
            message = R.string.wallpaper_set_message,
            topThemes = state.topThemes,
            onDiscover = onDiscover,
            onOpenTheme = onOpenTheme,
        )
        return
    }

    var previewing by rememberSaveable { mutableStateOf(false) }
    var choosingTarget by rememberSaveable { mutableStateOf(false) }

    val wallpapers = state.wallpapers
    // Khi danh sách về thì tạo lại pager đúng vị trí hình đã bấm.
    val pages = wallpapers ?: listOf(state.start)
    val pager = androidx.compose.runtime.key(wallpapers != null) {
        rememberPagerState(initialPage = if (wallpapers == null) 0 else state.startIndex) { pages.size }
    }
    val current = pages[pager.currentPage.coerceIn(pages.indices)]

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Header(onBack, onPreview = { previewing = true })
            // Thiết kế đặt dải thẻ ngay dưới thanh đầu, cao 400dp.
            Box(Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp, bottom = 8.dp)) {
                ThemeCards(pages, pager, Modifier.fillMaxWidth().height(400.dp))
            }
            GradientButton(
                stringResource(R.string.set_wallpaper),
                { choosingTarget = true },
                Modifier.padding(16.dp),
                textStyle = HomeText.Headline,
            )
        }

        if (state.failed) {
            FailureToast(Modifier.align(Alignment.BottomCenter).systemBarsPadding().padding(bottom = 96.dp))
            LaunchedEffect(Unit) {
                delay(TOAST_MILLIS)
                viewModel.failureShown()
            }
        }
        if (previewing) {
            BackHandler { previewing = false }
            Preview(current, onClose = { previewing = false })
        }
        if (state.busy) {
            BackHandler {}
            ProcessingOverlay()
        }
    }

    if (choosingTarget) {
        SetAsSheet(onDismiss = { choosingTarget = false }) { flags ->
            choosingTarget = false
            viewModel.set(current, flags)
        }
    }
}

/** Nút quay lại kèm tiêu đề bên trái, viên "Preview" bên phải. */
@Composable
private fun Header(onBack: () -> Unit, onPreview: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.back),
                tint = HomeColors.Grey900,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            stringResource(R.string.home_wallpaper),
            style = HomeText.PopupTitle,
            color = Color(0xFF2E2726),
            modifier = Modifier.padding(start = 8.dp),
        )
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(HomeColors.Pink.copy(alpha = 0.1f))
                .clickable(onClick = onPreview)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(R.drawable.ic_set_lock), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                stringResource(R.string.preview),
                style = HomeText.Body2.copy(fontWeight = FontWeight.Normal),
                color = HomeColors.Grey900,
            )
        }
    }
}

/** Xem thử hình nền toàn màn hình, có ngày giờ như màn khoá. */
@Composable
private fun Preview(wallpaper: ContentItem, onClose: () -> Unit) {
    WhiteSystemIcons()
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
    }
    val time = SimpleDateFormat(if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm", Locale.US)
        .format(Date(now))
    val date = SimpleDateFormat("EEE dd MMMM", Locale.US).format(Date(now))

    Box(Modifier.fillMaxSize().background(Color.Black).consumeTouches()) {
        AsyncImage(
            wallpaper.thumbUrl,
            contentDescription = wallpaper.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().systemBarsPadding()) {
            Box(
                Modifier
                    .padding(start = 16.dp, top = 12.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.ic_preview_close), contentDescription = "Close")
            }
            Column(
                Modifier.fillMaxWidth().padding(top = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(date, style = HomeText.PopupTitle.copy(fontWeight = FontWeight.Normal), color = Color.White)
                Text(
                    time,
                    style = HomeText.Title.copy(fontSize = 96.sp, lineHeight = 116.sp),
                    color = Color.White,
                )
            }
        }
    }
}

/** Chữ và biểu tượng trên thanh hệ thống màu trắng khi đang xem thử; đóng thì trả lại. */
@Composable
private fun WhiteSystemIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val status = controller?.isAppearanceLightStatusBars ?: false
        val navigation = controller?.isAppearanceLightNavigationBars ?: false
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = status
            controller?.isAppearanceLightNavigationBars = navigation
        }
    }
}

@Composable
private fun FailureToast(modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFFFDDDD))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.ic_toast_close), contentDescription = null)
        Text(stringResource(R.string.set_wallpaper_failed), style = HomeText.Headline, color = Color(0xFFEB282B))
    }
}

private const val TOAST_MILLIS = 2_500L
