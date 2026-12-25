package com.example.jaap

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.ui.Modifier
import com.example.jaap.kundliapp.ui.KundliApp
import com.example.jaap.ui.theme.JaapTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App luôn nền tối -> icon thanh hệ thống luôn sáng, kể cả khi máy đang ở light mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            // TẠM: mở thẳng màn Kundli để test. Khôi phục JaapNavHost() khi xong.
            JaapTheme {
                KundliApp(modifier = Modifier.fillMaxSize().systemBarsPadding())
            }
        }
    }
}
