package xx.gusss.ksu.ui.component.material

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * iOS-style pill switch: accent track with a plain white thumb when on,
 * neutral track with a white thumb when off, no thumb icon. Material3
 * fixes the switch size, so only the colors change here.
 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: SwitchColors = expressiveSwitchColors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    showThumbIcon: Boolean = false,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        thumbContent = thumbContent,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource
    )
}

@Composable
fun expressiveSwitchColors(
    checkedThumbColor: Color = Color.White,
    checkedTrackColor: Color = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor: Color = Color.White,
    uncheckedTrackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
    disabledCheckedThumbColor: Color = Color.White.copy(alpha = 0.6f),
    disabledCheckedTrackColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
    disabledUncheckedThumbColor: Color = Color.White.copy(alpha = 0.6f),
    disabledUncheckedTrackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = checkedThumbColor,
    checkedTrackColor = checkedTrackColor,
    checkedBorderColor = Color.Transparent,
    uncheckedThumbColor = uncheckedThumbColor,
    uncheckedTrackColor = uncheckedTrackColor,
    uncheckedBorderColor = Color.Transparent,
    disabledCheckedThumbColor = disabledCheckedThumbColor,
    disabledCheckedTrackColor = disabledCheckedTrackColor,
    disabledCheckedBorderColor = Color.Transparent,
    disabledUncheckedThumbColor = disabledUncheckedThumbColor,
    disabledUncheckedTrackColor = disabledUncheckedTrackColor,
    disabledUncheckedBorderColor = Color.Transparent,
)
