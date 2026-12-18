package xx.gusss.ksu.ui.screen.home

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.pm.PackageInfoCompat
import xx.gusss.ksu.R
import xx.gusss.ksu.data.repository.isSoftRebootPreferred
import xx.gusss.ksu.ui.component.dialog.rememberConfirmDialog
import xx.gusss.ksu.ui.util.PendingChange
import xx.gusss.ksu.ui.util.reboot

@Immutable
data class ManagerVersion(
    val versionName: String,
    val versionCode: Long
)

@Immutable
data class SystemInfo(
    val kernelVersion: String,
    val managerVersion: String,
    val deviceModel: String,
    val fingerprint: String,
    val selinuxStatus: String,
    val seccompStatus: Int,
    val androidVersion: String = "",
    /** "LKM" or "Built-in"; empty when the kernel mode is unknown. */
    val hookType: String = "",
    /** Detected Zygisk implementation module id; empty when none. */
    val zygisk: String = "",
    /** Active metamodule id; empty when none. */
    val metamodule: String = "",
    /** Detected SUSFS module id; empty when none. */
    val susfs: String = ""
)

fun getManagerVersion(context: Context): ManagerVersion {
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)!!
    val versionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
    return ManagerVersion(
        versionName = packageInfo.versionName!!,
        versionCode = versionCode
    )
}

@Composable
fun rememberPendingRebootDialog(changes: List<PendingChange>): () -> Unit {
    val context = LocalContext.current
    val title = stringResource(R.string.pending_reboot_dialog_title)
    val confirm = stringResource(if (isSoftRebootPreferred()) R.string.reboot_soft else R.string.reboot)
    val dismiss = stringResource(android.R.string.cancel)
    val confirmDialog = rememberConfirmDialog(onConfirm = {
        reboot(if (isSoftRebootPreferred()) "soft_reboot" else "")
    })
    return {
        val content = changes.joinToString("\n") {
            "- **${it.name}** \u00b7 ${context.getString(it.type.labelRes)}"
        }
        confirmDialog.showConfirm(
            title = title,
            content = content,
            markdown = true,
            confirm = confirm,
            dismiss = dismiss,
        )
    }
}
