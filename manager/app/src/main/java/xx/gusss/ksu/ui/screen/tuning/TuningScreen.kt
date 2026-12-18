package xx.gusss.ksu.ui.screen.tuning

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import xx.gusss.ksu.R
import xx.gusss.ksu.ui.LocalUiMode
import xx.gusss.ksu.ui.UiMode
import xx.gusss.ksu.ui.component.dialog.rememberConfirmDialog
import xx.gusss.ksu.ui.navigation3.LocalNavigator
import xx.gusss.ksu.ui.navigation3.Route
import xx.gusss.ksu.ui.viewmodel.TuningViewModel

@Composable
internal fun TuningError(message: String?) {
    val context = LocalContext.current
    LaunchedEffect(message) {
        if (message != null) Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
}

/**
 * KTune core tuning screen, the center bottom-bar tab (page 2).
 *
 * ksud refuses the dangerous knobs without an explicit flag, so every such
 * action is confirmed here first and only then forwarded with the flag:
 * Disabled/Extreme thermal and live zRAM changes need
 * --confirm-dangerous, cgroup uclamp needs --allow-uclamp-override, and
 * dangerous persistence needs --confirm-dangerous. Charge current is
 * capped by ksud; the sliders stop at the reported cap.
 */
@Composable
fun TuningScreen(bottomInnerPadding: Dp = 0.dp, showBackButton: Boolean = true) {
    val navigator = LocalNavigator.current
    val viewModel = viewModel<TuningViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    TuningError(uiState.errorMessage)

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val confirmDialog = rememberConfirmDialog(
        onConfirm = {
            pendingAction?.invoke()
            pendingAction = null
        },
        onDismiss = { pendingAction = null },
    )
    fun confirm(title: String, message: String, action: () -> Unit) {
        pendingAction = action
        confirmDialog.showConfirm(title = title, content = message)
    }

    val actions = TuningActions(
        onBack = dropUnlessResumed { navigator.pop() },
        onOpenThermalApps = dropUnlessResumed { navigator.push(Route.TuningThermalApps) },
        onSelectThermal = { index, _ ->
            if (index == 0 || index == 2) {
                val name = uiState.profiles.firstOrNull { it.index == index }?.name
                    ?: index.toString()
                confirm(
                    resources.getString(R.string.tuning_confirm_thermal_title, name),
                    resources.getString(R.string.tuning_confirm_thermal_message, name),
                ) { viewModel.selectThermal(index, confirmDangerous = true) }
            } else {
                viewModel.selectThermal(index)
            }
        },
        onSetChargeWritable = viewModel::setChargeWritable,
        onSetChargeCurrent = viewModel::setChargeCurrent,
        onSetChargeLimitEnabled = viewModel::setChargeLimitEnabled,
        onSetChargeLimitPercent = viewModel::setChargeLimitPercent,
        onSetBypass = viewModel::setBypass,
        onSetPersist = viewModel::setPersist,
        onSetPersistDangerous = { enabled, _ ->
            if (enabled) {
                confirm(
                    resources.getString(R.string.tuning_confirm_persist_dangerous_title),
                    resources.getString(R.string.tuning_confirm_persist_dangerous_message),
                ) { viewModel.setPersistDangerous(true, confirmDangerous = true) }
            } else {
                viewModel.setPersistDangerous(false)
            }
        },
        onSetSkipHeadroom = viewModel::setSkipHeadroom,
        onSetPeltMultiplier = viewModel::setPeltMultiplier,
        onSetHrScaling = viewModel::setHrScaling,
        onSetBoostHrLp = viewModel::setBoostHrLp,
        onSetBoostHrBig = viewModel::setBoostHrBig,
        onSetBoostHrPrime = viewModel::setBoostHrPrime,
        onSetCgroupUclampMin = { name, value, _ ->
            confirm(
                resources.getString(R.string.tuning_confirm_uclamp_title),
                resources.getString(R.string.tuning_confirm_uclamp_message),
            ) { viewModel.setCgroupUclampMin(name, value, allowUclampOverride = true) }
        },
        onSetCgroupUclampMax = { name, value, _ ->
            confirm(
                resources.getString(R.string.tuning_confirm_uclamp_title),
                resources.getString(R.string.tuning_confirm_uclamp_message),
            ) { viewModel.setCgroupUclampMax(name, value, allowUclampOverride = true) }
        },
        onSetCgroupShares = viewModel::setCgroupShares,
        onSetTcpCongestion = viewModel::setTcpCongestion,
        onSetQdisc = viewModel::setQdisc,
        onSetSwappiness = viewModel::setSwappiness,
        onSetVfsCache = viewModel::setVfsCache,
        onSetKcompressd = viewModel::setKcompressd,
        onSetMglru = viewModel::setMglru,
        onSetMglruTtl = viewModel::setMglruTtl,
        onSetZramSize = { sizeGb, _ ->
            if (sizeGb != 0L) {
                confirm(
                    resources.getString(R.string.tuning_confirm_zram_title),
                    resources.getString(R.string.tuning_confirm_zram_message),
                ) { viewModel.setZramSize(sizeGb, confirmDangerous = true) }
            } else {
                viewModel.setZramSize(sizeGb)
            }
        },
        onSetZramAlgorithm = { algorithm, _ ->
            confirm(
                resources.getString(R.string.tuning_confirm_zram_title),
                resources.getString(R.string.tuning_confirm_zram_message),
            ) { viewModel.setZramAlgorithm(algorithm, confirmDangerous = true) }
        },
    )

    when (LocalUiMode.current) {
        // Aurora reuses the Miuix variant, glass/custom background included.
        UiMode.Miuix, UiMode.Aurora -> TuningScreenMiuix(uiState, actions, bottomInnerPadding, showBackButton)
        UiMode.Material -> TuningScreenMaterial(uiState, actions, bottomInnerPadding, showBackButton)
    }
}
