package com.example.themekit.ui.apply

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.themekit.R
import com.example.themekit.data.apps.InstalledApp
import com.example.themekit.ui.common.GradientButton
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText

private val Hint = Color(0xFF767170)
private val Divider = Color(0xFFEBEAEA)
private val CheckColor = Color(0xFFE0215E)

/** Bảng "Select App": tìm theo tên, chọn một app rồi bấm Save. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectAppSheet(
    apps: List<InstalledApp>,
    current: String?,
    onDismiss: () -> Unit,
    onSave: (InstalledApp) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable { mutableStateOf(current) }
    val shown = remember(apps, query) { apps.filter { it.label.contains(query.trim(), ignoreCase = true) } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        // Cao cố định để bảng không co giãn khi lọc.
        Column(Modifier.fillMaxHeight(0.75f).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.select_app),
                    style = HomeText.PopupTitle,
                    color = HomeColors.Grey900,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = HomeColors.Grey900)
                }
            }
            SearchField(query) { query = it }
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                items(shown, key = { it.packageName }) { app ->
                    Row(
                        Modifier.fillMaxWidth().clickable { picked = app.packageName }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Image(app.icon, contentDescription = null, modifier = Modifier.padding(4.dp).size(32.dp))
                        Text(
                            app.label,
                            style = HomeText.PopupBody,
                            color = HomeColors.Grey900,
                            modifier = Modifier.weight(1f),
                        )
                        if (app.packageName == picked) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = CheckColor, modifier = Modifier.size(20.dp))
                        }
                    }
                    HorizontalDivider(color = Divider)
                }
            }
            val choice = apps.firstOrNull { it.packageName == picked }
            GradientButton(
                stringResource(R.string.save_choice),
                { choice?.let(onSave) },
                enabled = choice != null,
                textStyle = HomeText.Headline,
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    BasicTextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        textStyle = HomeText.Body2.copy(color = HomeColors.Grey900),
        cursorBrush = SolidColor(HomeColors.Pink),
        modifier = Modifier.fillMaxWidth(),
    ) { field ->
        Row(
            Modifier
                .shadow(1.dp, RoundedCornerShape(16.dp))
                .background(HomeColors.Grey50, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text(stringResource(R.string.app_name_hint), style = HomeText.Body2, color = Hint)
                field()
            }
            Image(painterResource(R.drawable.ic_search), contentDescription = null, Modifier.size(24.dp))
        }
    }
}
