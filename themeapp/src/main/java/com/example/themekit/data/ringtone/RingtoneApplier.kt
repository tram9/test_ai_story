package com.example.themekit.data.ringtone

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.themekit.data.apply.ApplyResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Đặt một [Ringtone] làm nhạc chuông / âm báo / chuông riêng cho một liên hệ.
 *
 * Android không cho app tự "đặt chuông" bằng đường dẫn file riêng của app, nên luôn gồm 2 bước:
 *  1. **Đưa file vào MediaStore** (thư mục Ringtones/Notifications) để hệ thống đọc được và hiện trong
 *     danh sách chuông của máy -> ra một `content://` Uri.
 *  2. **Trỏ cài đặt hệ thống tới Uri đó**: `RingtoneManager.setActualDefaultRingtoneUri` (chuông mặc định,
 *     cần quyền WRITE_SETTINGS) hoặc ghi `Contacts.CUSTOM_RINGTONE` (chuông riêng của liên hệ, cần WRITE_CONTACTS).
 */
class RingtoneApplier(
    private val context: Context,
    private val repository: RingtoneRepository,
) {

    /** Quyền "Sửa đổi cài đặt hệ thống" — người dùng phải bật tay trong Settings, không có hộp thoại xin quyền. */
    fun canWriteSettings(): Boolean = Settings.System.canWrite(context)

    /** Đặt làm chuông cuộc gọi mặc định ([RingtoneAction.RINGTONE]) hoặc âm báo thông báo ([RingtoneAction.NOTIFICATION]). */
    suspend fun setDefault(ringtone: Ringtone, action: RingtoneAction): ApplyResult = guarded("set default") {
        if (!canWriteSettings()) return@guarded ApplyResult.Failure("Missing WRITE_SETTINGS permission")
        val notification = action == RingtoneAction.NOTIFICATION
        val uri = saveToMediaStore(ringtone, notification)
        val type = if (notification) RingtoneManager.TYPE_NOTIFICATION else RingtoneManager.TYPE_RINGTONE
        RingtoneManager.setActualDefaultRingtoneUri(context, type, uri)
        ApplyResult.Success
    }

    /** Đặt chuông riêng cho liên hệ [contactUri] (Uri trả về từ màn chọn liên hệ của hệ thống). */
    suspend fun setForContact(ringtone: Ringtone, contactUri: Uri): ApplyResult = guarded("set contact") {
        val uri = saveToMediaStore(ringtone, notification = false)
        val values = ContentValues().apply { put(ContactsContract.Contacts.CUSTOM_RINGTONE, uri.toString()) }
        val updated = context.contentResolver.update(contactUri, values, null, null)
        if (updated > 0) ApplyResult.Success else ApplyResult.Failure("Contact not updated")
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

    /** Bước 1: copy file vào MediaStore và trả về Uri (dùng lại nếu đã có để không nhân bản mỗi lần đặt). */
    private suspend fun saveToMediaStore(ringtone: Ringtone, notification: Boolean): Uri {
        val source = repository.audioFile(ringtone)
        val fileName = "${ringtone.title}.wav"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveScoped(source, ringtone, fileName, notification)
        } else {
            saveLegacy(source, ringtone, fileName, notification)
        }
    }

    /** Android 10+: scoped storage, không cần quyền lưu trữ — chỉ cần khai báo RELATIVE_PATH. */
    private fun saveScoped(source: File, ringtone: Ringtone, fileName: String, notification: Boolean): Uri {
        val resolver = context.contentResolver
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val folder = if (notification) Environment.DIRECTORY_NOTIFICATIONS else Environment.DIRECTORY_RINGTONES

        // Mục do chính app tạo thì app được đọc/ghi lại mà không cần quyền gì thêm.
        resolver.query(
            collection,
            arrayOf(MediaStore.Audio.Media._ID),
            "${MediaStore.Audio.Media.DISPLAY_NAME}=? AND ${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?",
            arrayOf(fileName, "$folder/%"),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) return ContentUris.withAppendedId(collection, cursor.getLong(0))
        }

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.TITLE, ringtone.title)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/x-wav")
            put(MediaStore.Audio.Media.RELATIVE_PATH, folder)
            put(MediaStore.Audio.Media.IS_RINGTONE, !notification)
            put(MediaStore.Audio.Media.IS_NOTIFICATION, notification)
            put(MediaStore.Audio.Media.IS_ALARM, false)
            put(MediaStore.Audio.Media.IS_MUSIC, false)
            // IS_PENDING = 1: chưa cho app khác thấy cho tới khi ghi xong.
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: error("MediaStore insert returned null")
        try {
            resolver.openOutputStream(uri)!!.use { out -> source.inputStream().use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    /** Android 7–9: ghi thẳng vào thư mục công cộng (cần WRITE_EXTERNAL_STORAGE) rồi đăng ký với MediaStore. */
    @Suppress("DEPRECATION")
    private fun saveLegacy(source: File, ringtone: Ringtone, fileName: String, notification: Boolean): Uri {
        val folder = if (notification) Environment.DIRECTORY_NOTIFICATIONS else Environment.DIRECTORY_RINGTONES
        val dir = Environment.getExternalStoragePublicDirectory(folder).apply { mkdirs() }
        val target = File(dir, fileName)
        source.copyTo(target, overwrite = true)

        val resolver = context.contentResolver
        val collection = MediaStore.Audio.Media.getContentUriForPath(target.absolutePath)!!
        // Xoá dòng cũ cùng đường dẫn rồi chèn lại, tránh trùng lặp.
        resolver.delete(collection, "${MediaStore.MediaColumns.DATA}=?", arrayOf(target.absolutePath))
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DATA, target.absolutePath)
            put(MediaStore.MediaColumns.TITLE, ringtone.title)
            put(MediaStore.MediaColumns.MIME_TYPE, "audio/x-wav")
            put(MediaStore.Audio.Media.IS_RINGTONE, !notification)
            put(MediaStore.Audio.Media.IS_NOTIFICATION, notification)
            put(MediaStore.Audio.Media.IS_ALARM, false)
            put(MediaStore.Audio.Media.IS_MUSIC, false)
        }
        return resolver.insert(collection, values) ?: error("MediaStore insert returned null")
    }

    private companion object {
        const val TAG = "RingtoneApplier"
    }
}
