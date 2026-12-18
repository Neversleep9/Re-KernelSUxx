package xx.gusss.ksu.ui.component.profilebackup

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xx.gusss.ksu.Natives
import xx.gusss.ksu.R
import xx.gusss.ksu.data.model.AppInfo
import xx.gusss.ksu.ui.LocalUiMode
import xx.gusss.ksu.ui.UiMode
import xx.gusss.ksu.ui.component.dialog.ConfirmResult
import xx.gusss.ksu.ui.component.dialog.rememberConfirmDialog
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Menu entry points for the backup/restore dialogs hosted by [rememberProfileBackupState]. */
class ProfileBackupState internal constructor(
    private val showBackupOptions: MutableState<Boolean>,
    private val showRestoreOptions: MutableState<Boolean>,
) {
    fun showBackup() {
        showBackupOptions.value = true
    }

    fun showRestore() {
        showRestoreOptions.value = true
    }
}

/**
 * Hosts the app-profile backup/restore flow (export to file or clipboard,
 * import from file or clipboard) shared by the Material and Miuix/Aurora
 * SuperUser screens. The option dialogs follow the active UI mode.
 */
@Composable
fun rememberProfileBackupState(
    appsProvider: () -> List<AppInfo>,
    onRefresh: () -> Unit,
    showMessage: (String) -> Unit,
): ProfileBackupState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val confirmDialog = rememberConfirmDialog()
    val showBackupOptions = remember { mutableStateOf(false) }
    val showRestoreOptions = remember { mutableStateOf(false) }
    var pendingExportJson by rememberSaveable { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri == null || json == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val success = runCatching {
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: throw IOException("Unable to open output stream")
                stream.use { output ->
                    output.write(json.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)

            withContext(Dispatchers.Main) {
                if (success) {
                    showMessage(context.getString(R.string.backup_profiles_file_saved))
                } else {
                    showMessage(context.getString(R.string.backup_profiles_failed, "Failed to write file"))
                }
            }
        }
    }

    fun handleRestore(jsonString: String) {
        scope.launch {
            val payload = ProfileBackupHelper.parseBackup(jsonString)
            if (payload == null || payload.profiles.isEmpty()) {
                showMessage(context.getString(R.string.restore_data_invalid))
                return@launch
            }

            val currentApps = appsProvider()
            val analysis = ProfileBackupHelper.analyzeRestore(payload.profiles, currentApps)

            val confirmResult = confirmDialog.awaitConfirm(
                title = context.getString(R.string.restore_confirm_title),
                content = context.getString(
                    R.string.restore_confirm_message,
                    analysis.totalCount,
                    analysis.matchedCount,
                    analysis.unmatchedCount
                ),
                confirm = context.getString(android.R.string.ok),
                dismiss = context.getString(android.R.string.cancel)
            )

            if (confirmResult == ConfirmResult.Confirmed) {
                val result = withContext(Dispatchers.IO) {
                    ProfileBackupHelper.restoreProfiles(payload, currentApps)
                }
                onRefresh()
                showMessage(
                    context.getString(
                        R.string.restore_profiles_success,
                        result.restoredCount,
                        result.skippedCount
                    )
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val jsonString = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.reader(Charsets.UTF_8).readText()
                    }
                }.getOrNull()
            }

            if (jsonString.isNullOrBlank()) {
                showMessage(context.getString(R.string.restore_data_invalid))
                return@launch
            }

            handleRestore(jsonString)
        }
    }

    val onExportFile = {
        scope.launch {
            val json = ProfileBackupHelper.exportProfiles(appsProvider(), Natives.isDefaultUmountModules())
            if (json == null) {
                showMessage(context.getString(R.string.backup_profiles_empty))
                return@launch
            }
            pendingExportJson = json
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            exportLauncher.launch("Re-KernelSUxx_profiles_$timestamp.json")
        }
        Unit
    }

    val onCopyClipboard = {
        scope.launch {
            val json = ProfileBackupHelper.exportProfiles(appsProvider(), Natives.isDefaultUmountModules())
            if (json == null) {
                showMessage(context.getString(R.string.backup_profiles_empty))
                return@launch
            }
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Re-KernelSUxx Profiles", json))
            showMessage(context.getString(R.string.backup_profiles_success))
        }
        Unit
    }

    val onImportFile = {
        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }

    val onReadClipboard = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clipText = clipboard?.primaryClip?.let { clip ->
            if (clip.itemCount > 0) clip.getItemAt(0).text?.toString() else null
        }
        if (clipText.isNullOrBlank()) {
            showMessage(context.getString(R.string.restore_clipboard_invalid))
        } else {
            handleRestore(clipText)
        }
    }

    when (LocalUiMode.current) {
        UiMode.Material -> {
            ProfileBackupDialogMaterial(
                show = showBackupOptions.value,
                onDismissRequest = { showBackupOptions.value = false },
                onExportFile = onExportFile,
                onCopyClipboard = onCopyClipboard,
            )
            ProfileRestoreDialogMaterial(
                show = showRestoreOptions.value,
                onDismissRequest = { showRestoreOptions.value = false },
                onImportFile = onImportFile,
                onReadClipboard = onReadClipboard,
            )
        }

        UiMode.Miuix, UiMode.Aurora -> {
            ProfileBackupDialogMiuix(
                show = showBackupOptions.value,
                onDismissRequest = { showBackupOptions.value = false },
                onExportFile = onExportFile,
                onCopyClipboard = onCopyClipboard,
            )
            ProfileRestoreDialogMiuix(
                show = showRestoreOptions.value,
                onDismissRequest = { showRestoreOptions.value = false },
                onImportFile = onImportFile,
                onReadClipboard = onReadClipboard,
            )
        }
    }

    return ProfileBackupState(showBackupOptions, showRestoreOptions)
}
