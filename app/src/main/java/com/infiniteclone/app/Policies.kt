package com.infiniteclone.app

import android.content.Context
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.Locale

/**
 * Per-clone network control policy. The policy decision is real and tested;
 * enforcing it inside a running cloned app needs the Phase 2 runtime (or a
 * VPN service, which conflicts with a user's own VPN and needs its own
 * design decision). Nothing here silently routes traffic.
 */
object NetworkControl {
    enum class Transport { WIFI, MOBILE, OTHER, NONE }

    fun currentTransport(context: Context): Transport {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return Transport.NONE
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return Transport.NONE
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Transport.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Transport.MOBILE
            else -> Transport.OTHER
        }
    }

    fun isAllowed(policy: NetworkPolicy, transport: Transport): Boolean = when (policy) {
        NetworkPolicy.ALLOW_ALL -> transport != Transport.NONE
        NetworkPolicy.WIFI_ONLY -> transport == Transport.WIFI
        NetworkPolicy.MOBILE_ONLY -> transport == Transport.MOBILE
        NetworkPolicy.BLOCK_ALL -> false
    }
}

/**
 * Force dark / language / font overrides for a clone. Builds the real
 * [Configuration] the Phase 2 runtime must apply to the clone's context;
 * the registry layer also uses it for clone screens inside this app.
 */
object CloneConfigOverride {
    fun configurationFor(base: Configuration, clone: CloneProfile): Configuration {
        val config = Configuration(base)
        if (clone.forceDark) {
            config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                Configuration.UI_MODE_NIGHT_YES
        }
        clone.languageTag?.let { config.setLocale(Locale.forLanguageTag(it)) }
        config.fontScale = clone.fontScale
        return config
    }
}

/** Daily usage limit and report. Foreground minutes are recorded by the app
 * layer today and by the runtime once clones execute; the limit decision
 * and daily reset are real. */
object UsageTracker {
    fun recordMinutes(store: CloneStore, cloneId: String, minutes: Int): CloneProfile? {
        val today = LocalDate.now().toEpochDay()
        return store.update(cloneId) { clone ->
            val used = if (clone.usageDayEpochDay == today) clone.usageMinutesToday else 0
            clone.copy(usageMinutesToday = used + minutes.coerceAtLeast(0), usageDayEpochDay = today)
        }
    }

    fun limitReached(clone: CloneProfile): Boolean {
        if (clone.usageLimitMinutesPerDay <= 0) return false
        val today = LocalDate.now().toEpochDay()
        val used = if (clone.usageDayEpochDay == today) clone.usageMinutesToday else 0
        return used >= clone.usageLimitMinutesPerDay
    }

    fun report(store: CloneStore): List<String> {
        val today = LocalDate.now().toEpochDay()
        return store.list().map { clone ->
            val used = if (clone.usageDayEpochDay == today) clone.usageMinutesToday else 0
            val limit = if (clone.usageLimitMinutesPerDay > 0) "${clone.usageLimitMinutesPerDay} min/day" else "no limit"
            "${clone.displayName}: $used min today, limit $limit"
        }
    }
}

/** Editable preset: a reusable clone configuration template. */
data class ClonePreset(
    val id: String,
    val name: String,
    val badgeColorArgb: Int,
    val group: String?,
    val liteMode: Boolean,
    val networkPolicy: NetworkPolicy,
    val forceDark: Boolean,
    val languageTag: String?,
    val fontScale: Float,
    val usageLimitMinutesPerDay: Int,
    val notificationsEnabled: Boolean,
    val screenshotBlock: Boolean,
) {
    fun applyTo(clone: CloneProfile): CloneProfile = clone.copy(
        badgeColorArgb = badgeColorArgb, group = group, liteMode = liteMode,
        networkPolicy = networkPolicy, forceDark = forceDark, languageTag = languageTag,
        fontScale = fontScale, usageLimitMinutesPerDay = usageLimitMinutesPerDay,
        notificationsEnabled = notificationsEnabled, screenshotBlock = screenshotBlock,
        presetId = id,
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("badgeColorArgb", badgeColorArgb)
        put("group", group ?: JSONObject.NULL); put("liteMode", liteMode)
        put("networkPolicy", networkPolicy.name); put("forceDark", forceDark)
        put("languageTag", languageTag ?: JSONObject.NULL); put("fontScale", fontScale.toDouble())
        put("usageLimitMinutesPerDay", usageLimitMinutesPerDay)
        put("notificationsEnabled", notificationsEnabled); put("screenshotBlock", screenshotBlock)
    }

    companion object {
        fun fromJson(json: JSONObject): ClonePreset = ClonePreset(
            id = json.getString("id"), name = json.getString("name"),
            badgeColorArgb = json.optInt("badgeColorArgb", 0xFF3F51B5.toInt()),
            group = json.optStringOrNull("group"), liteMode = json.optBoolean("liteMode", false),
            networkPolicy = runCatching { NetworkPolicy.valueOf(json.optString("networkPolicy")) }
                .getOrDefault(NetworkPolicy.ALLOW_ALL),
            forceDark = json.optBoolean("forceDark", false),
            languageTag = json.optStringOrNull("languageTag"),
            fontScale = json.optDouble("fontScale", 1.0).toFloat(),
            usageLimitMinutesPerDay = json.optInt("usageLimitMinutesPerDay", 0),
            notificationsEnabled = json.optBoolean("notificationsEnabled", true),
            screenshotBlock = json.optBoolean("screenshotBlock", false),
        )

        fun fromClone(id: String, name: String, clone: CloneProfile): ClonePreset = ClonePreset(
            id, name, clone.badgeColorArgb, clone.group, clone.liteMode, clone.networkPolicy,
            clone.forceDark, clone.languageTag, clone.fontScale,
            clone.usageLimitMinutesPerDay, clone.notificationsEnabled, clone.screenshotBlock,
        )
    }
}

class PresetStore(context: Context) {
    private val file = File(context.filesDir, "presets.json")

    fun list(): List<ClonePreset> {
        if (!file.exists()) return emptyList()
        val array = JSONArray(file.readText())
        return List(array.length()) { ClonePreset.fromJson(array.getJSONObject(it)) }
    }

    fun save(preset: ClonePreset) {
        val all = list().filterNot { it.id == preset.id } + preset
        val array = JSONArray(); all.forEach { array.put(it.toJson()) }
        file.writeText(array.toString())
    }

    fun delete(presetId: String) {
        val array = JSONArray()
        list().filterNot { it.id == presetId }.forEach { array.put(it.toJson()) }
        file.writeText(array.toString())
    }
}

/** Storage manager: real per-clone sizes from the isolated trees. */
object StorageManager {
    data class CloneStorage(val clone: CloneProfile, val totalBytes: Long, val cacheBytes: Long)

    fun report(store: CloneStore): List<CloneStorage> = store.list().map { clone ->
        val cache = store.paths.resolveInside(clone.id, "cache")
        CloneStorage(
            clone,
            store.storageBytes(clone.id),
            if (cache.exists()) cache.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L,
        )
    }.sortedByDescending { it.totalBytes }

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    }
}
