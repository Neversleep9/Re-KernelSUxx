package xx.gusss.ksu.ui.component.bottombar

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import xx.gusss.ksu.Natives
import xx.gusss.ksu.R
import xx.gusss.ksu.ui.LocalMainPagerState
import xx.gusss.ksu.ui.theme.LocalGlassBackground
import xx.gusss.ksu.ui.theme.LocalProgressiveBlurRadius
import xx.gusss.ksu.ui.util.progressiveBarBlur
import top.yukonga.miuix.kmp.blur.LayerBackdrop

@Composable
fun BottomBarMaterial(navigationBadge: NavigationBadgeState, blurBackdrop: LayerBackdrop? = null) {
    val fullFeatured = Natives.isFullFeatured()

    val mainPagerState = LocalMainPagerState.current

    // Limited mode only exposes Home (page 0) and Settings (page 1 there).
    val allItems = listOf(
        Triple(R.string.home, Icons.Filled.Home, Icons.Outlined.Home),
        Triple(R.string.superuser, Icons.Filled.Shield, Icons.Outlined.Shield),
        Triple(R.string.tuning_title, Icons.Filled.Tune, Icons.Outlined.Tune),
        Triple(R.string.module, Icons.Filled.Extension, Icons.Outlined.Extension),
        Triple(R.string.settings, Icons.Filled.Settings, Icons.Outlined.Settings)
    )
    val pages = if (fullFeatured) listOf(0, 1, 2, 3, 4) else listOf(0, 4)
    val items = pages.map { allItems[it] }

    val progressiveRadius = LocalProgressiveBlurRadius.current
    val useProgressiveBlur = blurBackdrop != null && progressiveRadius > 0f
    Box(
        modifier = Modifier.progressiveBarBlur(
            backdrop = blurBackdrop,
            radiusDp = progressiveRadius,
            blendColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
        )
    ) {
    ShortNavigationBar(
        // Slightly stronger tint than the cards so the bar reads as the
        // concept's floating glass pill over bright parts of the image.
        // With progressive blur the blurred backdrop provides the tint.
        containerColor = when {
            useProgressiveBlur -> Color.Transparent
            LocalGlassBackground.current ->
                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.52f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
        )
    ) {
        items.forEachIndexed { itemIndex, (label, selectedIcon, unselectedIcon) ->
            val page = if (fullFeatured) pages[itemIndex] else itemIndex
            val selected = mainPagerState.selectedPage == page
            ShortNavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        mainPagerState.animateToPage(page)
                    }
                },
                icon = {
                    NavigationIconWithBadge(
                        icon = if (selected) selectedIcon else unselectedIcon,
                        contentDescription = stringResource(label),
                        badge = badgeFor(pages[itemIndex], navigationBadge),
                    )
                },
                label = {
                    Text(
                        stringResource(label),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
    }
}

@Composable
internal fun NavigationIconWithBadge(
    icon: ImageVector,
    contentDescription: String?,
    badge: NavBadge?,
) {
    if (badge != null) {
        BadgedBox(
            badge = {
                when (badge.tone) {
                    BadgeTone.Alert -> Badge {
                        Text(badge.count.toString())
                    }

                    BadgeTone.Accent -> Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(badge.count.toString())
                    }
                }
            }
        ) {
            Icon(icon, contentDescription)
        }
    } else {
        Icon(icon, contentDescription)
    }
}
