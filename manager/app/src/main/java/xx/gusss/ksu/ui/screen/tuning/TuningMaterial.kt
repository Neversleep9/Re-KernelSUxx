package xx.gusss.ksu.ui.screen.tuning

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import xx.gusss.ksu.R
import xx.gusss.ksu.ui.component.material.ExpressiveScaffold
import xx.gusss.ksu.ui.component.material.SegmentedColumn
import xx.gusss.ksu.ui.component.material.SegmentedDropdownItem
import xx.gusss.ksu.ui.component.material.SegmentedItemContainer
import xx.gusss.ksu.ui.component.material.SegmentedSwitchItem
import xx.gusss.ksu.ui.component.material.TonalCard
import xx.gusss.ksu.ui.component.material.TopBarBackButton
import xx.gusss.ksu.ui.component.material.expressiveTopAppBarColors
import xx.gusss.ksu.ui.viewmodel.TuningUiState
import kotlin.math.roundToInt
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Box

@Composable
fun TuningScreenMaterial(
    state: TuningUiState,
    actions: TuningActions,
    bottomInnerPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()

    // No containerColor: ExpressiveScaffold stays transparent over a custom
    // background so the glass cards keep showing it.
    ExpressiveScaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(stringResource(R.string.tuning_title), fontWeight = FontWeight.SemiBold)
                },
                navigationIcon = {
                    if (showBackButton) TopBarBackButton(onClick = actions.onBack)
                },
                colors = expressiveTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                start = innerPadding.calculateStartPadding(layoutDirection),
                end = innerPadding.calculateEndPadding(layoutDirection),
                bottom = maxOf(
                    bottomInnerPadding,
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ) + 24.dp,
            ),
        ) {
            state.errorMessage?.let { msg ->
                item {
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            // ---- PERSISTENCE ----
            item {
                SegmentedColumn(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 13.dp),
                ) {
                    item {
                        SegmentedSwitchItem(
                            icon = Icons.Filled.Save,
                            title = stringResource(R.string.tuning_persist_title),
                            summary = stringResource(
                                if (state.persist) R.string.tuning_persist_summary_on
                                else R.string.tuning_persist_summary_off
                            ),
                            checked = state.persist,
                            enabled = true,
                            onCheckedChange = actions.onSetPersist,
                        )
                    }
                    item {
                        SegmentedSwitchItem(
                            icon = Icons.Filled.Lock,
                            title = stringResource(R.string.tuning_persist_dangerous_title),
                            summary = stringResource(
                                if (state.persistDangerous) R.string.tuning_persist_dangerous_summary_on
                                else R.string.tuning_persist_dangerous_summary_off
                            ),
                            checked = state.persistDangerous,
                            enabled = state.persist,
                            onCheckedChange = { actions.onSetPersistDangerous(it, false) },
                        )
                    }
                }
            }

            // ---- THERMALS ----
            item { SectionHeader(stringResource(R.string.tuning_section_thermals)) }
            item {
                SegmentedColumn(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                ) {
                    item {
                        val thermalName = state.profiles.firstOrNull { it.index == state.thermalCurrent }?.name
                        val summary = when {
                            !state.thermalSupported -> stringResource(R.string.tuning_unsupported)
                            state.profiles.isEmpty() -> stringResource(R.string.tuning_profiles_unavailable)
                            thermalName == null -> stringResource(R.string.tuning_profiles_unavailable)
                            else -> stringResource(
                                R.string.tuning_thermal_current,
                                "${state.thermalCurrent} ($thermalName)",
                            )
                        }
                        SegmentedDropdownItem(
                            icon = Icons.Filled.Thermostat,
                            title = stringResource(R.string.tuning_thermal_profile),
                            summary = summary,
                            items = state.profiles.map { it.name },
                            enabled = state.thermalSupported && state.profiles.isNotEmpty(),
                            selectedIndex = state.profiles
                                .indexOfFirst { it.index == state.thermalIndex }
                                .coerceAtLeast(0),
                            onItemSelected = { pos ->
                                state.profiles.getOrNull(pos)?.let { actions.onSelectThermal(it.index, false) }
                            },
                        )
                    }
                    item {
                        SegmentedItemContainer {
                            PerAppThermalEntry(
                                count = state.thermalApps.size,
                                onClick = actions.onOpenThermalApps,
                            )
                        }
                    }
                    if (state.chargeCurrentSupported) {
                        item {
                            val tenths = (state.chargeCurrent / 100_000L).toInt()
                            val currentLabel = "${tenths / 10}.${tenths % 10} A"
                            SegmentedSwitchItem(
                                icon = Icons.Filled.Bolt,
                                title = stringResource(R.string.tuning_charge_current_title),
                                summary = stringResource(R.string.tuning_thermal_current, currentLabel),
                                checked = state.chargeWritable,
                                enabled = true,
                                onCheckedChange = actions.onSetChargeWritable,
                            )
                        }
                        if (state.chargeWritable) {
                            item {
                                val minTenths = 10   // 1.0A
                                // Slider stops at the ksud cap (device default,
                                // 5 A hard cap when unreadable), never above it.
                                val capTenths = (state.chargeCurrentCap / 100_000L).toInt()
                                val maxTenths = capTenths.coerceIn(minTenths, 100)
                                val currentTenths = (state.chargeCurrent / 100_000L).toInt()
                                    .coerceIn(minTenths, maxTenths)

                                SegmentedItemContainer {
                                    IntSliderItem(
                                        icon = Icons.Filled.Bolt,
                                        title = "Max Charging Current",
                                        value = currentTenths,
                                        range = minTenths..maxTenths,
                                        step = 5,
                                        formatter = { v -> "${v / 10}.${v % 10} A" },
                                        onValueChange = { v ->
                                            actions.onSetChargeCurrent(v * 100_000L)
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (state.chargeCurrentSupported && state.chargeCurrentCap > 0L) {
                        item {
                            SegmentedItemContainer {
                                TuningNotice(
                                    stringResource(
                                        R.string.tuning_charge_current_cap_summary,
                                        ampLabel(state.chargeCurrentDefault),
                                        ampLabel(state.chargeCurrentCap),
                                    )
                                )
                            }
                        }
                    }
                    if (state.chargeLimitSupported) {
                        item {
                            val summary = when {
                                !state.chargeLimitEnabled ->
                                    stringResource(R.string.tuning_charge_limit_off_summary)
                                state.batteryCapacity >= 0 -> stringResource(
                                    R.string.tuning_charge_limit_summary_now,
                                    state.chargeLimitPercent,
                                    state.batteryCapacity,
                                )
                                else -> stringResource(
                                    R.string.tuning_charge_limit_summary,
                                    state.chargeLimitPercent,
                                )
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.BatteryFull,
                                title = stringResource(R.string.tuning_charge_limit),
                                summary = summary,
                                checked = state.chargeLimitEnabled,
                                enabled = true,
                                onCheckedChange = actions.onSetChargeLimitEnabled,
                            )
                        }
                        if (state.chargeLimitEnabled) {
                            item {
                                SegmentedItemContainer {
                                    IntSliderItem(
                                        icon = Icons.Filled.BatteryFull,
                                        title = stringResource(R.string.tuning_charge_limit_slider),
                                        value = state.chargeLimitPercent,
                                        range = 70..100,
                                        step = 5,
                                        formatter = { v -> "$v%" },
                                        onValueChange = actions.onSetChargeLimitPercent,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        val summary = when {
                            !state.bypassSupported -> stringResource(R.string.tuning_unsupported)
                            state.bypassEnabled -> stringResource(R.string.tuning_bypass_on)
                            state.bypassCurrent -> stringResource(R.string.tuning_input_suspended)
                            else -> stringResource(R.string.tuning_bypass_off)
                        }
                        SegmentedSwitchItem(
                            icon = Icons.Filled.BatteryChargingFull,
                            title = stringResource(R.string.tuning_bypass_charging),
                            summary = summary,
                            checked = state.bypassEnabled,
                            enabled = state.bypassSupported,
                            onCheckedChange = actions.onSetBypass,
                        )
                    }
                }
            }

            // ---- MEMORY ----
            if (state.memory.supported) {
                item { SectionHeader("Memory Management") }
                item {
                    SegmentedColumn(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    ) {
                        if (state.memory.swappinessSupported) {
                            item {
                                SegmentedItemContainer {
                                    IntInputItem(
                                        title = "Swappiness",
                                        value = state.memory.swappiness,
                                        range = 0..100,
                                        enabled = !state.memory.swappinessRo,
                                        icon = Icons.Filled.Memory,
                                        onValueChange = actions.onSetSwappiness,
                                    )
                                }
                            }
                            if (state.memory.swappinessRo) {
                                item {
                                    SegmentedItemContainer {
                                        TuningNotice("Read-only in this kernel.")
                                    }
                                }
                            }
                        }

                        // VFS Cache Pressure
                        if (state.memory.vfsSupported) {
                            item {
                                SegmentedItemContainer {
                                    IntInputItem(
                                        title = "VFS Cache Pressure",
                                        value = state.memory.vfsCache,
                                        range = 0..1000,
                                        icon = Icons.Filled.Storage,
                                        onValueChange = actions.onSetVfsCache,
                                    )
                                }
                            }
                        } else {
                            item {
                                SegmentedItemContainer {
                                    TuningNotice("VFS Cache Pressure is not supported in this kernel.")
                                }
                            }
                        }

                        // kcompressd
                        if (state.memory.kcompressdSupported) {
                            item {
                                SegmentedItemContainer {
                                    IntInputItem(
                                        title = "kcompressd (minutes, 0 = off)",
                                        value = state.memory.kcompressd,
                                        range = 0..256,
                                        icon = Icons.Filled.Compress,
                                        onValueChange = actions.onSetKcompressd,
                                    )
                                }
                            }
                        } else {
                            item {
                                SegmentedItemContainer {
                                    TuningNotice("kcompressd is not supported in this kernel.")
                                }
                            }
                        }

                        // MGLRU
                        if (state.memory.mglruSupported) {
                            item {
                                SegmentedSwitchItem(
                                    icon = Icons.Filled.Memory,
                                    title = "MGLRU",
                                    summary = stringResource(R.string.tuning_thermal_current, state.memory.mglruRaw),
                                    checked = state.memory.mglruEnabled,
                                    onCheckedChange = actions.onSetMglru,
                                )
                            }
                        } else {
                            item {
                                SegmentedItemContainer {
                                    TuningNotice("MGLRU is not supported in this kernel.")
                                }
                            }
                        }

                        if (state.memory.mglruTtlSupported && (!state.memory.mglruSupported || state.memory.mglruEnabled)) {
                            item {
                                SegmentedItemContainer {
                                    IntInputItem(
                                        title = "MGLRU min_ttl_ms",
                                        value = state.memory.mglruTtl,
                                        range = 0..10000,
                                        icon = Icons.Filled.Memory,
                                        onValueChange = actions.onSetMglruTtl,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ---- ZRAM ----
            if (state.zram.supported) {
                item { SectionHeader("zRAM") }
                item {
                    SegmentedColumn(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    ) {
                        // Swap state
                        item {
                            SegmentedItemContainer {
                                TuningValueRow(
                                    icon = Icons.Filled.Storage,
                                    title = "State",
                                    value = state.zram.status,
                                    valueColor = if (state.zram.swapActive)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        // Size dropdown
                        item {
                            val currentGb = state.zram.sizeGb
                            val sizes = state.zram.sizes
                            val labels = state.zram.sizeLabels
                            val selectedIdx = sizes.indexOf(currentGb).takeIf { it >= 0 } ?: 0

                            SegmentedDropdownItem(
                                icon = Icons.Filled.Memory,
                                title = "Size",
                                summary = if (currentGb == 0L) stringResource(R.string.tuning_current_auto) else stringResource(R.string.tuning_thermal_current, "${currentGb} GB"),
                                items = labels,
                                enabled = sizes.size > 1 && !state.isApplying,
                                selectedIndex = selectedIdx,
                                onItemSelected = { pos ->
                                    sizes.getOrNull(pos)?.let { actions.onSetZramSize(it, false) }
                                },
                            )
                        }

                        // Compression algorithm dropdown
                        item {
                            val algos = state.zram.compAvailable
                            SegmentedDropdownItem(
                                icon = Icons.Filled.Compress,
                                title = "Compression Algorithm",
                                summary = stringResource(R.string.tuning_thermal_current, state.zram.compCurrent.ifEmpty { "—" }),
                                items = algos,
                                enabled = state.zram.swapActive && algos.isNotEmpty() && !state.isApplying,
                                selectedIndex = algos.indexOf(state.zram.compCurrent).coerceAtLeast(0),
                                onItemSelected = { pos ->
                                    algos.getOrNull(pos)?.let { actions.onSetZramAlgorithm(it, false) }
                                },
                            )
                        }
                    }
                }
            }

            // ---- SCHEDULERS ----
            if (state.scheduler.supported || state.cgroups.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.tuning_section_schedulers)) }

                // FakeDreamers
                item { SubHeader(stringResource(R.string.tuning_section_fakedreamers)) }
                item {
                    SegmentedColumn(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    ) {
                        if (state.scheduler.peltMultiplierSupported) {
                            item {
                                PeltMultiplierSwitch(
                                    checked = state.scheduler.peltMultiplier != 0,
                                    onCheckedChange = actions.onSetPeltMultiplier,
                                )
                            }
                        } else if (state.scheduler.skipHeadroomSupported) {
                            item {
                                Text(
                                    stringResource(R.string.tuning_sched_pelt_unsupported),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        }
                        if (state.scheduler.skipHeadroomSupported) {
                            item {
                                SegmentedSwitchItem(
                                    icon = Icons.Filled.Speed,
                                    title = stringResource(R.string.tuning_sched_skip_headroom),
                                    summary = stringResource(
                                        if (state.scheduler.skipHeadroom == 0) R.string.tuning_sched_skip_headroom_on
                                        else R.string.tuning_sched_skip_headroom_off
                                    ),
                                    checked = state.scheduler.skipHeadroom == 0,
                                    enabled = true,
                                    onCheckedChange = actions.onSetSkipHeadroom,
                                )
                            }
                        }
                        if (!state.scheduler.skipHeadroomSupported || state.scheduler.skipHeadroom == 0) {
                            if (state.scheduler.hrScalingSupported) {
                                item {
                                    SegmentedSwitchItem(
                                        icon = Icons.Filled.TrendingUp,
                                        title = stringResource(R.string.tuning_sched_hr_scaling),
                                        summary = if (state.scheduler.hrScaling != 0) "On" else "Off",
                                        checked = state.scheduler.hrScaling != 0,
                                        enabled = true,
                                        onCheckedChange = actions.onSetHrScaling,
                                    )
                                }
                            }
                            if (!state.scheduler.hrScalingSupported || state.scheduler.hrScaling != 0) {
                                if (state.scheduler.boostHrLpSupported) {
                                    item {
                                        SegmentedItemContainer {
                                            IntSliderItem(
                                                icon = Icons.Filled.TrendingUp,
                                                title = stringResource(R.string.tuning_sched_boost_lp),
                                                value = state.scheduler.boostHrLp,
                                                range = -50..100,
                                                onValueChange = actions.onSetBoostHrLp,
                                            )
                                        }
                                    }
                                }
                                if (state.scheduler.boostHrBigSupported) {
                                    item {
                                        SegmentedItemContainer {
                                            IntSliderItem(
                                                icon = Icons.Filled.TrendingUp,
                                                title = stringResource(R.string.tuning_sched_boost_big),
                                                value = state.scheduler.boostHrBig,
                                                range = -50..100,
                                                onValueChange = actions.onSetBoostHrBig,
                                            )
                                        }
                                    }
                                }
                                if (state.scheduler.boostHrPrimeSupported) {
                                    item {
                                        SegmentedItemContainer {
                                            IntSliderItem(
                                                icon = Icons.Filled.TrendingUp,
                                                title = stringResource(R.string.tuning_sched_boost_prime),
                                                value = state.scheduler.boostHrPrime,
                                                range = -50..30,
                                                onValueChange = actions.onSetBoostHrPrime,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (!state.scheduler.supported) {
                            item {
                                Text(
                                    "Headroom nodes are not supported in this kernel.",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                }

                // CGroup
                if (state.cgroups.isNotEmpty()) {
                    item { SubHeader(stringResource(R.string.tuning_section_cgroup)) }
                    state.cgroups.forEach { cg ->
                        item {
                            TonalCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 13.dp),
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Text(
                                    text = cgroupLabel(cg.name),
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                                )

                                // UClamp Min & Max
                                if (cg.uclampMinSupported) {
                                    IntInputItem(
                                        title = stringResource(R.string.tuning_sched_uclamp_min),
                                        value = cg.uclampMin,
                                        range = cg.minRange,
                                        icon = Icons.Filled.Speed,
                                        onValueChange = { actions.onSetCgroupUclampMin(cg.name, it, false) },
                                    )
                                }
                                if (cg.uclampMaxSupported) {
                                    IntInputItem(
                                        title = stringResource(R.string.tuning_sched_uclamp_max),
                                        value = cg.uclampMax,
                                        range = cg.maxRange,
                                        icon = Icons.Filled.Speed,
                                        onValueChange = { actions.onSetCgroupUclampMax(cg.name, it, false) },
                                    )
                                } else if (!cg.uclampMinSupported) {
                                    Text(
                                        "UClamp is not supported in this kernel.",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    )
                                }

                                // CPU Shares
                                if (cg.sharesSupported) {
                                    IntSliderItem(
                                        title = stringResource(R.string.tuning_sched_shares),
                                        value = (cg.shares * 100 / 20480).coerceIn(5, 100),
                                        range = 5..100,
                                        step = 5,
                                        icon = Icons.Filled.Speed,
                                        onValueChange = { pct -> actions.onSetCgroupShares(cg.name, pct * 20480 / 100) },
                                    )
                                } else {
                                    Text(
                                        "Fair group CPU scheduling is disabled in this kernel.",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ---- NETWORKING ----
            if (state.network.supported) {
                item { SectionHeader("Networking") }
                item {
                    SegmentedColumn(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    ) {
                        if (state.network.tcpSupported) {
                            item {
                                SegmentedDropdownItem(
                                    icon = Icons.Filled.NetworkCheck,
                                    title = "TCP Cong. Alg.",
                                    summary = stringResource(R.string.tuning_thermal_current, state.network.tcpCurrent),
                                    items = state.network.tcpAvailable,
                                    enabled = state.network.tcpAvailable.isNotEmpty(),
                                    selectedIndex = state.network.tcpAvailable.indexOf(state.network.tcpCurrent).coerceAtLeast(0),
                                    onItemSelected = { pos ->
                                        state.network.tcpAvailable.getOrNull(pos)?.let { actions.onSetTcpCongestion(it) }
                                    },
                                )
                            }
                        }
                        if (state.network.qdiscSupported) {
                            item {
                                val qdiscs = state.network.qdiscs
                                SegmentedDropdownItem(
                                    icon = Icons.Filled.Router,
                                    title = "Queueing Discipline",
                                    summary = stringResource(R.string.tuning_thermal_current, state.network.qdiscCurrent),
                                    items = qdiscs,
                                    enabled = true,
                                    selectedIndex = qdiscs.indexOf(state.network.qdiscCurrent).coerceAtLeast(0),
                                    onItemSelected = { pos ->
                                        qdiscs.getOrNull(pos)?.let { actions.onSetQdisc(it) }
                                    },
                                )
                            }
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
    )
}

private fun ampLabel(ua: Long): String {
    if (ua <= 0L) return "-"
    val tenths = (ua / 100_000L).toInt()
    return "${tenths / 10}.${tenths % 10} A"
}

@Composable
private fun SubHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun PeltMultiplierSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SegmentedSwitchItem(
        icon = Icons.Filled.Bolt,
        title = stringResource(R.string.tuning_sched_pelt_multiplier),
        summary = if (checked) "On" else "Off",
        checked = checked,
        enabled = true,
        onCheckedChange = onCheckedChange,
    )
}

/**
 * Read-only row that mirrors the icon + label layout of the switch and entry
 * rows, so the label lines up with the rest of the section.
 */
@Composable
private fun TuningValueRow(
    icon: ImageVector,
    title: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor,
        )
    }
}

@Composable
private fun TuningNotice(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/**
 * Slider that tracks the finger in local state and commits a single write
 * when the user releases. The previous version wrote on every frame, which
 * spawned ~60 `su` processes per gesture and made the thumb stutter.
 */
@Composable
private fun IntSliderItem(
    title: String,
    value: Int,
    range: IntRange,
    step: Int = 1,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    formatter: (Int) -> String = { it.toString() },
    onValueChange: (Int) -> Unit,
) {
    var dragValue by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatter(dragValue.roundToInt()),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.height(4.dp))
        Slider(
            value = dragValue,
            onValueChange = { dragValue = it },
            onValueChangeFinished = {
                onValueChange(dragValue.roundToInt())
                dragValue = value.toFloat()
            },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = ((range.last - range.first) / step).coerceAtLeast(0) - 1,
            enabled = enabled,
        )
    }
}

@Composable
private fun IntInputItem(
    title: String,
    value: Int,
    range: IntRange,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onValueChange: (Int) -> Unit,
) {
    var text by remember(value, range) { mutableStateOf(value.toString()) }

    fun commit() {
        if (!enabled) return
        val parsed = text.toIntOrNull() ?: value
        val clamped = parsed.coerceIn(range.first, range.last)
        text = value.toString()
        if (clamped != value) onValueChange(clamped)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Text(
                stringResource(R.string.tuning_current_range, value, range.first, range.last),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))

        BasicTextField(
            value = text,
            onValueChange = { new ->
                if (enabled && new.length <= 5 && new.all { it.isDigit() }) text = new
            },
            singleLine = true,
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                textAlign = TextAlign.Center
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commit() }),
            modifier = Modifier
                .width(64.dp)
                .height(36.dp)
                .border(
                    width = 1.dp,
                    color = if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(8.dp)
                ),
            decorationBox = { innerTextField ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    innerTextField()
                }
            }
        )
        
        Spacer(Modifier.width(8.dp))

        Button(
            onClick = { commit() },
            enabled = enabled,
            modifier = Modifier
                .width(48.dp)
                .height(36.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text("Set", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun PerAppThermalEntry(
    count: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Thermostat,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.tuning_thermal_apps_title),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = if (count == 0) {
                    stringResource(R.string.tuning_thermal_apps_summary_none)
                } else {
                    stringResource(R.string.tuning_thermal_apps_summary_count, count)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun cgroupLabel(name: String): String = when (name) {
    "background" -> stringResource(R.string.tuning_sched_cgroup_background)
    "top-app" -> stringResource(R.string.tuning_sched_cgroup_top_app)
    "foreground" -> stringResource(R.string.tuning_sched_cgroup_foreground)
    else -> name
}

