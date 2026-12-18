package xx.gusss.ksu.ui.viewmodel

import android.net.Uri
import android.system.OsConstants
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xx.gusss.ksu.Natives
import xx.gusss.ksu.R
import xx.gusss.ksu.data.repository.SettingsRepository
import xx.gusss.ksu.data.repository.SettingsRepositoryImpl
import xx.gusss.ksu.ksuApp
import xx.gusss.ksu.ui.component.background.CustomBackground
import xx.gusss.ksu.ui.screen.settings.SettingsUiState
import xx.gusss.ksu.ui.theme.ColorMode
import xx.gusss.ksu.ui.theme.GLASS_OPACITY_DEFAULT
import xx.gusss.ksu.ui.theme.GLASS_OPACITY_MAX
import xx.gusss.ksu.ui.theme.GLASS_OPACITY_MIN
import xx.gusss.ksu.ui.util.execKsud
import xx.gusss.ksu.ui.util.getRootShell
import java.io.File

class SettingsViewModel(
    private val repo: SettingsRepository = SettingsRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val checkUpdate = repo.checkUpdate
            val checkModuleUpdate = repo.checkModuleUpdate
            val modulePreflashInspection = repo.modulePreflashInspection
            val themeMode = repo.themeMode
            val miuixMonet = repo.miuixMonet
            val keyColor = repo.keyColor
            val enablePredictiveBack = repo.enablePredictiveBack
            val enableSwipeDismiss = repo.enableSwipeDismiss
            val pagerInterceptionMode = repo.pagerInterceptionMode
            val enableBlur = repo.enableBlur
            val enableFloatingBottomBar = repo.enableFloatingBottomBar
            val enableNavigationBadge = repo.enableNavigationBadge
            val pageScale = repo.pageScale
            val moduleDescriptionMaxLines = repo.moduleDescriptionMaxLines
            val enableWebDebugging = repo.enableWebDebugging
            val colorStyle = repo.colorStyle
            val colorSpec = repo.colorSpec
            val isLkmMode = repo.isLkmMode()

            // Async loading for natives/features
            val suCompatStatus = repo.getSuCompatStatus()
            val suCompatPersistValue = repo.getSuCompatPersistValue()
            val isSuEnabled = repo.isSuEnabled()

            // Forced features show the value in effect, the persisted one is ignored
            val suCompatMode = when {
                suCompatStatus == "forced" -> if (isSuEnabled) 0 else 2
                suCompatPersistValue == 0L -> 2
                !isSuEnabled -> 1
                else -> 0
            }

            val kernelUmountStatus = repo.getKernelUmountStatus()
            val isKernelUmountEnabled = repo.isKernelUmountEnabled()
            val selinuxHideStatus = repo.getSelinuxHideStatus()
            val isSelinuxHideEnabled = repo.isSelinuxHideEnabled()
            val sulogStatus = repo.getSulogStatus()
            val isSulogEnabled = if (sulogStatus == "forced") {
                repo.getSulogValue() == 1L
            } else {
                repo.getSulogPersistValue() == 1L
            }
            val adbRootStatus = repo.getAdbRootStatus()
            val isAdbRootEnabled = if (adbRootStatus == "forced") {
                repo.getAdbRootValue() == 1L
            } else {
                repo.getAdbRootPersistValue() == 1L
            }
            val isBootHideEnabled = repo.getBootHideStatus() == "enabled"
            val isUtsViewEnabled = repo.getUtsViewStatus() == "enabled"
            val mountViewFilterStatus = repo.getMountViewFilterStatus()
            val isMountViewFilterEnabled = if (mountViewFilterStatus == "forced") {
                repo.getMountViewFilterValue() == 1L
            } else {
                repo.getMountViewFilterPersistValue() == 1L
            }
            val shellSuAdbOnlyStatus = repo.getShellSuAdbOnlyStatus()
            val isShellSuAdbOnlyEnabled = if (shellSuAdbOnlyStatus == "forced") {
                repo.getShellSuAdbOnlyValue() == 1L
            } else {
                repo.getShellSuAdbOnlyPersistValue() == 1L
            }
            val isDefaultUmountModules = repo.isDefaultUmountModules()
            val uiMode = repo.uiMode
            val autoJailbreak = repo.autoJailbreak
            val useSoftReboot = repo.useSoftReboot
            val isLateLoadMode = Natives.isLateLoadMode

            _uiState.update {
                it.copy(
                    uiMode = uiMode,
                    checkUpdate = checkUpdate,
                    checkModuleUpdate = checkModuleUpdate,
                    modulePreflashInspection = modulePreflashInspection,
                    themeMode = themeMode,
                    miuixMonet = miuixMonet,
                    miuixPureBlack = repo.miuixPureBlack,
                    keyColor = keyColor,
                    enablePredictiveBack = enablePredictiveBack,
                    enableSwipeDismiss = enableSwipeDismiss,
                    pagerInterceptionMode = pagerInterceptionMode,
                    enableBlur = enableBlur,
                    enableFloatingBottomBar = enableFloatingBottomBar,
                    enableNavigationBadge = enableNavigationBadge,
                    pageScale = pageScale,
                    moduleDescriptionMaxLines = moduleDescriptionMaxLines,
                    customBackgroundVersion = repo.customBackgroundVersion,
                    customBackgroundBlur = repo.customBackgroundBlur,
                    customBackgroundDim = repo.customBackgroundDim,
                    customBackgroundGlassOpacity = repo.customBackgroundGlassOpacity,
                    enableWebDebugging = enableWebDebugging,
                    colorStyle = colorStyle,
                    colorSpec = colorSpec,
                    suCompatStatus = suCompatStatus,
                    suCompatMode = suCompatMode,
                    isSuEnabled = isSuEnabled,
                    adbRootStatus = adbRootStatus,
                    isAdbRootEnabled = isAdbRootEnabled,
                    isBootHideEnabled = isBootHideEnabled,
                    isUtsViewEnabled = isUtsViewEnabled,
                    mountViewFilterStatus = mountViewFilterStatus,
                    isMountViewFilterEnabled = isMountViewFilterEnabled,
                    shellSuAdbOnlyStatus = shellSuAdbOnlyStatus,
                    isShellSuAdbOnlyEnabled = isShellSuAdbOnlyEnabled,
                    kernelUmountStatus = kernelUmountStatus,
                    isKernelUmountEnabled = isKernelUmountEnabled,
                    selinuxHideStatus = selinuxHideStatus,
                    isSelinuxHideEnabled = isSelinuxHideEnabled,
                    sulogStatus = sulogStatus,
                    isSulogEnabled = isSulogEnabled,
                    isDefaultUmountModules = isDefaultUmountModules,
                    isLkmMode = isLkmMode,
                    autoJailbreak = autoJailbreak,
                    useSoftReboot = useSoftReboot,
                    isLateLoadMode = isLateLoadMode,
                    appLanguage = repo.appLanguage,
                    alternateIcon = repo.alternateIcon,
                    simpleMode = repo.simpleMode,
                    homeCardIcons = repo.homeCardIcons,
                    progressiveBlurRadius = repo.progressiveBlurRadius,
                    umountPaths = repo.umountPaths.sorted(),
                )
            }
        }
    }

    fun setCheckUpdate(enabled: Boolean) {
        repo.checkUpdate = enabled
        _uiState.update { it.copy(checkUpdate = enabled) }
    }

    fun setUiMode(mode: String) {
        val oldMode = repo.uiMode
        val currentThemeMode = repo.themeMode

        val newThemeMode = when {
            oldMode == "material" && mode != "material" -> {
                val colorMode = ColorMode.fromValue(currentThemeMode)
                val baseMode = if (colorMode == ColorMode.DARK_AMOLED) 2 else currentThemeMode
                if (repo.miuixMonet && !colorMode.isMonet) {
                    ColorMode.fromValue(baseMode).toMonetMode()
                } else if (!repo.miuixMonet && colorMode.isMonet) {
                    ColorMode.fromValue(baseMode).toNonMonetMode()
                } else baseMode
            }

            mode == "material" && oldMode != "material" -> {
                val colorMode = ColorMode.fromValue(currentThemeMode)
                if (colorMode.isMonet) {
                    colorMode.toNonMonetMode()
                } else currentThemeMode
            }

            else -> currentThemeMode
        }

        repo.uiMode = mode
        repo.themeMode = newThemeMode
        _uiState.update { it.copy(uiMode = mode, themeMode = newThemeMode) }
    }

    fun setCheckModuleUpdate(enabled: Boolean) {
        repo.checkModuleUpdate = enabled
        _uiState.update { it.copy(checkModuleUpdate = enabled) }
    }

    fun setModulePreflashInspection(enabled: Boolean) {
        repo.modulePreflashInspection = enabled
        _uiState.update { it.copy(modulePreflashInspection = enabled) }
    }

    fun setThemeMode(mode: Int) {
        val currentUiMode = repo.uiMode
        val effectiveMode = if (currentUiMode != "material" && _uiState.value.miuixMonet) {
            mode + 3
        } else {
            mode
        }
        repo.themeMode = effectiveMode
        _uiState.update { it.copy(themeMode = effectiveMode) }
    }

    fun setColorMode(mode: ColorMode) {
        repo.themeMode = mode.value
        _uiState.update { it.copy(themeMode = mode.value) }
    }

    fun setMiuixPureBlack(enabled: Boolean) {
        repo.miuixPureBlack = enabled
        _uiState.update { it.copy(miuixPureBlack = enabled) }
    }

    fun setMiuixMonet(enabled: Boolean) {
        val currentThemeMode = repo.themeMode
        val colorMode = ColorMode.fromValue(currentThemeMode)
        val newThemeMode = if (enabled) {
            if (!colorMode.isMonet) colorMode.toMonetMode() else currentThemeMode
        } else {
            if (colorMode.isMonet) colorMode.toNonMonetMode() else currentThemeMode
        }
        repo.miuixMonet = enabled
        repo.themeMode = newThemeMode
        _uiState.update { it.copy(miuixMonet = enabled, themeMode = newThemeMode) }
    }

    fun setKeyColor(color: Int) {
        repo.keyColor = color
        _uiState.update { it.copy(keyColor = color) }
    }

    fun setColorStyle(style: String) {
        repo.colorStyle = style
        _uiState.update { it.copy(colorStyle = style) }
    }

    fun setColorSpec(spec: String) {
        repo.colorSpec = spec
        _uiState.update { it.copy(colorSpec = spec) }
    }

    fun setEnablePredictiveBack(enabled: Boolean) {
        repo.enablePredictiveBack = enabled
        _uiState.update { it.copy(enablePredictiveBack = enabled) }
    }

    fun setEnableSwipeDismiss(enabled: Boolean) {
        repo.enableSwipeDismiss = enabled
        _uiState.update { it.copy(enableSwipeDismiss = enabled) }
    }

    fun setPagerInterceptionMode(mode: Int) {
        repo.pagerInterceptionMode = mode
        val savedMode = repo.pagerInterceptionMode
        _uiState.update { it.copy(pagerInterceptionMode = savedMode) }
    }

    fun setEnableBlur(enabled: Boolean) {
        repo.enableBlur = enabled
        _uiState.update { it.copy(enableBlur = enabled) }
    }

    fun setEnableFloatingBottomBar(enabled: Boolean) {
        repo.enableFloatingBottomBar = enabled
        _uiState.update { it.copy(enableFloatingBottomBar = enabled) }
    }

    fun setEnableNavigationBadge(enabled: Boolean) {
        repo.enableNavigationBadge = enabled
        _uiState.update { it.copy(enableNavigationBadge = enabled) }
    }

    fun setPageScale(scale: Float) {
        repo.pageScale = scale
        _uiState.update { it.copy(pageScale = scale) }
    }

    fun setModuleDescriptionMaxLines(lines: Int) {
        repo.moduleDescriptionMaxLines = lines
        _uiState.update { it.copy(moduleDescriptionMaxLines = lines) }
    }

    fun setAppLanguage(tag: String) {
        repo.appLanguage = tag
        _uiState.update { it.copy(appLanguage = tag) }
    }

    fun setAlternateIcon(enabled: Boolean) {
        repo.alternateIcon = enabled
        _uiState.update { it.copy(alternateIcon = enabled) }
    }

    fun setSimpleMode(enabled: Boolean) {
        repo.simpleMode = enabled
        _uiState.update { it.copy(simpleMode = enabled) }
    }

    fun setHomeCardIcons(enabled: Boolean) {
        repo.homeCardIcons = enabled
        _uiState.update { it.copy(homeCardIcons = enabled) }
    }

    fun setProgressiveBlurRadius(radius: Float) {
        repo.progressiveBlurRadius = radius
        _uiState.update { it.copy(progressiveBlurRadius = repo.progressiveBlurRadius) }
    }

    fun backupAllowlist(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    // The kernel file is root-only; stage it through the
                    // root shell into app cache, then copy to the picked
                    // document. The staged copy is always removed.
                    val staged = File(ksuApp.cacheDir, "allowlist_backup.tmp")
                    try {
                        val copied = getRootShell().newJob()
                            .add("cp /data/adb/ksu/.allowlist ${staged.absolutePath} && chmod 600 ${staged.absolutePath}")
                            .exec().isSuccess
                        if (!copied || !staged.isFile) return@runCatching false
                        val out = ksuApp.contentResolver.openOutputStream(uri, "wt")
                            ?: return@runCatching false
                        out.use { sink -> staged.inputStream().use { it.copyTo(sink) } }
                        true
                    } finally {
                        staged.delete()
                    }
                }.getOrDefault(false)
            }
            Toast.makeText(
                ksuApp,
                if (ok) R.string.allowlist_backup_done else R.string.allowlist_backup_failed,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun restoreAllowlist(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    ksuApp.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        Natives.restoreAllowlistFromFd(pfd.fd, IntArray(1))
                    } ?: Natives.ALLOWLIST_RESTORE_INVALID_FILE
                }.getOrDefault(Natives.ALLOWLIST_RESTORE_IO_ERROR)
            }
            val message = when (result) {
                Natives.ALLOWLIST_RESTORE_SUCCESS -> R.string.allowlist_restore_done
                Natives.ALLOWLIST_RESTORE_INVALID_FILE -> R.string.allowlist_restore_invalid
                Natives.ALLOWLIST_RESTORE_UNSUPPORTED_VERSION -> R.string.allowlist_restore_unsupported
                else -> R.string.allowlist_restore_failed
            }
            Toast.makeText(ksuApp, message, Toast.LENGTH_LONG).show()
        }
    }

    fun addUmountPath(path: String, flags: Int) {
        val clean = path.trim()
        if (!clean.startsWith("/") || clean.any { it.isWhitespace() || it == '|' || it == '\'' }) {
            Toast.makeText(ksuApp, R.string.umount_invalid_path, Toast.LENGTH_LONG).show()
            return
        }
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                execKsud("kernel umount add '$clean' --flags $flags", true)
            }
            if (ok) {
                repo.umountPaths = repo.umountPaths.filterNot { it.substringBefore('|') == clean }
                    .toSet() + "$clean|$flags"
                _uiState.update { it.copy(umountPaths = repo.umountPaths.sorted()) }
            } else {
                Toast.makeText(ksuApp, R.string.umount_op_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun removeUmountPath(entry: String) {
        val path = entry.substringBefore('|')
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                execKsud("kernel umount del '$path'", true)
            }
            if (ok) {
                repo.umountPaths = repo.umountPaths - entry
                _uiState.update { it.copy(umountPaths = repo.umountPaths.sorted()) }
            } else {
                Toast.makeText(ksuApp, R.string.umount_op_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun wipeUmountPaths() {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                execKsud("kernel umount wipe", true)
            }
            if (ok) {
                repo.umountPaths = emptySet()
                _uiState.update { it.copy(umountPaths = emptyList()) }
            } else {
                Toast.makeText(ksuApp, R.string.umount_op_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun importCustomBackground(uri: Uri, focalX: Float = 0.5f, focalY: Float = 0.5f) {
        viewModelScope.launch {
            val firstImport = repo.customBackgroundVersion == 0L
            val accent = withContext(Dispatchers.IO) {
                if (CustomBackground.importImage(ksuApp, uri, focalX, focalY)) {
                    CustomBackground.extractAccentColor(ksuApp)
                } else {
                    null
                }
            }
            if (accent != null) {
                if (firstImport) {
                    // Concept look out of the box: mostly sharp image with a
                    // light overlay; frosted cards provide the glass feel.
                    // Replacing an image keeps the user's slider values.
                    repo.customBackgroundBlur = CustomBackground.DEFAULT_BLUR
                    repo.customBackgroundDim = CustomBackground.DEFAULT_DIM
                    repo.customBackgroundGlassOpacity = GLASS_OPACITY_DEFAULT
                }
                repo.customBackgroundAccent = accent
                // Timestamp doubles as a cache-busting version for the
                // background layer and the settings thumbnail.
                val version = System.currentTimeMillis()
                repo.customBackgroundVersion = version
                _uiState.update {
                    it.copy(
                        customBackgroundVersion = version,
                        customBackgroundBlur = repo.customBackgroundBlur,
                        customBackgroundDim = repo.customBackgroundDim,
                        customBackgroundGlassOpacity = repo.customBackgroundGlassOpacity,
                    )
                }
            } else {
                Toast.makeText(ksuApp, R.string.settings_background_import_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun removeCustomBackground() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { CustomBackground.remove(ksuApp) }
            repo.customBackgroundVersion = 0L
            repo.customBackgroundAccent = 0
            _uiState.update { it.copy(customBackgroundVersion = 0L) }
        }
    }

    fun setCustomBackgroundBlur(blur: Float) {
        val value = blur.coerceIn(0f, CustomBackground.MAX_BLUR)
        repo.customBackgroundBlur = value
        _uiState.update { it.copy(customBackgroundBlur = value) }
    }

    fun setCustomBackgroundDim(dim: Float) {
        val value = dim.coerceIn(0f, CustomBackground.MAX_DIM)
        repo.customBackgroundDim = value
        _uiState.update { it.copy(customBackgroundDim = value) }
    }

    fun setCustomBackgroundGlassOpacity(opacity: Float) {
        val value = opacity.coerceIn(GLASS_OPACITY_MIN, GLASS_OPACITY_MAX)
        repo.customBackgroundGlassOpacity = value
        _uiState.update { it.copy(customBackgroundGlassOpacity = value) }
    }

    fun setEnableWebDebugging(enabled: Boolean) {
        repo.enableWebDebugging = enabled
        _uiState.update { it.copy(enableWebDebugging = enabled) }
    }

    fun setSuCompatMode(mode: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            when (mode) {
                0 -> if (repo.setSuEnabled(true)) {
                    repo.execKsudFeatureSave()
                    repo.setSuCompatModePref(0)
                    _uiState.update { it.copy(suCompatMode = 0, isSuEnabled = true) }
                }

                1 -> if (repo.setSuEnabled(true)) {
                    repo.execKsudFeatureSave()
                    if (repo.setSuEnabled(false)) {
                        // "Disable until reboot" implies it should be enabled on next boot.
                        // We set the preference to 0 (Enabled) to match the persistent state.
                        repo.setSuCompatModePref(0)
                        _uiState.update { it.copy(suCompatMode = 1, isSuEnabled = false) }
                    }
                }

                2 -> if (repo.setSuEnabled(false)) {
                    repo.execKsudFeatureSave()
                    repo.setSuCompatModePref(2)
                    _uiState.update { it.copy(suCompatMode = 2, isSuEnabled = false) }
                }
            }
        }
    }

    fun setKernelUmountEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setKernelUmountEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isKernelUmountEnabled = enabled) }
            }
        }
    }

    fun setSelinuxHideEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val status = repo.setSelinuxHideEnabled(enabled)
            repo.execKsudFeatureSave()
            _uiState.update { it.copy(isSelinuxHideEnabled = enabled) }
            when (status) {
                0 -> {}
                -OsConstants.EAGAIN -> {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(ksuApp, R.string.settings_selinux_hide_reboot_required,
                            Toast.LENGTH_LONG).show()
                    }
                }
                else -> {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(ksuApp, ksuApp.getString(R.string.settings_selinux_hide_failed, status),
                            Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    fun setAutoJailbreak(enabled: Boolean) {
        repo.autoJailbreak = enabled
        _uiState.update { it.copy(autoJailbreak = enabled) }
    }

    fun setUseSoftReboot(enabled: Boolean) {
        repo.useSoftReboot = enabled
        _uiState.update { it.copy(useSoftReboot = enabled) }
    }

    fun setSulogEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setSulogEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isSulogEnabled = enabled) }
            }
        }
    }

    fun setShellSuAdbOnlyEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setShellSuAdbOnlyEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isShellSuAdbOnlyEnabled = enabled) }
            }
        }
    }

    fun setAdbRootEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setAdbRootEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isAdbRootEnabled = enabled) }
            }
        }
    }

    fun setBootHideEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setBootHideEnabled(enabled)) {
                _uiState.update { it.copy(isBootHideEnabled = enabled) }
                if (!enabled) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(ksuApp, R.string.settings_boot_hide_reboot_hint,
                            Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    fun setUtsViewEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setUtsViewEnabled(enabled)) {
                _uiState.update { it.copy(isUtsViewEnabled = enabled) }
            }
        }
    }

    fun setMountViewFilterEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setMountViewFilterEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isMountViewFilterEnabled = enabled) }
            }
        }
    }

    fun setDefaultUmountModules(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setDefaultUmountModules(enabled)) {
                _uiState.update { it.copy(isDefaultUmountModules = enabled) }
            }
        }
    }
}
