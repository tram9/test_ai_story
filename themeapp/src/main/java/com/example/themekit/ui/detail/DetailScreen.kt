package com.example.themekit.ui.detail

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.themekit.R
import com.example.themekit.data.model.ContentType
import com.example.themekit.data.model.ResourceDetail
import com.example.themekit.ui.common.ContentThumb
import com.example.themekit.ui.common.ErrorView
import com.example.themekit.ui.common.LoadingView
import com.example.themekit.ui.common.thumbAspectRatio
import com.example.themekit.widget.WidgetSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onApplyTheme: () -> Unit = {},
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val applyState by viewModel.applyState.collectAsStateWithLifecycle()
    val widgetSize by viewModel.widgetSize.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current

    // Kết quả Apply -> Snackbar, rồi báo ViewModel về Idle.
    LaunchedEffect(applyState) {
        val message = when (val a = applyState) {
            ApplyUiState.Idle, ApplyUiState.Applying -> return@LaunchedEffect
            is ApplyUiState.Success -> resources.getString(
                when (a.type) {
                    ContentType.ICON -> R.string.apply_icon_success
                    ContentType.WIDGET -> R.string.apply_widget_success
                    else -> R.string.apply_wallpaper_success
                },
            )
            ApplyUiState.NotSupported -> resources.getString(R.string.apply_coming_soon)
            is ApplyUiState.Error -> resources.getString(R.string.apply_failed, a.message)
        }
        // Consume SAU khi hiện: đặt wallpaper mới làm đổi màu hệ thống (dynamic color) và có thể
        // tạo lại Activity giữa chừng; khi đó effect bị hủy và composition mới sẽ hiện lại kết quả.
        snackbar.showSnackbar(message)
        viewModel.consumeApplyResult()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text((state as? DetailUiState.Success)?.detail?.title.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when (val s = state) {
            DetailUiState.Loading -> LoadingView(Modifier.padding(padding))
            is DetailUiState.Error -> ErrorView(s.message, viewModel::load, Modifier.padding(padding))
            is DetailUiState.Success -> DetailBody(
                type = viewModel.type,
                detail = s.detail,
                applying = applyState == ApplyUiState.Applying,
                // THEME: mở wizard 4 bước (Wallpapers/Icons/Widgets/Icon Fonts) như app mẫu.
                onApply = if (viewModel.type == ContentType.THEME) onApplyTheme else viewModel::apply,
                widgetSize = widgetSize,
                onSelectWidgetSize = viewModel::selectWidgetSize,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun DetailBody(
    type: ContentType,
    detail: ResourceDetail,
    applying: Boolean,
    onApply: () -> Unit,
    widgetSize: WidgetSize,
    onSelectWidgetSize: (WidgetSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val aspect = type.thumbAspectRatio()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(detail.previewUrls.ifEmpty { listOf(detail.thumbUrl) }) { url ->
                ContentThumb(
                    url = url,
                    aspectRatio = aspect,
                    modifier = Modifier.width(if (aspect >= 1f) 300.dp else 220.dp),
                )
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(detail.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.size_label, Formatter.formatShortFileSize(context, detail.sizeBytes)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                detail.tags.forEach { tag -> AssistChip(onClick = {}, label = { Text("#$tag") }) }
            }
            if (type == ContentType.WIDGET) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WidgetSize.entries.forEach { size ->
                        FilterChip(
                            selected = size == widgetSize,
                            onClick = { onSelectWidgetSize(size) },
                            label = { Text(size.label) },
                        )
                    }
                }
            }
            Button(
                onClick = onApply,
                enabled = !applying,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) {
                if (applying) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.apply))
                }
            }
        }
    }
}
