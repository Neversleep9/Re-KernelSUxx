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
import xx.gusss.ksu.ui.util.getRootShell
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

/** Latest reading plus short history for the sparkline; oldest first. */
data class LiveSystemState(
    val info: LiveSystemInfo = LiveSystemInfo(),
    val cpuHistoryMhz: List<Float> = emptyList(),
    val memoryHistoryPercent: List<Float> = emptyList(),
)

private const val HISTORY_POINTS = 30

/** Polls while the panel is composed (Home visible); stops when it leaves composition. */
@Composable
fun rememberLiveSystemInfo(): LiveSystemState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(LiveSystemState()) }
    LaunchedEffect(context) {
        while (isActive) {
            val info = withContext(Dispatchers.IO) { readLiveSystemInfo(context) }
            state = LiveSystemState(
                info = info,
                cpuHistoryMhz = (state.cpuHistoryMhz + listOfNotNull(info.cpuFreqMhz?.toFloat()))
                    .takeLast(HISTORY_POINTS),
                memoryHistoryPercent = (
                    state.memoryHistoryPercent +
                        listOfNotNull(info.memoryUsedPercent?.toFloat())
                    ).takeLast(HISTORY_POINTS),
            )
            delay(2_000.milliseconds)
        }
    }
    return state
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

    val cpuTemp = readCpuTempDirect() ?: readCpuTempViaRoot()

    return LiveSystemInfo(
        memoryUsedPercent = memory,
        batteryPercent = battery,
        cpuFreqMhz = cpuFreq,
        cpuTempCelsius = cpuTemp,
    )
}

/** Zone score: cpu zones first, then soc/tsens; -1 means not a cpu sensor. */
private fun thermalZoneScore(type: String): Int {
    val name = type.lowercase()
    return when {
        "cpu" in name -> 2
        "soc" in name || "tsens" in name -> 1
        else -> -1
    }
}

/** Kernel thermal temp is millidegrees; a few zones report deci-degrees. */
private fun parseThermalTemp(raw: Float): Float? {
    val celsius = when {
        raw > 1000f -> raw / 1000f
        raw > 150f -> raw / 10f
        else -> raw
    }
    return celsius.takeIf { it in 0f..120f }
}

private fun readCpuTempDirect(): Float? = runCatching {
    val zones = File("/sys/class/thermal").listFiles { file ->
        file.name.startsWith("thermal_zone")
    }?.toList().orEmpty()
    zones.mapNotNull { zone ->
        val type = runCatching { File(zone, "type").readText().trim() }.getOrNull()
            ?: return@mapNotNull null
        val score = thermalZoneScore(type)
        if (score < 0) return@mapNotNull null
        val raw = runCatching { File(zone, "temp").readText().trim().toFloatOrNull() }
            .getOrNull() ?: return@mapNotNull null
        parseThermalTemp(raw)?.let { score to it }
    }.maxByOrNull { it.first }?.second
}.getOrNull()

// Cached after the first successful root scan so each poll is one cat.
@Volatile
private var cachedThermalTempPath: String? = null

private fun readCpuTempViaRoot(): Float? = runCatching {
    val shell = getRootShell()
    cachedThermalTempPath?.let { path ->
        val out = ArrayList<String>()
        val result = shell.newJob().add("cat $path").to(out, null).exec()
        val parsed = if (result.isSuccess) {
            out.firstOrNull()?.trim()?.toFloatOrNull()?.let(::parseThermalTemp)
        } else {
            null
        }
        if (parsed != null) return@runCatching parsed
        cachedThermalTempPath = null
    }
    val out = ArrayList<String>()
    val scan = "for z in /sys/class/thermal/thermal_zone*; do " +
        "echo \"\$z \$(cat \$z/type 2>/dev/null) \$(cat \$z/temp 2>/dev/null)\"; done"
    val result = shell.newJob().add(scan).to(out, null).exec()
    if (!result.isSuccess) return@runCatching null
    val best = out.mapNotNull { line ->
        val fields = line.trim().split(Regex("\\s+"))
        if (fields.size < 3) return@mapNotNull null
        val score = thermalZoneScore(fields[1])
        if (score < 0) return@mapNotNull null
        val temp = fields[2].toFloatOrNull()?.let(::parseThermalTemp)
            ?: return@mapNotNull null
        Triple(score, fields[0] + "/temp", temp)
    }.maxByOrNull { it.first } ?: return@runCatching null
    cachedThermalTempPath = best.second
    best.third
}.getOrNull()
