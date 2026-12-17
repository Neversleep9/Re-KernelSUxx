package xx.gusss.ksu.ui.screen.colorpalette

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialkolor.dynamiccolor.ColorSpec
import xx.gusss.ksu.R
import xx.gusss.ksu.ui.component.background.CustomBackground
import xx.gusss.ksu.ui.component.background.rememberCustomBackgroundBitmap
import xx.gusss.ksu.ui.component.miuix.ScaleDialog
import xx.gusss.ksu.ui.theme.AppSettings
import xx.gusss.ksu.ui.theme.ColorMode
import xx.gusss.ksu.ui.theme.LocalEnableBlur
import xx.gusss.ksu.ui.theme.PaletteStyle
import xx.gusss.ksu.ui.theme.keyColorOptions
import xx.gusss.ksu.ui.theme.rememberMiuixThemeController
import xx.gusss.ksu.ui.theme.withPureBlackBackground
import xx.gusss.ksu.ui.util.LocalPageBackdrop
import xx.gusss.ksu.ui.util.overScrollTopAppBar
import xx.gusss.ksu.ui.util.rememberBlurBackdrop
import xx.gusss.ksu.ui.util.shouldShowSplitPane
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ColorPaletteScreenMiuix(
    state: ColorPaletteUiState,
    actions: ColorPaletteScreenActions,
    aurora: Boolean = false,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlurState = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlurState)
    val uiState = state.uiState
    val wide = shouldShowSplitPane()

    Scaffold(
        topBar = {
            GlassTopAppBar(
                backdrop = backdrop,
                progressiveBlur = true,
                expandable = !wide,
                title = stringResource(R.string.settings_theme),
                navigationIcon = {
                    GlassIconButton(
                        onClick = actions.onBack
                    ) {
                        val layoutDirection = LocalLayoutDirection.current
                        Icon(
                            modifier = Modifier.size(28.dp).graphicsLayer {
                                if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
                            },
                            imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
                            contentDescription = null,
                            tint = colorScheme.onBackground
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        val showScaleDialog = rememberSaveable { mutableStateOf(false) }

        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollTopAppBar(scrollBehavior)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = innerPadding,
                overscrollEffect = null,
            ) {
                if (aurora) {
                    item(key = "auroraThemeBanner") {
                        AuroraThemeBanner()
                    }
                }
                item(key = "themePreviews") {
                    ThemeModePreviews(state, wide, aurora, actions.onSetThemeMode)
                }
                if (aurora) {
                    item(key = "auroraAccent") {
                        AuroraAccentStrip(state)
                    }
                }
                item(key = "themePreferences") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    ) {
                        FollowSystemSetting(state.currentColorMode, aurora, actions.onSetThemeMode)
                        SwitchPreference(
                            title = stringResource(id = R.string.settings_monet),
                            startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.AutoAwesome, Color(0xFFBF5AF2)) }) else null,
                            checked = uiState.miuixMonet,
                            onCheckedChange = {
                                actions.onSetMiuixMonet(it)
                            }
                        )

                        AnimatedVisibility(
                            visible = uiState.miuixMonet
                        ) {
                            Column {
                                val colorItems = listOf(
                                    stringResource(id = R.string.settings_key_color_default),
                                    stringResource(id = R.string.color_red),
                                    stringResource(id = R.string.color_pink),
                                    stringResource(id = R.string.color_purple),
                                    stringResource(id = R.string.color_deep_purple),
                                    stringResource(id = R.string.color_indigo),
                                    stringResource(id = R.string.color_blue),
                                    stringResource(id = R.string.color_cyan),
                                    stringResource(id = R.string.color_teal),
                                    stringResource(id = R.string.color_green),
                                    stringResource(id = R.string.color_yellow),
                                    stringResource(id = R.string.color_amber),
                                    stringResource(id = R.string.color_orange),
                                    stringResource(id = R.string.color_brown),
                                    stringResource(id = R.string.color_blue_grey),
                                    stringResource(id = R.string.color_sakura),
                                )
                                val colorValues = listOf(0) + keyColorOptions
                                GlassDropdownPreference(
                                    backdrop = LocalPageBackdrop.current,
                                    title = stringResource(id = R.string.settings_key_color),
                                    startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.ColorLens, Color(0xFFFF375F)) }) else null,
                                    items = colorItems,
                                    selectedIndex = colorValues.indexOf(uiState.keyColor).takeIf { it >= 0 } ?: 0,
                                    onSelectedIndexChange = { index ->
                                        actions.onSetKeyColor(colorValues[index])
                                    }
                                )

                                val styles = PaletteStyle.entries
                                GlassDropdownPreference(
                                    backdrop = LocalPageBackdrop.current,
                                    title = stringResource(R.string.settings_color_style),
                                    startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.Palette, Color(0xFF5E5CE6)) }) else null,
                                    items = styles.map { it.name },
                                    selectedIndex = state.currentPaletteStyle.ordinal,
                                    onSelectedIndexChange = { index ->
                                        actions.onSetColorStyle(styles[index].name)
                                    },
                                )

                                val isCmf = state.currentPaletteStyle == PaletteStyle.Cmf
                                val specs = if (isCmf) listOf(ColorSpec.SpecVersion.SPEC_2026)
                                else ColorSpec.SpecVersion.entries.filter { it != ColorSpec.SpecVersion.SPEC_2026 }
                                GlassDropdownPreference(
                                    backdrop = LocalPageBackdrop.current,
                                    title = stringResource(R.string.settings_color_spec),
                                    startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.Tune, Color(0xFF64D2FF)) }) else null,
                                    items = specs.map { it.name },
                                    selectedIndex = specs.indexOf(state.currentColorSpec).coerceAtLeast(0),
                                    enabled = !isCmf,
                                    onSelectedIndexChange = { index ->
                                        actions.onSetColorSpec(specs[index].name)
                                    },
                                )
                                SwitchPreference(
                                    title = stringResource(R.string.settings_theme_pure_black),
                                    startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.DarkMode, Color(0xFF1C1C1E)) }) else null,
                                    summary = stringResource(R.string.settings_theme_pure_black_summary),
                                    checked = uiState.miuixPureBlack,
                                    onCheckedChange = actions.onSetMiuixPureBlack,
                                )
                            }
                        }
                    }
                }
                item(key = "interface") {
                    ThemeSettingsGroup(R.string.settings_theme_group_interface) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_enable_blur),
                                startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.BlurOn, Color(0xFF64D2FF)) }) else null,
                                summary = stringResource(id = R.string.settings_enable_blur_summary),
                                checked = uiState.enableBlur,
                                onCheckedChange = {
                                    actions.onSetEnableBlur(it)
                                }
                            )
                        }
                        var sliderValue by remember(uiState.pageScale) { mutableFloatStateOf(uiState.pageScale) }
                        ArrowPreference(
                            title = stringResource(id = R.string.settings_page_scale),
                            startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.ZoomIn, Color(0xFFFF9F0A)) }) else null,
                            summary = stringResource(id = R.string.settings_page_scale_summary),
                            endActions = {
                                Text(
                                    text = "${(sliderValue * 100).toInt()}%",
                                    color = colorScheme.onSurfaceVariantActions,
                                    fontSize = textStyles.body2.fontSize,
                                )
                            },
                            onClick = { showScaleDialog.value = true },
                            holdDownState = showScaleDialog.value,
                            bottomAction = {
                                Slider(
                                    value = sliderValue,
                                    onValueChange = { sliderValue = it },
                                    onValueChangeFinished = { actions.onSetPageScale(sliderValue) },
                                    valueRange = 0.8f..1.1f,
                                    showKeyPoints = true,
                                    keyPoints = listOf(0.8f, 0.9f, 1f, 1.1f),
                                    magnetThreshold = 0.01f,
                                    hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                )
                            },
                        )
                    }
                }
                item(key = "navigation") {
                    ThemeSettingsGroup(R.string.settings_theme_group_navigation) {
                        val bottomBarStyles = listOf(stringResource(R.string.profile_default), "iOS")
                        val bottomBarStyle = if (uiState.enableFloatingBottomBar) 1 else 0
                        GlassDropdownPreference(
                            backdrop = LocalPageBackdrop.current,
                            title = stringResource(R.string.settings_floating_bottom_bar),
                            startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.Dashboard, Color(0xFF30D158)) }) else null,
                            items = bottomBarStyles,
                            selectedIndex = bottomBarStyle,
                            onSelectedIndexChange = { actions.onSetEnableFloatingBottomBar(it == 1) },
                        )
                        SwitchPreference(
                            title = stringResource(id = R.string.settings_navigation_badge),
                            startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.Notifications, Color(0xFFFF453A)) }) else null,
                            summary = stringResource(id = R.string.settings_navigation_badge_summary),
                            checked = uiState.enableNavigationBadge,
                            onCheckedChange = actions.onSetEnableNavigationBadge,
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            SwitchPreference(
                                title = stringResource(id = R.string.settings_enable_predictive_back),
                                startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.ArrowBack, Color(0xFF0A84FF)) }) else null,
                                summary = stringResource(id = R.string.settings_enable_predictive_back_summary),
                                checked = uiState.enablePredictiveBack,
                                onCheckedChange = actions.onSetEnablePredictiveBack,
                            )
                        }
                        SwitchPreference(
                            title = stringResource(id = R.string.settings_enable_swipe_dismiss),
                            startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.Swipe, Color(0xFF30D158)) }) else null,
                            summary = stringResource(id = R.string.settings_enable_swipe_dismiss_summary),
                            checked = uiState.enableSwipeDismiss,
                            onCheckedChange = actions.onSetEnableSwipeDismiss,
                        )
                        GlassDropdownPreference(
                            backdrop = LocalPageBackdrop.current,
                            title = stringResource(id = R.string.settings_pager_gesture_mode),
                            startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.Gesture, Color(0xFFFF9F0A)) }) else null,
                            items = listOf(
                                stringResource(id = R.string.settings_pager_gesture_native),
                                stringResource(id = R.string.settings_pager_gesture_cross_axis),
                            ),
                            selectedIndex = uiState.pagerInterceptionMode,
                            onSelectedIndexChange = actions.onSetPagerInterceptionMode,
                        )
                    }
                }

                item(key = "module") {
                    ThemeSettingsGroup(R.string.module) {
                        var linesValue by remember(uiState.moduleDescriptionMaxLines) { mutableIntStateOf(uiState.moduleDescriptionMaxLines) }
                        BasicComponent(
                            title = stringResource(id = R.string.settings_module_description_max_lines),
                            startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.Notes, Color(0xFFFFD60A)) }) else null,
                            summary = stringResource(id = R.string.settings_module_description_max_lines_summary),
                            endActions = {
                                Text(
                                    text = "$linesValue " + stringResource(R.string.unit_lines),
                                    color = colorScheme.onSurfaceVariantActions,
                                    fontSize = textStyles.body2.fontSize,
                                )
                            },
                            bottomAction = {
                                Slider(
                                    value = linesValue.toFloat(),
                                    onValueChange = {
                                        linesValue = it.roundToInt()
                                    },
                                    onValueChangeFinished = {
                                        actions.onSetModuleDescriptionMaxLines(linesValue)
                                    },
                                    valueRange = 1f..5f,
                                    showKeyPoints = true,
                                    keyPoints = listOf(1f, 2f, 3f, 4f, 5f),
                                    magnetThreshold = 0.25f,
                                    hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                )
                            },
                        )
                    }
                }
                item {
                    Spacer(
                        Modifier.height(
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                    WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() +
                                    12.dp
                        )
                    )
                }
            }
        }
        ScaleDialog(
            show = showScaleDialog.value,
            onDismissRequest = { showScaleDialog.value = false },
            volumeState = { uiState.pageScale },
            onVolumeChange = actions.onSetPageScale,
        )
    }
}

