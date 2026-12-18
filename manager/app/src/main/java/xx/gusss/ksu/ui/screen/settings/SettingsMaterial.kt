package xx.gusss.ksu.ui.screen.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Adb
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import xx.gusss.ksu.ui.component.material.ExpressiveScaffold
import xx.gusss.ksu.ui.component.material.IosSlider
import xx.gusss.ksu.ui.component.material.SegmentedColumn
import xx.gusss.ksu.ui.component.material.SegmentedDropdownItem
import xx.gusss.ksu.ui.component.material.SegmentedItemContainer
import xx.gusss.ksu.ui.component.material.SegmentedListItem
import xx.gusss.ksu.ui.component.material.SegmentedSwitchItem
import xx.gusss.ksu.ui.component.material.SendLogBottomSheet
import xx.gusss.ksu.ui.component.material.SnackBarHost
import xx.gusss.ksu.ui.component.material.expressiveTopAppBarColors
import xx.gusss.ksu.ui.component.uninstalldialog.UninstallDialog
import xx.gusss.ksu.ui.theme.GLASS_OPACITY_MAX
import xx.gusss.ksu.ui.theme.GLASS_OPACITY_MIN

/**
 * @author weishu
 * @date 2023/1/1.
 */
@Composable
fun SettingPagerMaterial(
    uiState: SettingsUiState,
    actions: SettingsScreenActions,
    bottomInnerPadding: Dp,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val snackBarHost = remember { SnackbarHostState() }
    val pickBackground = rememberCustomBackgroundPicker(actions.onImportCustomBackground)
    val (backupAllowlist, restoreAllowlist) = rememberAllowlistLaunchers(actions)
    var showUmountAdd by rememberSaveable { mutableStateOf(false) }
    if (showUmountAdd) {
        UmountAddDialog(
            onDismiss = { showUmountAdd = false },
            onAdd = actions.onAddUmountPath
        )
    }
    val showUninstallDialog = rememberSaveable { mutableStateOf(false) }
    var showBottomSheet by remember { mutableStateOf(false) }

    UninstallDialog(
        show = showUninstallDialog.value,
        onDismissRequest = { showUninstallDialog.value = false },
        restoreOnly = uiState.isLateLoadMode
    )

    ExpressiveScaffold(
        topBar = {
            TopBar(scrollBehavior = scrollBehavior)
        },
        snackbarHost = { SnackBarHost(hostState = snackBarHost, modifier = Modifier.padding(bottom = bottomInnerPadding)) },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
        ) {
            KsuIsValid {
                SegmentedColumn(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    insetGrouped = true,
                    content = listOf(
                        {
                            SegmentedSwitchItem(
                                icon = Icons.Filled.SystemUpdate,
                                title = stringResource(id = R.string.settings_check_update),
                                summary = stringResource(id = R.string.settings_check_update_summary),
                                checked = uiState.checkUpdate,
                                badgeCount = if (uiState.managerUpdateAvailable) 1 else 0,
                                onCheckedChange = actions.onSetCheckUpdate
                            )
                        },
                        {
                            SegmentedSwitchItem(
                                icon = Icons.Filled.SystemUpdateAlt,
                                title = stringResource(id = R.string.settings_module_check_update),
                                summary = stringResource(id = R.string.settings_check_update_summary),
                                checked = uiState.checkModuleUpdate,
                                badgeCount = uiState.moduleUpdateCount,
                                onCheckedChange = actions.onSetCheckModuleUpdate
                            )
                        },
                        {
                            SegmentedSwitchItem(
                                icon = Icons.Filled.Security,
                                title = stringResource(R.string.settings_module_preflash),
                                summary = stringResource(R.string.settings_module_preflash_summary),
                                checked = uiState.modulePreflashInspection,
                                onCheckedChange = actions.onSetModulePreflashInspection
                            )
                        }
                    )
                )
            }

            SegmentedColumn(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                insetGrouped = true,
                content = buildList {
                    add {
                        SegmentedDropdownItem(
                            icon = Icons.Filled.DisplaySettings,
                            title = stringResource(id = R.string.settings_ui_mode),
                            summary = stringResource(id = R.string.settings_ui_mode_summary),
                            items = listOf(UiMode.Miuix.name, UiMode.Material.name, stringResource(id = R.string.settings_ui_mode_aurora)),
                            selectedIndex = UiMode.fromValue(uiState.uiMode).ordinal,
                            onItemSelected = actions.onSetUiModeIndex
                        )
                    }
                    add {
                        SegmentedListItem(
                            onClick = actions.onOpenTheme,
                            headlineContent = { Text(stringResource(id = R.string.settings_theme)) },
                            supportingContent = { Text(stringResource(id = R.string.settings_theme_summary)) },
                            leadingContent = { Icon(Icons.Filled.Palette, stringResource(id = R.string.settings_theme)) },
                            trailingContent = {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    null
                                )
                            }
                        )
                    }
                }
            )

            SegmentedColumn(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                insetGrouped = true,
                content = listOf(
                    {
                        SegmentedDropdownItem(
                            icon = Icons.Filled.Language,
                            title = stringResource(id = R.string.settings_language),
                            summary = stringResource(id = R.string.settings_language_summary),
                            items = APP_LANGUAGE_OPTIONS.map { stringResource(id = it.second) },
                            selectedIndex = appLanguageIndex(uiState.appLanguage),
                            onItemSelected = { actions.onSetAppLanguage(APP_LANGUAGE_OPTIONS[it].first) }
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            icon = Icons.Filled.Apps,
                            title = stringResource(id = R.string.settings_alternate_icon),
                            summary = stringResource(id = R.string.settings_alternate_icon_summary),
                            checked = uiState.alternateIcon,
                            onCheckedChange = actions.onSetAlternateIcon
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            icon = Icons.Filled.Tune,
                            title = stringResource(id = R.string.settings_simple_mode),
                            summary = stringResource(id = R.string.settings_simple_mode_summary),
                            checked = uiState.simpleMode,
                            onCheckedChange = actions.onSetSimpleMode
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            icon = Icons.Filled.Home,
                            title = stringResource(id = R.string.settings_home_card_icons),
                            summary = stringResource(id = R.string.settings_home_card_icons_summary),
                            checked = uiState.homeCardIcons,
                            onCheckedChange = actions.onSetHomeCardIcons
                        )
                    },
                    {
                        var radiusValue by remember(uiState.progressiveBlurRadius) {
                            mutableFloatStateOf(uiState.progressiveBlurRadius)
                        }
                        SegmentedItemContainer {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.BlurOn, stringResource(id = R.string.settings_progressive_blur_radius))
                                    Text(
                                        text = stringResource(id = R.string.settings_progressive_blur_radius),
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f).padding(start = 12.dp)
                                    )
                                    Text(
                                        text = "${radiusValue.toInt()}dp",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IosSlider(
                                    value = radiusValue,
                                    onValueChange = {
                                        radiusValue = it
                                        actions.onSetProgressiveBlurRadius(it)
                                    },
                                    onValueChangeFinished = {
                                        actions.onSetProgressiveBlurRadius(radiusValue)
                                    },
                                    valueRange = 0f..50f,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                )
            )

            SegmentedColumn(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                insetGrouped = true,
                content = buildList {
                    add {
                        SegmentedListItem(
                            onClick = pickBackground,
                            headlineContent = { Text(stringResource(id = R.string.settings_background)) },
                            supportingContent = {
                                Text(
                                    stringResource(
                                        id = if (uiState.customBackgroundVersion != 0L) {
                                            R.string.settings_background_change
                                        } else {
                                            R.string.settings_background_summary
                                        }
                                    )
                                )
                            },
                            leadingContent = {
                                if (uiState.customBackgroundVersion != 0L) {
                                    CustomBackgroundThumbnail(
                                        version = uiState.customBackgroundVersion,
                                        modifier = Modifier.size(48.dp),
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Wallpaper,
                                        stringResource(id = R.string.settings_background)
                                    )
                                }
                            },
                            trailingContent = {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    null
                                )
                            }
                        )
                    }
                    if (uiState.customBackgroundVersion != 0L) {
                        add {
                            var blurValue by remember(uiState.customBackgroundBlur) {
                                mutableFloatStateOf(uiState.customBackgroundBlur)
                            }
                            SegmentedItemContainer {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.settings_background_blur),
                                            style = MaterialTheme.typography.bodyLarge,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${(blurValue / CustomBackground.MAX_BLUR * 100).toInt()}%",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IosSlider(
                                        value = blurValue,
                                        onValueChange = {
                                            blurValue = it
                                            actions.onSetCustomBackgroundBlur(it)
                                        },
                                        onValueChangeFinished = {
                                            actions.onSetCustomBackgroundBlur(blurValue)
                                        },
                                        valueRange = 0f..CustomBackground.MAX_BLUR,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        add {
                            var dimValue by remember(uiState.customBackgroundDim) {
                                mutableFloatStateOf(uiState.customBackgroundDim)
                            }
                            SegmentedItemContainer {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.settings_background_dim),
                                            style = MaterialTheme.typography.bodyLarge,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${(dimValue * 100).toInt()}%",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IosSlider(
                                        value = dimValue,
                                        onValueChange = {
                                            dimValue = it
                                            actions.onSetCustomBackgroundDim(it)
                                        },
                                        onValueChangeFinished = {
                                            actions.onSetCustomBackgroundDim(dimValue)
                                        },
                                        valueRange = 0f..CustomBackground.MAX_DIM,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        add {
                            var glassValue by remember(uiState.customBackgroundGlassOpacity) {
                                mutableFloatStateOf(uiState.customBackgroundGlassOpacity)
                            }
                            SegmentedItemContainer {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.settings_background_glass_opacity),
                                            style = MaterialTheme.typography.bodyLarge,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${(glassValue * 100).toInt()}%",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IosSlider(
                                        value = glassValue,
                                        onValueChange = {
                                            glassValue = it
                                            actions.onSetCustomBackgroundGlassOpacity(it)
                                        },
                                        onValueChangeFinished = {
                                            actions.onSetCustomBackgroundGlassOpacity(glassValue)
                                        },
                                        valueRange = GLASS_OPACITY_MIN..GLASS_OPACITY_MAX,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        add {
                            SegmentedListItem(
                                onClick = actions.onRemoveCustomBackground,
                                headlineContent = {
                                    Text(stringResource(id = R.string.settings_background_remove))
                                },
                                leadingContent = {
                                    Icon(
                                        Icons.Filled.Delete,
                                        stringResource(id = R.string.settings_background_remove)
                                    )
                                }
                            )
                        }
                    }
                }
            )

            KsuIsValid {
                SegmentedColumn(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    insetGrouped = true,
                    content = buildList {
                        add {
                            SegmentedListItem(
                                onClick = backupAllowlist,
                                headlineContent = { Text(stringResource(id = R.string.settings_allowlist_backup)) },
                                supportingContent = { Text(stringResource(id = R.string.settings_allowlist_backup_summary)) },
                                leadingContent = { Icon(Icons.Filled.Backup, stringResource(id = R.string.settings_allowlist_backup)) }
                            )
                        }
                        add {
                            SegmentedListItem(
                                onClick = restoreAllowlist,
                                headlineContent = { Text(stringResource(id = R.string.settings_allowlist_restore)) },
                                supportingContent = { Text(stringResource(id = R.string.settings_allowlist_restore_summary)) },
                                leadingContent = { Icon(Icons.Filled.Restore, stringResource(id = R.string.settings_allowlist_restore)) }
                            )
                        }
                        add {
                            SegmentedListItem(
                                onClick = { showUmountAdd = true },
                                headlineContent = { Text(stringResource(id = R.string.umount_add_path)) },
                                supportingContent = {
                                    Text(
                                        if (uiState.umountPaths.isEmpty()) {
                                            stringResource(id = R.string.umount_no_paths)
                                        } else {
                                            stringResource(id = R.string.umount_path_manager_summary)
                                        }
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.LayersClear, stringResource(id = R.string.umount_path_manager)) }
                            )
                        }
                        uiState.umountPaths.forEach { entry ->
                            add {
                                SegmentedListItem(
                                    onClick = { actions.onRemoveUmountPath(entry) },
                                    headlineContent = { Text(entry.substringBefore('|')) },
                                    supportingContent = {
                                        Text("${stringResource(id = R.string.umount_flags)}: ${entry.substringAfter('|', "0")}")
                                    },
                                    leadingContent = {
                                        Icon(Icons.Filled.Delete, stringResource(id = R.string.umount_add_path))
                                    }
                                )
                            }
                        }
                        if (uiState.umountPaths.isNotEmpty()) {
                            add {
                                SegmentedListItem(
                                    onClick = actions.onWipeUmountPaths,
                                    headlineContent = { Text(stringResource(id = R.string.umount_wipe)) },
                                    leadingContent = { Icon(Icons.Filled.Delete, stringResource(id = R.string.umount_wipe)) }
                                )
                            }
                        }
                    }
                )
            }

            val profileTemplate = stringResource(id = R.string.settings_profile_template)
            KsuIsValid {
                SegmentedColumn(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    insetGrouped = true,
                    content = listOf({
                        SegmentedListItem(
                            onClick = actions.onOpenProfileTemplate,
                            headlineContent = { Text(profileTemplate) },
                            supportingContent = { Text(stringResource(id = R.string.settings_profile_template_summary)) },
                            leadingContent = { Icon(Icons.Filled.Description, profileTemplate) },
                            trailingContent = {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    null
                                )
                            }
                        )
                    }, {
                        SegmentedListItem(
                            onClick = actions.onOpenTuning,
                            headlineContent = { Text(stringResource(id = R.string.tuning_title)) },
                            supportingContent = { Text(stringResource(id = R.string.tuning_settings_summary)) },
                            leadingContent = {
                                Icon(
                                    Icons.Filled.Tune,
                                    stringResource(id = R.string.tuning_title)
                                )
                            },
                            trailingContent = {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    null
                                )
                            }
                        )
                    })
                )
            }

            KsuIsValid {
                val suCompatModeItems = listOf(
                    stringResource(id = R.string.settings_mode_enable_by_default),
                    stringResource(id = R.string.settings_mode_disable_until_reboot),
                    stringResource(id = R.string.settings_mode_disable_always),
                )

                SegmentedColumn(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    insetGrouped = true,
                    content = listOf(
                        {
                            val suSummary = when (uiState.suCompatStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_sucompat_summary)
                            }
                            SegmentedDropdownItem(
                                icon = Icons.Filled.AdminPanelSettings,
                                title = stringResource(id = R.string.settings_sucompat),
                                summary = suSummary,
                                items = suCompatModeItems,
                                enabled = uiState.suCompatStatus == "supported",
                                selectedIndex = uiState.suCompatMode,
                                onItemSelected = actions.onSetSuCompatMode
                            )
                        },
                        {
                            val umountSummary = when (uiState.kernelUmountStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_kernel_umount_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.LayersClear,
                                title = stringResource(id = R.string.settings_kernel_umount),
                                summary = umountSummary,
                                enabled = uiState.kernelUmountStatus == "supported",
                                checked = uiState.isKernelUmountEnabled,
                                onCheckedChange = actions.onSetKernelUmountEnabled
                            )
                        },
                        {
                            val selinuxHideSummary = when (uiState.selinuxHideStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_selinux_hide_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.Security,
                                title = stringResource(id = R.string.settings_selinux_hide),
                                summary = selinuxHideSummary,
                                enabled = uiState.selinuxHideStatus == "supported",
                                checked = uiState.isSelinuxHideEnabled,
                                onCheckedChange = actions.onSetSelinuxHideEnabled
                            )
                        },
                        {
                            val sulogSummary = when (uiState.sulogStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_sulog_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.AutoMirrored.Filled.Article,
                                title = stringResource(id = R.string.settings_sulog),
                                summary = sulogSummary,
                                enabled = uiState.sulogStatus == "supported",
                                checked = uiState.isSulogEnabled,
                                onCheckedChange = actions.onSetSulogEnabled
                            )
                        },
                        {
                            val adbRootSummary = when (uiState.adbRootStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_adb_root_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.Adb,
                                title = stringResource(id = R.string.settings_adb_root),
                                summary = adbRootSummary,
                                enabled = uiState.adbRootStatus == "supported",
                                checked = uiState.isAdbRootEnabled,
                                onCheckedChange = actions.onSetAdbRootEnabled
                            )
                        },
                        {
                            SegmentedSwitchItem(
                                icon = Icons.Filled.PhonelinkLock,
                                title = stringResource(id = R.string.settings_boot_hide),
                                summary = stringResource(id = R.string.settings_boot_hide_summary),
                                // Shells out to ksud; unavailable in limited mode.
                                enabled = Natives.isFullFeatured(),
                                checked = uiState.isBootHideEnabled,
                                onCheckedChange = actions.onSetBootHideEnabled
                            )
                        },
                        {
                            SegmentedSwitchItem(
                                icon = Icons.Filled.Terminal,
                                title = stringResource(id = R.string.settings_uts_view),
                                summary = stringResource(id = R.string.settings_uts_view_summary),
                                enabled = Natives.isFullFeatured(),
                                checked = uiState.isUtsViewEnabled,
                                onCheckedChange = actions.onSetUtsViewEnabled
                            )
                        },
                        {
                            val mountViewFilterSummary = when (uiState.mountViewFilterStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_mount_view_filter_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.VisibilityOff,
                                title = stringResource(id = R.string.settings_mount_view_filter),
                                summary = mountViewFilterSummary,
                                enabled = uiState.mountViewFilterStatus == "supported",
                                checked = uiState.isMountViewFilterEnabled,
                                onCheckedChange = actions.onSetMountViewFilterEnabled
                            )
                        },
                        {
                            val shellSuAdbOnlySummary = when (uiState.shellSuAdbOnlyStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_shell_su_adb_only_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.VerifiedUser,
                                title = stringResource(id = R.string.settings_shell_su_adb_only),
                                summary = shellSuAdbOnlySummary,
                                enabled = uiState.shellSuAdbOnlyStatus == "supported",
                                checked = uiState.isShellSuAdbOnlyEnabled,
                                onCheckedChange = actions.onSetShellSuAdbOnlyEnabled
                            )
                        },
                        {
                            SegmentedSwitchItem(
                                icon = Icons.Filled.RestartAlt,
                                title = stringResource(id = R.string.settings_soft_reboot),
                                summary = stringResource(id = R.string.settings_soft_reboot_summary),
                                enabled = !uiState.isLateLoadMode,
                                checked = uiState.isLateLoadMode || uiState.useSoftReboot,
                                onCheckedChange = actions.onSetUseSoftReboot
                            )
                        },
                    )
                )

                SegmentedColumn(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    insetGrouped = true,
                    content = listOf(
                        {
                            SegmentedSwitchItem(
                                icon = Icons.AutoMirrored.Filled.Rule,
                                title = stringResource(id = R.string.settings_umount_modules_default),
                                summary = stringResource(id = R.string.settings_umount_modules_default_summary),
                                enabled = Natives.isFullFeatured(),
                                checked = uiState.isDefaultUmountModules,
                                onCheckedChange = actions.onSetDefaultUmountModules
                            )
                        },
                        {
                            SegmentedSwitchItem(
                                icon = Icons.Filled.DeveloperMode,
                                title = stringResource(id = R.string.enable_web_debugging),
                                summary = stringResource(id = R.string.enable_web_debugging_summary),
                                checked = uiState.enableWebDebugging,
                                onCheckedChange = actions.onSetEnableWebDebugging
                            )
                        },
                        {
                            SegmentedSwitchItem(
                                icon = Icons.Filled.FlashOn,
                                title = stringResource(id = R.string.settings_auto_jailbreak),
                                summary = stringResource(id = R.string.settings_auto_jailbreak_summary),
                                enabled = uiState.isLateLoadMode,
                                checked = uiState.autoJailbreak,
                                onCheckedChange = actions.onSetAutoJailbreak
                            )
                        }
                    )
                )
            }

            if (uiState.isLkmMode || uiState.isLateLoadMode) {
                SegmentedColumn(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    insetGrouped = true,
                    content = listOf(
                        {
                            val uninstall = stringResource(id = R.string.settings_uninstall)
                            SegmentedListItem(
                                onClick = { showUninstallDialog.value = true },
                                headlineContent = { Text(uninstall) },
                                leadingContent = { Icon(Icons.Filled.Delete, uninstall) }
                            )
                        }
                    )
                )
            }

            SegmentedColumn(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                insetGrouped = true,
                content = listOf(
                    {
                        SegmentedListItem(
                            onClick = { showBottomSheet = true },
                            headlineContent = { Text(stringResource(id = R.string.send_log)) },
                            leadingContent = {
                                Icon(
                                    Icons.Filled.BugReport,
                                    stringResource(id = R.string.send_log)
                                )
                            },
                        )
                    },
                    {
                        SegmentedListItem(
                            onClick = actions.onOpenAbout,
                            headlineContent = { Text(stringResource(id = R.string.about)) },
                            leadingContent = {
                                Icon(
                                    Icons.Filled.Info,
                                    stringResource(id = R.string.about)
                                )
                            },
                        )
                    }
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (showBottomSheet) {
                SendLogBottomSheet(
                    onDismiss = { showBottomSheet = false },
                    snackbarHostState = snackBarHost,
                )
            }
            Spacer(modifier = Modifier.height(bottomInnerPadding))
        }
    }
}

@Composable
private fun TopBar(
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    LargeFlexibleTopAppBar(
        title = { Text(stringResource(R.string.settings)) },
        colors = expressiveTopAppBarColors(),
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        scrollBehavior = scrollBehavior
    )
}
