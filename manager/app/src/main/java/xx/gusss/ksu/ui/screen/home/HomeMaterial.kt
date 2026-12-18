package xx.gusss.ksu.ui.screen.home

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import xx.gusss.ksu.KernelVersion
import xx.gusss.ksu.Natives
import xx.gusss.ksu.R
import xx.gusss.ksu.ui.component.WarningLevel
import xx.gusss.ksu.ui.component.dialog.rememberConfirmDialog
import xx.gusss.ksu.ui.component.material.ExpressiveScaffold
import xx.gusss.ksu.ui.component.material.SegmentedColumn
import xx.gusss.ksu.ui.component.material.SegmentedListItem
import xx.gusss.ksu.ui.component.material.TonalCard
import xx.gusss.ksu.ui.component.material.expressiveTopAppBarColors
import xx.gusss.ksu.ui.component.rebootlistpopup.RebootListPopup
import xx.gusss.ksu.ui.component.statustag.StatusTag
import xx.gusss.ksu.ui.theme.LocalGlassBackground
import xx.gusss.ksu.ui.util.BootStageStatus

@Composable
fun HomePagerMaterial(
    state: HomeUiState,
    actions: HomeActions,
    bottomInnerPadding: Dp,
    summary: HomeSummary? = null,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    ExpressiveScaffold(
        topBar = { TopBar(scrollBehavior = scrollBehavior) },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            if (state.checkUpdateEnabled) {
                UpdateCard(state = state, actions = actions)
            }
            // One boot-health card for both checks: #3722 boot-stage records take
            // priority, #3706 last-successful-boot fills in when stages look fine.
            val bootWarningMessage: String?
            val bootWarningLevel: WarningLevel
            when (val status = state.bootStageStatus) {
                is BootStageStatus.Incomplete -> {
                    bootWarningMessage = stringResource(
                        R.string.home_boot_stages_incomplete,
                        status.stages.joinToString(", ") { it.displayName },
                    )
                    bootWarningLevel = WarningLevel.Error
                }

                BootStageStatus.RecordsMissing -> {
                    bootWarningMessage = stringResource(R.string.home_boot_stage_records_missing)
                    bootWarningLevel = WarningLevel.Notice
                }

                BootStageStatus.Successful -> {
                    bootWarningMessage = if (state.showKsudWarning) {
                        stringResource(
                            if (state.isLateLoadMode) R.string.home_late_load_warning
                            else R.string.home_ksud_not_loaded_warning
                        )
                    } else {
                        null
                    }
                    bootWarningLevel = WarningLevel.Error
                }
            }
            if (bootWarningMessage != null) {
                WarningCard(
                    message = bootWarningMessage,
                    level = bootWarningLevel,
                    onClick = actions.onKsudWarningClick,
                )
            }
            if (state.showManagerPrBuildWarning) {
                WarningCard(stringResource(id = R.string.home_pr_build_warning), level = WarningLevel.Notice)
            } else if (state.showKernelPrBuildWarning) {
                WarningCard(stringResource(id = R.string.home_pr_kernel_warning), level = WarningLevel.Notice)
            }
            if (state.requiresNewKernel) {
                WarningCard(
                    stringResource(
                        id = if (state.canInstallKernelUpdate) R.string.require_kernel_version else R.string.require_kernel_version_gki
                    ),
                    onClick = if (state.canInstallKernelUpdate) actions.onInstallClick else null
                )
            }
            if (state.requiresNewManager) {
                WarningCard(
                    stringResource(
                        id = R.string.require_manager_version
                    )
                )
            }
            if (state.showLkmUpdate) {
                WarningCard(
                    message = stringResource(R.string.home_lkm_update_available),
                    level = WarningLevel.Notice,
                    onClick = actions.onInstallClick,
                )
            }
            // Limited-mode summary with the concrete UAPI numbers. It replaces
            // the plain root warning, which would only repeat its root line; the
            // requires-new-kernel/manager cards stay for their install action.
            val showLimitedMode = state.ksuVersion != null &&
                !(state.isManager && state.kernelUAPIVersion == Natives.managerUAPIVersion && state.isRootAvailable)
            if (showLimitedMode) {
                WarningCard(
                    stringResource(
                        id = R.string.home_limited_mode,
                        stringResource(if (state.isManager) R.string.home_limited_yes else R.string.home_limited_no),
                        stringResource(if (state.isRootAvailable) R.string.home_limited_yes else R.string.home_limited_no),
                        // Null only when not the manager, which the card condition excludes.
                        state.kernelUAPIVersion ?: 0,
                        Natives.managerUAPIVersion
                    )
                )
            }
            if (state.showRootWarning && !showLimitedMode) {
                WarningCard(stringResource(id = R.string.grant_root_failed))
            }
            StatusCard(
                state = state,
                actions = actions,
            )
            val showPendingRebootDialog = rememberPendingRebootDialog(state.pendingReboot)
            if (state.pendingReboot.isNotEmpty()) {
                WarningCard(
                    message = stringResource(id = R.string.pending_reboot_card_title, state.pendingReboot.size),
                    level = WarningLevel.Notice,
                    onClick = showPendingRebootDialog
                )
            }
            // Concept summary cards sit right under the Working card:
            // status and warnings keep priority at the top, counts follow
            // before the info card.
            if (summary != null) {
                SummaryCards(summary = summary, actions = actions)
            }
            InfoCard(
                systemInfo = state.systemInfo,
                simpleMode = state.simpleMode,
                showIcons = state.homeCardIcons
            )
            if (!state.simpleMode) {
                SupportLinks(onOpenUrl = actions.onOpenUrl)
            }
            Spacer(
                Modifier.height(
                    bottomInnerPadding
                )
            )
        }
    }
}

