package com.example.themekit.di

import com.example.themekit.data.remote.ContentDataSource
import com.example.themekit.data.remote.kika.KikaContentDataSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    /**
     * Demo gọi API Kika thật. Muốn quay lại dữ liệu giả (offline) thì đổi dòng dưới
     * sang MockContentDataSource (class vẫn còn trong data/remote/mock).
     */
    @Binds
    @Singleton
    abstract fun bindContentDataSource(impl: KikaContentDataSource): ContentDataSource
}
