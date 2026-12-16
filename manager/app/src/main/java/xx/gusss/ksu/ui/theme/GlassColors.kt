package xx.gusss.ksu.ui.theme

import androidx.compose.material3.ColorScheme
import top.yukonga.miuix.kmp.theme.Colors

/**
 * Translucent surface tokens used while a custom background image is set.
 *
 * The background layer (pre-blurred, dimmed) is drawn behind the whole UI;
 * scaffolds become mostly transparent so the image shows through, while
 * card/container tokens keep enough opacity for readable text. Because the
 * blur is baked into the background bitmap, these "glass" cards need no
 * per-frame backdrop capture and scrolling stays cheap. When no background
 * is set the schemes are used untouched, so the UI looks exactly as before.
 */
fun ColorScheme.withGlassSurfaces(): ColorScheme = copy(
    background = background.copy(alpha = 0.25f),
    surface = surface.copy(alpha = 0.55f),
    surfaceVariant = surfaceVariant.copy(alpha = 0.68f),
    surfaceBright = surfaceBright.copy(alpha = 0.68f),
    surfaceDim = surfaceDim.copy(alpha = 0.45f),
    surfaceContainerLowest = surfaceContainerLowest.copy(alpha = 0.68f),
    surfaceContainerLow = surfaceContainerLow.copy(alpha = 0.68f),
    surfaceContainer = surfaceContainer.copy(alpha = 0.30f),
    surfaceContainerHigh = surfaceContainerHigh.copy(alpha = 0.80f),
    surfaceContainerHighest = surfaceContainerHighest.copy(alpha = 0.85f),
    primaryContainer = primaryContainer.copy(alpha = 0.72f),
    secondaryContainer = secondaryContainer.copy(alpha = 0.72f),
    tertiaryContainer = tertiaryContainer.copy(alpha = 0.72f),
    errorContainer = errorContainer.copy(alpha = 0.80f),
    primaryFixed = primaryFixed.copy(alpha = 0.85f),
    primaryFixedDim = primaryFixedDim.copy(alpha = 0.85f),
    secondaryFixed = secondaryFixed.copy(alpha = 0.85f),
    secondaryFixedDim = secondaryFixedDim.copy(alpha = 0.85f),
    tertiaryFixed = tertiaryFixed.copy(alpha = 0.85f),
    tertiaryFixedDim = tertiaryFixedDim.copy(alpha = 0.85f),
)

fun Colors.withGlassSurfaces(): Colors = copy(
    background = background.copy(alpha = 0.25f),
    surface = surface.copy(alpha = 0.45f),
    surfaceContainer = surfaceContainer.copy(alpha = 0.68f),
    surfaceContainerHigh = surfaceContainerHigh.copy(alpha = 0.78f),
    primaryContainer = primaryContainer.copy(alpha = 0.72f),
    secondaryContainer = secondaryContainer.copy(alpha = 0.72f),
    secondaryContainerVariant = secondaryContainerVariant.copy(alpha = 0.72f),
    tertiaryContainer = tertiaryContainer.copy(alpha = 0.72f),
    errorContainer = errorContainer.copy(alpha = 0.80f),
)
