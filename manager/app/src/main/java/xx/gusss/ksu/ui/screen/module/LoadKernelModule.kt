package xx.gusss.ksu.ui.screen.module

import android.content.Context
import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xx.gusss.ksu.R
import xx.gusss.ksu.ui.component.dialog.ModalGlassDialog
import xx.gusss.ksu.ui.component.dialog.dialogActionFocus
import xx.gusss.ksu.ui.component.material.ExpressiveDialog
import xx.gusss.ksu.ui.util.getFileName
import xx.gusss.ksu.ui.util.insmodKernelModule
import xx.gusss.ksu.ui.util.listLoadedKernelModules
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

// A .ko larger than this is not a plausible kernel module; refuse to copy it.
private const val MAX_KO_BYTES = 64L * 1024 * 1024
private const val MAX_OUTPUT_CHARS = 4000

internal enum class LoadKoStage { Hidden, List, Confirm, Loading, Result }

internal data class LoadedKernelModule(val name: String, val sizeBytes: Long, val state: String)

/**
 * State for loading an arbitrary kernel module (.ko) through `ksud insmod`.
 * Entry is the Modules screen overflow menu in both themes, so limited mode
 * (Home and Settings only) never exposes it.
 */
internal class LoadKernelModuleState(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    var stage by mutableStateOf(LoadKoStage.Hidden)
        private set

    // null while reading /proc/modules or when it cannot be read; see loadedUnavailable.
    var loadedModules by mutableStateOf<List<LoadedKernelModule>?>(null)
        private set
    var loadedUnavailable by mutableStateOf(false)
        private set

    var pendingName by mutableStateOf("")
        private set
    var pendingSize by mutableStateOf(0L)
        private set
    private var pendingFile: File? = null

    val paramsField = TextFieldState("")

    var resultSuccess by mutableStateOf(false)
        private set
    var resultCode by mutableStateOf<Int?>(null)
        private set
    var resultMessageRes by mutableStateOf<Int?>(null)
        private set
    var resultOutput by mutableStateOf("")
        private set

    /** Set by rememberLoadKernelModuleState once the picker launcher exists. */
    var launchPicker: () -> Unit = {}

    fun open() {
        stage = LoadKoStage.List
        refreshLoaded()
    }

    fun dismiss() {
        if (stage == LoadKoStage.Loading) return
        deletePending()
        paramsField.setTextAndPlaceCursorAtEnd("")
        stage = LoadKoStage.Hidden
    }

    private fun refreshLoaded() {
        loadedModules = null
        loadedUnavailable = false
        scope.launch {
            val lines = withContext(Dispatchers.IO) { listLoadedKernelModules() }
            if (lines == null) {
                loadedUnavailable = true
                loadedModules = emptyList()
            } else {
                loadedModules = lines.mapNotNull { line ->
                    val fields = line.split(Regex("\\s+"))
                    if (fields.size < 5) null
                    else LoadedKernelModule(fields[0], fields[1].toLongOrNull() ?: 0L, fields[4])
                }
            }
        }
    }

    fun onPicked(uri: Uri?) {
        if (uri == null) return
        stage = LoadKoStage.Loading
        scope.launch {
            val copied = withContext(Dispatchers.IO) { copyToCache(uri) }
            when (copied) {
                is CopyResult.Ok -> {
                    pendingFile = copied.file
                    pendingName = copied.displayName
                    pendingSize = copied.file.length()
                    stage = LoadKoStage.Confirm
                }

                is CopyResult.Error -> showError(copied.messageRes)
            }
        }
    }

    fun confirmLoad() {
        val file = pendingFile ?: return
        val params = paramsField.text.toString()
        stage = LoadKoStage.Loading
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    insmodKernelModule(file.absolutePath, params)
                } finally {
                    // The kernel keeps its own copy once loaded; never leave
                    // kernel code sitting in the app cache afterwards.
                    file.delete()
                }
            }
            pendingFile = null
            resultSuccess = result.isSuccess
            resultCode = result.code
            resultMessageRes = null
            resultOutput = result.output.take(MAX_OUTPUT_CHARS)
            stage = LoadKoStage.Result
        }
    }

    private fun showError(messageRes: Int) {
        deletePending()
        resultSuccess = false
        resultCode = null
        resultMessageRes = messageRes
        resultOutput = ""
        stage = LoadKoStage.Result
    }

    private fun deletePending() {
        pendingFile?.delete()
        pendingFile = null
    }

    private sealed interface CopyResult {
        data class Ok(val file: File, val displayName: String) : CopyResult
        data class Error(val messageRes: Int) : CopyResult
    }

    private fun copyToCache(uri: Uri): CopyResult {
        val displayName = uri.getFileName(context)?.substringAfterLast('/')?.trim().orEmpty()
        if (!displayName.endsWith(".ko", ignoreCase = true)) {
            return CopyResult.Error(R.string.module_load_ko_not_ko)
        }
        // Keep only a safe file name for the cache copy; the display name is
        // shown as-is but never reaches a shell.
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dir = File(context.cacheDir, "kernel-modules").apply { mkdirs() }
        val target = File(dir, "${System.currentTimeMillis()}-$safeName")
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return CopyResult.Error(R.string.module_load_ko_copy_failed)
            input.use { stream ->
                target.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_KO_BYTES) {
                            target.delete()
                            return CopyResult.Error(R.string.module_load_ko_too_large)
                        }
                        out.write(buffer, 0, read)
                    }
                }
            }
        } catch (e: IOException) {
            target.delete()
            return CopyResult.Error(R.string.module_load_ko_copy_failed)
        }
        if (!hasElfMagic(target)) {
            target.delete()
            return CopyResult.Error(R.string.module_load_ko_not_ko)
        }
        return CopyResult.Ok(target, displayName)
    }

    private fun hasElfMagic(file: File): Boolean {
        return try {
            file.inputStream().use { stream ->
                val magic = ByteArray(4)
                stream.read(magic) == 4 &&
                    magic[0] == 0x7F.toByte() &&
                    magic[1] == 'E'.code.toByte() &&
                    magic[2] == 'L'.code.toByte() &&
                    magic[3] == 'F'.code.toByte()
            }
        } catch (e: IOException) {
            false
        }
    }
}

