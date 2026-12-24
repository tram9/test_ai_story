package com.example.themekit.ui.ringtone

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.themekit.R
import com.example.themekit.data.ringtone.RingtoneAction

/** Quyền/bước phải có trước khi đặt chuông. */
private enum class Requirement {
    /** Android 7–9: ghi file vào thư mục Ringtones công cộng. */
    STORAGE,
    /** "Sửa đổi cài đặt hệ thống": đặt chuông/âm báo mặc định. Người dùng bật tay trong Settings. */
    WRITE_SETTINGS,
    /** Ghi chuông riêng vào danh bạ. */
    WRITE_CONTACTS,
}

/**
 * Trả về hàm `start(action)` điều phối cả chuỗi bước cho một lần "Set as ...":
 *
 *  1. Kiểm tra còn thiếu quyền nào ([missing]); thiếu thì xin (hộp thoại quyền, hoặc mở trang Settings).
 *  2. Mỗi khi người dùng quay lại thì kiểm tra lại từ đầu; quyền nào đã xin mà vẫn thiếu -> coi là bị từ chối.
 *  3. Đủ quyền: với liên hệ thì mở màn chọn liên hệ của hệ thống, còn lại gọi [onReady] ngay.
 *
 * Các quyền KHÔNG xin một lần cho cả app mà xin đúng lúc cần, đúng thứ cần (WRITE_CONTACTS chỉ khi chọn "Set as contact").
 */
@Composable
internal fun rememberRingtoneSetter(
    onReady: (action: RingtoneAction, contactUri: Uri?) -> Unit,
    onDenied: (message: Int) -> Unit,
): (RingtoneAction) -> Unit {
    val context = LocalContext.current
    // Launcher cần gọi lại "run" khi có kết quả, nhưng "run" lại cần launcher -> đi vòng qua holder.
    val flow = remember { SetterFlow() }
    flow.onReady = onReady
    flow.onDenied = onDenied

    val storage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { flow.resume() }
    val contacts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { flow.resume() }
    // Trang Settings luôn trả RESULT_CANCELED; chỉ cần biết người dùng đã quay lại rồi kiểm tra lại quyền.
    val writeSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { flow.resume() }
    val pickContact = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        val action = flow.action
        flow.reset()
        if (uri != null && action != null) flow.onReady(action, uri)
    }

    flow.launch = { requirement ->
        when (requirement) {
            Requirement.STORAGE -> storage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            Requirement.WRITE_CONTACTS -> contacts.launch(Manifest.permission.WRITE_CONTACTS)
            Requirement.WRITE_SETTINGS -> writeSettings.launch(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")),
            )
        }
    }
    flow.missing = { action -> missing(context, action) }
    flow.pick = { pickContact.launch(Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)) }

    return flow::start
}

private class SetterFlow {
    var action: RingtoneAction? = null
        private set
    private val asked = mutableSetOf<Requirement>()

    var onReady: (RingtoneAction, Uri?) -> Unit = { _, _ -> }
    var onDenied: (Int) -> Unit = {}
    var launch: (Requirement) -> Unit = {}
    var missing: (RingtoneAction) -> Requirement? = { null }
    var pick: () -> Unit = {}

    fun start(action: RingtoneAction) {
        this.action = action
        asked.clear()
        resume()
    }

    fun reset() {
        action = null
        asked.clear()
    }

    fun resume() {
        val action = action ?: return
        val requirement = missing(action)
        when {
            requirement == null -> if (action == RingtoneAction.CONTACT) pick() else {
                reset()
                onReady(action, null)
            }
            // Đã xin rồi mà vẫn thiếu: người dùng từ chối -> dừng, báo lý do.
            requirement in asked -> {
                reset()
                onDenied(denialMessage(requirement))
            }
            else -> {
                asked += requirement
                launch(requirement)
            }
        }
    }
}

private fun missing(context: Context, action: RingtoneAction): Requirement? = when {
    Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
        !granted(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) -> Requirement.STORAGE
    action != RingtoneAction.CONTACT && !Settings.System.canWrite(context) -> Requirement.WRITE_SETTINGS
    action == RingtoneAction.CONTACT && !granted(context, Manifest.permission.WRITE_CONTACTS) -> Requirement.WRITE_CONTACTS
    else -> null
}

private fun granted(context: Context, permission: String) =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

@StringRes
private fun denialMessage(requirement: Requirement): Int = when (requirement) {
    Requirement.STORAGE -> R.string.ringtone_need_storage
    Requirement.WRITE_SETTINGS -> R.string.ringtone_need_write_settings
    Requirement.WRITE_CONTACTS -> R.string.ringtone_need_contacts
}