@Composable
private fun ThemeModePreviews(state: ColorPaletteUiState, wide: Boolean, aurora: Boolean, onSetThemeMode: (Int) -> Unit) {
    val isDark = state.currentColorMode.usesDarkColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 12.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (aurora) {
            // Reuse the pre-blurred custom background inside the glass
            // panels; a minimum blur keeps the preview frosted even when
            // the user runs the background itself sharp.
            val background = rememberCustomBackgroundBitmap(
                version = state.uiState.customBackgroundVersion,
                blur = maxOf(state.uiState.customBackgroundBlur, 14f),
                onInvalid = {},
            )
            AuroraThemeModePreview(
                title = stringResource(R.string.settings_theme_mode_light),
                dark = false,
                colors = previewMonetColors(state, dark = false),
                background = background,
                selected = !isDark,
                onClick = { onSetThemeMode(ColorMode.LIGHT.value) },
                modifier = Modifier.weight(1f),
            )
            AuroraThemeModePreview(
                title = stringResource(R.string.settings_theme_mode_dark),
                dark = true,
                colors = previewMonetColors(state, dark = true),
                background = background,
                selected = isDark,
                onClick = { onSetThemeMode(ColorMode.DARK.value) },
                modifier = Modifier.weight(1f),
            )
            return@Row
        }
        ThemeModePreview(
            title = stringResource(R.string.settings_theme_mode_light),
            dark = false,
            wide = wide,
            colors = previewMonetColors(state, dark = false),
            selected = !isDark,
            onClick = { onSetThemeMode(ColorMode.LIGHT.value) },
            modifier = Modifier.weight(1f),
        )
        ThemeModePreview(
            title = stringResource(R.string.settings_theme_mode_dark),
            dark = true,
            wide = wide,
            colors = previewMonetColors(state, dark = true),
            selected = isDark,
            onClick = { onSetThemeMode(ColorMode.DARK.value) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FollowSystemSetting(mode: ColorMode, aurora: Boolean, onSetThemeMode: (Int) -> Unit) {
    val isDark = mode.usesDarkColors()
    SwitchPreference(
        title = stringResource(R.string.settings_theme_mode_system),
        startAction = if (aurora) ({ AuroraRowIcon(Icons.Rounded.BrightnessAuto, Color(0xFF0A84FF)) }) else null,
        checked = mode.isSystem,
        onCheckedChange = { followSystem ->
            val nextMode = if (followSystem) ColorMode.SYSTEM else if (isDark) ColorMode.DARK else ColorMode.LIGHT
            onSetThemeMode(nextMode.value)
        },
    )
}

@Composable
private fun ColorMode.usesDarkColors(): Boolean = isDark || (isSystem && isSystemInDarkTheme())

@Composable
private fun previewMonetColors(state: ColorPaletteUiState, dark: Boolean): Colors? {
    if (!state.uiState.miuixMonet) return null
    val settings = AppSettings(
        colorMode = if (dark) ColorMode.MONET_DARK else ColorMode.MONET_LIGHT,
        keyColor = state.uiState.keyColor,
        paletteStyle = state.currentPaletteStyle,
        colorSpec = state.currentColorSpec,
    )
    val colors = rememberMiuixThemeController(settings, darkTheme = dark).currentColors()
    return if (dark && state.uiState.miuixPureBlack) {
        remember(colors) { colors.withPureBlackBackground() }
    } else {
        colors
    }
}

@Composable
private fun ThemeModePreview(
    title: String,
    dark: Boolean,
    wide: Boolean,
    colors: Colors?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = colorScheme.primary
    Card(
        modifier = modifier.selectable(
            selected = selected,
            interactionSource = null,
            indication = null,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(bottom = 6.dp),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
    ) {
        ThemeModeIllustration(
            dark = dark,
            wide = wide,
            colors = colors,
            modifier = Modifier
                .fillMaxWidth()
                .squircleBorder(3.dp, if (selected) accent else Color.Transparent, 26.dp)
                .padding(6.dp),
        )
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            color = if (selected) accent else colorScheme.onSurfaceSecondary,
            style = textStyles.body2,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ThemeModeIllustration(dark: Boolean, wide: Boolean, colors: Colors?, modifier: Modifier = Modifier) {
    val gradient = remember { Brush.verticalGradient(listOf(Color(0xFF406EFF), Color(0xFF55B9FA))) }
    val panelColor = if (dark) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.2f)
    val lineColor = if (dark) Color.White.copy(alpha = 0.35f) else Color(0xFF285ABC).copy(alpha = 0.6f)
    Canvas(
        modifier = modifier
            .aspectRatio(if (wide) 2f else 1f)
            .squircleClip(20.dp),
    ) {
        if (colors == null) drawRect(brush = gradient) else drawRect(color = colors.background)

        val illustrationWidth = size.width * if (wide) 0.7f else 1f
        val start = (size.width - illustrationWidth) / 2f
        val unitX = illustrationWidth / 680f
        val unitY = size.height / 680f
        val cornerUnit = minOf(unitX, unitY)
        repeat(2) { panel ->
            val top = 148f + 208f * panel
            val containerColor = if (panel == 0) colors?.secondaryContainerVariant else colors?.surfaceContainer
            val contentColor = if (panel == 0) colors?.onSecondaryContainerVariant else colors?.onSurfaceContainer
            drawRoundRect(
                color = containerColor ?: panelColor,
                topLeft = Offset(start + 48f * unitX, top * unitY),
                size = Size(584f * unitX, 176f * unitY),
                cornerRadius = CornerRadius(44f * cornerUnit),
            )
            repeat(2) { line ->
                drawRoundRect(
                    color = contentColor ?: lineColor,
                    topLeft = Offset(start + 112f * unitX, (top + 52f + 48f * line) * unitY),
                    size = Size((if (line == 0) 460f else 312f) * unitX, 24f * unitY),
                    cornerRadius = CornerRadius(12f * cornerUnit),
                )
            }
        }
    }
}

@Composable
private fun ThemeSettingsGroup(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column {
        SmallTitle(text = stringResource(title))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
            content = content,
        )
    }
}

/** Aurora identity header so the theme screen matches the Aurora settings. */
@Composable
private fun AuroraThemeBanner() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 12.dp, end = 12.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.settings_theme),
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
                text = stringResource(R.string.settings_theme_summary),
                fontSize = 15.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

/** iOS-style colored icon square used by Aurora theme rows. */
@Composable
private fun AuroraRowIcon(icon: ImageVector, color: Color) {
    Box(
        modifier = Modifier
            .padding(end = 12.dp)
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = Color.White,
        )
    }
}

/** Aurora Light/Dark choice: large glass preview card with a mini UI inside. */
@Composable
private fun AuroraThemeModePreview(
    title: String,
    dark: Boolean,
    colors: Colors?,
    background: ImageBitmap?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = colorScheme.primary
    val base = colors?.background ?: if (dark) Color(0xFF101016) else Color(0xFFF2F2F7)
    val tint = if (dark) Color(0xFF2C2C3A) else Color(0xFFDCE6FF)
    val glass = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f)
    val bar = if (dark) Color.White.copy(alpha = 0.55f) else Color(0xFF3A3A4A).copy(alpha = 0.55f)
    val faintBar = bar.copy(alpha = 0.35f)
    Card(
        modifier = modifier.selectable(
            selected = selected,
            interactionSource = null,
            indication = null,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        cornerRadius = 28.dp,
        insideMargin = PaddingValues(10.dp),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.62f)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(tint, base)))
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    // Warm selected edge, Aurora's own identity rather
                    // than the Monet accent Material uses.
                    color = if (selected) Color(0xFFE8B87D) else Color.White.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(22.dp),
                ),
        ) {
            if (background != null) {
                Image(
                    bitmap = background,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                // Tone the same wallpaper toward light or dark so the
                // two panels read as the two modes of one background.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    (if (dark) Color.Black else Color.White).copy(alpha = 0.18f),
                                    (if (dark) Color.Black else Color.White).copy(alpha = 0.42f),
                                )
                            )
                        ),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(bar),
                )
                AuroraMiniGlassCard(glass, bar, faintBar, height = 64)
                AuroraMiniGlassCard(glass, bar, faintBar, height = 48)
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth(0.78f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(glass),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(4) { index ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (index == 0) accent else faintBar),
                        )
                    }
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.White,
                    )
                }
            }
        }
        // Pill behind the label so it stays readable over a bright
        // wallpaper, where plain text washed out.
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(horizontal = 14.dp, vertical = 3.dp),
                color = Color.White,
                style = textStyles.body2,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Accent taken from the custom background, shown as a soft gradient. */
@Composable
private fun AuroraAccentStrip(state: ColorPaletteUiState) {
    val context = LocalContext.current
    val version = state.uiState.customBackgroundVersion
    var extracted by remember(version) { mutableIntStateOf(0) }
    LaunchedEffect(version) {
        extracted = if (version == 0L) {
            0
        } else {
            withContext(Dispatchers.IO) { CustomBackground.extractAccentColor(context) }
        }
    }
    val accent = when {
        extracted != 0 -> Color(extracted)
        state.uiState.keyColor != 0 -> Color(state.uiState.keyColor)
        else -> colorScheme.primary
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_aurora_accent_wallpaper),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_aurora_accent_wallpaper_summary),
                fontSize = 14.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, colorScheme.primaryContainer, colorScheme.primary)
                        )
                    ),
            )
        }
    }
}

@Composable
private fun AuroraMiniGlassCard(glass: Color, bar: Color, faintBar: Color, height: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(glass)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(bar),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(faintBar),
        )
    }
}
