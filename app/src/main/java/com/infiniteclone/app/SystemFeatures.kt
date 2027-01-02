package com.infiniteclone.app

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.Process
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Real measured process/device stats. Per-clone battery/RAM attribution is
 * only possible once clones run as separate runtime processes; until then
 * this reports Infinite Clone's own real numbers and says so. No estimates
 * are presented as measurements.
 */
object ProcessStats {
    data class Stats(
        val ownProcessPssKb: Int,
        val deviceAvailableRamBytes: Long,
        val deviceTotalRamBytes: Long,
        val batteryPercent: Int,
        val charging: Boolean,
        val note: String,
    )

    fun read(context: Context): Stats {
        val am = context.getSystemService(ActivityManager::class.java)
        val pss = am?.getProcessMemoryInfo(intArrayOf(Process.myPid()))
            ?.firstOrNull()?.totalPss ?: 0
        val mem = ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }
        val battery = context.getSystemService(BatteryManager::class.java)
        return Stats(
            ownProcessPssKb = pss,
            deviceAvailableRamBytes = mem.availMem,
            deviceTotalRamBytes = mem.totalMem,
            batteryPercent = battery?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1,
            charging = battery?.isCharging ?: false,
            note = "Measured for the Infinite Clone process. Per-clone attribution " +
                "requires the Phase 2 runtime's separate clone processes.",
        )
    }
}

/**
 * Keep-alive foreground service. It keeps Infinite Clone's process resident
 * with a visible notification. It cannot guarantee survival against OEM
 * battery killers, and it does not keep cloned apps alive until the
 * Phase 2 runtime runs them.
 */
class KeepAliveService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Keep-alive", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.sym_def_app_icon)
            .setContentTitle("Infinite Clone keep-alive is on")
            .setContentText("Tap to manage clones. OEM battery settings may still stop this service.")
            .build()
        startForeground(NOTIFICATION_ID, notification)
        return START_STICKY
    }

    companion object {
        private const val CHANNEL = "keep-alive"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, KeepAliveService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) =
            context.stopService(Intent(context, KeepAliveService::class.java))
    }
}

/** Clone update / repair against the installed source app. No root needed. */
object CloneMaintenance {
    sealed interface UpdateState {
        data class UpToDate(val versionCode: Long) : UpdateState
        data class SourceUpdated(val recorded: Long, val installed: Long) : UpdateState
        data object SourceMissing : UpdateState
    }

    fun installedVersionCode(context: Context, packageName: String): Long? = try {
        val info = context.packageManager.getPackageInfo(packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    fun updateState(context: Context, clone: CloneProfile): UpdateState {
        val installed = installedVersionCode(context, clone.sourcePackage)
            ?: return UpdateState.SourceMissing
        return if (installed > clone.sourceVersionCode) {
            UpdateState.SourceUpdated(clone.sourceVersionCode, installed)
        } else {
            UpdateState.UpToDate(installed)
        }
    }

    /** Accept the updated source app: re-point the clone, keep its data. */
    fun applyUpdate(context: Context, store: CloneStore, clone: CloneProfile): String =
        when (val state = updateState(context, clone)) {
            is UpdateState.SourceUpdated -> {
                store.update(clone.id) { it.copy(sourceVersionCode = state.installed) }
                "Clone updated to source version ${state.installed}; clone data kept."
            }
            is UpdateState.UpToDate -> "Source app is already at version ${state.versionCode}."
            UpdateState.SourceMissing -> "Source app ${clone.sourcePackage} is no longer installed."
        }

    /** Repair: clear cache only, keep data, report real bytes freed. */
    fun repair(store: CloneStore, clone: CloneProfile): String {
        val freed = store.clearCache(clone.id)
        return "Repair done for ${clone.displayName}: cleared " +
            "${StorageManager.formatBytes(freed)} of cache, data kept."
    }
}

/**
 * GitHub update checker for Infinite Clone itself. Read-only release check;
 * it never downloads or installs anything without explicit user action.
 */
object GitHubUpdateChecker {
    const val REPO = "tayhidofficial/infinite-clone"

    data class Release(val tag: String, val name: String, val url: String)

    /** Blocking network call; run off the main thread. */
    fun latestRelease(): Release? {
        val connection = URL("https://api.github.com/repos/$REPO/releases/latest")
            .openConnection() as HttpURLConnection
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        return try {
            if (connection.responseCode != 200) return null
            val json = JSONObject(connection.inputStream.bufferedReader().readText())
            Release(
                tag = json.optString("tag_name"),
                name = json.optString("name"),
                url = json.optString("html_url"),
            )
        } finally {
            connection.disconnect()
        }
    }

    /** True when [latestTag] (for example "v1.2.0") is newer than [current]. */
    fun isNewer(latestTag: String, current: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").split(".")
            .map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val latest = parts(latestTag)
        val mine = parts(current)
        for (i in 0 until maxOf(latest.size, mine.size)) {
            val a = latest.getOrElse(i) { 0 }
            val b = mine.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
