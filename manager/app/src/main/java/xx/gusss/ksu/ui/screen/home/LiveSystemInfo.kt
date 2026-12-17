package xx.gusss.ksu.ui.screen.home

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/** Live device readings for the Home glass panel; null means honestly unavailable. */
data class LiveSystemInfo(
    val memoryUsedPercent: Int? = null,
    val batteryPercent: Int? = null,
    val cpuFreqMhz: Int? = null,
    val cpuTempCelsius: Float? = null,
)

/** Polls while the panel is composed (Home visible); stops when it leaves composition. */
@Composable
fun rememberLiveSystemInfo(): LiveSystemInfo {
    val context = LocalContext.current
    var info by remember { mutableStateOf(LiveSystemInfo()) }
    LaunchedEffect(context) {
        while (isActive) {
            info = withContext(Dispatchers.IO) { readLiveSystemInfo(context) }
            delay(2_000.milliseconds)
        }
    }
    return info
}

private fun readLiveSystemInfo(context: Context): LiveSystemInfo {
    val memory = runCatching {
        val manager = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memInfo)
        if (memInfo.totalMem > 0) {
            (((memInfo.totalMem - memInfo.availMem).toDouble() / memInfo.totalMem) * 100)
                .toInt().coerceIn(0, 100)
        } else {
            null
        }
    }.getOrNull()

    val battery = runCatching {
        val manager = context.getSystemService(BatteryManager::class.java)
        val capacity = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        if (capacity in 0..100) {
            capacity
        } else {
            val intent = context.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            )
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else null
        }
    }.getOrNull()

    // Highest current core frequency; scaling_cur_freq is kHz and may be
    // unreadable under SELinux on some devices, then the tile says so.
    val cpuFreq = runCatching {
        File("/sys/devices/system/cpu").listFiles { file ->
            file.name.matches(Regex("cpu[0-9]+"))
        }?.mapNotNull { cpu ->
            File(cpu, "cpufreq/scaling_cur_freq").readText().trim().toIntOrNull()
        }?.maxOrNull()?.let { it / 1000 }
    }.getOrNull()?.takeIf { it > 0 }

    // Prefer a cpu/soc thermal zone; values are usually millidegrees.
    val cpuTemp = runCatching {
        val zones = File("/sys/class/thermal").listFiles { file ->
            file.name.startsWith("thermal_zone")
        }?.toList().orEmpty()
        val preferred = zones.sortedByDescending { zone ->
            val type = runCatching { File(zone, "type").readText().trim().lowercase() }
                .getOrDefault("")
            when {
                "cpu" in type -> 2
                "soc" in type || "tsens" in type -> 1
                else -> 0
            }
        }
        preferred.firstNotNullOfOrNull { zone ->
            val raw = runCatching { File(zone, "temp").readText().trim().toFloatOrNull() }
                .getOrNull() ?: return@firstNotNullOfOrNull null
            val celsius = if (raw > 1000f) raw / 1000f else raw
            celsius.takeIf { it in 0f..120f }
        }
    }.getOrNull()

    return LiveSystemInfo(
        memoryUsedPercent = memory,
        batteryPercent = battery,
        cpuFreqMhz = cpuFreq,
        cpuTempCelsius = cpuTemp,
    )
}
