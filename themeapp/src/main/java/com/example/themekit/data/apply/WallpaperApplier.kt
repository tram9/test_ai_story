package com.example.themekit.data.apply

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.themekit.data.model.ResourceDetail
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Đặt ảnh của [ResourceDetail] làm hình nền màn hình chính và/hoặc màn hình khóa. */
@Singleton
class WallpaperApplier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloader: ImageDownloader,
) : ContentApplier {

    override suspend fun apply(detail: ResourceDetail): ApplyResult =
        apply(detail, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)

    /** [flags] = FLAG_SYSTEM (màn hình chính) và/hoặc FLAG_LOCK (màn hình khoá). */
    suspend fun apply(detail: ResourceDetail, flags: Int): ApplyResult {
        val url = detail.bestImageUrl() ?: return ApplyResult.Failure("No image URL")
        return applyUrl(url, flags)
    }

    /** Tải ảnh ở [url] rồi đặt làm hình nền theo [flags]. */
    suspend fun applyUrl(url: String, flags: Int): ApplyResult {
        val manager = WallpaperManager.getInstance(context)
        if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) {
            return ApplyResult.Failure("Wallpaper changes are not allowed on this device")
        }

        return try {
            // Tải ảnh, giảm mẫu nhưng vẫn >= kích thước launcher yêu cầu (thường = màn hình).
            val metrics = context.resources.displayMetrics
            val minW = manager.desiredMinimumWidth.takeIf { it > 0 } ?: metrics.widthPixels
            val minH = manager.desiredMinimumHeight.takeIf { it > 0 } ?: metrics.heightPixels
            val bitmap = downloader.download(url, minW, minH)

            // setBitmap ghi file và báo launcher -> chặn luồng, nên chạy trên IO.
            // visibleCropHint = null: dùng toàn bộ ảnh; allowBackup = true.
            withContext(Dispatchers.IO) { manager.setBitmap(bitmap, null, true, flags) }
            ApplyResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "set wallpaper failed for $url", e)
            ApplyResult.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    /** DIY: đặt [bitmap] làm hình nền; [flags] = FLAG_SYSTEM và/hoặc FLAG_LOCK. */
    suspend fun setBitmap(bitmap: Bitmap, flags: Int): ApplyResult {
        val manager = WallpaperManager.getInstance(context)
        if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) {
            return ApplyResult.Failure("Wallpaper changes are not allowed on this device")
        }
        return try {
            withContext(Dispatchers.IO) { manager.setBitmap(bitmap, null, true, flags) }
            ApplyResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "set DIY wallpaper failed", e)
            ApplyResult.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    private companion object {
        const val TAG = "WallpaperApplier"
    }
}
