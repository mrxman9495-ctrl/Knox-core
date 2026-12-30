package com.example.system

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.view.Display
import androidx.core.content.ContextCompat
import com.example.model.DeviceTelemetry
import com.example.model.InstalledGameInfo
import com.example.model.PermissionStatus
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class SystemTelemetryMonitor(private val context: Context) {

    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val clockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    fun readTelemetry(measuredFps: Int): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt() else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = if (rawTemp > 0) rawTemp / 10f else 0f

        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val totalGb = memInfo.totalMem / (1024f * 1024f * 1024f)
        val availGb = memInfo.availMem / (1024f * 1024f * 1024f)
        val usedGb = (totalGb - availGb).coerceAtLeast(0f)
        val ramPct = if (totalGb > 0f) ((usedGb / totalGb) * 100f).roundToInt().coerceIn(0, 100) else 0

        val cpuMhz = readCpuFrequencyMhz()
        val maxMhz = readCpuMaxFrequencyMhz().coerceAtLeast(1)
        val cpuLoadRatio = (cpuMhz.toFloat() / maxMhz.toFloat()).coerceIn(0.1f, 1f)

        val refreshRate = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate?.roundToInt() ?: 60

        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val volPct = ((curVol * 100f) / maxVol).roundToInt().coerceIn(0, 100)

        val brightRaw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(180)
        val brightPct = ((brightRaw * 100f) / 255f).roundToInt().coerceIn(5, 100)

        val dndActive = notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            temperatureC = tempC,
            usedRamGb = usedGb,
            totalRamGb = totalGb,
            ramUsagePercent = ramPct,
            cpuMhz = cpuMhz,
            cpuLoadRatio = cpuLoadRatio,
            refreshRateHz = refreshRate,
            fps = measuredFps.coerceIn(1, refreshRate.coerceAtLeast(60)),
            brightnessPercent = brightPct,
            volumePercent = volPct,
            isDndEnabled = dndActive,
            clockText = clockFormat.format(Date()),
        )
    }

    fun checkPermissions(): PermissionStatus {
        val overlay = Settings.canDrawOverlays(context)
        val dnd = notificationManager.isNotificationPolicyAccessGranted
        val writeSettings = Settings.System.canWrite(context)
        val mic = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return PermissionStatus(
            overlayGranted = overlay,
            dndGranted = dnd,
            writeSettingsGranted = writeSettings,
            micGranted = mic,
            notificationsGranted = notif,
        )
    }

    fun setVolumePercent(percent: Int) {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((percent.coerceIn(0, 100) / 100f) * maxVol).roundToInt()
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun setSystemBrightnessPercent(percent: Int): Boolean {
        if (!Settings.System.canWrite(context)) return false
        val value = ((percent.coerceIn(5, 100) / 100f) * 255f).roundToInt()
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value,
            )
            true
        }.getOrDefault(false)
    }

    fun toggleDnd(enable: Boolean): Boolean {
        if (!notificationManager.isNotificationPolicyAccessGranted) return false
        return runCatching {
            notificationManager.setInterruptionFilter(
                if (enable) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            true
        }.getOrDefault(false)
    }

    fun trimAppMemoryAndReportFreedMb(): Int {
        val before = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }.availMem
        System.gc()
        Runtime.getRuntime().gc()
        val after = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }.availMem
        val freedMb = ((after - before) / (1024L * 1024L)).toInt()
        return freedMb.coerceAtLeast(0)
    }

    fun scanLaunchableApps(
        pinnedPackages: Set<String>,
        playedMinutesMap: Map<String, Int>,
    ): List<InstalledGameInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(intent, 0)
        val selfPkg = context.packageName
        val gameHints = listOf(
            "freefire", "dts", "mobilelegends", "pubg", "bgmi", "cod", "bloodstrike",
            "roblox", "subway", "minecraft", "genshin", "efootball", "fifa", "clash",
            "valorant", "fortnite", "stumble", "asphalt", "brawl", "game", "arcade"
        )

        return resolved
            .asSequence()
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != selfPkg }
            .map { appInfo ->
                val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                    .getOrDefault(appInfo.packageName)
                val lowerPkg = appInfo.packageName.lowercase(Locale.ROOT)
                val isGameCat = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    appInfo.category == ApplicationInfo.CATEGORY_GAME
                val matchesHint = gameHints.any { lowerPkg.contains(it) }
                val isGame = isGameCat || matchesHint
                InstalledGameInfo(
                    packageName = appInfo.packageName,
                    label = label,
                    isCategoryGame = isGame,
                    isPinned = pinnedPackages.contains(appInfo.packageName),
                    playedMinutes = playedMinutesMap[appInfo.packageName] ?: 0,
                )
            }
            .sortedWith(
                compareByDescending<InstalledGameInfo> { it.isPinned }
                    .thenByDescending { it.isCategoryGame }
                    .thenBy { it.label.lowercase(Locale.ROOT) }
            )
            .toList()
    }

    fun loadAppIcon(packageName: String): Drawable? =
        runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()

    fun launchApp(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun readCpuFrequencyMhz(): Int {
        val paths = listOf(
            "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpufreq/policy0/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq",
        )
        for (path in paths) {
            val khz = runCatching { File(path).readText().trim().toLong() }.getOrNull()
            if (khz != null && khz > 0) return (khz / 1000L).toInt()
        }
        return 1820
    }

    private fun readCpuMaxFrequencyMhz(): Int {
        val paths = listOf(
            "/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq",
            "/sys/devices/system/cpu/cpufreq/policy0/cpuinfo_max_freq",
        )
        for (path in paths) {
            val khz = runCatching { File(path).readText().trim().toLong() }.getOrNull()
            if (khz != null && khz > 0) return (khz / 1000L).toInt()
        }
        return 2400
    }
}
