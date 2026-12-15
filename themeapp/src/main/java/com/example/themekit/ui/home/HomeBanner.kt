package com.example.themekit.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.themekit.R
import kotlinx.coroutines.delay

/** Ảnh và vị trí nút "Get Theme" (dp trong khung 328×120 của thiết kế). */
private data class BannerSlide(@DrawableRes val image: Int, val buttonX: Float)

private val Slides = listOf(
    BannerSlide(R.drawable.home_banner_1, 20f),
    BannerSlide(R.drawable.home_banner_2, 200f),
    BannerSlide(R.drawable.home_banner_3, 19f),
)

private const val BANNER_WIDTH = 328f
private const val BANNER_HEIGHT = 120f
private const val BUTTON_Y = 78f
private const val AUTO_ADVANCE_MS = 3_000L

/** Banner vuốt được, tự chuyển sau mỗi [AUTO_ADVANCE_MS] và lặp vòng. */
@Composable
internal fun HomeBanner(onGetTheme: () -> Unit, modifier: Modifier = Modifier) {
    // Số trang rất lớn, bắt đầu ở giữa -> vuốt được cả hai chiều như vòng lặp.
    val start = Int.MAX_VALUE / 2 - (Int.MAX_VALUE / 2) % Slides.size
    val pager = rememberPagerState(initialPage = start) { Int.MAX_VALUE }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // Đang giữ tay thì dừng; thả ra (hoặc sang trang mới) thì đếm lại từ đầu.
    LaunchedEffect(dragged, pager.settledPage, lifecycle) {
        if (dragged) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(AUTO_ADVANCE_MS)
            pager.animateScrollToPage(pager.settledPage + 1)
        }
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // Lề nằm trong pager để ảnh trượt ra tận mép màn hình, không bị cắt vuông ở lề.
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 16.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val slide = Slides[page % Slides.size]
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(BANNER_WIDTH / BANNER_HEIGHT)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                Image(
                    painter = painterResource(slide.image),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                GetThemeButton(
                    onGetTheme,
                    Modifier.offset(
                        x = maxWidth * (slide.buttonX / BANNER_WIDTH),
                        y = maxHeight * (BUTTON_Y / BANNER_HEIGHT),
                    ),
                )
            }
        }
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            repeat(Slides.size) { index ->
                val active = index == pager.currentPage % Slides.size
                val width by animateDpAsState(if (active) 16.dp else 8.dp, label = "dotWidth")
                val color by animateColorAsState(
                    if (active) HomeColors.Pink else HomeColors.Grey100,
                    label = "dotColor",
                )
                Box(Modifier.width(width).height(4.dp).background(color, CircleShape))
            }
        }
    }
}

@Composable
private fun GetThemeButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .shadow(2.dp, CircleShape, spotColor = Color(0xFF650043))
            .clip(CircleShape)
            .background(HomeColors.Gradient)
            .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.home_get_theme), color = Color.White, style = HomeText.Body2)
        Image(painterResource(R.drawable.ic_home_arrow), contentDescription = null, Modifier.size(16.dp))
    }
}
