package com.example.jaap.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.jaap.R
import com.example.jaap.data.jaap.MantraCatalog
import com.example.jaap.ui.jaap.JaapHomeScreen
import com.example.jaap.ui.jaap.JaapPlayScreen
import com.example.jaap.ui.jaap.MantraDetailScreen
import com.example.jaap.ui.ringtone.RingtoneListScreen
import com.example.jaap.ui.ringtone.RingtonePlayerScreen
import com.example.jaap.ui.theme.AppColors
import com.example.jaap.kundli.ui.VedicApp
import com.example.jaap.kundli.ui.VedicColors
import com.example.jaap.ui.wallpaper.WallpaperDetailScreen
import com.example.jaap.ui.wallpaper.WallpaperListScreen
import com.example.jaap.ui.wallpaper.WallpaperSuccessScreen

private enum class Tab(val route: Any, val label: Int, val icon: ImageVector) {
    JAAP(JaapHomeRoute, R.string.tab_jaap, Icons.Filled.SelfImprovement),
    RINGTONES(RingtonesRoute, R.string.tab_ringtones, Icons.Filled.MusicNote),
    WALLPAPERS(WallpapersRoute, R.string.tab_wallpaper, Icons.Filled.Wallpaper),
    KUNDLI(KundliRoute, R.string.tab_kundli, Icons.Filled.AutoAwesome),
}

@Composable
fun JaapNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    // Thanh dưới chỉ hiện ở hai tab; các màn con tự chừa thanh hệ thống và chiếm trọn màn hình.
    val showBar = Tab.entries.any { destination.isTab(it) }

    Scaffold(
        containerColor = AppColors.Background,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = AppColors.Card) {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = destination.isTab(tab),
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(JaapHomeRoute) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AppColors.Accent,
                                selectedTextColor = AppColors.Accent,
                                indicatorColor = AppColors.AccentDim,
                                unselectedIconColor = AppColors.TextSecondary,
                                unselectedTextColor = AppColors.TextSecondary,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = JaapHomeRoute,
            modifier = Modifier.padding(if (showBar) padding else PaddingValues(0.dp)),
        ) {
            composable<JaapHomeRoute> {
                JaapHomeScreen(onOpenMantra = { navController.navigate(MantraRoute(it.id)) })
            }
            composable<RingtonesRoute> {
                RingtoneListScreen(
                    onBack = null,
                    onOpenRingtone = { navController.navigate(RingtonePlayerRoute(it.id)) },
                )
            }
            composable<MantraRoute> { entry ->
                val mantra = MantraCatalog.get(entry.toRoute<MantraRoute>().id) ?: MantraCatalog.all.first()
                MantraDetailScreen(
                    mantra = mantra,
                    onBack = navController::popBackStack,
                    // Thay màn chi tiết bằng màn đếm: thoát khỏi đếm quay thẳng về danh sách.
                    onStart = { target ->
                        navController.navigate(JaapPlayRoute(mantra.id, target)) {
                            popUpTo(JaapHomeRoute)
                        }
                    },
                )
            }
            composable<JaapPlayRoute> { JaapPlayScreen(onBack = navController::popBackStack) }
            composable<RingtonePlayerRoute> { RingtonePlayerScreen(onBack = navController::popBackStack) }
            composable<WallpapersRoute> {
                WallpaperListScreen(onOpen = { wallpaper, category -> navController.navigate(WallpaperDetailRoute(category, wallpaper.id)) })
            }
            composable<KundliRoute> { KundliTab() }
            composable<WallpaperDetailRoute> {
                WallpaperDetailScreen(
                    onBack = navController::popBackStack,
                    // Đặt xong: thay màn chi tiết bằng màn thành công; Back từ đó về thẳng danh sách.
                    onApplied = {
                        navController.navigate(WallpaperSuccessRoute) {
                            popUpTo<WallpaperDetailRoute> { inclusive = true }
                        }
                    },
                )
            }
            composable<WallpaperSuccessRoute> {
                WallpaperSuccessScreen(onGoHome = { navController.popBackStack(JaapHomeRoute, inclusive = false) })
            }
        }
    }
}

/** Tab Kundli (chiêm tinh Vệ Đà): giữ nguyên giao diện riêng, chỉ chừa thanh trạng thái và bàn phím. */
@Composable
private fun KundliTab() {
    Box(Modifier.fillMaxSize().background(VedicColors.Maroon).statusBarsPadding().imePadding()) { VedicApp() }
}

private fun NavDestination?.isTab(tab: Tab): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
