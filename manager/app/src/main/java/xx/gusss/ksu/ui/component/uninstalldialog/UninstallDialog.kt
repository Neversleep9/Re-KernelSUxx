package xx.gusss.ksu.ui.component.uninstalldialog

import androidx.compose.runtime.Composable
import xx.gusss.ksu.ui.LocalUiMode
import xx.gusss.ksu.ui.UiMode

@Composable
fun UninstallDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    restoreOnly: Boolean = false
) {
    when (LocalUiMode.current) {
        UiMode.Miuix, UiMode.Aurora -> UninstallDialogMiuix(show, onDismissRequest, restoreOnly)
        UiMode.Material -> UninstallDialogMaterial(show, onDismissRequest, restoreOnly)
    }
}
