package xx.gusss.ksu.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

val LocalPageBackdrop = compositionLocalOf<LayerBackdrop?> { null }

@Composable
fun rememberBlurBackdrop(
    enableBlur: Boolean,
    backgroundColor: Color? = null,
): LayerBackdrop? {
    if (!enableBlur || !isRuntimeShaderSupported()) return null
    // Material mode has no MiuixTheme, so callers there pass their surface.
    return rememberLayerBackdrop(
        backgroundColor = backgroundColor ?: MiuixTheme.colorScheme.surface
    )
}

/**
 * Progressive (gradient falloff) backdrop blur for a bottom bar: full
 * blur at the bottom edge fading out towards the content above it.
 * No-op without a backdrop or with a zero radius.
 */
@Composable
fun Modifier.progressiveBarBlur(
    backdrop: Backdrop?,
    radiusDp: Float,
    blendColor: Color,
): Modifier {
    if (backdrop == null || radiusDp <= 0f || !isRuntimeShaderSupported()) return this
    val colors = remember(blendColor) {
        BlurDefaults.blurColors(blendColors = listOf(BlendColorEntry(blendColor)))
    }
    return progressiveTextureBlur(
        backdrop = backdrop,
        shape = RectangleShape,
        gradient = ProgressiveBlur.Bottom,
        blurRadius = radiusDp,
        colors = colors,
    )
}
