package com.example.themekit.data.apply

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.URI

/** Tải ảnh qua HTTP và decode thành [Bitmap], thu nhỏ để không tràn bộ nhớ. */
class ImageDownloader(
    private val client: HttpClient,
) {

    /**
     * Tải [url] rồi decode. Ảnh được giảm mẫu (inSampleSize, lũy thừa 2) sao cho
     * vẫn >= [minWidth] x [minHeight]; truyền 0 để giữ nguyên kích thước.
     * Chạy hoàn toàn trên [Dispatchers.IO].
     */
    suspend fun download(url: String, minWidth: Int = 0, minHeight: Int = 0): Bitmap =
        withContext(Dispatchers.IO) {
            val bytes = fetchBytes(url)

            // Bước 1: chỉ đọc kích thước ảnh, chưa cấp phát pixel.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IOException("Not an image: $url")
            }

            // Bước 2: decode thật với hệ số thu nhỏ phù hợp màn hình.
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, minWidth, minHeight)
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                ?: throw IOException("Cannot decode image: $url")
        }

    private suspend fun fetchBytes(url: String): ByteArray {
        // Icon tự thiết kế nằm sẵn trong bộ nhớ đệm của app.
        if (url.startsWith("file:")) return File(URI(url)).readBytes()
        val response = client.get(url) {
            timeout {
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 30_000
            }
        }
        if (!response.status.isSuccess()) throw IOException("HTTP ${response.status.value}")
        return response.bodyAsBytes()
    }

    private fun sampleSize(width: Int, height: Int, minWidth: Int, minHeight: Int): Int {
        if (minWidth <= 0 || minHeight <= 0) return 1
        var sample = 1
        while (width / (sample * 2) >= minWidth && height / (sample * 2) >= minHeight) {
            sample *= 2
        }
        return sample
    }
}
