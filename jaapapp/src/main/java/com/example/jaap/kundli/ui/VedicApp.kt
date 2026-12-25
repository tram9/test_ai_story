package com.example.jaap.kundli.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Điểm vào: điều hướng đơn giản bằng state giữa Home → Chi tiết / Công cụ thô. */
@Composable
fun VedicApp(modifier: Modifier = Modifier) {
    var route by rememberSaveable { mutableStateOf("home") }

    when {
        route == "home" -> VedicHome(
            modifier = modifier,
            onOpen = { route = "f:${it.id}" },
            onOpenRaw = { route = "raw" },
            onOpenAstro = { route = "astro" }
        )
        route == "raw" -> {
            BackHandler { route = "home" }
            Column(modifier.fillMaxSize()) {
                VedicTopBar("Công cụ API (thô)") { route = "home" }
                VedicDreamScreen()
            }
        }
        route == "astro" -> {
            BackHandler { route = "home" }
            Column(modifier.fillMaxSize()) {
                VedicTopBar("AstrologyAPI (Kundli)") { route = "home" }
                AstrologyScreen()
            }
        }
        route.startsWith("f:") -> {
            val feature = findFeature(route.removePrefix("f:"))
            BackHandler { route = "home" }
            if (feature == null) route = "home"
            else VedicDetailScreen(feature = feature, modifier = modifier, onBack = { route = "home" })
        }
    }
}

@Composable
private fun VedicHome(
    modifier: Modifier = Modifier,
    onOpen: (VedicFeature) -> Unit,
    onOpenRaw: () -> Unit,
    onOpenAstro: () -> Unit
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VedicColors.Cream),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item { VedicBrandHeader() }
        VEDIC_SECTIONS.forEach { section ->
            item { SectionHeader(section.title) }
            items(section.features) { f ->
                FeatureRow(f, onClick = { onOpen(f) })
            }
        }
        item { SectionHeader("NHÀ PHÁT TRIỂN") }
        item { RawToolRow(onClick = onOpenRaw) }
        item {
            AstroToolRow(onClick = onOpenAstro)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun VedicBrandHeader() {
    Column(
        Modifier
            .fillMaxWidth()
            .background(VedicColors.Maroon)
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(VedicColors.Gold),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Star, null, tint = VedicColors.MaroonDark, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.size(12.dp))
            Column {
                Text("VedicDream", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Chiêm tinh Vệ Đà & Kundli", color = Color(0xFFF0D7DF), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        color = VedicColors.TextSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun FeatureRow(feature: VedicFeature, onClick: () -> Unit) {
    CardRow(onClick) {
        IconBadge(feature.icon)
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(feature.title, color = VedicColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(feature.subtitle, color = VedicColors.TextSecondary, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = VedicColors.TextSecondary)
    }
}

@Composable
private fun RawToolRow(onClick: () -> Unit) {
    CardRow(onClick) {
        IconBadge(Icons.Filled.Build)
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Công cụ API (thô)", color = VedicColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text("Gọi mọi endpoint, xem JSON gốc", color = VedicColors.TextSecondary, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = VedicColors.TextSecondary)
    }
}

@Composable
private fun AstroToolRow(onClick: () -> Unit) {
    CardRow(onClick) {
        IconBadge(Icons.Filled.Star)
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text("AstrologyAPI (Kundli)", color = VedicColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text("Test key khôi phục từ APK, gọi json/api.astrologyapi.com", color = VedicColors.TextSecondary, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = VedicColors.TextSecondary)
    }
}

@Composable
private fun CardRow(onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(VedicColors.CardBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        content = content
    )
}

@Composable
private fun IconBadge(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(VedicColors.IconBg),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = VedicColors.IconTint, modifier = Modifier.size(24.dp)) }
}

@Composable
fun VedicTopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(VedicColors.Maroon)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", tint = Color.White) }
        Spacer(Modifier.size(4.dp))
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
    }
}
