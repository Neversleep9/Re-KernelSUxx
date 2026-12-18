package xx.gusss.ksu.ui.screen.module

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import xx.gusss.ksu.data.model.Module
import xx.gusss.ksu.ui.component.dialog.rememberLoadingDialog

/**
 * Shared "export module as ZIP" flow for the Material and Miuix/Aurora module
 * screens: asks for a destination document, then runs [onExport] behind the
 * loading dialog. Returns the click handler for a module's export button.
 */
@Composable
fun rememberModuleExportLauncher(
    modules: List<Module>,
    onExport: suspend (Module, Uri) -> Unit,
): (Module) -> Unit {
    val scope = rememberCoroutineScope()
    val loadingDialog = rememberLoadingDialog()
    var exportTargetModuleId by rememberSaveable { mutableStateOf<String?>(null) }
    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val target = modules.firstOrNull { it.id == exportTargetModuleId }
        if (uri != null && target != null) {
            scope.launch {
                loadingDialog.withLoading {
                    onExport(target, uri)
                }
            }
        }
        exportTargetModuleId = null
    }

    return { module ->
        exportTargetModuleId = module.id
        val cleanVersion = module.version.replace(Regex("[^a-zA-Z0-9._-]"), "_").trim('_')
        exportZipLauncher.launch("Re-KernelSUxx_${module.id}_$cleanVersion.zip")
    }
}
