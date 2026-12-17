package xx.gusss.ksu.ui.component.background

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Custom background image support.
 *
 * The picked image is decoded once at import time, downsampled to
 * [MAX_DIMENSION], orientation-corrected and re-encoded as a JPEG in
 * app-private storage, so rendering never touches the original URI again.
 * Blur is baked into a small cached bitmap instead of being applied per
 * frame: scrolling only composites one static image under translucent
 * ("glass") cards, which keeps the lists jank-free on every API level
 * (minSdk 25 has no RenderEffect).
 */
object CustomBackground {
    const val MAX_DIMENSION = 2048
    const val DEFAULT_BLUR = 6f
    const val MAX_BLUR = 50f
    const val DEFAULT_DIM = 0.15f
    const val MAX_DIM = 0.8f

    private const val FILE_NAME = "custom_background.jpg"
    private const val MAX_IMPORT_BYTES = 64L * 1024 * 1024
    private const val BLUR_MAX_DIMENSION = 640
    private const val THUMBNAIL_MAX_DIMENSION = 384

    private data class CacheKey(val version: Long, val blur: Int)

    @Volatile
    private var cachedKey: CacheKey? = null

    @Volatile
    private var cachedBitmap: Bitmap? = null

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    /**
     * Copies [uri] into app-private storage. Returns false (leaving any
     * previous background untouched) when the image cannot be read or
     * decoded. Must be called off the main thread.
     */
    fun importImage(
        context: Context,
        uri: Uri,
        focalX: Float = 0.5f,
        focalY: Float = 0.5f,
    ): Boolean {
        val staging = File(context.cacheDir, "custom_background_import.tmp")
        val encoded = File(context.filesDir, "custom_background_encoded.tmp")
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return false
            input.use { source ->
                FileOutputStream(staging).use { sink ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_IMPORT_BYTES) return false
                        sink.write(buffer, 0, read)
                    }
                }
            }
            val decoded = decodeSampled(staging, MAX_DIMENSION) ?: return false
            val oriented = applyExifOrientation(staging, decoded)
            val cropped = cropToDisplayAspect(context, oriented, focalX, focalY)
            val scaled = scaleToMaxDimension(cropped, MAX_DIMENSION)
            val written = FileOutputStream(encoded).use { sink ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, sink)
            }
            if (!written) return false
            val target = file(context)
            if (!encoded.renameTo(target)) {
                encoded.copyTo(target, overwrite = true)
                encoded.delete()
            }
            clearCache()
            true
        } catch (_: Exception) {
            false
        } finally {
            staging.delete()
            encoded.delete()
        }
    }

    fun remove(context: Context) {
        runCatching { file(context).delete() }
        clearCache()
    }

    /**
     * Vibrant accent color derived from the stored background, as an ARGB
     * int, or 0 when no usable color is found. Pixels of a small copy are
     * bucketed by hue and scored by saturation, so a pink blossom image
     * yields a pink seed instead of a muddy average. Must be called off
     * the main thread.
     */
    fun extractAccentColor(context: Context): Int {
        val source = file(context)
        if (!source.isFile) return 0
        val bitmap = decodeSampled(source, 96) ?: return 0
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return 0
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        // 24 hue buckets; each accumulates saturation-weighted RGB sums.
        val buckets = Array(24) { DoubleArray(4) } // weight, r, g, b
        val hsv = FloatArray(3)
        for (pixel in pixels) {
            android.graphics.Color.colorToHSV(pixel, hsv)
            val saturation = hsv[1]
            val value = hsv[2]
            // Skip near-gray, near-black and blown-out pixels: they carry
            // no usable accent hue.
            if (saturation < 0.25f || value < 0.15f || value > 0.98f) continue
            val bucket = buckets[((hsv[0] / 15f).toInt()).coerceIn(0, 23)]
            val weight = saturation * saturation * (1f - kotlin.math.abs(value - 0.65f))
            bucket[0] += weight
            bucket[1] += weight * android.graphics.Color.red(pixel)
            bucket[2] += weight * android.graphics.Color.green(pixel)
            bucket[3] += weight * android.graphics.Color.blue(pixel)
        }
        val best = buckets.maxByOrNull { it[0] } ?: return 0
        if (best[0] <= 0.0) return 0
        val red = (best[1] / best[0]).roundToInt().coerceIn(0, 255)
        val green = (best[2] / best[0]).roundToInt().coerceIn(0, 255)
        val blue = (best[3] / best[0]).roundToInt().coerceIn(0, 255)
        // Normalize lightness so the seed works as a palette key color in
        // both dark and light themes.
        android.graphics.Color.RGBToHSV(red, green, blue, hsv)
        hsv[1] = hsv[1].coerceIn(0.45f, 0.9f)
        hsv[2] = hsv[2].coerceIn(0.5f, 0.9f)
        return android.graphics.Color.HSVToColor(hsv)
    }

    /**
     * Decoded (and, when [blur] > 0, pre-blurred) background bitmap, or null
     * when no background is set or the stored file is missing/corrupt.
     * The result is cached per (version, blur) pair.
     */
    @Synchronized
    fun loadBitmap(context: Context, version: Long, blur: Float): Bitmap? {
        if (version == 0L) return null
        val key = CacheKey(version, blur.roundToInt().coerceIn(0, MAX_BLUR.toInt()))
        cachedBitmap?.takeIf { cachedKey == key && !it.isRecycled }?.let { return it }
        val source = file(context)
        if (!source.isFile) return null
        val decoded = decodeSampled(source, MAX_DIMENSION) ?: return null
        val result = if (key.blur > 0) blurBitmap(decoded, key.blur) else decoded
        cachedKey = key
        cachedBitmap = result
        return result
    }

    fun loadThumbnail(context: Context, version: Long): Bitmap? {
        if (version == 0L) return null
        val source = file(context)
        if (!source.isFile) return null
        return decodeSampled(source, THUMBNAIL_MAX_DIMENSION)
    }

    private fun clearCache() {
        cachedKey = null
        cachedBitmap = null
    }

    /**
     * Crop to the display aspect ratio around the focal point chosen in
     * the crop dialog, so the stored image fills the screen without the
     * renderer stretching or centre-cropping away the subject.
     */
    private fun cropToDisplayAspect(
        context: Context,
        bitmap: Bitmap,
        focalX: Float,
        focalY: Float,
    ): Bitmap {
        val metrics = context.resources.displayMetrics
        if (metrics.widthPixels <= 0 || metrics.heightPixels <= 0) return bitmap
        val targetAspect = metrics.widthPixels.toFloat() / metrics.heightPixels
        val sourceAspect = bitmap.width.toFloat() / bitmap.height
        if (kotlin.math.abs(sourceAspect - targetAspect) < 0.01f) return bitmap
        val cropWidth: Int
        val cropHeight: Int
        if (sourceAspect > targetAspect) {
            cropHeight = bitmap.height
            cropWidth = (bitmap.height * targetAspect).roundToInt().coerceIn(1, bitmap.width)
        } else {
            cropWidth = bitmap.width
            cropHeight = (bitmap.width / targetAspect).roundToInt().coerceIn(1, bitmap.height)
        }
        val left = ((bitmap.width - cropWidth) * focalX.coerceIn(0f, 1f))
            .roundToInt().coerceIn(0, bitmap.width - cropWidth)
        val top = ((bitmap.height - cropHeight) * focalY.coerceIn(0f, 1f))
            .roundToInt().coerceIn(0, bitmap.height - cropHeight)
        return try {
            Bitmap.createBitmap(bitmap, left, top, cropWidth, cropHeight)
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun decodeSampled(source: File, maxDimension: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxDimension ||
                bounds.outHeight / (sample * 2) >= maxDimension
            ) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeFile(
                source.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample },
            ) ?: return null
            scaleToMaxDimension(decoded, maxDimension)
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun scaleToMaxDimension(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / largest
        val width = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    private fun applyExifOrientation(source: File, bitmap: Bitmap): Bitmap {
        val orientation = try {
            ExifInterface(source.absolutePath)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    /**
     * Two separable box-blur passes over a downscaled copy. The background
     * sits behind a dim overlay and translucent cards, so the reduced
     * resolution is invisible while decode/blur cost stays tiny.
     */
    private fun blurBitmap(source: Bitmap, blur: Int): Bitmap {
        val scaled = scaleToMaxDimension(source, BLUR_MAX_DIMENSION)
        val width = scaled.width
        val height = scaled.height
        if (width < 2 || height < 2) return scaled
        val radius = (blur * 0.5f).roundToInt().coerceIn(1, 25)
        var pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        repeat(2) {
            pixels = boxBlurPass(pixels, width, height, radius, horizontal = true)
            pixels = boxBlurPass(pixels, width, height, radius, horizontal = false)
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun boxBlurPass(
        pixels: IntArray,
        width: Int,
        height: Int,
        radius: Int,
        horizontal: Boolean,
    ): IntArray {
        val output = IntArray(pixels.size)
        val window = radius * 2 + 1
        val lines = if (horizontal) height else width
        val length = if (horizontal) width else height
        fun index(line: Int, position: Int): Int =
            if (horizontal) line * width + position else position * width + line

        for (line in 0 until lines) {
            var sumA = 0
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (offset in -radius..radius) {
                val pixel = pixels[index(line, offset.coerceIn(0, length - 1))]
                sumA += pixel ushr 24
                sumR += (pixel shr 16) and 0xFF
                sumG += (pixel shr 8) and 0xFF
                sumB += pixel and 0xFF
            }
            for (position in 0 until length) {
                output[index(line, position)] =
                    ((sumA / window) shl 24) or
                        ((sumR / window) shl 16) or
                        ((sumG / window) shl 8) or
                        (sumB / window)
                val leaving = pixels[index(line, (position - radius).coerceIn(0, length - 1))]
                val entering = pixels[index(line, (position + radius + 1).coerceIn(0, length - 1))]
                sumA += (entering ushr 24) - (leaving ushr 24)
                sumR += ((entering shr 16) and 0xFF) - ((leaving shr 16) and 0xFF)
                sumG += ((entering shr 8) and 0xFF) - ((leaving shr 8) and 0xFF)
                sumB += (entering and 0xFF) - (leaving and 0xFF)
            }
        }
        return output
    }
}

/**
 * Loads the custom background for [version]/[blur], keeping the previous
 * bitmap on screen while a new blur level is computed. [onInvalid] runs
 * when a stored background turns out missing/corrupt so the caller can
 * clear the preference and fall back to the plain theme.
 */
@Composable
fun rememberCustomBackgroundBitmap(
    version: Long,
    blur: Float,
    onInvalid: () -> Unit,
): ImageBitmap? {
    val context = LocalContext.current
    val latestOnInvalid by rememberUpdatedState(onInvalid)
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    val blurKey = blur.roundToInt()
    LaunchedEffect(version, blurKey) {
        if (version == 0L) {
            bitmap = null
        } else {
            val loaded = withContext(Dispatchers.IO) {
                CustomBackground.loadBitmap(context, version, blur)
            }
            if (loaded != null) {
                bitmap = loaded.asImageBitmap()
            } else {
                bitmap = null
                latestOnInvalid()
            }
        }
    }
    return bitmap
}

/** Full-screen background image plus dim overlay; draws nothing when unset. */
@Composable
fun CustomBackgroundLayer(
    bitmap: ImageBitmap?,
    dim: Float,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    if (bitmap == null) return
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        // Overlay toward the theme's background tone (darken in dark mode,
        // lighten in light mode) so bare text over the image stays readable.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    (if (darkTheme) Color.Black else Color.White)
                        .copy(alpha = dim.coerceIn(0f, CustomBackground.MAX_DIM))
                )
        )
        // Soft scrim behind the title area and the bottom bar, like the
        // concept mockups, so headings stay readable on bright images
        // even when the user sets the overlay slider to 0.
        val scrim = if (darkTheme) Color.Black else Color.White
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to scrim.copy(alpha = 0.28f),
                        0.30f to Color.Transparent,
                        0.85f to Color.Transparent,
                        1f to scrim.copy(alpha = 0.20f),
                    )
                )
        )
    }
}

/** Small preview of the stored background for the settings screens. */
@Composable
fun CustomBackgroundThumbnail(
    version: Long,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var thumbnail by remember(version) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(version) {
        thumbnail = if (version == 0L) {
            null
        } else {
            withContext(Dispatchers.IO) {
                CustomBackground.loadThumbnail(context, version)
            }?.asImageBitmap()
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.08f))
    ) {
        thumbnail?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/**
 * System photo picker (no storage permission needed; AndroidX falls back
 * to the document picker where the photo picker is unavailable).
 * Returns a launcher to invoke from a click handler.
 */
@Composable
fun rememberCustomBackgroundPicker(onPicked: (Uri) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPicked(uri)
    }
    return remember(launcher) {
        {
            launcher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }
}
