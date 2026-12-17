package xx.gusss.ksu.ui.screen.home

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.core.content.pm.PackageInfoCompat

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
