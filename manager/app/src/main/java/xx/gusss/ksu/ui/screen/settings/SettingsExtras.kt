package xx.gusss.ksu.ui.screen.settings

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import xx.gusss.ksu.R
import xx.gusss.ksu.ui.component.dialog.rememberConfirmDialog
import xx.gusss.ksu.ui.theme.isInDarkTheme

/** In-app language choices: BCP-47 tag to label resource. Empty = system. */
val APP_LANGUAGE_OPTIONS: List<Pair<String, Int>> = listOf(
    "" to R.string.settings_language_system,
    "en" to R.string.settings_language_english,
    "in" to R.string.settings_language_indonesian,
)

fun appLanguageIndex(tag: String): Int =
    APP_LANGUAGE_OPTIONS.indexOfFirst { it.first == tag }.coerceAtLeast(0)

/**
 * SAF launchers for allowlist backup/restore, shared by both themes.
 * Restore asks for confirmation first because it overwrites profiles.
 */
@Composable
fun rememberAllowlistLaunchers(actions: SettingsScreenActions): Pair<() -> Unit, () -> Unit> {
    val resources = LocalResources.current
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    val confirmRestore = rememberConfirmDialog(
        onConfirm = {
            pendingRestore?.let(actions.onRestoreAllowlist)
            pendingRestore = null
        },
        onDismiss = { pendingRestore = null }
    )
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri -> if (uri != null) actions.onBackupAllowlist(uri) }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestore = uri
            confirmRestore.showConfirm(
                title = resources.getString(R.string.settings_allowlist_restore),
                content = resources.getString(R.string.allowlist_restore_confirm)
            )
        }
    }
    return remember(backupLauncher, restoreLauncher) {
        Pair(
            { backupLauncher.launch("ksu-allowlist.bak") },
            { restoreLauncher.launch(arrayOf("*/*")) }
        )
    }
}

@Composable
private fun ExtrasDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val dark = isInDarkTheme()
    val surface = if (dark) Color(0xFF2A2A2E) else Color.White
    val onSurface = if (dark) Color.White else Color(0xFF1B1B1F)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(surface)
                .padding(20.dp)
        ) {
            BasicText(
                text = title,
                style = TextStyle(color = onSurface, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            )
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
private fun ExtrasTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String? = null,
) {
    val dark = isInDarkTheme()
    val onSurface = if (dark) Color.White else Color(0xFF1B1B1F)
    val muted = onSurface.copy(alpha = 0.6f)
    Column {
        BasicText(label, style = TextStyle(color = muted, fontSize = 13.sp))
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, muted.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = onSurface, fontSize = 15.sp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (hint != null) {
            Spacer(Modifier.height(4.dp))
            BasicText(hint, style = TextStyle(color = muted, fontSize = 12.sp))
        }
    }
}

@Composable
private fun ExtrasButtons(
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dark = isInDarkTheme()
    val onSurface = if (dark) Color.White else Color(0xFF1B1B1F)
    Spacer(Modifier.height(20.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = stringResource(R.string.background_crop_cancel),
            style = TextStyle(color = onSurface.copy(alpha = 0.7f), fontSize = 15.sp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { onDismiss() }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
        BasicText(
            text = confirmLabel,
            style = TextStyle(color = onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { onConfirm() }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

/** Add-umount-path dialog shared by both themes. */
@Composable
fun UmountAddDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Int) -> Unit,
) {
    var path by remember { mutableStateOf("") }
    var flags by remember { mutableStateOf("0") }
    ExtrasDialog(
        title = stringResource(R.string.umount_add_path),
        onDismiss = onDismiss
    ) {
        ExtrasTextField(
            value = path,
            onValueChange = { path = it },
            label = stringResource(R.string.umount_path)
        )
        Spacer(Modifier.height(14.dp))
        ExtrasTextField(
            value = flags,
            onValueChange = { flags = it.filter { c -> c.isDigit() } },
            label = stringResource(R.string.umount_flags),
            hint = stringResource(R.string.umount_flags_hint)
        )
        ExtrasButtons(
            confirmLabel = stringResource(R.string.umount_add_path),
            onConfirm = {
                onAdd(path, flags.toIntOrNull() ?: 0)
                onDismiss()
            },
            onDismiss = onDismiss
        )
    }
}

/**
 * Focal-point crop picker for the custom background. The preview shows
 * the picked image; sliders choose where the screen-shaped crop window
 * sits (0 = start edge, 1 = end edge, 0.5 = centred).
 */
@Composable
fun BackgroundCropDialog(
    uri: Uri,
    onDismiss: () -> Unit,
    onApply: (Float, Float) -> Unit,
) {
    val context = LocalContext.current
    val dark = isInDarkTheme()
    val onSurface = if (dark) Color.White else Color(0xFF1B1B1F)
    var focalX by remember { mutableFloatStateOf(0.5f) }
    var focalY by remember { mutableFloatStateOf(0.5f) }
    var preview by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    LaunchedEffect(uri) {
        preview = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeStream(input, null, options)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    ExtrasDialog(
        title = stringResource(R.string.settings_background_crop),
        onDismiss = onDismiss
    ) {
        preview?.let { bitmap ->
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.settings_background_crop),
                contentScale = ContentScale.Crop,
                alignment = androidx.compose.ui.BiasAlignment(
                    horizontalBias = focalX * 2f - 1f,
                    verticalBias = focalY * 2f - 1f
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(16.dp))
        }
        FocalSlider(
            label = stringResource(R.string.background_crop_horizontal),
            value = focalX,
            onValueChange = { focalX = it },
            textColor = onSurface
        )
        Spacer(Modifier.height(12.dp))
        FocalSlider(
            label = stringResource(R.string.background_crop_vertical),
            value = focalY,
            onValueChange = { focalY = it },
            textColor = onSurface
        )
        ExtrasButtons(
            confirmLabel = stringResource(R.string.background_crop_apply),
            onConfirm = { onApply(focalX, focalY) },
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun FocalSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    textColor: Color,
) {
    Column {
        BasicText(label, style = TextStyle(color = textColor.copy(alpha = 0.7f), fontSize = 13.sp))
        Spacer(Modifier.height(6.dp))
        // Foundation slider via material3 would need a MaterialTheme in
        // Miuix mode, so use a simple tap/drag track instead.
        var trackWidth by remember { mutableIntStateOf(1) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(textColor.copy(alpha = 0.12f))
                .onSizeChanged { trackWidth = it.width.coerceAtLeast(1) }
                .pointerInput(trackWidth) {
                    detectTapGestures { offset ->
                        onValueChange((offset.x / trackWidth).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(trackWidth) {
                    detectHorizontalDragGestures { change, _ ->
                        onValueChange((change.position.x / trackWidth).coerceIn(0f, 1f))
                    }
                }
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value.coerceIn(0f, 1f))
                    .height(20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(textColor.copy(alpha = 0.55f))
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { step ->
                BasicText(
                    text = "${(step * 100).toInt()}%",
                    style = TextStyle(
                        color = if (value == step) textColor else textColor.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        fontWeight = if (value == step) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onValueChange(step) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}
