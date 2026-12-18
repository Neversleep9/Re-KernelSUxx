package xx.gusss.ksu.ui.screen.settings

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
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
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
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
    aurora: Boolean = false,
) {
    // Aurora root shows only the banner and category cards; entries
    // appear after a category is opened. Null means the root page.
    var auroraCategory by rememberSaveable { mutableStateOf<String?>(null) }
    fun showCategory(category: String) = !aurora || auroraCategory == category
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val loadingDialog = rememberLoadingDialog()
    val showUninstallDialog = rememberSaveable { mutableStateOf(false) }
    val showSendLogDialog = rememberSaveable { mutableStateOf(false) }
    val pickBackground = rememberCustomBackgroundPicker(actions.onImportCustomBackground)
    val (backupAllowlist, restoreAllowlist) = rememberAllowlistLaunchers(actions)
    var showUmountAdd by rememberSaveable { mutableStateOf(false) }
    if (showUmountAdd) {
        UmountAddDialog(
            onDismiss = { showUmountAdd = false },
            onAdd = actions.onAddUmountPath
        )
    }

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
                    if (aurora) {
                        AuroraSettingsHeader(
                            selected = auroraCategory,
                            onSelect = { auroraCategory = it },
                        )
                    }
                    if (showCategory("modules")) {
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
                            InsetDivider()
                            SwitchPreference(
                                title = stringResource(R.string.settings_module_preflash),
                                summary = stringResource(R.string.settings_module_preflash_summary),
                                startAction = {
                                    Icon(
                                        Icons.Rounded.Shield,
                                        modifier = Modifier.padding(end = 6.dp),
                                        contentDescription = stringResource(R.string.settings_module_preflash),
                                        tint = colorScheme.onBackground
                                    )
                                },
                                checked = uiState.modulePreflashInspection,
                                onCheckedChange = actions.onSetModulePreflashInspection
                            )
                        }
                    }

                    }
                    if (showCategory("appearance")) {
                    Card(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                    ) {
                        GlassDropdownPreference(
                            backdrop = LocalPageBackdrop.current,
                            title = stringResource(id = R.string.settings_ui_mode),
                            summary = stringResource(id = R.string.settings_ui_mode_summary),
                            items = listOf(UiMode.Miuix.name, UiMode.Material.name, stringResource(id = R.string.settings_ui_mode_aurora)),
                            selectedIndex = UiMode.fromValue(uiState.uiMode).ordinal,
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
                        GlassDropdownPreference(
                            backdrop = LocalPageBackdrop.current,
                            title = stringResource(id = R.string.settings_language),
                            summary = stringResource(id = R.string.settings_language_summary),
                            items = APP_LANGUAGE_OPTIONS.map { stringResource(id = it.second) },
                            selectedIndex = appLanguageIndex(uiState.appLanguage),
                            onSelectedIndexChange = { actions.onSetAppLanguage(APP_LANGUAGE_OPTIONS[it].first) }
                        )
                        InsetDivider()
                        SwitchPreference(
                            title = stringResource(id = R.string.settings_alternate_icon),
                            summary = stringResource(id = R.string.settings_alternate_icon_summary),
                            checked = uiState.alternateIcon,
                            onCheckedChange = actions.onSetAlternateIcon
                        )
                        InsetDivider()
                        SwitchPreference(
                            title = stringResource(id = R.string.settings_simple_mode),
                            summary = stringResource(id = R.string.settings_simple_mode_summary),
                            checked = uiState.simpleMode,
                            onCheckedChange = actions.onSetSimpleMode
                        )
                        InsetDivider()
                        SwitchPreference(
                            title = stringResource(id = R.string.settings_home_card_icons),
                            summary = stringResource(id = R.string.settings_home_card_icons_summary),
                            checked = uiState.homeCardIcons,
                            onCheckedChange = actions.onSetHomeCardIcons
                        )
                        InsetDivider()
                        var radiusValue by remember(uiState.progressiveBlurRadius) {
                            mutableFloatStateOf(uiState.progressiveBlurRadius)
                        }
                        BasicComponent(
                            title = stringResource(id = R.string.settings_progressive_blur_radius),
                            endActions = {
                                Text(
                                    text = "${radiusValue.toInt()}dp",
                                    color = colorScheme.onSurfaceVariantActions,
                                )
                            },
                            bottomAction = {
                                Slider(
                                    value = radiusValue,
                                    onValueChange = {
                                        radiusValue = it
                                        actions.onSetProgressiveBlurRadius(it)
                                    },
                                    onValueChangeFinished = {
                                        actions.onSetProgressiveBlurRadius(radiusValue)
                                    },
                                    valueRange = 0f..50f,
                                    hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                )
                            },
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

                    }
                    if (showCategory("security")) {
                    KsuIsValid {
                        Card(
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .fillMaxWidth(),
                        ) {
                            ArrowPreference(
                                title = stringResource(id = R.string.settings_allowlist_backup),
                                summary = stringResource(id = R.string.settings_allowlist_backup_summary),
                                onClick = backupAllowlist
                            )
                            InsetDivider()
                            ArrowPreference(
                                title = stringResource(id = R.string.settings_allowlist_restore),
                                summary = stringResource(id = R.string.settings_allowlist_restore_summary),
                                onClick = restoreAllowlist
                            )
                            InsetDivider()
                            ArrowPreference(
                                title = stringResource(id = R.string.umount_add_path),
                                summary = if (uiState.umountPaths.isEmpty()) {
                                    stringResource(id = R.string.umount_no_paths)
                                } else {
                                    stringResource(id = R.string.umount_path_manager_summary)
                                },
                                onClick = { showUmountAdd = true }
                            )
                            uiState.umountPaths.forEach { entry ->
                                InsetDivider()
                                ArrowPreference(
                                    title = entry.substringBefore('|'),
                                    summary = "${stringResource(id = R.string.umount_flags)}: ${entry.substringAfter('|', "0")}",
                                    onClick = { actions.onRemoveUmountPath(entry) }
                                )
                            }
                            if (uiState.umountPaths.isNotEmpty()) {
                                InsetDivider()
                                ArrowPreference(
                                    title = stringResource(id = R.string.umount_wipe),
                                    onClick = actions.onWipeUmountPaths
                                )
                            }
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
                            InsetDivider()
                            ArrowPreference(
                                title = stringResource(id = R.string.tuning_title),
                                summary = stringResource(id = R.string.tuning_settings_summary),
                                startAction = {
                                    Icon(
                                        Icons.Rounded.Tune,
                                        modifier = Modifier.padding(end = 6.dp),
                                        contentDescription = stringResource(id = R.string.tuning_title),
                                        tint = colorScheme.onBackground
                                    )
                                },
                                onClick = actions.onOpenTuning
                            )
                        }
                    }

                    }
                    KsuIsValid {
                        if (showCategory("security")) {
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

                        }
                        if (showCategory("modules")) {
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
                    }

                    if (showCategory("backup")) {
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
                    }
                    Spacer(Modifier.height(bottomInnerPadding))
                }
            }
        }
    }
}

