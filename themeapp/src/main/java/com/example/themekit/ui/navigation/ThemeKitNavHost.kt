package com.example.themekit.ui.navigation

import android.app.Activity
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.themekit.R
import com.example.themekit.data.model.ContentGroup
import com.example.themekit.data.model.ContentItem
import com.example.themekit.data.model.ContentType
import com.example.themekit.ui.browse.BrowseScreen
import com.example.themekit.ui.category.CategoryScreen
import com.example.themekit.ui.apply.ApplyThemeScreen
import com.example.themekit.ui.apply.DIY_ICONS_TYPE
import com.example.themekit.ui.apply.InstallTab
import com.example.themekit.ui.detail.DetailScreen
import com.example.themekit.ui.diy.DiyHomeScreen
import com.example.themekit.ui.diy.DiyIconScreen
import com.example.themekit.ui.diy.DiyPhotoWallScreen
import com.example.themekit.ui.diy.DiyWidgetScreen
import com.example.themekit.ui.home.HomeScreen
import com.example.themekit.data.mytheme.SavedKind
import com.example.themekit.ui.mine.MineScreen
import com.example.themekit.ui.mine.MyThemeScreen
import com.example.themekit.ui.mine.MyThemeViewModel
import com.example.themekit.ui.iconsets.IconSetsScreen
import com.example.themekit.ui.widgets.WidgetListScreen
import com.example.themekit.ui.widgets.WidgetSizeScreen
import com.example.themekit.ui.pager.ThemePagerScreen
import com.example.themekit.ui.ringtone.RingtoneListScreen
import com.example.themekit.ui.ringtone.RingtonePlayerScreen
import com.example.themekit.ui.wallpaper.WallpaperListScreen
import com.example.themekit.ui.wallpaper.WallpaperScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeKitNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentTab = TopLevelTab.entries.firstOrNull { destination.isTab(it) }

    val isHome = currentTab == TopLevelTab.THEMES
    // Home, Icons Set, Widget, Wallpaper và các luồng cài đặt luôn nền trắng.
    // Ba tab này có thanh đầu riêng theo thiết kế.
    val ownHeader = currentTab == TopLevelTab.ICONS || currentTab == TopLevelTab.WIDGETS ||
        currentTab == TopLevelTab.WALLPAPERS
    // Màn Ringtone nền đen -> icon thanh hệ thống phải sáng kể cả khi máy ở light mode.
    val onDark = destination?.hasRoute<RingtonesRoute>() == true ||
        destination?.hasRoute<RingtonePlayerRoute>() == true
    SystemBarIcons(
        onDark = onDark,
        onWhite = isHome || ownHeader || destination?.hasRoute<ThemePagerRoute>() == true ||
            destination?.hasRoute<WidgetSizeRoute>() == true ||
            destination?.hasRoute<WallpaperPagerRoute>() == true ||
            destination?.hasRoute<DiyIconRoute>() == true ||
            destination?.hasRoute<ApplyRoute>() == true ||
            destination?.hasRoute<MineRoute>() == true ||
            destination?.hasRoute<MyThemeRoute>() == true,
    )

    Scaffold(
        // Home có header riêng; các mục mở từ Home có thanh tiêu đề kèm nút quay lại.
        containerColor = if (isHome || ownHeader) Color.White else MaterialTheme.colorScheme.background,
        topBar = {
            // Category/Detail draw their own top bar with a back button.
            if (currentTab != null && !isHome && !ownHeader) {
                TopAppBar(
                    title = { Text(stringResource(currentTab.label)) },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                )
            }
        },
    ) { padding ->
        // Only consume Scaffold padding on tab screens; sub-screens own their insets.
        // Màn có thanh đầu riêng tự chừa thanh hệ thống như các màn con.
        val contentModifier = if (currentTab != null && !ownHeader) Modifier.padding(padding) else Modifier
        NavHost(
            navController = navController,
            startDestination = ThemesRoute,
            modifier = contentModifier,
        ) {
            composable<ThemesRoute> {
                HomeScreen(
                    onOpenTheme = { item, categoryTitle, categoryKey ->
                        navController.navigate(ThemePagerRoute(categoryKey, categoryTitle, item.key, item.thumbUrl))
                    },
                    onOpenIcons = { navController.navigate(IconsRoute) },
                    onOpenDiy = { navController.navigate(DiyIconRoute) },
                    onOpenWidgets = { navController.navigate(WidgetsRoute) },
                    onOpenWallpapers = { navController.navigate(WallpapersRoute) },
                    onOpenMine = { navController.navigate(MineRoute) },
                    onOpenRingtones = { navController.navigate(RingtonesRoute) },
                )
            }
            composable<RingtonesRoute> {
                RingtoneListScreen(
                    onBack = navController::popBackStack,
                    onOpenRingtone = { navController.navigate(RingtonePlayerRoute(it.id)) },
                )
            }
            composable<RingtonePlayerRoute> {
                RingtonePlayerScreen(onBack = navController::popBackStack)
            }
            composable<MineRoute> {
                val saved by koinViewModel<MyThemeViewModel>().themes.collectAsStateWithLifecycle()
                MineScreen(
                    themeCount = saved.items.size,
                    onBack = navController::popBackStack,
                    onOpenMyTheme = { navController.navigate(MyThemeRoute) },
                )
            }
            composable<MyThemeRoute> {
                MyThemeScreen(
                    onBack = navController::popBackStack,
                    // Mở lại đúng màn cài của mục đã lưu.
                    onOpen = { item ->
                        // Phần cài từ trong theme: mở lại màn cài theme ở đúng tab.
                        val themeTab = when (item.kind) {
                            SavedKind.THEME -> InstallTab.THEMES
                            SavedKind.ICONS -> InstallTab.ICONS
                            SavedKind.WIDGET -> InstallTab.WIDGET
                            SavedKind.WALLPAPER -> InstallTab.WALLPAPERS
                        }
                        navController.navigate(
                            if (item.themeKey.isNotEmpty()) {
                                ApplyRoute(
                                    ContentType.THEME.path,
                                    item.themeKey,
                                    item.themeThumb,
                                    fromMyTheme = true,
                                    tab = themeTab.name,
                                )
                            } else when (item.kind) {
                                SavedKind.THEME ->
                                    ApplyRoute(ContentType.THEME.path, item.key, item.thumbUrl, fromMyTheme = true)
                                SavedKind.ICONS -> ApplyRoute(
                                    if (item.diy) DIY_ICONS_TYPE else ContentType.ICON.path,
                                    item.key,
                                    item.thumbUrl,
                                    fromMyTheme = true,
                                )
                                SavedKind.WIDGET -> WidgetSizeRoute(item.key)
                                SavedKind.WALLPAPER -> WallpaperPagerRoute(item.categoryKey, item.key, item.thumbUrl)
                            },
                        )
                    },
                    onAddNew = { kind ->
                        when (kind) {
                            SavedKind.THEME -> navController.popBackStack(ThemesRoute, inclusive = false)
                            SavedKind.ICONS -> navController.navigate(IconsRoute)
                            SavedKind.WIDGET -> navController.navigate(WidgetsRoute)
                            SavedKind.WALLPAPER -> navController.navigate(WallpapersRoute)
                        }
                    },
                )
            }
            composable<ThemePagerRoute> {
                ThemePagerScreen(
                    onBack = navController::popBackStack,
                    onGetTheme = { item ->
                        navController.navigate(ApplyRoute(ContentType.THEME.path, item.key, item.thumbUrl))
                    },
                )
            }
            composable<IconsRoute> {
                IconSetsScreen(
                    onBack = navController::popBackStack,
                    onOpenSet = { set ->
                        navController.navigate(ApplyRoute(ContentType.ICON.path, set.key, set.thumbUrl))
                    },
                )
            }
            composable<WidgetsRoute> {
                WidgetListScreen(
                    onBack = navController::popBackStack,
                    onOpenWidget = { item -> navController.navigate(WidgetSizeRoute(item.key)) },
                )
            }
            composable<WidgetSizeRoute> {
                WidgetSizeScreen(
                    onBack = navController::popBackStack,
                    onDiscover = { navController.popBackStack() },
                    onOpenTheme = { item, categoryTitle, categoryKey ->
                        navController.navigate(ThemePagerRoute(categoryKey, categoryTitle, item.key, item.thumbUrl))
                    },
                )
            }
            composable<WallpapersRoute> {
                WallpaperListScreen(
                    onBack = navController::popBackStack,
                    onOpenWallpaper = { categoryKey, item ->
                        navController.navigate(WallpaperPagerRoute(categoryKey, item.key, item.thumbUrl))
                    },
                )
            }
            composable<WallpaperPagerRoute> {
                WallpaperScreen(
                    onBack = navController::popBackStack,
                    onDiscover = { navController.popBackStack() },
                    onOpenTheme = { item, categoryTitle, categoryKey ->
                        navController.navigate(ThemePagerRoute(categoryKey, categoryTitle, item.key, item.thumbUrl))
                    },
                )
            }
            composable<DiyRoute> {
                DiyHomeScreen(
                    onOpenIcon = { navController.navigate(DiyIconRoute) },
                    onOpenWidget = { navController.navigate(DiyWidgetRoute) },
                    onOpenPhotoWall = { navController.navigate(DiyPhotoWallRoute) },
                )
            }
            composable<DiyIconRoute> {
                DiyIconScreen(
                    onBack = navController::popBackStack,
                    onContinue = { setKey -> navController.navigate(ApplyRoute(DIY_ICONS_TYPE, setKey)) },
                )
            }
            composable<DiyWidgetRoute> { DiyWidgetScreen(onBack = navController::popBackStack) }
            composable<DiyPhotoWallRoute> { DiyPhotoWallScreen(onBack = navController::popBackStack) }
            composable<CategoryRoute> { entry ->
                val route = entry.toRoute<CategoryRoute>()
                CategoryScreen(
                    onBack = navController::popBackStack,
                    onOpenItem = { item -> navController.navigate(DetailRoute(route.type, item.key, item.thumbUrl)) },
                )
            }
            composable<DetailRoute> { entry ->
                val route = entry.toRoute<DetailRoute>()
                DetailScreen(
                    onBack = navController::popBackStack,
                    onApplyTheme = { navController.navigate(ApplyRoute(route.type, route.key, route.thumb)) },
                )
            }
            composable<ApplyRoute> {
                ApplyThemeScreen(
                    onBack = navController::popBackStack,
                    onExploreThemes = { navController.popBackStack(ThemesRoute, inclusive = false) },
                )
            }
        }
    }
}

/**
 * Màn nền trắng cần icon thanh hệ thống màu tối kể cả khi máy ở dark mode. Đặt tại một chỗ
 * theo màn đang mở để hai màn trắng chuyển qua nhau không ghi đè lẫn nhau.
 */
@Composable
private fun SystemBarIcons(onWhite: Boolean, onDark: Boolean = false) {
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = !onDark && (onWhite || !darkTheme)
            isAppearanceLightNavigationBars = !onDark && (onWhite || !darkTheme)
        }
    }
}

@Composable
private fun BrowseTab(type: ContentType, navController: NavHostController) {
    BrowseScreen(
        type = type,
        // Card trang chính của mọi loại (kể cả widget) là bìa một bộ sưu tập -> mở category.
        onOpenItem = { item: ContentItem ->
            navController.navigate(CategoryRoute(type.path, item.key, item.title))
        },
        onOpenCategory = { group: ContentGroup ->
            navController.navigate(CategoryRoute(type.path, group.key, group.title))
        },
    )
}

private fun NavDestination?.isTab(tab: TopLevelTab): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
