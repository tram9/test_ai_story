package com.example.themekit.ui.pager

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.themekit.R
import com.example.themekit.data.model.ContentItem
import com.example.themekit.ui.common.FlowHeader
import com.example.themekit.ui.common.GradientButton
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText
import kotlin.math.abs

/** Vuốt ngang xem từng theme trong một mục rồi bấm "Get Theme" để sang bước cài. */
@Composable
fun ThemePagerScreen(
    onBack: () -> Unit,
    onGetTheme: (ContentItem) -> Unit,
    viewModel: ThemePagerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ui_hints", Context.MODE_PRIVATE) }
    var showHint by remember { mutableStateOf(!prefs.getBoolean(KEY_SWIPE_SEEN, false)) }

    val themes = state.themes
    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            FlowHeader(state.title, onBack)
            val content = Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)
            val button = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)
            if (themes == null) {
                ThemeCards(listOf(state.start), rememberPagerState { 1 }, content)
                GradientButton(stringResource(R.string.home_get_theme), { onGetTheme(state.start) }, button)
            } else {
                val pager = rememberPagerState(initialPage = state.startIndex) { themes.size }
                ThemeCards(themes, pager, content)
                GradientButton(
                    stringResource(R.string.home_get_theme),
                    { onGetTheme(themes[pager.currentPage]) },
                    button,
                )
            }
        }
        if (showHint && themes != null && themes.size > 1) {
            SwipeHint {
                showHint = false
                prefs.edit().putBoolean(KEY_SWIPE_SEEN, true).apply()
            }
        }
    }
}

/** Thẻ giữa to, hai thẻ bên ló ra một phần và thấp hơn. */
@Composable
internal fun ThemeCards(themes: List<ContentItem>, pager: PagerState, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val width = min(maxWidth * 0.6f, maxHeight * CARD_ASPECT)
        val height = width / CARD_ASPECT
        HorizontalPager(
            state = pager,
            pageSize = PageSize.Fixed(width),
            contentPadding = PaddingValues(horizontal = (maxWidth - width) / 2),
            pageSpacing = 16.dp,
        ) { page ->
            Box(
                Modifier
                    .size(width, height)
                    .graphicsLayer {
                        val offset = (page - pager.currentPage) - pager.currentPageOffsetFraction
                        val scale = 1f - 0.25f * abs(offset).coerceAtMost(1f)
                        scaleX = scale
                        scaleY = scale
                        // Co về phía thẻ giữa để khe hở giữa các thẻ không đổi.
                        transformOrigin = TransformOrigin(if (offset > 0) 0f else 1f, 0.5f)
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(HomeColors.Grey50),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.ic_theme_placeholder), contentDescription = null)
                AsyncImage(
                    model = themes[page].thumbUrl,
                    contentDescription = themes[page].title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

/** Hướng dẫn vuốt, chỉ hiện lần đầu; chạm hoặc vuốt bất kỳ đâu để tắt. */
@Composable
private fun SwipeHint(onDismiss: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    waitForUpOrCancellation()
                    onDismiss()
                }
            }
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.theme_swipe_hint),
            style = HomeText.Body1,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        SwipeAnimation(Modifier.padding(top = 10.dp))
    }
}

/** Bàn tay vuốt ngang (res/raw/swipe_hint.json), lặp tới khi người dùng tắt hướng dẫn. */
@Composable
private fun SwipeAnimation(modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.swipe_hint))
    Box(modifier.size(120.dp)) {
        // Hình chỉ chiếm phần giữa-dưới của khung 500×500 trong file, nên vẽ khung lớn hơn ô
        // 120dp của thiết kế rồi kéo lên cho bàn tay đúng cỡ và đúng chỗ.
        LottieAnimation(
            composition,
            iterations = LottieConstants.IterateForever,
            modifier = Modifier
                .wrapContentSize(Alignment.TopCenter, unbounded = true)
                .size(CANVAS_SIZE)
                .offset(x = CANVAS_OFFSET_X, y = CANVAS_OFFSET_Y),
        )
    }
}

private val CANVAS_SIZE = 190.dp
private val CANVAS_OFFSET_X = (-8).dp
private val CANVAS_OFFSET_Y = (-68).dp

private const val CARD_ASPECT = 108f / 200f
private const val KEY_SWIPE_SEEN = "theme_swipe_seen"
