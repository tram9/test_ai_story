package com.example.themekit.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.themekit.R
import com.example.themekit.data.model.ContentType

/** Preview proportions per content type: themes/wallpapers are phone-shaped, icons square, widgets wide. */
fun ContentType.thumbAspectRatio(): Float = when (this) {
    ContentType.THEME, ContentType.WALLPAPER -> 9f / 16f
    ContentType.ICON, ContentType.STICKER -> 1f
    ContentType.WIDGET -> 2f
}

/**
 * Thumbnail that accepts either a real image URL (loaded by Coil, from the CDN in later
 * milestones) or the mock backend's `gradient://RRGGBB/RRGGBB` pseudo-URL, drawn locally.
 */
@Composable
fun ContentThumb(
    url: String,
    aspectRatio: Float,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    background: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val boxModifier = modifier
        .fillMaxWidth()
        .aspectRatio(aspectRatio)
        .clip(shape)
    val gradient = parseGradient(url)
    if (gradient != null) {
        Box(boxModifier.background(Brush.linearGradient(gradient)))
    } else {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = boxModifier.background(background),
        )
    }
}

private fun parseGradient(url: String): List<Color>? {
    if (!url.startsWith("gradient://")) return null
    val colors = url.removePrefix("gradient://").split('/').mapNotNull { hex ->
        hex.toLongOrNull(16)?.let { Color(0xFF000000 or it) }
    }
    return colors.takeIf { it.size >= 2 }
}

@Composable
fun LoadingView(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun ErrorView(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.load_failed, message),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}
