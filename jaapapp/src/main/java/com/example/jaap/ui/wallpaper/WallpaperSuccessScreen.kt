package com.example.jaap.ui.wallpaper

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaap.R
import com.example.jaap.ui.theme.AppColors

/** "Congratulations!": dấu tick cam trên nền mandala mờ, nút Go home. */
@Composable
fun WallpaperSuccessScreen(onGoHome: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AppColors.Background, Color(0xFF1A0E06), Color(0xFF2E1404)))),
    ) {
        // Mandala làm nền trang trí (cùng ảnh với tràng hạt).
        Image(
            painterResource(R.drawable.mala_mandala), contentDescription = null,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 56.dp).size(300.dp).alpha(0.45f),
        )
        Column(
            Modifier.align(Alignment.Center).padding(top = 140.dp).padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.size(72.dp).shadow(24.dp, CircleShape, ambientColor = AppColors.Accent, spotColor = AppColors.Accent)
                    .clip(CircleShape).background(AppColors.AccentGradient),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(40.dp)) }
            Text(
                stringResource(R.string.wallpaper_congrats),
                color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                stringResource(R.string.wallpaper_congrats_message),
                color = Color(0xFFDDDDDD), fontSize = 13.sp, textAlign = TextAlign.Center,
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 80.dp, vertical = 32.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .background(AppColors.AccentGradient)
                .clickable(onClick = onGoHome),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Home, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.wallpaper_go_home), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
