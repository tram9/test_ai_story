package com.example.jaap.kundli.ui

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Render chuỗi SVG (server VedicDream trả về sẵn) bằng WebView.
 * Không cần thư viện SVG ngoài; nền luôn trắng để biểu đồ (mực đỏ) luôn đọc được kể cả dark mode.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SvgView(svg: String, modifier: Modifier = Modifier) {
    val html = """
        <!DOCTYPE html>
        <html><head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
        <style>
          html,body{margin:0;padding:0;background:#ffffff;}
          #wrap{padding:8px;}
          svg{width:100% !important;height:auto !important;display:block;}
        </style></head>
        <body><div id="wrap">$svg</div></body></html>
    """.trimIndent()

    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = false
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                setBackgroundColor(android.graphics.Color.WHITE)
            }
        },
        update = { it.loadDataWithBaseURL(null, html, "text/html", "utf-8", null) }
    )
}