@Composable
internal fun rememberLoadKernelModuleState(): LoadKernelModuleState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { LoadKernelModuleState(context.applicationContext, scope) }
    // System document picker: no broad storage permission needed. The .ko
    // extension and ELF magic are checked on the copy, since .ko has no
    // reliable MIME type to filter by.
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> state.onPicked(uri) }
    state.launchPicker = { picker.launch(arrayOf("*/*")) }
    return state
}

@Composable
private fun LoadedModulesText(state: LoadKernelModuleState, material: Boolean) {
    val modules = state.loadedModules
    val text: @Composable (String) -> Unit = { value ->
        if (material) {
            Text(value, style = MaterialTheme.typography.bodyMedium)
        } else {
            MiuixText(value, style = MiuixTheme.textStyles.body2)
        }
    }
    when {
        modules == null -> text(stringResource(R.string.module_load_ko_loading))
        state.loadedUnavailable -> text(stringResource(R.string.module_load_ko_loaded_unavailable))
        modules.isEmpty() -> text(stringResource(R.string.module_load_ko_loaded_empty))
        else -> {
            val context = LocalContext.current
            Column(
                modifier = Modifier
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                modules.forEach { module ->
                    text(
                        "${module.name} · ${Formatter.formatFileSize(context, module.sizeBytes)} · ${module.state}"
                    )
                }
            }
        }
    }
}

