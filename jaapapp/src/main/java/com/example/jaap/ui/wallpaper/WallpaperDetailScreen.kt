package com.example.jaap.ui.wallpaper

import android.Manifest
import android.app.WallpaperManager
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.jaap.R
import com.example.jaap.data.wallpaper.Wallpaper
import com.example.jaap.ui.theme.AppColors
import org.koin.compose.viewmodel.koinViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FavoriteRed = Color(0xFFFF3B5C)

/**
 * Chi tiết hình nền: vuốt ngang để xem hình kế tiếp; Download / Apply / tim ở dưới; "Preview" xem thử
 * trên màn hình khóa; Apply mở bảng chọn nơi đặt rồi hiện vòng xoay trong lúc đặt.
 */
@Composable
fun WallpaperDetailScreen(
    onBack: () -> Unit,
    onApplied: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WallpaperDetailViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val items = viewModel.items
    val pager = rememberPagerState(initialPage = viewModel.startIndex) { items.size }
    val favorites by viewModel.store.favorites.collectAsStateWithLifecycle()
    val downloaded by viewModel.store.downloaded.collectAsStateWithLifecycle()
    val applying by viewModel.applying.collectAsStateWithLifecycle()
    val download by viewModel.download.collectAsStateWithLifecycle()
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var preview by rememberSaveable { mutableStateOf(false) }

    val current: Wallpaper = items[pager.currentPage]

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is WallpaperEvent.Message -> Toast.makeText(context, context.getString(event.text), Toast.LENGTH_LONG).show()
                WallpaperEvent.Applied -> onApplied()
            }
        }
    }

    // Android 9 trở xuống: ghi vào thư viện ảnh cần quyền lưu trữ, xin đúng lúc bấm Download.
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.download(current) else viewModel.message(R.string.wallpaper_need_storage)
    }
    val onDownload = {
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else viewModel.download(current)
    }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !preview && !applying) { page ->
            AsyncImage(
                model = items[page].uri, contentDescription = items[page].title,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            )
        }

        if (preview) {
            LockScreenPreview(onClose = { preview = false })
        } else {
            // Lớp mờ dần ở đầu và cuối để nút nổi lên trên ảnh sáng.
            Box(Modifier.fillMaxWidth().height(120.dp).background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent))))
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(160.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))),
            )
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color(0x66000000)).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White, modifier = Modifier.size(18.dp)) }
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(R.string.wallpaper_preview),
                    color = Color.White, fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x66000000))
                        .clickable { preview = true }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val isDownloaded = current.id in downloaded
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, if (isDownloaded) FavoriteYellow else Color(0x66FFFFFF), RoundedCornerShape(10.dp))
                        .clickable(enabled = download == null, onClick = onDownload),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Download, stringResource(R.string.wallpaper_download),
                        tint = if (isDownloaded) FavoriteYellow else Color.White, modifier = Modifier.size(20.dp),
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(AppColors.AccentGradient)
                        .clickable(enabled = !applying) { showSheet = true },
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.wallpaper_apply), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                val liked = current.id in favorites
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable { viewModel.toggleFavorite(current.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        stringResource(R.string.wallpaper_favorites),
                        tint = if (liked) FavoriteRed else Color.White, modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        download?.let { DownloadCard(it, Modifier.align(Alignment.CenterStart)) }

        if (applying) {
            // Che toàn màn hình, chặn mọi thao tác trong lúc đang đặt.
            Box(
                Modifier.fillMaxSize().background(Color(0x99000000))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = AppColors.Accent, strokeWidth = 3.dp, modifier = Modifier.size(36.dp)) }
        }
    }

    if (showSheet) {
        ApplySheet(
            onDismiss = { showSheet = false },
            onPick = { flags ->
                showSheet = false
                viewModel.apply(current, flags)
            },
        )
    }
}

/** Thẻ "Downloading..." giữa màn hình bên trái, có thanh tiến độ cam và phần trăm. */
@Composable
private fun DownloadCard(progress: Int, modifier: Modifier = Modifier) {
    Row(
        modifier
            .padding(start = 16.dp)
            .fillMaxWidth(0.72f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xE6161412))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Filled.ArrowDownward, null, tint = AppColors.Accent, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.wallpaper_downloading), color = Color.White, fontSize = 11.sp)
            LinearProgressIndicator(
                progress = { progress / 100f },
                color = AppColors.Accent, trackColor = Color(0xFF3A3A3A),
                modifier = Modifier.fillMaxWidth().height(3.dp),
            )
            Text("$progress%", color = Color.White, fontSize = 11.sp)
        }
    }
}

/** Xem thử trên màn hình khóa: đồng hồ lớn, ngày, nút gọi/máy ảnh giả; X để thoát. */
@Composable
private fun LockScreenPreview(onClose: () -> Unit) {
    val now = remember { Date() }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth().height(260.dp)
                .background(Brush.verticalGradient(listOf(Color(0x66000000), Color.Transparent))),
        )
        Box(
            Modifier.statusBarsPadding().padding(16.dp).size(32.dp).clip(CircleShape).background(Color(0x66000000)).clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Close, stringResource(R.string.wallpaper_close_preview), tint = Color.White, modifier = Modifier.size(18.dp)) }

        Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(now), color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Medium)
            Text(SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(now), color = Color.White, fontSize = 13.sp)
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FakeShortcut(Icons.Filled.Call)
            FakeShortcut(Icons.Filled.CameraAlt)
        }
    }
}

@Composable
private fun FakeShortcut(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0x66000000)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

/** Bảng chọn nơi đặt: Lock screen / Home screen / cả hai / Cancel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApplySheet(onDismiss: () -> Unit, onPick: (flags: Int) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xF2161412),
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetOption(R.string.wallpaper_lock_screen) { onPick(WallpaperManager.FLAG_LOCK) }
            SheetOption(R.string.wallpaper_home_screen) { onPick(WallpaperManager.FLAG_SYSTEM) }
            SheetOption(R.string.wallpaper_both_screens) { onPick(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK) }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(Color(0xFF1F1D1B)).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(R.string.cancel), color = Color.White, fontSize = 15.sp) }
        }
    }
}

@Composable
private fun SheetOption(label: Int, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(48.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(stringResource(label), color = Color.White, fontSize = 15.sp)
    }
}
