package xx.gusss.ksu.ui.screen.settings

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import android.app.Activity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import xx.gusss.ksu.ui.LocalUiMode
import xx.gusss.ksu.ui.UiMode
import xx.gusss.ksu.ui.navigation3.Navigator
import xx.gusss.ksu.ui.navigation3.Route
import xx.gusss.ksu.ui.viewmodel.HomeViewModel
import xx.gusss.ksu.ui.viewmodel.ModuleViewModel
import xx.gusss.ksu.ui.viewmodel.SettingsViewModel

@Composable
fun SettingPager(
    navigator: Navigator,
    bottomInnerPadding: Dp,
    isCurrentPage: Boolean = true,
) {
    val viewModel = viewModel<SettingsViewModel>()
    val activity = LocalContext.current as? Activity
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    pendingCropUri?.let { uri ->
        BackgroundCropDialog(
            uri = uri,
            onDismiss = { pendingCropUri = null },
            onApply = { focalX, focalY ->
                pendingCropUri = null
                viewModel.importCustomBackground(uri, focalX, focalY)
            }
        )
    }
    val settingsUiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Red update badges reuse the existing update-check state: the Home
    // manager check and the module update info synced in MainActivity.
    // Nothing new is fetched here, so a badge only shows for an update
    // those checks actually found.
    val homeUiState by viewModel<HomeViewModel>().uiState.collectAsStateWithLifecycle()
    val moduleUiState by viewModel<ModuleViewModel>().uiState.collectAsStateWithLifecycle()
    val uiState = settingsUiState.copy(
        managerUpdateAvailable = homeUiState.checkUpdateEnabled && homeUiState.hasUpdate,
        moduleUpdateCount = if (settingsUiState.checkModuleUpdate) {
            moduleUiState.updateInfo.count { it.value.downloadUrl.isNotBlank() }
        } else {
            0
        },
    )
    val latestIsCurrentPage by rememberUpdatedState(isCurrentPage)
    val initialResumeHandled = rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) {
            viewModel.refresh()
        }
    }

    LifecycleResumeEffect(Unit) {
        if (initialResumeHandled.value && latestIsCurrentPage) {
            viewModel.refresh()
        }
        initialResumeHandled.value = true
        onPauseOrDispose { }
    }

    val actions = SettingsScreenActions(
        onSetCheckUpdate = viewModel::setCheckUpdate,
        onSetCheckModuleUpdate = viewModel::setCheckModuleUpdate,
        onSetModulePreflashInspection = viewModel::setModulePreflashInspection,
        onOpenTheme = { navigator.push(Route.ColorPalette) },
        onSetUiModeIndex = { index ->
            viewModel.setUiMode(UiMode.entries.getOrElse(index) { UiMode.Material }.value)
        },
        onOpenProfileTemplate = { navigator.push(Route.AppProfileTemplate) },
        onOpenTuning = { navigator.push(Route.Tuning) },
        onSetSuCompatMode = viewModel::setSuCompatMode,
        onSetKernelUmountEnabled = viewModel::setKernelUmountEnabled,
        onSetSelinuxHideEnabled = viewModel::setSelinuxHideEnabled,
        onSetSulogEnabled = viewModel::setSulogEnabled,
        onSetAdbRootEnabled = viewModel::setAdbRootEnabled,
        onSetBootHideEnabled = viewModel::setBootHideEnabled,
        onSetUtsViewEnabled = viewModel::setUtsViewEnabled,
        onSetMountViewFilterEnabled = viewModel::setMountViewFilterEnabled,
        onSetShellSuAdbOnlyEnabled = viewModel::setShellSuAdbOnlyEnabled,
        onSetDefaultUmountModules = viewModel::setDefaultUmountModules,
        onSetEnableWebDebugging = viewModel::setEnableWebDebugging,
        onSetAutoJailbreak = viewModel::setAutoJailbreak,
        onSetUseSoftReboot = viewModel::setUseSoftReboot,
        onOpenAbout = { navigator.push(Route.About) },
        onImportCustomBackground = { uri -> pendingCropUri = uri },
        onRemoveCustomBackground = viewModel::removeCustomBackground,
        onSetCustomBackgroundBlur = viewModel::setCustomBackgroundBlur,
        onSetCustomBackgroundDim = viewModel::setCustomBackgroundDim,
        onSetCustomBackgroundGlassOpacity = viewModel::setCustomBackgroundGlassOpacity,
        onSetAppLanguage = { tag ->
            if (tag != uiState.appLanguage) {
                viewModel.setAppLanguage(tag)
                // Strings resolve from the wrapped base context, so the
                // activity must restart to pick the new language up.
                activity?.recreate()
            }
        },
        onSetAlternateIcon = viewModel::setAlternateIcon,
        onSetSimpleMode = viewModel::setSimpleMode,
        onSetHomeCardIcons = viewModel::setHomeCardIcons,
        onSetProgressiveBlurRadius = viewModel::setProgressiveBlurRadius,
        onBackupAllowlist = viewModel::backupAllowlist,
        onRestoreAllowlist = viewModel::restoreAllowlist,
        onAddUmountPath = viewModel::addUmountPath,
        onRemoveUmountPath = viewModel::removeUmountPath,
        onWipeUmountPaths = viewModel::wipeUmountPaths,
    )

    when (LocalUiMode.current) {
        UiMode.Miuix -> SettingPagerMiuix(uiState, actions, bottomInnerPadding)
        UiMode.Aurora -> SettingPagerMiuix(uiState, actions, bottomInnerPadding, aurora = true)
        UiMode.Material -> SettingPagerMaterial(uiState, actions, bottomInnerPadding)
    }
}
