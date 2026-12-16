package xx.gusss.ksu.ui.theme

import androidx.compose.material3.ColorScheme
import top.yukonga.miuix.kmp.theme.Colors

/**
 * Translucent surface tokens used while a custom background image is set.
 *
 * The background layer (pre-blurred, dimmed) is drawn behind the whole UI;
 * page/scaffold tokens go (nearly) transparent so the image shows through
 * top to bottom, while card/container tokens keep a frosted-glass tint
 * around 0.42 alpha in both dark and light themes, so the image stays
 * clearly visible through the cards like the concept mockups. Dialog and
 * menu level containers stay a step more opaque for readability. Because
 * the blur is baked into the background bitmap, these "glass" cards need
 * no per-frame backdrop capture and scrolling stays cheap. When no
 * background is set the schemes are used untouched, so the UI looks
 * exactly as before.
 */
fun ColorScheme.withGlassSurfaces(): ColorScheme = copy(
    background = background.copy(alpha = 0f),
    surface = surface.copy(alpha = 0.12f),
    surfaceVariant = surfaceVariant.copy(alpha = 0.42f),
    surfaceBright = surfaceBright.copy(alpha = 0.42f),
    surfaceDim = surfaceDim.copy(alpha = 0.22f),
    surfaceContainerLowest = surfaceContainerLowest.copy(alpha = 0.38f),
    surfaceContainerLow = surfaceContainerLow.copy(alpha = 0.40f),
    surfaceContainer = surfaceContainer.copy(alpha = 0.42f),
    surfaceContainerHigh = surfaceContainerHigh.copy(alpha = 0.55f),
    surfaceContainerHighest = surfaceContainerHighest.copy(alpha = 0.62f),
    primaryContainer = primaryContainer.copy(alpha = 0.45f),
    secondaryContainer = secondaryContainer.copy(alpha = 0.45f),
    tertiaryContainer = tertiaryContainer.copy(alpha = 0.45f),
    errorContainer = errorContainer.copy(alpha = 0.55f),
    primaryFixed = primaryFixed.copy(alpha = 0.60f),
    primaryFixedDim = primaryFixedDim.copy(alpha = 0.60f),
    secondaryFixed = secondaryFixed.copy(alpha = 0.60f),
    secondaryFixedDim = secondaryFixedDim.copy(alpha = 0.60f),
    tertiaryFixed = tertiaryFixed.copy(alpha = 0.60f),
    tertiaryFixedDim = tertiaryFixedDim.copy(alpha = 0.60f),
    outlineVariant = outlineVariant.copy(alpha = 0.55f),
)

fun Colors.withGlassSurfaces(): Colors = copy(
    background = background.copy(alpha = 0f),
    surface = surface.copy(alpha = 0.15f),
    surfaceContainer = surfaceContainer.copy(alpha = 0.42f),
    surfaceContainerHigh = surfaceContainerHigh.copy(alpha = 0.55f),
    primaryContainer = primaryContainer.copy(alpha = 0.45f),
    secondaryContainer = secondaryContainer.copy(alpha = 0.45f),
    secondaryContainerVariant = secondaryContainerVariant.copy(alpha = 0.45f),
    tertiaryContainer = tertiaryContainer.copy(alpha = 0.45f),
    errorContainer = errorContainer.copy(alpha = 0.55f),
)
