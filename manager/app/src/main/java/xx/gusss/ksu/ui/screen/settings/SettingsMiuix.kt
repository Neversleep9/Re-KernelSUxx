package xx.gusss.ksu.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import xx.gusss.ksu.Natives
import xx.gusss.ksu.R
import xx.gusss.ksu.ui.UiMode
import xx.gusss.ksu.ui.component.KsuIsValid
import xx.gusss.ksu.ui.component.background.CustomBackground
import xx.gusss.ksu.ui.component.background.CustomBackgroundThumbnail
import xx.gusss.ksu.ui.component.background.rememberCustomBackgroundPicker
import xx.gusss.ksu.ui.component.bottombar.LocalRailCenterObstructionStart
import xx.gusss.ksu.ui.component.bottombar.LocalRailTitleAlpha
import xx.gusss.ksu.ui.component.bottombar.miuixPageHorizontalInsets
import xx.gusss.ksu.ui.component.bottombar.miuixPageTopBarInsets
import xx.gusss.ksu.ui.component.dialog.rememberLoadingDialog
import xx.gusss.ksu.ui.component.miuix.SendLogDialog
import xx.gusss.ksu.ui.component.uninstalldialog.UninstallDialog
import xx.gusss.ksu.ui.theme.GLASS_OPACITY_MAX
import xx.gusss.ksu.ui.theme.GLASS_OPACITY_MIN
import xx.gusss.ksu.ui.theme.LocalEnableBlur
import xx.gusss.ksu.ui.util.LocalPageBackdrop
import xx.gusss.ksu.ui.util.overScrollTopAppBar
import xx.gusss.ksu.ui.util.rememberBlurBackdrop
import xx.gusss.ksu.ui.util.shouldShowSplitPane
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * @author weishu
 * @date 2023/1/1.
 */