private data class AuroraCategory(
    val key: String,
    val titleRes: Int,
    val summaryRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val iconColor: Color,
)

/** Aurora banner and two-column category cards over the existing entries. */
@Composable
private fun AuroraSettingsHeader(
    selected: String?,
    onSelect: (String) -> Unit,
) {
    Card(
        modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_ui_mode_aurora),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = listOf(Build.MANUFACTURER, Build.MODEL)
                    .filter { it.isNotBlank() }
                    .joinToString(" "),
                fontSize = 15.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    val categories = listOf(
        AuroraCategory(
            "appearance",
            R.string.settings_category_appearance,
            R.string.settings_category_appearance_summary,
            Icons.Rounded.Palette,
            Color(0xFFBF5AF2),
        ),
        AuroraCategory(
            "security",
            R.string.settings_category_security,
            R.string.settings_category_security_summary,
            Icons.Rounded.Shield,
            Color(0xFF30D158),
        ),
        AuroraCategory(
            "modules",
            R.string.settings_category_modules,
            R.string.settings_category_modules_summary,
            Icons.Rounded.Extension,
            Color(0xFF0A84FF),
        ),
        AuroraCategory(
            "backup",
            R.string.settings_category_backup,
            R.string.settings_category_backup_summary,
            Icons.Rounded.Backup,
            Color(0xFFFF9F0A),
        ),
    )
    categories.chunked(2).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            row.forEach { category ->
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (category.key == selected) {
                                Modifier.border(
                                    1.5.dp,
                                    colorScheme.primary,
                                    RoundedCornerShape(16.dp),
                                )
                            } else {
                                Modifier
                            }
                        ),
                    onClick = { onSelect(category.key) },
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(min = 104.dp)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(category.iconColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = stringResource(category.titleRes),
                                    modifier = Modifier.size(23.dp),
                                    tint = Color.White,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(category.titleRes),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(category.summaryRes),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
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