@Composable
internal fun LoadKernelModuleDialogsMaterial(state: LoadKernelModuleState) {
    when (state.stage) {
        LoadKoStage.Hidden -> Unit

        LoadKoStage.List -> ExpressiveDialog(
            onDismissRequest = state::dismiss,
            title = { Text(stringResource(R.string.module_load_ko)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.module_load_ko_loaded),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    LoadedModulesText(state, material = true)
                }
            },
            confirmButton = {
                Button(onClick = state.launchPicker) {
                    Text(stringResource(R.string.module_load_ko_choose))
                }
            },
            dismissButton = {
                TextButton(onClick = state::dismiss) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )

        LoadKoStage.Confirm -> {
            val context = LocalContext.current
            ExpressiveDialog(
                onDismissRequest = state::dismiss,
                title = { Text(stringResource(R.string.module_load_ko_confirm_title)) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "${state.pendingName} (${Formatter.formatFileSize(context, state.pendingSize)})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            stringResource(R.string.module_load_ko_warning),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        OutlinedTextField(
                            state = state.paramsField,
                            label = { Text(stringResource(R.string.module_load_ko_params_label)) },
                            placeholder = { Text(stringResource(R.string.module_load_ko_params_hint)) },
                            lineLimits = TextFieldLineLimits.SingleLine,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = state::confirmLoad) {
                        Text(stringResource(R.string.module_load_ko_load))
                    }
                },
                dismissButton = {
                    TextButton(onClick = state::dismiss) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
            )
        }

        LoadKoStage.Loading -> ExpressiveDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = { Text(stringResource(R.string.module_load_ko)) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text(stringResource(R.string.module_load_ko_loading))
                }
            },
            confirmButton = {},
        )

        LoadKoStage.Result -> ExpressiveDialog(
            onDismissRequest = state::dismiss,
            title = {
                Text(
                    stringResource(
                        if (state.resultSuccess) R.string.module_load_ko_success
                        else R.string.module_load_ko_failed
                    )
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.resultMessageRes?.let { Text(stringResource(it)) }
                    state.resultCode?.let {
                        Text(stringResource(R.string.module_load_ko_exit_code, it))
                    }
                    if (state.resultMessageRes == null) {
                        Text(
                            state.resultOutput.ifEmpty {
                                stringResource(R.string.module_load_ko_no_output)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = state::dismiss) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }
}

@Composable
internal fun LoadKernelModuleDialogsMiuix(state: LoadKernelModuleState) {
    val primaryFocus = remember { FocusRequester() }
    val dismissFocus = remember { FocusRequester() }
    val context = LocalContext.current

    when (state.stage) {
        LoadKoStage.Hidden -> Unit

        LoadKoStage.List -> ModalGlassDialog(
            show = true,
            initialFocus = dismissFocus,
            firstFocus = primaryFocus,
            lastFocus = dismissFocus,
            title = stringResource(R.string.module_load_ko),
            onDismissRequest = state::dismiss,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MiuixText(
                    stringResource(R.string.module_load_ko_loaded),
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Bold,
                )
                LoadedModulesText(state, material = false)
                GlassDialogButton(
                    modifier = Modifier.fillMaxWidth().dialogActionFocus(primaryFocus),
                    onClick = state.launchPicker,
                    role = GlassDialogButtonRole.Primary,
                ) {
                    MiuixText(
                        stringResource(R.string.module_load_ko_choose),
                        style = MiuixTheme.textStyles.button,
                    )
                }
                GlassDialogButton(
                    modifier = Modifier.fillMaxWidth().dialogActionFocus(dismissFocus),
                    onClick = state::dismiss,
                ) {
                    MiuixText(
                        stringResource(android.R.string.cancel),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }

        LoadKoStage.Confirm -> ModalGlassDialog(
            show = true,
            initialFocus = dismissFocus,
            firstFocus = primaryFocus,
            lastFocus = dismissFocus,
            title = stringResource(R.string.module_load_ko_confirm_title),
            summary = "${state.pendingName} (${Formatter.formatFileSize(context, state.pendingSize)})\n\n" +
                stringResource(R.string.module_load_ko_warning),
            onDismissRequest = state::dismiss,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassTextField(
                    state = state.paramsField,
                    label = stringResource(R.string.module_load_ko_params_label),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassDialogButton(
                        modifier = Modifier.weight(1f).dialogActionFocus(dismissFocus),
                        onClick = state::dismiss,
                    ) {
                        MiuixText(
                            stringResource(android.R.string.cancel),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                    GlassDialogButton(
                        modifier = Modifier.weight(1f).dialogActionFocus(primaryFocus),
                        onClick = state::confirmLoad,
                        role = GlassDialogButtonRole.Primary,
                    ) {
                        MiuixText(
                            stringResource(R.string.module_load_ko_load),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            }
        }

        LoadKoStage.Loading -> ModalGlassDialog(
            show = true,
            initialFocus = dismissFocus,
            title = stringResource(R.string.module_load_ko),
            summary = stringResource(R.string.module_load_ko_loading),
            dismissOnBack = false,
            onDismissRequest = {},
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .focusRequester(dismissFocus)
                    .focusable(),
            ) {
                InfiniteProgressIndicator(color = MiuixTheme.colorScheme.onBackground)
            }
        }

        LoadKoStage.Result -> ModalGlassDialog(
            show = true,
            initialFocus = primaryFocus,
            title = stringResource(
                if (state.resultSuccess) R.string.module_load_ko_success
                else R.string.module_load_ko_failed
            ),
            onDismissRequest = state::dismiss,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.resultMessageRes?.let {
                        MiuixText(stringResource(it), style = MiuixTheme.textStyles.body2)
                    }
                    state.resultCode?.let {
                        MiuixText(
                            stringResource(R.string.module_load_ko_exit_code, it),
                            style = MiuixTheme.textStyles.body2,
                        )
                    }
                    if (state.resultMessageRes == null) {
                        MiuixText(
                            state.resultOutput.ifEmpty {
                                stringResource(R.string.module_load_ko_no_output)
                            },
                            style = MiuixTheme.textStyles.body2,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
                GlassDialogButton(
                    modifier = Modifier.fillMaxWidth().dialogActionFocus(primaryFocus),
                    onClick = state::dismiss,
                    role = GlassDialogButtonRole.Primary,
                ) {
                    MiuixText(
                        stringResource(android.R.string.ok),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}
