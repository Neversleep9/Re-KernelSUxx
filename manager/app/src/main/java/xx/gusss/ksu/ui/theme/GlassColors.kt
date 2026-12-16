package xx.gusss.ksu.ui.theme

import androidx.compose.material3.ColorScheme
import top.yukonga.miuix.kmp.theme.Colors

/** Card glass alpha slider bounds; the default keeps the original look. */
const val GLASS_OPACITY_MIN = 0.15f
const val GLASS_OPACITY_MAX = 0.85f
const val GLASS_OPACITY_DEFAULT = 0.42f

/**
 * Translucent surface tokens used while a custom background image is set.
 *
 * The background layer (pre-blurred, dimmed) is drawn behind the whole UI;
 * page/scaffold tokens go (nearly) transparent so the image shows through
 * top to bottom, while card/container tokens keep a frosted-glass tint so
 * the image stays clearly visible through the cards like the concept
 * mockups. [opacity] is the card alpha the user picks with the glass
 * opacity slider (clear at the low end, tinted at the high end, like iOS
 * Liquid Glass); the other tokens keep their original offsets from it, so
 * the default 0.42 reproduces the previous fixed 0.38-0.42 card range.
 * Dialog and menu level containers stay a step more opaque for
 * readability. Because the blur is baked into the background bitmap, these
 * "glass" cards need no per-frame backdrop capture and scrolling stays
 * cheap. When no background is set the schemes are used untouched, so the
 * UI looks exactly as before.
 */
private fun Float.glassAlpha(offset: Float): Float =
    (this + offset).coerceIn(0.03f, 0.95f)

fun ColorScheme.withGlassSurfaces(opacity: Float = GLASS_OPACITY_DEFAULT): ColorScheme = copy(
    background = background.copy(alpha = 0f),
    surface = surface.copy(alpha = opacity.glassAlpha(-0.30f)),
    surfaceVariant = surfaceVariant.copy(alpha = opacity.glassAlpha(0f)),
    surfaceBright = surfaceBright.copy(alpha = opacity.glassAlpha(0f)),
    surfaceDim = surfaceDim.copy(alpha = opacity.glassAlpha(-0.20f)),
    surfaceContainerLowest = surfaceContainerLowest.copy(alpha = opacity.glassAlpha(-0.04f)),
    surfaceContainerLow = surfaceContainerLow.copy(alpha = opacity.glassAlpha(-0.02f)),
    surfaceContainer = surfaceContainer.copy(alpha = opacity.glassAlpha(0f)),
    surfaceContainerHigh = surfaceContainerHigh.copy(alpha = opacity.glassAlpha(0.13f)),
    surfaceContainerHighest = surfaceContainerHighest.copy(alpha = opacity.glassAlpha(0.20f)),
    primaryContainer = primaryContainer.copy(alpha = opacity.glassAlpha(0.03f)),
    secondaryContainer = secondaryContainer.copy(alpha = opacity.glassAlpha(0.03f)),
    tertiaryContainer = tertiaryContainer.copy(alpha = opacity.glassAlpha(0.03f)),
    errorContainer = errorContainer.copy(alpha = opacity.glassAlpha(0.13f)),
    primaryFixed = primaryFixed.copy(alpha = opacity.glassAlpha(0.18f)),
    primaryFixedDim = primaryFixedDim.copy(alpha = opacity.glassAlpha(0.18f)),
    secondaryFixed = secondaryFixed.copy(alpha = opacity.glassAlpha(0.18f)),
    secondaryFixedDim = secondaryFixedDim.copy(alpha = opacity.glassAlpha(0.18f)),
    tertiaryFixed = tertiaryFixed.copy(alpha = opacity.glassAlpha(0.18f)),
    tertiaryFixedDim = tertiaryFixedDim.copy(alpha = opacity.glassAlpha(0.18f)),
    outlineVariant = outlineVariant.copy(alpha = opacity.glassAlpha(0.13f)),
)

fun Colors.withGlassSurfaces(opacity: Float = GLASS_OPACITY_DEFAULT): Colors = copy(
    background = background.copy(alpha = 0f),
    surface = surface.copy(alpha = opacity.glassAlpha(-0.27f)),
    surfaceContainer = surfaceContainer.copy(alpha = opacity.glassAlpha(0f)),
    surfaceContainerHigh = surfaceContainerHigh.copy(alpha = opacity.glassAlpha(0.13f)),
    primaryContainer = primaryContainer.copy(alpha = opacity.glassAlpha(0.03f)),
    secondaryContainer = secondaryContainer.copy(alpha = opacity.glassAlpha(0.03f)),
    secondaryContainerVariant = secondaryContainerVariant.copy(alpha = opacity.glassAlpha(0.03f)),
    tertiaryContainer = tertiaryContainer.copy(alpha = opacity.glassAlpha(0.03f)),
    errorContainer = errorContainer.copy(alpha = opacity.glassAlpha(0.13f)),
)