@Composable
private fun UpdateCard(
    state: HomeUiState,
    actions: HomeActions,
) {
    val newVersion = state.latestVersionInfo
    val title = stringResource(id = R.string.module_changelog)
    val updateText = stringResource(id = R.string.module_update)

    AnimatedVisibility(
        visible = state.hasUpdate,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val updateDialog = rememberConfirmDialog(onConfirm = { actions.onOpenUrl(newVersion.downloadUrl) })
        WarningCard(
            message = stringResource(id = R.string.new_version_available, newVersion.versionCode),
            level = WarningLevel.Notice
        ) {
            if (newVersion.changelog.isEmpty()) {
                actions.onOpenUrl(newVersion.downloadUrl)
            } else {
                updateDialog.showConfirm(
                    title = title,
                    content = newVersion.changelog,
                    markdown = true,
                    confirm = updateText
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    LargeFlexibleTopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        actions = { RebootListPopup() },
        colors = expressiveTopAppBarColors(),
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        scrollBehavior = scrollBehavior
    )
}

@Composable
private fun StatusCard(
    state: HomeUiState,
    actions: HomeActions,
) {
    val ksuActive = state.ksuVersion != null
    val notInstalled = !ksuActive && state.kernelVersion.isGKI()
    val glassBackground = LocalGlassBackground.current
    // Over a custom background the Working header is frosted glass like
    // the rest, not a solid accent fill; the status icon keeps the
    // accent color. Without a background it keeps the normal tonal fill.
    val containerColor = when {
        glassBackground && ksuActive -> MaterialTheme.colorScheme.surfaceContainer
        ksuActive -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = if (glassBackground && ksuActive) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.contentColorFor(containerColor)
    }
    val statusIcon = when {
        ksuActive -> Icons.Rounded.CheckCircle
        notInstalled -> Icons.Rounded.Warning
        else -> Icons.Rounded.Block
    }
    val statusTitle = when {
        ksuActive -> "${stringResource(R.string.home_working)} 🍉"
        notInstalled -> stringResource(R.string.home_not_installed)
        else -> stringResource(R.string.home_unsupported)
    }
    val workingMode = if (ksuActive) {
        when (state.lkmMode) {
            null -> if (Build.SUPPORTED_64_BIT_ABIS.isEmpty()) "32-BIT" else "LEGACY"
            true -> "LKM"
            else -> "GKI"
        }
    } else {
        ""
    }
    val selinuxDisplay = when (state.systemInfo.selinuxStatus) {
        "Enforcing" -> stringResource(R.string.selinux_status_enforcing)
        "Permissive" -> stringResource(R.string.selinux_status_permissive)
        "Disabled" -> stringResource(R.string.selinux_status_disabled)
        else -> stringResource(R.string.selinux_status_unknown)
    }
    val statusSummary = when {
        ksuActive -> listOf(
            stringResource(
                R.string.home_working_version,
                "${state.ksuVersion}-${state.kernelUAPIVersion}"
            ),
            workingMode,
            "SELinux $selinuxDisplay",
        ).filter { it.isNotEmpty() }.joinToString(" · ")
        notInstalled -> stringResource(R.string.home_click_to_install)
        else -> stringResource(R.string.home_unsupported_reason)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(28.dp),
        border = if (glassBackground) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        } else {
            null
        },
        onClick = {
            if (!state.isLateLoadMode) {
                actions.onInstallClick()
            }
        }
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (ksuActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    statusIcon,
                    contentDescription = statusTitle,
                    modifier = Modifier.size(40.dp),
                    tint = if (ksuActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                if (ksuActive) Color(0xFF30D158)
                                else MaterialTheme.colorScheme.error
                            )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = statusSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.75f),
                )
                if (state.showCustomLkmBadge ||
                    (ksuActive && (state.isSafeMode || state.isLateLoadMode))
                ) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (ksuActive && state.isSafeMode) {
                            StatusTag(
                                label = stringResource(id = R.string.safe_mode),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                backgroundColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        }
                        if (ksuActive && state.isLateLoadMode) {
                            StatusTag(
                                label = stringResource(id = R.string.jailbreak_mode),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                backgroundColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        }
                        if (state.showCustomLkmBadge) {
                            StatusTag(
                                label = stringResource(R.string.home_lkm_custom),
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                            )
                        }
                    }
                }
            }
            if (notInstalled && state.isSELinuxPermissive) {
                Button(
                    onClick = actions.onJailbreakClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.home_jailbreak))
                }
            } else if (!state.isLateLoadMode) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.6f),
                )
            }
        }
    }
}

