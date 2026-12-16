package xx.gusss.ksu.ui.component.material

import android.os.Build
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExpandedFullScreenContainedSearchBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberContainedSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge

/**
 * Search chrome split into pieces so the collapsed search field can float
 * as a pill above the bottom bar (iOS style) while the title bar stays on
 * top: [TopBar] for the scaffold top bar slot, [FloatingPill] overlaid at
 * the bottom of the page content, and [Expanded] for the full-screen
 * search overlay. With floatingPill off, [TopBar] keeps the search field
 * under the title as before and [FloatingPill] draws nothing.
 */
class SearchAppBarHolder internal constructor(
    internal val floatingPill: Boolean,
) {
    // Snapshot state so the pieces recompose when the captured search
    // state (query, expanded) changes in rememberSearchAppBar.
    internal var topBarContent: @Composable () -> Unit by mutableStateOf({})
    internal var pillContent: @Composable (Modifier) -> Unit by mutableStateOf({})
    internal var expandedContent: @Composable () -> Unit by mutableStateOf({})

    @Composable
    fun TopBar() = topBarContent()

    @Composable
    fun FloatingPill(modifier: Modifier = Modifier) {
        if (floatingPill) pillContent(modifier)
    }

    @Composable
    fun Expanded() = expandedContent()
}

