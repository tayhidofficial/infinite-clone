package com.infiniteclone.app

import org.json.JSONObject

enum class CloneState { ACTIVE, FROZEN, GUEST }
enum class NetworkPolicy { ALLOW_ALL, WIFI_ONLY, MOBILE_ONLY, BLOCK_ALL }

/**
 * One clone of one installed app. [id] is registry-generated and is the only
 * key used for on-disk isolation; user text never becomes a path.
 * Runtime-enforced fields (network, config overrides, lite mode) are stored
 * here for the Phase 2 virtual runtime; they are not claimed to affect a
 * running cloned app until that runtime exists.
 */
data class CloneProfile(
    val id: String,
    val sourcePackage: String,
    val displayName: String,
    val createdAtMillis: Long,
    val state: CloneState = CloneState.ACTIVE,
    val badgeColorArgb: Int = 0xFF3F51B5.toInt(),
    val group: String? = null,
    val favorite: Boolean = false,
    val hidden: Boolean = false,
    val lastUsedAtMillis: Long = 0L,
    val sourceVersionCode: Long = 0L,
    val notificationsEnabled: Boolean = true,
    val liteMode: Boolean = false,
    val keepAlive: Boolean = false,
    val screenshotBlock: Boolean = false,
    val intruderSelfie: Boolean = false,
    val disguiseLabel: String? = null,
    val fakeCrashOnOpen: Boolean = false,
    val networkPolicy: NetworkPolicy = NetworkPolicy.ALLOW_ALL,
    val forceDark: Boolean = false,
    val languageTag: String? = null,
    val fontScale: Float = 1.0f,
    val usageLimitMinutesPerDay: Int = 0,
    val usageMinutesToday: Int = 0,
    val usageDayEpochDay: Long = 0L,
    val presetId: String? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("sourcePackage", sourcePackage); put("displayName", displayName)
        put("createdAtMillis", createdAtMillis); put("state", state.name)
        put("badgeColorArgb", badgeColorArgb); put("group", group ?: JSONObject.NULL)
        put("favorite", favorite); put("hidden", hidden)
        put("lastUsedAtMillis", lastUsedAtMillis); put("sourceVersionCode", sourceVersionCode)
        put("notificationsEnabled", notificationsEnabled); put("liteMode", liteMode)
        put("keepAlive", keepAlive); put("screenshotBlock", screenshotBlock)
        put("intruderSelfie", intruderSelfie); put("disguiseLabel", disguiseLabel ?: JSONObject.NULL)
        put("fakeCrashOnOpen", fakeCrashOnOpen); put("networkPolicy", networkPolicy.name)
        put("forceDark", forceDark); put("languageTag", languageTag ?: JSONObject.NULL)
        put("fontScale", fontScale.toDouble())
        put("usageLimitMinutesPerDay", usageLimitMinutesPerDay)
        put("usageMinutesToday", usageMinutesToday); put("usageDayEpochDay", usageDayEpochDay)
        put("presetId", presetId ?: JSONObject.NULL)
    }

    companion object {
        fun fromJson(json: JSONObject): CloneProfile = CloneProfile(
            id = json.getString("id"),
            sourcePackage = json.getString("sourcePackage"),
            displayName = json.getString("displayName"),
            createdAtMillis = json.getLong("createdAtMillis"),
            state = runCatching { CloneState.valueOf(json.optString("state")) }.getOrDefault(CloneState.ACTIVE),
            badgeColorArgb = json.optInt("badgeColorArgb", 0xFF3F51B5.toInt()),
            group = json.optStringOrNull("group"),
            favorite = json.optBoolean("favorite", false),
            hidden = json.optBoolean("hidden", false),
            lastUsedAtMillis = json.optLong("lastUsedAtMillis", 0L),
            sourceVersionCode = json.optLong("sourceVersionCode", 0L),
            notificationsEnabled = json.optBoolean("notificationsEnabled", true),
            liteMode = json.optBoolean("liteMode", false),
            keepAlive = json.optBoolean("keepAlive", false),
            screenshotBlock = json.optBoolean("screenshotBlock", false),
            intruderSelfie = json.optBoolean("intruderSelfie", false),
            disguiseLabel = json.optStringOrNull("disguiseLabel"),
            fakeCrashOnOpen = json.optBoolean("fakeCrashOnOpen", false),
            networkPolicy = runCatching { NetworkPolicy.valueOf(json.optString("networkPolicy")) }
                .getOrDefault(NetworkPolicy.ALLOW_ALL),
            forceDark = json.optBoolean("forceDark", false),
            languageTag = json.optStringOrNull("languageTag"),
            fontScale = json.optDouble("fontScale", 1.0).toFloat().coerceIn(0.7f, 1.6f),
            usageLimitMinutesPerDay = json.optInt("usageLimitMinutesPerDay", 0),
            usageMinutesToday = json.optInt("usageMinutesToday", 0),
            usageDayEpochDay = json.optLong("usageDayEpochDay", 0L),
            presetId = json.optStringOrNull("presetId"),
        )
    }
}

internal fun JSONObject.optStringOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).ifEmpty { null }