@Composable
fun SettingPagerMiuix(
    uiState: SettingsUiState,
    actions: SettingsScreenActions,
    bottomInnerPadding: Dp,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val loadingDialog = rememberLoadingDialog()
    val showUninstallDialog = rememberSaveable { mutableStateOf(false) }
    val showSendLogDialog = rememberSaveable { mutableStateOf(false) }
    val pickBackground = rememberCustomBackgroundPicker(actions.onImportCustomBackground)

    Scaffold(
        topBar = {
            GlassTopAppBar(
                expandable = !shouldShowSplitPane(),
                titleAlpha = LocalRailTitleAlpha.current,
                centerObstructionStart = LocalRailCenterObstructionStart.current(),
                contentModifier = Modifier.miuixPageTopBarInsets(),
                defaultWindowInsetsPadding = false,
                backdrop = backdrop,
                progressiveBlur = true,
                title = stringResource(R.string.settings),
                scrollBehavior = scrollBehavior
            )
        },
        popupHost = { },
        contentWindowInsets = miuixPageHorizontalInsets(),
    ) { innerPadding ->
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            LazyColumn(
                modifier = Modifier
                    .focusRestorer()
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollTopAppBar(scrollBehavior)
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .padding(horizontal = 12.dp),
                contentPadding = innerPadding,
                overscrollEffect = null,
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                    ) {
                        Box {
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_check_update),
                                summary = stringResource(id = R.string.settings_check_update_summary),
                                checked = uiState.checkUpdate,
                                onCheckedChange = actions.onSetCheckUpdate
                            )
                            if (uiState.managerUpdateAvailable) {
                                UpdateCountBadgeMiuix(
                                    count = 1,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 68.dp),
                                )
                            }
                        }
                        KsuIsValid {
                            InsetDivider()
                            Box {
                                SwitchPreference(
                                    title = stringResource(id = R.string.settings_module_check_update),
                                    summary = stringResource(id = R.string.settings_check_update_summary),
                                    checked = uiState.checkModuleUpdate,
                                    onCheckedChange = actions.onSetCheckModuleUpdate
                                )
                                if (uiState.moduleUpdateCount > 0) {
                                    UpdateCountBadgeMiuix(
                                        count = uiState.moduleUpdateCount,
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = 68.dp),
                                    )
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                    ) {
                        GlassDropdownPreference(
                            backdrop = LocalPageBackdrop.current,
                            title = stringResource(id = R.string.settings_ui_mode),
                            summary = stringResource(id = R.string.settings_ui_mode_summary),
                            items = UiMode.entries.map { it.name },
                            selectedIndex = if (uiState.uiMode == UiMode.Material.value) 1 else 0,
                            onSelectedIndexChange = actions.onSetUiModeIndex
                        )
                        InsetDivider()
                        ArrowPreference(
                            title = stringResource(id = R.string.settings_theme),
                            summary = stringResource(id = R.string.settings_theme_summary),
                            onClick = actions.onOpenTheme
                        )
                    }

                    Card(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                    ) {
                        ArrowPreference(
                            title = stringResource(id = R.string.settings_background),
                            summary = stringResource(
                                id = if (uiState.customBackgroundVersion != 0L) {
                                    R.string.settings_background_change
                                } else {
                                    R.string.settings_background_summary
                                }
                            ),
                            startAction = {
                                if (uiState.customBackgroundVersion != 0L) {
                                    CustomBackgroundThumbnail(
                                        version = uiState.customBackgroundVersion,
                                        modifier = Modifier
                                            .padding(end = 10.dp)
                                            .size(48.dp),
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Wallpaper,
                                        modifier = Modifier.padding(end = 6.dp),
                                        contentDescription = stringResource(id = R.string.settings_background),
                                        tint = colorScheme.onBackground
                                    )
                                }
                            },
                            onClick = pickBackground
                        )
                        if (uiState.customBackgroundVersion != 0L) {
                            var blurValue by remember(uiState.customBackgroundBlur) {
                                mutableFloatStateOf(uiState.customBackgroundBlur)
                            }
                            InsetDivider()
                            BasicComponent(
                                title = stringResource(id = R.string.settings_background_blur),
                                endActions = {
                                    Text(
                                        text = "${(blurValue / CustomBackground.MAX_BLUR * 100).toInt()}%",
                                        color = colorScheme.onSurfaceVariantActions,
                                    )
                                },
                                bottomAction = {
                                    Slider(
                                        value = blurValue,
                                        onValueChange = {
                                            blurValue = it
                                            actions.onSetCustomBackgroundBlur(it)
                                        },
                                        onValueChangeFinished = {
                                            actions.onSetCustomBackgroundBlur(blurValue)
                                        },
                                        valueRange = 0f..CustomBackground.MAX_BLUR,
                                        hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                    )
                                },
                            )
                            var dimValue by remember(uiState.customBackgroundDim) {
                                mutableFloatStateOf(uiState.customBackgroundDim)
                            }
                            InsetDivider()
                            BasicComponent(
                                title = stringResource(id = R.string.settings_background_dim),
                                endActions = {
                                    Text(
                                        text = "${(dimValue * 100).toInt()}%",
                                        color = colorScheme.onSurfaceVariantActions,
                                    )
                                },
                                bottomAction = {
                                    Slider(
                                        value = dimValue,
                                        onValueChange = {
                                            dimValue = it
                                            actions.onSetCustomBackgroundDim(it)
                                        },
                                        onValueChangeFinished = {
                                            actions.onSetCustomBackgroundDim(dimValue)
                                        },
                                        valueRange = 0f..CustomBackground.MAX_DIM,
                                        hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                    )
                                },
                            )
                            var glassValue by remember(uiState.customBackgroundGlassOpacity) {
                                mutableFloatStateOf(uiState.customBackgroundGlassOpacity)
                            }
                            InsetDivider()
                            BasicComponent(
                                title = stringResource(id = R.string.settings_background_glass_opacity),
                                endActions = {
                                    Text(
                                        text = "${(glassValue * 100).toInt()}%",
                                        color = colorScheme.onSurfaceVariantActions,
                                    )
                                },
                                bottomAction = {
                                    Slider(
                                        value = glassValue,
                                        onValueChange = {
                                            glassValue = it
                                            actions.onSetCustomBackgroundGlassOpacity(it)
                                        },
                                        onValueChangeFinished = {
                                            actions.onSetCustomBackgroundGlassOpacity(glassValue)
                                        },
                                        valueRange = GLASS_OPACITY_MIN..GLASS_OPACITY_MAX,
                                        hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                    )
                                },
                            )
                            InsetDivider()
                            ArrowPreference(
                                title = stringResource(id = R.string.settings_background_remove),
                                onClick = actions.onRemoveCustomBackground
                            )
                        }
                    }

                    KsuIsValid {
                        Card(
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .fillMaxWidth(),
                        ) {
                            val profileTemplate = stringResource(id = R.string.settings_profile_template)
                            ArrowPreference(
                                title = profileTemplate,
                                summary = stringResource(id = R.string.settings_profile_template_summary),
                                onClick = actions.onOpenProfileTemplate
                            )
                        }
                    }

                    KsuIsValid {
                        Card(
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .fillMaxWidth(),
                        ) {
                            val suCompatModeItems = listOf(
                                stringResource(id = R.string.settings_mode_enable_by_default),
                                stringResource(id = R.string.settings_mode_disable_until_reboot),
                                stringResource(id = R.string.settings_mode_disable_always),
                            )

                            val suSummary = when (uiState.suCompatStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_sucompat_summary)
                            }
                            GlassDropdownPreference(
                                backdrop = LocalPageBackdrop.current,
                                title = stringResource(id = R.string.settings_sucompat),
                                summary = suSummary,
                                items = suCompatModeItems,
                                enabled = uiState.suCompatStatus == "supported",
                                selectedIndex = uiState.suCompatMode,
                                onSelectedIndexChange = actions.onSetSuCompatMode
                            )

                            val umountSummary = when (uiState.kernelUmountStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_kernel_umount_summary)
                            }
                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_kernel_umount),
                                summary = umountSummary,
                                enabled = uiState.kernelUmountStatus == "supported",
                                checked = uiState.isKernelUmountEnabled,
                                onCheckedChange = actions.onSetKernelUmountEnabled
                            )

                            val selinuxHideSummary = when (uiState.selinuxHideStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_selinux_hide_summary)
                            }
                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_selinux_hide),
                                summary = selinuxHideSummary,
                                enabled = uiState.selinuxHideStatus == "supported",
                                checked = uiState.isSelinuxHideEnabled,
                                onCheckedChange = actions.onSetSelinuxHideEnabled
                            )

                            val sulogSummary = when (uiState.sulogStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_sulog_summary)
                            }
                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_sulog),
                                summary = sulogSummary,
                                enabled = uiState.sulogStatus == "supported",
                                checked = uiState.isSulogEnabled,
                                onCheckedChange = actions.onSetSulogEnabled
                            )

                            val adbRootSummary = when (uiState.adbRootStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_adb_root_summary)
                            }
                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_adb_root),
                                summary = adbRootSummary,
                                enabled = uiState.adbRootStatus == "supported",
                                checked = uiState.isAdbRootEnabled,
                                onCheckedChange = actions.onSetAdbRootEnabled
                            )

                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_boot_hide),
                                summary = stringResource(id = R.string.settings_boot_hide_summary),
                                startAction = {
                                    Icon(
                                        Icons.Rounded.PhonelinkLock,
                                        modifier = Modifier.padding(end = 6.dp),
                                        contentDescription = stringResource(id = R.string.settings_boot_hide),
                                        tint = colorScheme.onBackground
                                    )
                                },
                                // Shells out to ksud; unavailable in limited mode.
                                enabled = Natives.isFullFeatured(),
                                checked = uiState.isBootHideEnabled,
                                onCheckedChange = actions.onSetBootHideEnabled
                            )

                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_uts_view),
                                summary = stringResource(id = R.string.settings_uts_view_summary),
                                startAction = {
                                    Icon(
                                        Icons.Rounded.Terminal,
                                        modifier = Modifier.padding(end = 6.dp),
                                        contentDescription = stringResource(id = R.string.settings_uts_view),
                                        tint = colorScheme.onBackground
                                    )
                                },
                                enabled = Natives.isFullFeatured(),
                                checked = uiState.isUtsViewEnabled,
                                onCheckedChange = actions.onSetUtsViewEnabled
                            )

                            val mountViewFilterSummary = when (uiState.mountViewFilterStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_mount_view_filter_summary)
                            }
                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_mount_view_filter),
                                summary = mountViewFilterSummary,
                                startAction = {
                                    Icon(
                                        Icons.Rounded.VisibilityOff,
                                        modifier = Modifier.padding(end = 6.dp),
                                        contentDescription = stringResource(id = R.string.settings_mount_view_filter),
                                        tint = if (uiState.mountViewFilterStatus == "supported") colorScheme.onBackground else colorScheme.disabledOnSecondaryVariant
                                    )
                                },
                                enabled = uiState.mountViewFilterStatus == "supported",
                                checked = uiState.isMountViewFilterEnabled,
                                onCheckedChange = actions.onSetMountViewFilterEnabled
                            )

                            val shellSuAdbOnlySummary = when (uiState.shellSuAdbOnlyStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_shell_su_adb_only_summary)
                            }
                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_shell_su_adb_only),
                                summary = shellSuAdbOnlySummary,
                                enabled = uiState.shellSuAdbOnlyStatus == "supported",
                                checked = uiState.isShellSuAdbOnlyEnabled,
                                onCheckedChange = actions.onSetShellSuAdbOnlyEnabled
                            )
                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_soft_reboot),
                                summary = stringResource(id = R.string.settings_soft_reboot_summary),
                                enabled = !uiState.isLateLoadMode,
                                checked = uiState.isLateLoadMode || uiState.useSoftReboot,
                                onCheckedChange = actions.onSetUseSoftReboot
                            )
                        }

                        Card(
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .fillMaxWidth(),
                        ) {
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_umount_modules_default),
                                summary = stringResource(id = R.string.settings_umount_modules_default_summary),
                                enabled = Natives.isFullFeatured(),
                                checked = uiState.isDefaultUmountModules,
                                onCheckedChange = actions.onSetDefaultUmountModules
                            )

                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.enable_web_debugging),
                                summary = stringResource(id = R.string.enable_web_debugging_summary),
                                checked = uiState.enableWebDebugging,
                                onCheckedChange = actions.onSetEnableWebDebugging
                            )
                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_auto_jailbreak),
                                summary = stringResource(id = R.string.settings_auto_jailbreak_summary),
                                enabled = uiState.isLateLoadMode,
                                checked = uiState.autoJailbreak,
                                onCheckedChange = actions.onSetAutoJailbreak
                            )
                        }
                    }

                    if (uiState.isLkmMode || uiState.isLateLoadMode) {
                        Card(
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .fillMaxWidth(),
                        ) {
                            val uninstall = stringResource(id = R.string.settings_uninstall)
                            ArrowPreference(
                                title = uninstall,
                                onClick = { showUninstallDialog.value = true },
                            )
                            UninstallDialog(
                                show = showUninstallDialog.value,
                                onDismissRequest = { showUninstallDialog.value = false },
                                restoreOnly = uiState.isLateLoadMode
                            )
                        }
                    }

                    Card(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .fillMaxWidth(),
                    ) {
                        ArrowPreference(
                            title = stringResource(id = R.string.send_log),
                            onClick = { showSendLogDialog.value = true },
                        )
                        SendLogDialog(
                            show = showSendLogDialog.value,
                            onDismissRequest = { showSendLogDialog.value = false },
                            loadingDialog = loadingDialog
                        )
                        InsetDivider()
                        val about = stringResource(id = R.string.about)
                        ArrowPreference(
                            title = about,
                            onClick = actions.onOpenAbout,
                        )
                    }
                    Spacer(Modifier.height(bottomInnerPadding))
                }
            }
        }
    }
}

/** Indented hairline between rows of an inset grouped card. */
@Composable
private fun InsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        thickness = 0.5.dp,
        color = colorScheme.outline.copy(alpha = 0.5f),
    )
}

/** Red iOS-style count badge, for example for an available update. */
@Composable
private fun UpdateCountBadgeMiuix(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = 22.dp)
            .background(Color(0xFFFF3B30), CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = count.toString(),
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 16.sp,
        )
    }
}
