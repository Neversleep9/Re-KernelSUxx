package xx.gusss.ksu.ui.component.material

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import xx.gusss.ksu.ui.theme.LocalGlassBackground

@Composable
fun ExpressiveScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color? = null,
    contentColor: Color? = null,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    // Over a custom background the page scaffold must not stack its own
    // tint under the glass cards, or the image disappears behind them.
    val resolvedContainerColor = containerColor ?: if (LocalGlassBackground.current) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val resolvedContentColor = contentColor ?: if (containerColor != null) {
        contentColorFor(containerColor)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = resolvedContainerColor,
        contentColor = resolvedContentColor,
        contentWindowInsets = contentWindowInsets,
        content = content,
    )
}

@Composable
fun expressiveTopAppBarColors(
    containerColor: Color? = null,
    scrolledContainerColor: Color? = null,
): TopAppBarColors {
    val glass = LocalGlassBackground.current
    val resolvedContainerColor = containerColor ?: if (glass) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    // Once content scrolls under it, the bar gets the frosted card tint
    // (already translucent in the glass scheme) for readability.
    val resolvedScrolledColor = scrolledContainerColor ?: if (glass) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        resolvedContainerColor
    }
    return TopAppBarDefaults.topAppBarColors(
        containerColor = resolvedContainerColor,
        scrolledContainerColor = resolvedScrolledColor,
    )
}
