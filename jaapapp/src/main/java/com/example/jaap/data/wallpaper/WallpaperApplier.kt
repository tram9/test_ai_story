package com.example.jaap.data.wallpaper

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.jaap.data.apply.ApplyResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/** Đặt hình nền (màn khóa / màn chính / cả hai) và tải ảnh về thư viện ảnh của máy. */
class WallpaperApplier(
    private val context: Context,
    private val repository: WallpaperRepository,
) {

    /** [flags] = FLAG_SYSTEM (màn chính) và/hoặc FLAG_LOCK (màn khóa). */
    suspend fun apply(wallpaper: Wallpaper, flags: Int): ApplyResult = guarded("set wallpaper") {
        val manager = WallpaperManager.getInstance(context)
        if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) {
            return@guarded ApplyResult.Failure("Wallpaper changes are not allowed on this device")
        }
        val metrics = context.resources.displayMetrics
        val bitmap = centerCrop(repository.decode(wallpaper), metrics.widthPixels, metrics.heightPixels)
        // setBitmap ghi file và báo launcher -> chạy trên IO (guarded đã chuyển sang IO).
        manager.setBitmap(bitmap, null, true, flags)
        ApplyResult.Success
    }

    /**
     * Lưu ảnh vào thư viện (Pictures/Jaap). [onProgress] nhận 0..100, gọi từ luồng IO.
     * Android 9 trở xuống cần WRITE_EXTERNAL_STORAGE (màn hình tự xin trước khi gọi).
     */
    suspend fun download(wallpaper: Wallpaper, onProgress: (Int) -> Unit): ApplyResult = guarded("download") {
        val name = "Jaap_${wallpaper.id}.jpg"
        val total = repository.open(wallpaper).use { it.available() }.coerceAtLeast(1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Jaap")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values) ?: error("MediaStore insert returned null")
            try {
                resolver.openOutputStream(uri)!!.use { out -> repository.open(wallpaper).use { copy(it, out, total, onProgress) } }
                resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Jaap").apply { mkdirs() }
            val file = File(dir, name)
            file.outputStream().use { out -> repository.open(wallpaper).use { copy(it, out, total, onProgress) } }
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/jpeg"), null)
        }
        onProgress(100)
        ApplyResult.Success
    }

    private fun copy(input: InputStream, out: OutputStream, total: Int, onProgress: (Int) -> Unit) {
        val buffer = ByteArray(8 * 1024)
        var done = 0L
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            done += n
            onProgress((done * 100 / total).toInt().coerceAtMost(99))
        }
    }

    /** Cắt giữa ảnh cho đúng tỉ lệ màn hình rồi phóng/thu về đúng kích thước màn hình. */
    private fun centerCrop(source: Bitmap, width: Int, height: Int): Bitmap {
        val targetRatio = width.toFloat() / height
        val sourceRatio = source.width.toFloat() / source.height
        val crop = if (sourceRatio > targetRatio) {
            val w = (source.height * targetRatio).toInt()
            Rect((source.width - w) / 2, 0, (source.width + w) / 2, source.height)
        } else {
            val h = (source.width / targetRatio).toInt()
            Rect(0, (source.height - h) / 2, source.width, (source.height + h) / 2)
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawBitmap(source, crop, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
        }
    }

    private suspend fun guarded(label: String, block: suspend () -> ApplyResult): ApplyResult =
        try {
            withContext(Dispatchers.IO) { block() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "$label failed", e)
            ApplyResult.Failure(e.message ?: e.javaClass.simpleName)
        }

    private companion object {
        const val TAG = "WallpaperApplier"
    }
}
