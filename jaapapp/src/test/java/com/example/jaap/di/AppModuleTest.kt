package com.example.jaap.di

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.verify

class AppModuleTest {

    /** Koin chỉ phát hiện thiếu khai báo lúc chạy, nên kiểm tra cả đồ thị DI ở đây. */
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun everyDependencyIsDeclared() {
        appModule.verify(extraTypes = listOf(Context::class, SavedStateHandle::class))
    }
}
