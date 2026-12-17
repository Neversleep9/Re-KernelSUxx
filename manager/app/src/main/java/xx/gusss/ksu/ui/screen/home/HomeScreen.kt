package xx.gusss.ksu.ui.screen.home

import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xx.gusss.ksu.Natives
import xx.gusss.ksu.R
import xx.gusss.ksu.data.repository.isSoftRebootPreferred
import xx.gusss.ksu.magica.MagicaService
import xx.gusss.ksu.ui.LocalMainPagerState
import xx.gusss.ksu.ui.LocalUiMode
import xx.gusss.ksu.ui.UiMode
import xx.gusss.ksu.ui.component.dialog.rememberLoadingDialog
import xx.gusss.ksu.ui.navigation3.Navigator
import xx.gusss.ksu.ui.navigation3.Route
import xx.gusss.ksu.ui.theme.LocalGlassBackground
import xx.gusss.ksu.ui.util.getSuperuserCount
import xx.gusss.ksu.ui.util.reboot
import xx.gusss.ksu.ui.viewmodel.HomeViewModel
import xx.gusss.ksu.ui.viewmodel.ModuleViewModel
import xx.gusss.ksu.ui.viewmodel.SuperUserViewModel
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun HomePager(
    navigator: Navigator,
    bottomInnerPadding: Dp,
    isCurrentPage: Boolean = true,
) {
    val viewModel = viewModel<HomeViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val loadingDialog = rememberLoadingDialog()
    val scope = rememberCoroutineScope()
    val latestIsCurrentPage by rememberUpdatedState(isCurrentPage)
    val initialResumeHandled = rememberSaveable { mutableStateOf(false) }

    var hasActivated by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage && !hasActivated) {
            hasActivated = true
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

    // Summary cards show over a custom background, and always in Aurora.
    // Counts come from the same sources as the nav badges: kernel
    // allowlist for Superuser, installed modules list.
    val glassBackground = LocalGlassBackground.current
    val aurora = LocalUiMode.current == UiMode.Aurora
    val mainPagerState = LocalMainPagerState.current
    val fullFeatured = Natives.isFullFeatured()
    val moduleViewModel = viewModel<ModuleViewModel>()
    val moduleUiState by moduleViewModel.uiState.collectAsStateWithLifecycle()
    val superUserViewModel = viewModel<SuperUserViewModel>()
    val grantedUidCount by remember(superUserViewModel) {
        superUserViewModel.uiState
            .map { state -> state.groupedApps.count { it.anyAllowSu } }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(0)
    var superuserCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(glassBackground, aurora, fullFeatured, grantedUidCount, isCurrentPage) {
        if ((glassBackground || aurora) && fullFeatured) {
            superuserCount = withContext(Dispatchers.IO) { getSuperuserCount() }
        }
    }
    val summary = if ((glassBackground || aurora) && fullFeatured) {
        HomeSummary(
            superuserCount = superuserCount,
            moduleCount = moduleUiState.modules.size,
        )
    } else {
        null
    }

    val actions = HomeActions(
        onInstallClick = { navigator.push(Route.Install) },
        onOpenUrl = uriHandler::openUri,
        onJailbreakClick = {
            loadingDialog.showLoading()
            context.startService(Intent(context, MagicaService::class.java))
            // Manager will be force-stopped and restarted by late-load on success.
            // If that doesn't happen within timeout, jailbreak likely failed.
            scope.launch(Dispatchers.IO) {
                delay(30_000.milliseconds)
                withContext(Dispatchers.Main) {
                    loadingDialog.hide()
                    Toast.makeText(context, R.string.jailbreak_timeout, Toast.LENGTH_LONG).show()
                }
            }
        },
        // One card covers both boot-health checks (#3722 boot stages, #3706 last
        // successful boot). Soft reboot in late-load mode so the jailbreak survives,
        // or when the user prefers soft reboot; full reboot otherwise.
        onKsudWarningClick = {
            reboot(if (uiState.isLateLoadMode || isSoftRebootPreferred()) "soft_reboot" else "")
        },
        onSuperuserClick = { mainPagerState.animateToPage(1) },
        onModulesClick = { mainPagerState.animateToPage(2) },
    )

    when (LocalUiMode.current) {
        UiMode.Miuix -> HomePagerMiuix(
            state = uiState,
            actions = actions,
            bottomInnerPadding = bottomInnerPadding,
            summary = summary,
        )

        UiMode.Aurora -> HomePagerMiuix(
            state = uiState,
            actions = actions,
            bottomInnerPadding = bottomInnerPadding,
            summary = summary,
            aurora = true,
        )

        UiMode.Material -> HomePagerMaterial(
            state = uiState,
            actions = actions,
            bottomInnerPadding = bottomInnerPadding,
            summary = summary,
        )
    }
}
