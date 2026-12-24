package com.example.themekit.ui.mine

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.themekit.R
import com.example.themekit.ui.home.HomeColors
import com.example.themekit.ui.home.HomeText
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val TitleColor = Color(0xFF2E2726)
private val Grey600 = Color(0xFF636E85)

/** Màn "Mine" (cài đặt), mở từ icon người ở Home. Theo khung Figma 40:34539. */
@Composable
fun MineScreen(
    themeCount: Int,
    onBack: () -> Unit,
    onOpenMyTheme: () -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]

    Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding()) {
        MineHeader(stringResource(R.string.mine_title), onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            MyThemeCard(themeCount, onOpenMyTheme)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Divider()
                SettingRow(
                    R.string.mine_language,
                    R.drawable.ic_mine_language,
                    -67.1f, Color(0xFFFF7BD3), Color(0xFFFF96DD),
                    onClick = context::openLanguageSettings,
                ) {
                    Text(
                        locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) },
                        style = HomeText.Body1,
                        color = HomeColors.Pink,
                    )
                    Spacer(Modifier.width(8.dp))
                    Image(painterResource(R.drawable.ic_mine_expand), contentDescription = null, Modifier.size(24.dp))
                }
                Divider()
                SettingRow(
                    R.string.mine_rate,
                    R.drawable.ic_mine_rate,
                    -67.1f, Color(0xFFFFA27B), Color(0xFFFFBA96),
                    onClick = context::openStorePage,
                )
                Divider()
                // Chưa có địa chỉ trang chính sách nên dòng này chưa bấm được.
                SettingRow(
                    R.string.mine_privacy,
                    R.drawable.ic_mine_privacy,
                    -67.1f, Color(0xFF15EFBC), Color(0xFF6CEE75),
                    onClick = null,
                )
                Divider()
                SettingRow(
                    R.string.mine_version,
                    R.drawable.ic_mine_version,
                    -67.1f, Color(0xFF7BC8FF), Color(0xFF96ECFF),
                    onClick = context::showVersion,
                )
            }
        }
    }
}

/** Thanh đầu chung của Mine và My Theme. */
@Composable
internal fun MineHeader(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painterResource(R.drawable.ic_mine_back),
                contentDescription = stringResource(R.string.back),
                Modifier.size(24.dp),
            )
        }
        Text(
            title,
            style = HomeText.PopupTitle,
            color = TitleColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.size(40.dp))
    }
}

@Composable
private fun MyThemeCard(count: Int, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .cssGradient(-30.98f, 0.15859f to Color(0x4DFF93DB), 0.83814f to Color(0x26FF93DB))
            .clickable(onClick = onClick),
    ) {
        Image(
            painterResource(R.drawable.ic_mine_wave),
            contentDescription = null,
            Modifier.align(Alignment.BottomEnd).size(152.dp, 56.dp),
        )
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(R.drawable.mine_theme_icon), contentDescription = null, Modifier.size(40.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.mine_my_theme), style = HomeText.Body1, color = HomeColors.Grey900)
                Text(count.toString(), style = HomeText.Body2.copy(fontWeight = FontWeight.Normal), color = Grey600)
            }
            Image(painterResource(R.drawable.ic_mine_go), contentDescription = null, Modifier.size(52.dp, 28.dp))
        }
    }
}

/** Một dòng cài đặt: ô icon nền chuyển màu, nhãn và phần cuối dòng tuỳ chọn; [onClick] null = không bấm được. */
@Composable
private fun SettingRow(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    angle: Float,
    start: Color,
    end: Color,
    onClick: (() -> Unit)?,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(11.2.dp))
                .cssGradient(angle, 0.20607f to start, 0.80004f to end),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(icon), contentDescription = null, Modifier.size(16.8.dp))
        }
        Spacer(Modifier.width(13.dp))
        Text(
            stringResource(label),
            style = HomeText.Body2.copy(fontWeight = FontWeight.Normal),
            color = HomeColors.Grey900,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/** Đường kẻ không chiếm chiều cao, giống thiết kế. */
@Composable
private fun Divider() {
    Box(
        Modifier.fillMaxWidth().height(0.dp).drawBehind {
            drawLine(HomeColors.Grey50, Offset.Zero, Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
        },
    )
}

/** Nền chuyển màu theo cách tính góc của CSS (0 độ = hướng lên, tăng theo chiều kim đồng hồ). */
private fun Modifier.cssGradient(angle: Float, vararg stops: Pair<Float, Color>) = drawBehind {
    val radians = Math.toRadians(angle.toDouble())
    val dx = sin(radians).toFloat()
    val dy = -cos(radians).toFloat()
    val half = (abs(size.width * dx) + abs(size.height * dy)) / 2f
    val reach = Offset(dx * half, dy * half)
    drawRect(Brush.linearGradient(*stops, start = center - reach, end = center + reach))
}

/** Android 13+ chọn ngôn ngữ riêng cho app; máy cũ hơn mở cài đặt ngôn ngữ của máy. */
private fun Context.openLanguageSettings() {
    val device = Intent(Settings.ACTION_LOCALE_SETTINGS)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        openFirst(
            Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", packageName, null)),
            device,
        )
    } else {
        openFirst(device)
    }
}

private fun Context.openStorePage() = openFirst(
    Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")),
    Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")),
)

private fun Context.showVersion() {
    val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
    Toast.makeText(this, getString(R.string.mine_version_value, version), Toast.LENGTH_SHORT).show()
}

/** Mở intent đầu tiên mà máy có ứng dụng nhận. */
private fun Context.openFirst(vararg intents: Intent) {
    for (intent in intents) {
        try {
            startActivity(intent)
            return
        } catch (e: ActivityNotFoundException) {
            // Thử phương án kế tiếp.
        }
    }
}
