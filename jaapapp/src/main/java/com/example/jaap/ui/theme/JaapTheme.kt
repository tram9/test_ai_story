package com.example.jaap.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val Colors = darkColorScheme(
    primary = AppColors.Accent,
    secondary = AppColors.AccentSoft,
    background = AppColors.Background,
    surface = AppColors.Card,
)

@Composable
fun JaapTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
