package xx.gusss.ksu.ui.viewmodel

import androidx.compose.runtime.Immutable
import xx.gusss.ksu.ui.UiMode
import xx.gusss.ksu.ui.theme.AppSettings

@Immutable
data class MainActivityUiState(
    val appSettings: AppSettings,
    val pageScale: Float,
    val enableBlur: Boolean,
    val progressiveBlurRadius: Float = 25f,
    val enableFloatingBottomBar: Boolean,
    val enableNavigationBadge: Boolean,
    val enableSwipeDismiss: Boolean,
    val pagerInterceptionMode: Int,
    val moduleDescriptionMaxLines: Int = 4,
    val customBackgroundVersion: Long = 0L,
    val customBackgroundBlur: Float = 18f,
    val customBackgroundDim: Float = 0.32f,
    val customBackgroundGlassOpacity: Float = 0.42f,
    val customBackgroundAccent: Int = 0,
    val uiMode: UiMode,
)