@Composable
private fun SummaryCards(
    summary: HomeSummary,
    actions: HomeActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        SummaryCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.Shield,
            label = stringResource(R.string.superuser),
            count = summary.superuserCount,
            onClick = actions.onSuperuserClick,
        )
        SummaryCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.Extension,
            label = stringResource(R.string.home_summary_modules),
            count = summary.moduleCount,
            onClick = actions.onModulesClick,
        )
    }
}

@Composable
private fun SummaryCard(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WarningCard(
    message: String,
    level: WarningLevel = WarningLevel.Error,
    onClick: (() -> Unit)? = null
) {
    val containerColor = when (level) {
        WarningLevel.Error -> MaterialTheme.colorScheme.errorContainer
        WarningLevel.Notice -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val content = @Composable {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.contentColorFor(containerColor)
            )
        }
    }
    if (onClick != null) {
        TonalCard(containerColor = containerColor, onClick = onClick, content = content)
    } else {
        TonalCard(containerColor = containerColor, content = content)
    }
}

@Composable
private fun SupportLinks(
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val learnMoreUrl = stringResource(R.string.home_learn_kernelsu_url)

    SegmentedColumn(
        modifier = modifier.fillMaxWidth(),
        insetGrouped = true,
        content = listOf(
            {
                SegmentedListItem(
                    onClick = { onOpenUrl("https://patreon.com/weishu") },
                    headlineContent = { Text(stringResource(R.string.home_support_title)) },
                    supportingContent = { Text(stringResource(R.string.home_support_content)) },
                    leadingContent = {
                        Icon(Icons.Filled.VolunteerActivism, stringResource(R.string.home_support_title))
                    },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                )
            },
            {
                SegmentedListItem(
                    onClick = { onOpenUrl(learnMoreUrl) },
                    headlineContent = { Text(stringResource(R.string.home_learn_kernelsu)) },
                    supportingContent = { Text(stringResource(R.string.home_click_to_learn_kernelsu)) },
                    leadingContent = {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, stringResource(R.string.home_learn_kernelsu))
                    },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                )
            },
        )
    )
}

