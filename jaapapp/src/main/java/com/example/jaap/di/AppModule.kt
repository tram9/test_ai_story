package com.example.jaap.di

import com.example.jaap.data.content.ContentCatalog
import com.example.jaap.data.jaap.JaapSound
import com.example.jaap.data.jaap.JaapStatsStore
import com.example.jaap.data.ringtone.RingtoneApplier
import com.example.jaap.data.ringtone.RingtonePlayer
import com.example.jaap.data.ringtone.RingtoneRepository
import com.example.jaap.data.wallpaper.WallpaperApplier
import com.example.jaap.data.wallpaper.WallpaperRepository
import com.example.jaap.data.wallpaper.WallpaperStore
import com.example.jaap.ui.jaap.JaapHomeViewModel
import com.example.jaap.ui.jaap.JaapPlayViewModel
import com.example.jaap.ui.ringtone.RingtoneListViewModel
import com.example.jaap.ui.ringtone.RingtonePlayerViewModel
import com.example.jaap.ui.wallpaper.WallpaperDetailViewModel
import com.example.jaap.ui.wallpaper.WallpaperListViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Toàn bộ khai báo DI của app. Thêm class mới cần inject thì khai báo ở đây. */
val appModule = module {
    // Nội dung dùng chung (ringtone + wallpaper + ảnh bìa mantra) đọc từ assets/content.
    singleOf(::ContentCatalog)

    // Jaap
    singleOf(::JaapStatsStore)
    singleOf(::JaapSound)
    viewModelOf(::JaapHomeViewModel)
    viewModelOf(::JaapPlayViewModel)

    // Ringtone: Player là singleton để danh sách và màn Now playing dùng chung một bộ phát.
    singleOf(::RingtoneRepository)
    singleOf(::RingtonePlayer)
    singleOf(::RingtoneApplier)
    viewModelOf(::RingtoneListViewModel)
    viewModelOf(::RingtonePlayerViewModel)

    // Wallpaper
    singleOf(::WallpaperRepository)
    singleOf(::WallpaperStore)
    singleOf(::WallpaperApplier)
    viewModelOf(::WallpaperListViewModel)
    viewModelOf(::WallpaperDetailViewModel)
}
