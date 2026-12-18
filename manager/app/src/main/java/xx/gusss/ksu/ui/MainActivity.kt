package xx.gusss.ksu.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults.flingBehavior
import androidx.compose.foundation.pager.PagerDefaults.pageNestedScrollConnection
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import xx.gusss.ksu.Natives
import xx.gusss.ksu.R
import xx.gusss.ksu.ui.component.background.CustomBackground
import xx.gusss.ksu.ui.component.background.CustomBackgroundLayer
import xx.gusss.ksu.ui.component.background.rememberCustomBackgroundBitmap
import xx.gusss.ksu.ui.component.bottombar.BottomBar
import xx.gusss.ksu.ui.component.bottombar.MainPagerState
import xx.gusss.ksu.ui.component.bottombar.NavigationBadgeState
import xx.gusss.ksu.ui.component.bottombar.NavigationRailMaterial
import xx.gusss.ksu.ui.component.bottombar.NavigationRailMiuix
import xx.gusss.ksu.ui.component.bottombar.WithMiuixPageRailInsets
import xx.gusss.ksu.ui.component.bottombar.rememberMainPagerState
import xx.gusss.ksu.ui.component.bottombar.rememberMaterialNavigationRailState
import xx.gusss.ksu.ui.component.bottombar.rememberMiuixNavigationRailState
import xx.gusss.ksu.ui.component.bottombar.useNavigationRail
import xx.gusss.ksu.ui.component.dialog.GlassModalFocusHost
import xx.gusss.ksu.ui.component.miuix.GlassMenuHost
import xx.gusss.ksu.ui.component.miuix.GlassSearchRoute
import xx.gusss.ksu.ui.navigation3.IntentDispatcher
import xx.gusss.ksu.ui.navigation3.LocalNavigator
import xx.gusss.ksu.ui.navigation3.Navigator
import xx.gusss.ksu.ui.navigation3.Route
import xx.gusss.ksu.ui.navigation3.rememberNavigator
import xx.gusss.ksu.ui.screen.about.AboutScreen
import xx.gusss.ksu.ui.screen.appprofile.AppProfileScreen
import xx.gusss.ksu.ui.screen.colorpalette.ColorPaletteScreen
import xx.gusss.ksu.ui.screen.executemoduleaction.ExecuteModuleActionScreen
import xx.gusss.ksu.ui.screen.flash.FlashScreen
import xx.gusss.ksu.ui.screen.home.HomePager
import xx.gusss.ksu.ui.screen.install.InstallScreen
import xx.gusss.ksu.ui.screen.module.ModulePager
import xx.gusss.ksu.ui.screen.modulerepo.ModuleRepoDetailScreen
import xx.gusss.ksu.ui.screen.modulerepo.ModuleRepoScreen
import xx.gusss.ksu.ui.screen.scriptrun.ScriptRunScreen
import xx.gusss.ksu.ui.screen.settings.SettingPager
import xx.gusss.ksu.ui.screen.sulog.SulogScreen
import xx.gusss.ksu.ui.screen.superuser.SuperUserPager
import xx.gusss.ksu.ui.screen.template.AppProfileTemplateScreen
import xx.gusss.ksu.ui.screen.templateeditor.TemplateEditorScreen
import xx.gusss.ksu.ui.screen.tuning.TuningScreen
import xx.gusss.ksu.ui.screen.tuning.TuningThermalAppsScreen
import xx.gusss.ksu.ui.theme.ColorMode
import xx.gusss.ksu.ui.theme.KernelSUTheme
import xx.gusss.ksu.ui.theme.LocalColorMode
import xx.gusss.ksu.ui.theme.LocalEnableBlur
import xx.gusss.ksu.ui.theme.LocalProgressiveBlurRadius
import xx.gusss.ksu.ui.theme.LocalEnableFloatingBottomBar
import xx.gusss.ksu.ui.theme.LocalEnableNavigationBadge
import xx.gusss.ksu.ui.theme.LocalGlassBackground
import xx.gusss.ksu.ui.theme.LocalModuleDescriptionMaxLines
import xx.gusss.ksu.ui.util.LocalPageBackdrop
import xx.gusss.ksu.ui.util.getSuperuserCount
import xx.gusss.ksu.ui.util.install
import xx.gusss.ksu.ui.util.rememberBlurBackdrop
import xx.gusss.ksu.ui.util.rememberContentReady
import xx.gusss.ksu.ui.viewmodel.MainActivityViewModel
import xx.gusss.ksu.ui.viewmodel.MainPagerConfig
import xx.gusss.ksu.ui.viewmodel.ModuleViewModel
import xx.gusss.ksu.ui.viewmodel.SuperUserViewModel
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerInterceptionMode
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(xx.gusss.ksu.ui.util.AppLanguage.wrap(newBase))
    }

    private val intentChannel = Channel<Intent>(capacity = Channel.BUFFERED)
    private var contentReady = false
    private var splashStartedAt = 0L
    private val splashAnimationDurationMs = 500L


    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashStartedAt = SystemClock.uptimeMillis()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition {
            !contentReady || SystemClock.uptimeMillis() - splashStartedAt < splashAnimationDurationMs
        }

        val isManager = Natives.isManager
        if (isManager && Natives.kernelUAPIVersion == Natives.managerUAPIVersion) install()

        if (savedInstanceState == null) intent?.let { intentChannel.trySend(it) }

        setContent {
            val viewModel = viewModel<MainActivityViewModel>()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val selectedMainPage by viewModel.selectedMainPage.collectAsStateWithLifecycle()
            val appSettings = uiState.appSettings
            val uiMode = uiState.uiMode
            val darkMode = appSettings.colorMode.isDark || (appSettings.colorMode.isSystem && isSystemInDarkTheme())
            val backgroundBitmap = rememberCustomBackgroundBitmap(
                version = uiState.customBackgroundVersion,
                blur = uiState.customBackgroundBlur,
                onInvalid = viewModel::clearCustomBackground,
            )
            // Accent follows the background image (pink blossom, sunset, ...)
            // unless the user picked an explicit key color. Monet mode is
            // forced for the derived seed so both themes actually use it;
            // the stored theme settings themselves are never rewritten.
            val effectiveAppSettings = if (
                backgroundBitmap != null &&
                appSettings.keyColor == 0 &&
                uiState.customBackgroundAccent != 0
            ) {
                appSettings.copy(
                    keyColor = uiState.customBackgroundAccent,
                    colorMode = ColorMode.fromValue(
                        appSettings.colorMode.toMonetMode()
                    ),
                )
            } else {
                appSettings
            }

            DisposableEffect(darkMode) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { darkMode },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { darkMode },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { window.isNavigationBarContrastEnforced = false }
                onDispose { }
            }

            val navigator = rememberNavigator(Route.Main)
            val context = LocalContext.current
            // Backgrounds imported before accent extraction existed get
            // their seed derived once, on first load.
            LaunchedEffect(uiState.customBackgroundVersion, uiState.customBackgroundAccent) {
                if (uiState.customBackgroundVersion != 0L && uiState.customBackgroundAccent == 0) {
                    val accent = withContext(Dispatchers.IO) {
                        CustomBackground.extractAccentColor(context)
                    }
                    if (accent != 0) viewModel.setCustomBackgroundAccent(accent)
                }
            }
            val uriHandler = LocalUriHandler.current
            val systemDensity = LocalDensity.current
            val density = remember(systemDensity, uiState.pageScale) {
                Density(systemDensity.density * uiState.pageScale, systemDensity.fontScale)
            }

            CompositionLocalProvider(
                LocalUriHandler provides object : UriHandler {
                    override fun openUri(uri: String) {
                        try {
                            uriHandler.openUri(uri)
                        } catch (_: IllegalArgumentException) {
                            Toast.makeText(context, R.string.external_link_open_failed, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                LocalNavigator provides navigator,
                LocalDensity provides density,
                LocalColorMode provides effectiveAppSettings.colorMode.value,
                LocalEnableBlur provides uiState.enableBlur,
                LocalProgressiveBlurRadius provides uiState.progressiveBlurRadius,
                LocalEnableFloatingBottomBar provides uiState.enableFloatingBottomBar,
                LocalEnableNavigationBadge provides uiState.enableNavigationBadge,
                LocalModuleDescriptionMaxLines provides uiState.moduleDescriptionMaxLines,
                LocalUiMode provides uiMode,
            ) {
                KernelSUTheme(
                    appSettings = effectiveAppSettings,
                    uiMode = uiMode,
                    glassBackground = backgroundBitmap != null,
                    glassOpacity = uiState.customBackgroundGlassOpacity,
                ) {
                    val swipeDismiss = if (uiState.enableSwipeDismiss) {
                        if (LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl) {
                            NavSwipeDirection.RightToLeft
                        } else {
                            NavSwipeDirection.LeftToRight
                        }
                    } else {
                        NavSwipeDirection.None
                    }
                    val flashRoute = navigator.current() as? Route.Flash
                    var flashBackEnabled by remember(flashRoute) { mutableStateOf(false) }
                    val scriptRunRoute = navigator.current() as? Route.ScriptRun
                    var scriptRunBackEnabled by remember(scriptRunRoute) { mutableStateOf(true) }
                    // Read here, not inside the NavDisplay builder: NavDisplay only rebuilds its entries
                    // (and their swipeDismiss) when the builder lambda changes, so it must capture the value.
                    val scriptRunSwipeDismiss = if (scriptRunBackEnabled) swipeDismiss else NavSwipeDirection.None
                    val mainScreenEntry: @Composable (Route) -> Unit = { route ->
                        GlassSearchRoute(active = navigator.current() == route) {
                            MainScreen(
                                initialPage = selectedMainPage,
                                pagerInterceptionMode = uiState.pagerInterceptionMode,
                                onPageChanged = viewModel::setSelectedMainPage,
                            )
                        }
                    }

                    // Pushed pages have transparent scaffolds while a custom
                    // background is set, and NavDisplay keeps the previous
                    // entry composed underneath for swipe-back, so without
                    // their own background layer the page below bleeds
                    // through. Redraw the same image/dim/scrim behind each
                    // pushed route; swipe-back still reveals the previous
                    // page as this entry slides away. No-op without a
                    // background, so the plain theme is unchanged.
                    val pushedScreenEntry: @Composable (@Composable () -> Unit) -> Unit = { content ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            CustomBackgroundLayer(
                                bitmap = backgroundBitmap,
                                dim = uiState.customBackgroundDim,
                                darkTheme = darkMode,
                            )
                            content()
                        }
                    }

                    val navDisplay = @Composable {
                        NavDisplay(
                            backStack = navigator.backStack,
                            effects = NavDisplayEffects(cornerClipRadius = rememberNavSystemCornerRadius()),
                            onBack = {
                                when (val top = navigator.current()) {
                                    is Route.TemplateEditor -> {
                                        if (!top.readOnly) {
                                            navigator.setResult("template_edit", true)
                                        } else {
                                            navigator.pop()
                                        }
                                    }

                                    else -> navigator.pop()
                                }
                            }) {
                            entry<Route.Main>(swipeDismiss = swipeDismiss) { mainScreenEntry(it) }
                            entry<Route.About>(swipeDismiss = swipeDismiss) { pushedScreenEntry { AboutScreen() } }
                            entry<Route.Sulog>(swipeDismiss = swipeDismiss) { key ->
                                pushedScreenEntry { GlassSearchRoute(active = navigator.current() == key) { SulogScreen() } }
                            }
                            entry<Route.ColorPalette>(swipeDismiss = swipeDismiss) { pushedScreenEntry { ColorPaletteScreen() } }
                            entry<Route.Tuning>(swipeDismiss = swipeDismiss) { pushedScreenEntry { TuningScreen() } }
                            entry<Route.TuningThermalApps>(swipeDismiss = swipeDismiss) { pushedScreenEntry { TuningThermalAppsScreen() } }
                            entry<Route.AppProfileTemplate>(swipeDismiss = swipeDismiss) { pushedScreenEntry { AppProfileTemplateScreen() } }
                            entry<Route.TemplateEditor>(swipeDismiss = swipeDismiss) { key -> pushedScreenEntry { TemplateEditorScreen(key.template, key.readOnly) } }
                            entry<Route.AppProfile>(swipeDismiss = swipeDismiss) { key -> pushedScreenEntry { AppProfileScreen(key.uid) } }
                            entry<Route.ModuleRepo>(swipeDismiss = swipeDismiss) { key ->
                                pushedScreenEntry { GlassSearchRoute(active = navigator.current() == key) { ModuleRepoScreen() } }
                            }
                            entry<Route.ModuleRepoDetail>(swipeDismiss = swipeDismiss) { key -> pushedScreenEntry { ModuleRepoDetailScreen(key.module) } }
                            entry<Route.Install>(swipeDismiss = swipeDismiss) { pushedScreenEntry { InstallScreen() } }
                            entry<Route.Flash>(swipeDismiss = if (flashBackEnabled) swipeDismiss else NavSwipeDirection.None) { key ->
                                pushedScreenEntry { FlashScreen(
                                    key.flashIt,
                                    onBackEnabledChange = { enabled ->
                                        if (navigator.current() == key) flashBackEnabled = enabled
                                    },
                                ) }
                            }
                            entry<Route.ExecuteModuleAction>(swipeDismiss = swipeDismiss) { key ->
                                pushedScreenEntry { ExecuteModuleActionScreen(
                                    key.moduleId,
                                    key.fromShortcut
                                ) }
                            }
                            entry<Route.ScriptRun>(swipeDismiss = scriptRunSwipeDismiss) { key ->
                                pushedScreenEntry { ScriptRunScreen(
                                    key.arg,
                                    onBackEnabledChange = { enabled ->
                                        if (navigator.current() == key) scriptRunBackEnabled = enabled
                                    },
                                ) }
                            }
                            entry<Route.Home>(swipeDismiss = swipeDismiss) { mainScreenEntry(it) }
                            entry<Route.SuperUser>(swipeDismiss = swipeDismiss) { mainScreenEntry(it) }
                            entry<Route.Module>(swipeDismiss = swipeDismiss) { mainScreenEntry(it) }
                            entry<Route.Settings>(swipeDismiss = swipeDismiss) { mainScreenEntry(it) }
                        }
                    }

                    when (uiMode) {
                        UiMode.Material -> Box(modifier = Modifier.fillMaxSize()) {
                            CustomBackgroundLayer(
                                bitmap = backgroundBitmap,
                                dim = uiState.customBackgroundDim,
                                darkTheme = darkMode,
                            )
                            androidx.compose.material3.Scaffold(
                                containerColor = if (backgroundBitmap != null) {
                                    Color.Transparent
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                }
                            ) {
                                IntentDispatcher(intentChannel = intentChannel)
                                navDisplay()
                            }
                        }

                        UiMode.Miuix, UiMode.Aurora -> {
                            val pageBackdrop = rememberBlurBackdrop(uiState.enableBlur)
                            Scaffold {
                                CompositionLocalProvider(LocalPageBackdrop provides pageBackdrop) {
                                    GlassModalFocusHost(activeDestination = navigator.current()) {
                                        IntentDispatcher(intentChannel = intentChannel)
                                        GlassMenuHost {
                                            // Background lives inside the backdrop layer so the
                                            // glass top bar / menus blur the image, not a flat color.
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                                            ) {
                                                CustomBackgroundLayer(
                                                    bitmap = backgroundBitmap,
                                                    dim = uiState.customBackgroundDim,
                                                    darkTheme = darkMode,
                                                )
                                                navDisplay()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    SideEffect { contentReady = true }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intentChannel.trySend(intent)
    }
}

val LocalMainPagerState = staticCompositionLocalOf<MainPagerState> { error("LocalMainPagerState not provided") }

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun MainScreen(
    initialPage: Int = 0,
    pagerInterceptionMode: Int = PagerInterceptionMode.CrossAxis.ordinal,
    onPageChanged: (Int) -> Unit = {},
) {
    val navController = LocalNavigator.current
    val enableBlur = LocalEnableBlur.current
    val enableFloatingBottomBar = LocalEnableFloatingBottomBar.current
    val useNavigationRail = useNavigationRail(enableFloatingBottomBar)
    val uiMode = LocalUiMode.current
    val isFullFeatured = Natives.isFullFeatured()
    val glassRailState = if (useNavigationRail && uiMode != UiMode.Material) {
        rememberMiuixNavigationRailState()
    } else {
        null
    }
    val materialRailState = if (useNavigationRail && uiMode == UiMode.Material) {
        rememberMaterialNavigationRailState()
    } else {
        null
    }
    val railAnimating: (() -> Boolean)? = remember(glassRailState, materialRailState) {
        when {
            glassRailState != null -> ({ glassRailState.progress != if (glassRailState.expanded) 1f else 0f })
            materialRailState != null -> ({ materialRailState.isAnimating })
            else -> null
        }
    }
    // Limited mode (not installed, UAPI mismatch, or root unavailable) keeps
    // Home and Settings reachable instead of hiding all navigation: page 0 is
    // Home and page 1 is Settings, so diagnostics stay available.
    val pagerState = rememberPagerState(
        initialPage = if (isFullFeatured) initialPage else if (initialPage == 4) 1 else 0,
        pageCount = { if (isFullFeatured) MainPagerConfig.PAGE_COUNT else 2 },
    )
    val mainPagerState = rememberMainPagerState(
        pagerState = pagerState,
        animatePageChanges = { glassRailState?.let { !it.expanded } ?: !useNavigationRail },
    )
    val pagerMode = PagerInterceptionMode.entries.getOrElse(pagerInterceptionMode) {
        PagerInterceptionMode.Native
    }
    val interceptPagerGestures = pagerMode == PagerInterceptionMode.CrossAxis

    val enableNavigationBadge = LocalEnableNavigationBadge.current
    val glassBackground = LocalGlassBackground.current
    val badgeEnabled = enableNavigationBadge && isFullFeatured
    val moduleViewModel = viewModel<ModuleViewModel>()
    val moduleUiState by moduleViewModel.uiState.collectAsStateWithLifecycle()

    val superUserViewModel = viewModel<SuperUserViewModel>()
    val grantedUidCount by remember(superUserViewModel) {
        superUserViewModel.uiState
            .map { state -> state.groupedApps.count { it.anyAllowSu } }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(0)

    LifecycleResumeEffect(isFullFeatured, moduleViewModel) {
        if (isFullFeatured) {
            val state = moduleViewModel.uiState.value
            if (!state.hasLoaded && !state.isRefreshing) {
                moduleViewModel.initializePreferences()
                moduleViewModel.fetchModuleList()
            }
        }
        onPauseOrDispose {}
    }

    LaunchedEffect(isFullFeatured, moduleViewModel) {
        if (isFullFeatured) {
            val state = moduleViewModel.uiState.first { it.hasLoaded }
            moduleViewModel.syncModuleUpdateInfo(state.modules)
        }
    }

    LaunchedEffect(isFullFeatured, superUserViewModel) {
        if (isFullFeatured) {
            val state = superUserViewModel.uiState.value
            if (!state.hasLoaded && !state.isRefreshing) {
                superUserViewModel.initializePreferences()
                superUserViewModel.loadAppList()
            }
        }
    }

    // Loading the app list just for a badge is too expensive; read the kernel allowlist instead.
    var superuserCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(badgeEnabled, grantedUidCount) {
        superuserCount = if (badgeEnabled) withContext(Dispatchers.IO) { getSuperuserCount() } else 0
    }

    val navigationBadge = if (badgeEnabled) {
        NavigationBadgeState(
            superuserCount = superuserCount,
            moduleEnabledCount = moduleUiState.modules.count { it.enabled },
            moduleUpdatableCount = moduleUiState.updateInfo.count { it.value.downloadUrl.isNotBlank() },
        )
    } else {
        NavigationBadgeState()
    }
    val surfaceColor = when (uiMode) {
        UiMode.Material -> MaterialTheme.colorScheme.surface
        UiMode.Miuix, UiMode.Aurora -> MiuixTheme.colorScheme.surface
    }
    // Material gets the progressive bottom-bar blur; Miuix/Aurora keep
    // their glass bar. Both sample the pager through this backdrop.
    val blurBackdrop = rememberBlurBackdrop(
        enableBlur && !useNavigationRail && !enableFloatingBottomBar,
        backgroundColor = surfaceColor
    )

    val backdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)

    val settledPage = mainPagerState.pagerState.settledPage
    LaunchedEffect(settledPage) {
        // Report the full-featured page index so the persisted selection is
        // not clobbered by the limited-mode mapping (Settings is page 1 there).
        onPageChanged(if (!isFullFeatured && settledPage == 1) 4 else settledPage)
    }

    val currentPage = mainPagerState.pagerState.currentPage
    LaunchedEffect(currentPage) {
        mainPagerState.syncPage()
    }

    MainScreenBackHandler(mainPagerState, navController)

    CompositionLocalProvider(
        LocalMainPagerState provides mainPagerState
    ) {
        val contentReady = rememberContentReady()
        val pagerFlingBehavior = flingBehavior(
            state = mainPagerState.pagerState,
            snapAnimationSpec = PagerNavigationSpringSpec,
        )
        val pagerContent = @Composable { bottomInnerPadding: Dp ->
            Box(modifier = if (blurBackdrop != null) Modifier.layerBackdrop(blurBackdrop) else Modifier) {
                HorizontalPager(
                    modifier = Modifier
                        .then(if (uiMode != UiMode.Material) Modifier.focusRestorer() else Modifier)
                        .pagerGestureOverride(
                            pagerState = mainPagerState.pagerState,
                            flingBehavior = pagerFlingBehavior,
                            mode = pagerMode,
                            enabled = true,
                        )
                        .then(if (enableFloatingBottomBar && isRuntimeShaderSupported()) Modifier.layerBackdrop(backdrop) else Modifier),
                    state = mainPagerState.pagerState,
                    beyondViewportPageCount = if (contentReady) 3 else 0,
                    overscrollEffect = null,
                    userScrollEnabled = !interceptPagerGestures,
                    pageNestedScrollConnection = if (interceptPagerGestures) {
                        PagerGestureNestedScrollConnection
                    } else {
                        pageNestedScrollConnection(
                            state = mainPagerState.pagerState,
                            orientation = androidx.compose.foundation.gestures.Orientation.Horizontal,
                        )
                    },
                    flingBehavior = pagerFlingBehavior,
                ) { page ->
                    val isCurrentPage = page == settledPage
                    MainPagerPage(page, uiMode, railAnimating) {
                        when {
                            page == 0 -> if (contentReady || isCurrentPage) HomePager(navController, bottomInnerPadding, isCurrentPage)
                            !isFullFeatured -> if (contentReady || isCurrentPage) SettingPager(navController, bottomInnerPadding, isCurrentPage)
                            page == 1 -> if (contentReady || isCurrentPage) SuperUserPager(navController, bottomInnerPadding, isCurrentPage)
                            page == 2 -> if (contentReady || isCurrentPage) TuningScreen(bottomInnerPadding, showBackButton = false)
                            page == 3 -> if (contentReady || isCurrentPage) ModulePager(bottomInnerPadding, isCurrentPage)
                            page == 4 -> if (contentReady || isCurrentPage) SettingPager(navController, bottomInnerPadding, isCurrentPage)
                        }
                    }
                }
            }
        }

        if (useNavigationRail) {
            val startInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Start)
            val navBarBottomPadding = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

            when (uiMode) {
                UiMode.Material -> androidx.compose.material3.Scaffold(
                    containerColor = if (glassBackground) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ) {
                    Row {
                        if (materialRailState != null) {
                            NavigationRailMaterial(navigationBadge, materialRailState)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .consumeWindowInsets(startInsets)
                        ) {
                            pagerContent(navBarBottomPadding)
                        }
                    }
                }

                UiMode.Miuix, UiMode.Aurora -> Scaffold(popupHost = {}) { _ ->
                    if (glassRailState != null) {
                        NavigationRailMiuix(navigationBadge, glassRailState) { pagerContent(navBarBottomPadding) }
                    } else {
                        pagerContent(navBarBottomPadding)
                    }
                }
            }
        } else {
            val bottomBar = @Composable {
                Box(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BottomBar(
                        blurBackdrop = blurBackdrop,
                        backdrop = backdrop,
                        navigationBadge = navigationBadge,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }

            when (uiMode) {
                UiMode.Material -> androidx.compose.material3.Scaffold(
                    bottomBar = bottomBar,
                    containerColor = if (glassBackground) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ) { innerPadding ->
                    pagerContent(innerPadding.calculateBottomPadding())
                }

                UiMode.Miuix, UiMode.Aurora -> Scaffold(bottomBar = bottomBar, popupHost = {}) { innerPadding ->
                    pagerContent(innerPadding.calculateBottomPadding())
                }
            }
        }
    }
}

@Composable
private fun MainPagerPage(
    page: Int,
    uiMode: UiMode,
    railAnimating: (() -> Boolean)?,
    content: @Composable () -> Unit,
) {
    if (railAnimating == null) {
        content()
        return
    }

    val pagerState = LocalMainPagerState.current.pagerState
    val freeze = remember(pagerState, page, railAnimating) {
        derivedStateOf {
            kotlin.math.abs(page - pagerState.currentPage - pagerState.currentPageOffsetFraction) >= 1f && railAnimating()
        }
    }
    // Update preloaded pages at rest, before the next swipe can expose their old layout.
    val shouldFreeze = remember(freeze) { { freeze.value } }
    when (uiMode) {
        UiMode.Miuix, UiMode.Aurora -> WithMiuixPageRailInsets(shouldFreeze, content)
        UiMode.Material -> Box(remember(shouldFreeze) { Modifier.keepPageWidthWhileFrozen(shouldFreeze) }) { content() }
    }
}

private fun Modifier.keepPageWidthWhileFrozen(freeze: () -> Boolean): Modifier {
    var lastWidth: Constraints? = null
    return clipToBounds().layout { measurable, constraints ->
        val held = lastWidth
        val used = if (freeze() && held != null) {
            constraints.copy(minWidth = held.minWidth, maxWidth = held.maxWidth)
        } else {
            constraints.also { lastWidth = it }
        }
        val placeable = measurable.measure(used)
        layout(constraints.constrainWidth(placeable.width), placeable.height) {
            placeable.placeRelative(0, 0)
        }
    }
}


@Composable
private fun MainScreenBackHandler(
    mainState: MainPagerState,
    navController: Navigator,
) {
    val isPagerBackHandlerEnabled by remember {
        derivedStateOf {
            navController.current() is Route.Main && navController.backStackSize() == 1 && mainState.selectedPage != 0
        }
    }

    val navEventState = rememberNavigationEventState(NavigationEventInfo.None)

    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = isPagerBackHandlerEnabled,
        onBackCompleted = {
            mainState.animateToPage(0)
        }
    )
}