@Composable
private fun InfoCard(
    systemInfo: SystemInfo,
    modifier: Modifier = Modifier,
    simpleMode: Boolean = false,
    showIcons: Boolean = true,
) {
    @Composable
    fun InfoCardItem(
        icon: ImageVector,
        label: String,
        content: String,
        modifier: Modifier = Modifier,
    ) {
        SegmentedListItem(
            modifier = modifier,
            headlineContent = { Text(text = label, style = MaterialTheme.typography.bodyLarge) },
            leadingContent = if (showIcons) {
                { Icon(imageVector = icon, contentDescription = label) }
            } else {
                null
            },
            supportingContent = {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
    }

    val selinuxDisplay = when (systemInfo.selinuxStatus) {
        "Enforcing" -> stringResource(R.string.selinux_status_enforcing)
        "Permissive" -> stringResource(R.string.selinux_status_permissive)
        "Disabled" -> stringResource(R.string.selinux_status_disabled)
        else -> stringResource(R.string.selinux_status_unknown)
    }
    val seccompDisplay = when (systemInfo.seccompStatus) {
        -1 -> stringResource(R.string.seccomp_status_not_supported)
        0 -> stringResource(R.string.seccomp_status_disabled)
        1 -> stringResource(R.string.seccomp_status_strict)
        2 -> stringResource(R.string.seccomp_status_filter)
        else -> stringResource(R.string.seccomp_status_unknown)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        SegmentedColumn(
            modifier = Modifier.fillMaxWidth(),
            insetGrouped = true,
            content = listOf(
                {
                    InfoCardItem(
                        icon = Icons.Filled.Tag,
                        label = stringResource(R.string.home_manager_version),
                        content = systemInfo.managerVersion,
                    )
                },
                {
                    InfoCardItem(
                        icon = Icons.Filled.DeveloperBoard,
                        label = stringResource(R.string.home_kernel),
                        content = systemInfo.kernelVersion,
                    )
                },
                {
                    InfoCardItem(
                        icon = Icons.Filled.Smartphone,
                        label = stringResource(R.string.home_device_model),
                        content = systemInfo.deviceModel,
                    )
                },
                {
                    InfoCardItem(
                        icon = Icons.Filled.Fingerprint,
                        label = stringResource(R.string.home_fingerprint),
                        content = systemInfo.fingerprint,
                    )
                },
            )
        )
        SegmentedColumn(
            modifier = Modifier.fillMaxWidth(),
            insetGrouped = true,
            content = buildList {
                add {
                    InfoCardItem(
                        icon = Icons.Filled.Security,
                        label = stringResource(R.string.home_selinux_status),
                        content = selinuxDisplay,
                    )
                }
                add {
                    InfoCardItem(
                        icon = Icons.Filled.FilterList,
                        label = stringResource(R.string.home_seccomp_status),
                        content = seccompDisplay,
                    )
                }
                if (!simpleMode) {
                    if (systemInfo.androidVersion.isNotEmpty()) {
                        add {
                            InfoCardItem(
                                icon = Icons.Filled.Smartphone,
                                label = stringResource(R.string.home_android_version),
                                content = systemInfo.androidVersion,
                            )
                        }
                    }
                    if (systemInfo.hookType.isNotEmpty()) {
                        add {
                            InfoCardItem(
                                icon = Icons.Filled.DeveloperBoard,
                                label = stringResource(R.string.home_hook_type),
                                content = systemInfo.hookType,
                            )
                        }
                    }
                    if (systemInfo.zygisk.isNotEmpty()) {
                        add {
                            InfoCardItem(
                                icon = Icons.Filled.Extension,
                                label = stringResource(R.string.home_zygisk),
                                content = systemInfo.zygisk,
                            )
                        }
                    }
                    if (systemInfo.metamodule.isNotEmpty()) {
                        add {
                            InfoCardItem(
                                icon = Icons.Filled.Extension,
                                label = stringResource(R.string.home_metamodule),
                                content = systemInfo.metamodule,
                            )
                        }
                    }
                    if (systemInfo.susfs.isNotEmpty()) {
                        add {
                            InfoCardItem(
                                icon = Icons.Filled.Security,
                                label = stringResource(R.string.home_susfs),
                                content = systemInfo.susfs,
                            )
                        }
                    }
                }
            }
        )
    }
}

@Preview(name = "Activated")
@Composable
private fun StatusCardActivatedPreview() {
    StatusCard(
        state = previewHomeScreenState(ksuVersion = 12345, lkmMode = true),
        actions = HomeActions({}, {})
    )
}

@Preview(name = "Not Activated")
@Composable
private fun StatusCardNotActivatedPreview() {
    StatusCard(state = previewHomeScreenState(ksuVersion = null, lkmMode = null), actions = HomeActions({}, {}))
}

@Preview(name = "Permissive")
@Composable
private fun StatusCardPermissivePreview() {
    StatusCard(
        state = previewHomeScreenState(ksuVersion = null, lkmMode = null, selinuxStatus = "Permissive"),
        actions = HomeActions({}, {})
    )
}

@Preview(name = "Jailbreak")
@Composable
private fun StatusCardJailbreakPreview() {
    StatusCard(
        state = previewHomeScreenState(ksuVersion = 12345, lkmMode = true, isLateLoadMode = true),
        actions = HomeActions({}, {})
    )
}

private val previewSystemInfo = SystemInfo(
    kernelVersion = "6.1.0-android14-0-g123456789000-ab12345678",
    managerVersion = "3.0.0 (30000)",
    deviceModel = "Google Pixel 6 Pro",
    fingerprint = "google/raven/raven:14/AP1A.240305.019:user/release-keys",
    selinuxStatus = "Enforcing",
    seccompStatus = 2
)

private val previewUriHandler = object : UriHandler {
    override fun openUri(uri: String) {}
}

@Composable
private fun HomeScreenPreviewContent(
    ksuVersion: Int?,
    lkmMode: Boolean?,
    isSafeMode: Boolean = false,
    isLateLoadMode: Boolean = false,
    selinuxStatus: String = "Enforcing",
) {
    CompositionLocalProvider(LocalUriHandler provides previewUriHandler) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val actions = HomeActions({}, {})
            StatusCard(
                state = previewHomeScreenState(
                    ksuVersion = ksuVersion,
                    lkmMode = lkmMode,
                    isSafeMode = isSafeMode,
                    isLateLoadMode = isLateLoadMode,
                    selinuxStatus = selinuxStatus,
                ),
                actions = actions
            )
            InfoCard(previewSystemInfo.copy(selinuxStatus = selinuxStatus))
            SupportLinks(onOpenUrl = {})
        }
    }
}

