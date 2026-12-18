package xx.gusss.ksu.ui.viewmodel

import android.os.Build
import android.system.Os
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xx.gusss.ksu.BuildConfig
import xx.gusss.ksu.Natives
import xx.gusss.ksu.data.repository.SettingsRepository
import xx.gusss.ksu.data.repository.SettingsRepositoryImpl
import xx.gusss.ksu.getKernelVersion
import xx.gusss.ksu.ksuApp
import xx.gusss.ksu.ui.screen.home.HomeUiState
import xx.gusss.ksu.ui.screen.home.SystemInfo
import xx.gusss.ksu.ui.screen.home.getManagerVersion
import xx.gusss.ksu.ui.util.BootStageStatus
import xx.gusss.ksu.ui.util.PendingRebootHelper
import xx.gusss.ksu.ui.util.checkBootStages
import xx.gusss.ksu.ui.util.checkNewVersion
import xx.gusss.ksu.ui.util.getRootShell
import xx.gusss.ksu.ui.util.getSELinuxStatusRaw
import xx.gusss.ksu.ui.util.isLastSuccessfulBoot
import xx.gusss.ksu.ui.util.listModules
import xx.gusss.ksu.ui.util.module.LatestVersionInfo
import xx.gusss.ksu.ui.util.resolveDeviceName
import xx.gusss.ksu.ui.util.rootAvailable

class HomeViewModel(
    private val settingsRepo: SettingsRepository = SettingsRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(buildState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val baseState = withContext(Dispatchers.IO) { buildState(probeRuntime = true) }
            _uiState.update { baseState }
            if (baseState.checkUpdateEnabled) {
                val latestVersionInfo = withContext(Dispatchers.IO) { checkNewVersion() }
                _uiState.update { it.copy(latestVersionInfo = latestVersionInfo) }
            }
        }
    }

    /**
     * Best-effort runtime detection for the extra home rows. One root
     * shell round-trip; every value stays empty when not detected so
     * the rows simply do not appear.
     */
    private fun probeRuntimeInfo(): Map<String, String> {
        if (!rootAvailable()) return emptyMap()
        val script = """
            for m in zygisksu zygisknext rezygisk neozygisk; do
              if [ -d /data/adb/modules/${'$'}m ]; then echo "zygisk=${'$'}m"; break; fi
            done
            meta=${'$'}(readlink /data/adb/metamodule 2>/dev/null)
            [ -n "${'$'}meta" ] && echo "metamodule=${'$'}(basename "${'$'}meta")"
            for d in /data/adb/modules/*susfs* /data/adb/modules/*SUSFS*; do
              if [ -d "${'$'}d" ]; then echo "susfs=${'$'}(basename "${'$'}d")"; break; fi
            done
        """.trimIndent()
        return runCatching {
            val out = ArrayList<String>()
            getRootShell().newJob().add(script).to(out, null).exec()
            out.mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx <= 0) null else line.substring(0, idx) to line.substring(idx + 1).trim()
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    private fun buildState(probeRuntime: Boolean = false): HomeUiState {
        val kernelVersion = getKernelVersion()
        val isManager = Natives.isManager
        val ksuVersion = if (isManager) Natives.version else null
        val kernelUAPIVersion = if (isManager) Natives.kernelUAPIVersion else null
        val managerUAPIVersion = Natives.managerUAPIVersion
        val lkmMode = ksuVersion?.let { if (kernelVersion.isGKI()) Natives.isLkmMode else null }
        val isRootAvailable = rootAvailable()
        val managerVersion = getManagerVersion(ksuApp)
        val runtime = if (probeRuntime && isManager) probeRuntimeInfo() else emptyMap()

        return HomeUiState(
            kernelVersion = kernelVersion,
            ksuVersion = ksuVersion,
            lkmMode = lkmMode,
            isLkmBundled = lkmMode == true && Natives.isLkmBundled,
            isManager = isManager,
            isManagerPrBuild = BuildConfig.IS_PR_BUILD,
            isKernelPrBuild = Natives.isPrBuild,
            requiresNewKernel = isManager && Natives.managerUAPIVersion > Natives.kernelUAPIVersion,
            requiresNewManager = isManager && Natives.managerUAPIVersion < Natives.kernelUAPIVersion,
            kernelUAPIVersion = kernelUAPIVersion,
            managerUAPIVersion = managerUAPIVersion,
            isRootAvailable = isRootAvailable,
            isSafeMode = Natives.isSafeMode,
            isLateLoadMode = Natives.isLateLoadMode,
            checkUpdateEnabled = settingsRepo.checkUpdate,
            latestVersionInfo = LatestVersionInfo(),
            currentManagerVersionCode = managerVersion.versionCode,
            bootStageStatus = if (isManager) checkBootStages() else BootStageStatus.Successful,
            showKsudWarning = isManager && !isLastSuccessfulBoot(),
            systemInfo = SystemInfo(
                kernelVersion = Os.uname().release,
                managerVersion = "${managerVersion.versionName} (${managerVersion.versionCode}-${managerUAPIVersion})",
                deviceModel = resolveDeviceName(),
                fingerprint = Build.FINGERPRINT,
                selinuxStatus = getSELinuxStatusRaw(),
                seccompStatus = runCatching {
                    Os.prctl(21 /* PR_GET_SECCOMP */, 0, 0, 0, 0)
                }.getOrDefault(-1),
                androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                hookType = when (lkmMode) {
                    true -> "LKM"
                    false -> "Built-in"
                    null -> ""
                },
                zygisk = runtime["zygisk"].orEmpty(),
                metamodule = runtime["metamodule"].orEmpty(),
                susfs = runtime["susfs"].orEmpty(),
            ),
            simpleMode = settingsRepo.simpleMode,
            homeCardIcons = settingsRepo.homeCardIcons,
            pendingReboot = if (probeRuntime && isManager && isRootAvailable) {
                runCatching { PendingRebootHelper.compute(ksuApp, listModules()) }
                    .getOrDefault(emptyList())
            } else {
                emptyList()
            },
        )
    }
}