@Composable
fun rememberSearchAppBar(
    title: @Composable () -> Unit,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onClearClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    floatingPill: Boolean = false,
    defaultContent: @Composable BoxScope.(bottomPadding: Dp, closeSearch: () -> Unit) -> Unit = { _, _ -> },
    searchContent: @Composable BoxScope.(bottomPadding: Dp, closeSearch: () -> Unit) -> Unit = { _, _ -> }
): SearchAppBarHolder {
    val holder = remember(floatingPill) { SearchAppBarHolder(floatingPill) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val scaledDensity = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }

    val hasFocusReassignBug = Build.VERSION.SDK_INT <= 27
    val focusRequester = remember { FocusRequester() }

    val scope = rememberCoroutineScope()
    val searchBarState = rememberContainedSearchBarState()
    val textFieldState = rememberTextFieldState()
    val currentQuery = textFieldState.text.toString()
    val latestSearchText by rememberUpdatedState(searchText)
    val isSearchExpanded = searchBarState.currentValue != SearchBarValue.Collapsed || searchBarState.targetValue != SearchBarValue.Collapsed
    var previousSearchBarValue by remember { mutableStateOf(searchBarState.currentValue) }
    var shouldClearOnCollapse by remember { mutableStateOf(true) }
    val clearSearchText: () -> Unit = {
        textFieldState.setTextAndPlaceCursorAtEnd("")
        onClearClick()
    }
    val collapseAndClear: () -> Unit = {
        shouldClearOnCollapse = false
        clearSearchText()
        scope.launch { searchBarState.animateToCollapsed() }
        keyboardController?.hide()
    }

    DisposableEffect(Unit) {
        onDispose {
            keyboardController?.hide()
        }
    }

    LaunchedEffect(searchText) {
        val current = textFieldState.text.toString()
        if (current != searchText) {
            textFieldState.setTextAndPlaceCursorAtEnd(searchText)
        }
    }

    LaunchedEffect(textFieldState, latestSearchText) {
        snapshotFlow { textFieldState.text.toString() }
            .distinctUntilChanged()
            .collect { value ->
                if (value != latestSearchText) {
                    onSearchTextChange(value)
                }
            }
    }

    LaunchedEffect(searchBarState) {
        snapshotFlow { searchBarState.currentValue }
            .distinctUntilChanged()
            .collect { value ->
                val collapsedFromExpanded =
                    previousSearchBarValue != SearchBarValue.Collapsed && value == SearchBarValue.Collapsed
                previousSearchBarValue = value
                if (collapsedFromExpanded) {
                    if (shouldClearOnCollapse) {
                        clearSearchText()
                    }
                    shouldClearOnCollapse = true
                    keyboardController?.hide()
                    scope.launch {
                        if (hasFocusReassignBug) delay(100)
                        focusManager.clearFocus()
                    }
                }
            }
    }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded && hasFocusReassignBug) {
            delay(100)
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    BackHandler(isSearchExpanded) {
        if (isSearchExpanded) {
            collapseAndClear()
        }
    }

    val isInputFieldEnabled = !hasFocusReassignBug || isSearchExpanded

    val inputField: @Composable () -> Unit = {
        val expandOnTapModifier = if (hasFocusReassignBug && !isSearchExpanded) {
            Modifier.pointerInput(Unit) {
                detectTapGestures {
                    scope.launch { searchBarState.animateToExpanded() }
                }
            }
        } else {
            Modifier
        }
        CompositionLocalProvider(LocalDensity provides scaledDensity) {
            SearchBarDefaults.InputField(
                modifier = expandOnTapModifier.focusRequester(focusRequester),
                enabled = isInputFieldEnabled,
                textFieldState = textFieldState,
                searchBarState = searchBarState,
                onSearch = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
                leadingIcon = {
                    if (isSearchExpanded) {
                        IconButton(
                            modifier = Modifier.padding(end = 8.dp),
                            onClick = { collapseAndClear() },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null)
                        }
                    } else {
                        Icon(Icons.Filled.Search, null)
                    }
                },
                trailingIcon = {
                    if (isSearchExpanded && currentQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { clearSearchText() },
                            content = { Icon(Icons.Filled.Close, null) }
                        )
                    }
                },
                interactionSource = interactionSource
            )
        }
    }

    holder.topBarContent = {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                LargeFlexibleTopAppBar(
                    title = title,
                    colors = expressiveTopAppBarColors(),
                    navigationIcon = { if (navigationIcon != null) navigationIcon() },
                    actions = { if (actions != null) actions() },
                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    scrollBehavior = scrollBehavior
                )

                if (!floatingPill) {
                    SearchBar(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 13.dp),
                        state = searchBarState,
                        inputField = inputField,
                        colors = SearchBarDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                    )
                }
            }
        }
    }

    holder.pillContent = { modifier ->
        // The collapsed field itself is the pill; tapping it expands the
        // same full-screen search as the top placement did, so keyboard
        // and list behaviour are unchanged. It only overlays the list,
        // whose bottom padding clears it.
        if (!isSearchExpanded) {
            SearchBar(
                modifier = modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp),
                state = searchBarState,
                inputField = inputField,
                shape = CircleShape,
                colors = SearchBarDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                shadowElevation = 8.dp,
            )
        }
    }

    holder.expandedContent = {
        ExpandedFullScreenContainedSearchBar(
            state = searchBarState,
            inputField = inputField,
            windowInsets = { SearchBarDefaults.fullScreenWindowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal) },
            content = {
                WindowNavigationEventBridge()
                val bottomPadding = SearchBarDefaults.fullScreenWindowInsets.asPaddingValues().calculateBottomPadding()
                Box(modifier = Modifier.fillMaxSize()) {
                    if (currentQuery.isNotEmpty()) {
                        searchContent(bottomPadding, collapseAndClear)
                    } else {
                        defaultContent(bottomPadding, collapseAndClear)
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(bottom = 16.dp)
                    ) {
                        SnackBarHost(hostState = snackbarHostState)
                    }
                }
            }
        )
    }

    return holder
}

@Composable
fun SearchAppBar(
    title: @Composable () -> Unit,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onClearClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    defaultContent: @Composable BoxScope.(bottomPadding: Dp, closeSearch: () -> Unit) -> Unit = { _, _ -> },
    searchContent: @Composable BoxScope.(bottomPadding: Dp, closeSearch: () -> Unit) -> Unit = { _, _ -> }
) {
    val holder = rememberSearchAppBar(
        title = title,
        searchText = searchText,
        onSearchTextChange = onSearchTextChange,
        onClearClick = onClearClick,
        snackbarHostState = snackbarHostState,
        navigationIcon = navigationIcon,
        actions = actions,
        scrollBehavior = scrollBehavior,
        defaultContent = defaultContent,
        searchContent = searchContent,
    )
    holder.TopBar()
    holder.Expanded()
}
