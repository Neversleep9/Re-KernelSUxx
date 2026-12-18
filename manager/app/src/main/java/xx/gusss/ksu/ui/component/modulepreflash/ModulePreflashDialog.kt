package xx.gusss.ksu.ui.component.modulepreflash

import androidx.compose.runtime.Composable
import xx.gusss.ksu.ui.LocalUiMode
import xx.gusss.ksu.ui.UiMode
import xx.gusss.ksu.ui.util.ModulePreflashResult

@Composable
fun ModulePreflashDialog(
    show: Boolean,
    results: List<ModulePreflashResult>,
    isInspecting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!show) return
    when (LocalUiMode.current) {
        UiMode.Miuix, UiMode.Aurora -> ModulePreflashDialogMiuix(
            show = true,
            results = results,
            isInspecting = isInspecting,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )
        UiMode.Material -> ModulePreflashDialogMaterial(
            show = true,
            results = results,
            isInspecting = isInspecting,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )
    }
}
