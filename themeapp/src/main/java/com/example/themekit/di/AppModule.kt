package com.example.themekit.di

import com.example.themekit.data.apply.ContentApplierResolver
import com.example.themekit.data.apply.IconShortcutApplier
import com.example.themekit.data.apply.ImageDownloader
import com.example.themekit.data.apply.ThemeApplier
import com.example.themekit.data.apply.WallpaperApplier
import com.example.themekit.data.apply.WidgetApplier
import com.example.themekit.data.apps.InstalledAppsProvider
import com.example.themekit.data.diy.DiyIconFactory
import com.example.themekit.data.mytheme.MyThemeStore
import com.example.themekit.data.ringtone.RingtoneApplier
import com.example.themekit.data.ringtone.RingtonePlayer
import com.example.themekit.data.ringtone.RingtoneRepository
import com.example.themekit.data.remote.ContentDataSource
import com.example.themekit.data.remote.kika.KikaContentDataSource
import com.example.themekit.data.repository.ContentRepository
import com.example.themekit.data.repository.LocaleProvider
import com.example.themekit.ui.apply.ApplyThemeViewModel
import com.example.themekit.ui.apply.IconDraftStore
import com.example.themekit.ui.browse.BrowseViewModel
import com.example.themekit.ui.category.CategoryViewModel
import com.example.themekit.ui.detail.DetailViewModel
import com.example.themekit.ui.diy.DiyCanvasViewModel
import com.example.themekit.ui.diy.DiyIconViewModel
import com.example.themekit.ui.home.HomeViewModel
import com.example.themekit.ui.iconsets.IconSetsViewModel
import com.example.themekit.ui.mine.MyThemeViewModel
import com.example.themekit.ui.pager.ThemePagerViewModel
import com.example.themekit.ui.ringtone.RingtoneListViewModel
import com.example.themekit.ui.ringtone.RingtonePlayerViewModel
import com.example.themekit.ui.wallpaper.WallpaperListViewModel
import com.example.themekit.ui.wallpaper.WallpaperViewModel
import com.example.themekit.ui.widgets.WidgetListViewModel
import com.example.themekit.ui.widgets.WidgetSizeViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

/** Toàn bộ khai báo DI của app. Thêm class mới cần inject thì khai báo ở đây. */
val appModule = module {
    // Một HttpClient dùng chung cho API và tải ảnh (kể cả Coil). Timeout đặt theo từng request.
    single { HttpClient(OkHttp) { install(HttpTimeout) } }

    /*
     * Demo gọi API Kika thật. Muốn quay lại dữ liệu giả (offline) thì đổi dòng dưới
     * sang MockContentDataSource (class vẫn còn trong data/remote/mock).
     */
    singleOf(::KikaContentDataSource) bind ContentDataSource::class

    factoryOf(::LocaleProvider)
    singleOf(::ContentRepository)

    singleOf(::ImageDownloader)
    singleOf(::WallpaperApplier)
    singleOf(::IconShortcutApplier)
    singleOf(::WidgetApplier)
    singleOf(::ThemeApplier)
    singleOf(::ContentApplierResolver)
    singleOf(::InstalledAppsProvider)
    singleOf(::DiyIconFactory)
    singleOf(::MyThemeStore)
    singleOf(::IconDraftStore)

    // Ringtone: Player là singleton để danh sách và màn Now playing dùng chung một bộ phát.
    singleOf(::RingtoneRepository)
    singleOf(::RingtonePlayer)
    singleOf(::RingtoneApplier)

    viewModelOf(::ApplyThemeViewModel)
    viewModelOf(::BrowseViewModel)
    viewModelOf(::CategoryViewModel)
    viewModelOf(::DetailViewModel)
    viewModelOf(::DiyCanvasViewModel)
    viewModelOf(::DiyIconViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::IconSetsViewModel)
    viewModelOf(::MyThemeViewModel)
    viewModelOf(::RingtoneListViewModel)
    viewModelOf(::RingtonePlayerViewModel)
    viewModelOf(::ThemePagerViewModel)
    viewModelOf(::WallpaperListViewModel)
    viewModelOf(::WallpaperViewModel)
    viewModelOf(::WidgetListViewModel)
    viewModelOf(::WidgetSizeViewModel)
}