@Preview(name = "Home Activated", showBackground = true)
@Composable
private fun HomeScreenActivatedPreview() {
    HomeScreenPreviewContent(ksuVersion = 12345, lkmMode = true)
}

@Preview(name = "Home Not Activated", showBackground = true)
@Composable
private fun HomeScreenNotActivatedPreview() {
    HomeScreenPreviewContent(ksuVersion = null, lkmMode = null)
}

@Preview(name = "Home Permissive", showBackground = true)
@Composable
private fun HomeScreenPermissivePreview() {
    HomeScreenPreviewContent(ksuVersion = null, lkmMode = null, selinuxStatus = "Permissive")
}

@Preview(name = "Home Jailbreak", showBackground = true)
@Composable
private fun HomeScreenJailbreakPreview() {
    HomeScreenPreviewContent(ksuVersion = 12345, lkmMode = true, isLateLoadMode = true)
}

private fun previewHomeScreenState(
    ksuVersion: Int?,
    lkmMode: Boolean?,
    isSafeMode: Boolean = false,
    isLateLoadMode: Boolean = false,
    selinuxStatus: String = "Enforcing",
) = HomeUiState(
    kernelVersion = KernelVersion(6, 1, 0),
    ksuVersion = ksuVersion,
    lkmMode = lkmMode,
    isLkmBundled = lkmMode == true,
    isManager = true,
    isManagerPrBuild = false,
    isKernelPrBuild = false,
    requiresNewKernel = false,
    requiresNewManager = false,
    isRootAvailable = ksuVersion != null,
    isSafeMode = isSafeMode,
    isLateLoadMode = isLateLoadMode,
    checkUpdateEnabled = false,
    latestVersionInfo = xx.gusss.ksu.ui.util.module.LatestVersionInfo(),
    currentManagerVersionCode = 10000,
    systemInfo = previewSystemInfo.copy(selinuxStatus = selinuxStatus),
    kernelUAPIVersion = 1,
    managerUAPIVersion = 1,
)
