package com.example.themekit.data.apply

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.themekit.data.model.IconSpec
import com.example.themekit.data.model.ResourceDetail
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Áp dụng bộ icon giống app mẫu: với mỗi icon trong [ResourceDetail.icons], ghim một
 * launcher shortcut mang ảnh icon đó và TRỎ TỚI app đích (target package).
 *
 * - App đã cài  -> shortcut mở app đó (launch intent).
 * - App chưa cài -> shortcut mở trang cài (market://details?id=...), icon vẫn hiện.
 *
 * Android hiện mỗi shortcut một hộp thoại xác nhận; vì vậy giới hạn [MAX_PIN] icon mỗi lần,
 * ưu tiên các app đã cài.
 */
@Singleton
class IconShortcutApplier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloader: ImageDownloader,
) : ContentApplier {

    override suspend fun apply(detail: ResourceDetail): ApplyResult {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return ApplyResult.Failure("Launcher does not support pinned shortcuts")
        }
        if (detail.icons.isEmpty()) return applySingle(detail)
        return pinIcons(detail.icons)
    }

    /**
     * Ghim một shortcut cho TỪNG app trong [icons] (icon theme -> launch intent app đó),
     * ưu tiên app đã cài. Android hiện một hộp thoại xác nhận cho mỗi shortcut.
     */
    suspend fun pinIcons(icons: List<IconSpec>): ApplyResult {
        if (icons.isEmpty()) return ApplyResult.Failure("No icon selected")
        val pm = context.packageManager
        val installed = icons.filter { pm.getLaunchIntentForPackage(it.target) != null }
        val ordered = installed + (icons - installed.toSet())
        var requested = 0
        for (spec in ordered) {
            if (pinOne(spec)) requested++
        }
        return if (requested > 0) ApplyResult.Success else ApplyResult.Failure("No icon could be pinned")
    }

    /**
     * Ghim MỘT icon. Trả true nếu launcher nhận yêu cầu (hộp thoại xác nhận sẽ hiện).
     * Khi người dùng bấm "Thêm", launcher gọi [IconPinCallbackReceiver] -> [pinned] phát package.
     */
    suspend fun pinOne(spec: IconSpec, shortcutId: String = "icon_${spec.target}"): Boolean = try {
        val bitmap = downloader.download(spec.url, ICON_PX, ICON_PX)
        val icon = Bitmap.createScaledBitmap(bitmap, ICON_PX, ICON_PX, true)
        val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
            .setShortLabel(spec.title.ifBlank { spec.target }.take(MAX_LABEL))
            .setIcon(IconCompat.createWithBitmap(icon))
            .setIntent(openIntent(spec.target))
            .build()
        ShortcutManagerCompat.requestPinShortcut(context, shortcut, pinCallback(spec.target).intentSender)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "pin icon failed for ${spec.target}", e)
        false
    }

    private fun pinCallback(target: String): PendingIntent {
        val intent = Intent(context, IconPinCallbackReceiver::class.java)
            .putExtra(IconPinCallbackReceiver.EXTRA_TARGET, target)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        return PendingIntent.getBroadcast(context, target.hashCode(), intent, flags)
    }

    /** Intent luôn mở được: app đã cài -> mở app; chưa cài -> trang Play trên web (Chrome). */
    private fun openIntent(pkg: String): Intent {
        val launch = context.packageManager.getLaunchIntentForPackage(pkg)
        if (launch != null) return launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Dự phòng khi không có danh sách icon (vd mở từ tab Icon): ghim 1 shortcut mở chính app. */
    private suspend fun applySingle(detail: ResourceDetail): ApplyResult {
        val url = detail.bestImageUrl() ?: return ApplyResult.Failure("No image URL")
        return try {
            val bitmap = downloader.download(url, ICON_PX, ICON_PX)
            val icon = Bitmap.createScaledBitmap(bitmap, ICON_PX, ICON_PX, true)
            val shortcut = ShortcutInfoCompat.Builder(context, "icon_${detail.key}")
                .setShortLabel(detail.title.ifBlank { detail.key }.take(MAX_LABEL))
                .setIcon(IconCompat.createWithBitmap(icon))
                .setIntent(openIntent(context.packageName))
                .build()
            if (ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)) ApplyResult.Success
            else ApplyResult.Failure("Pin shortcut request was rejected")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "pin single shortcut failed", e)
            ApplyResult.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    private companion object {
        const val TAG = "IconShortcutApplier"
        const val ICON_PX = 192
        const val MAX_LABEL = 24
    }
}

/** Nhận xác nhận "đã thêm" từ launcher cho từng icon. */
class IconPinCallbackReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra(EXTRA_TARGET)?.let { _pinned.tryEmit(it) }
    }

    companion object {
        const val EXTRA_TARGET = "com.example.themekit.icon.TARGET"
        private val _pinned = MutableSharedFlow<String>(extraBufferCapacity = 64)

        /** Package của các icon người dùng vừa đồng ý thêm. */
        val pinned: SharedFlow<String> = _pinned.asSharedFlow()
    }
}
