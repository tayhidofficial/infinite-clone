package com.infiniteclone.app

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.util.UUID

/**
 * Clone registry: profiles persisted as JSON in private storage, each with
 * an isolated directory tree. No cap on clone count; device storage is the
 * only limit. Data moves between clones only through [copyData], called
 * solely from an explicit user action.
 */
class CloneStore(context: Context) {

    private val registryFile = File(context.filesDir, "clones.json")
    val paths = IsolationPaths(File(context.filesDir, "clones"))

    fun list(): List<CloneProfile> {
        if (!registryFile.exists()) return emptyList()
        val array = JSONArray(registryFile.readText())
        return List(array.length()) { CloneProfile.fromJson(array.getJSONObject(it)) }
            .sortedBy { it.createdAtMillis }
    }

    fun byId(cloneId: String): CloneProfile? = list().firstOrNull { it.id == cloneId }

    fun create(
        sourcePackage: String,
        displayName: String,
        sourceVersionCode: Long = 0L,
        guest: Boolean = false,
    ): CloneProfile {
        val profile = CloneProfile(
            id = "clone-" + UUID.randomUUID().toString(),
            sourcePackage = sourcePackage,
            displayName = displayName.ifBlank { sourcePackage },
            createdAtMillis = System.currentTimeMillis(),
            state = if (guest) CloneState.GUEST else CloneState.ACTIVE,
            sourceVersionCode = sourceVersionCode,
        )
        paths.createTree(profile.id)
        save(list() + profile)
        return profile
    }

    /** Batch clone: several profiles in one pass, each fully isolated. */
    fun createBatch(requests: List<Pair<String, String>>): List<CloneProfile> =
        requests.map { (pkg, name) -> create(pkg, name) }

    fun update(cloneId: String, transform: (CloneProfile) -> CloneProfile): CloneProfile? {
        val updated = list().map { if (it.id == cloneId) transform(it) else it }
        save(updated)
        return updated.firstOrNull { it.id == cloneId }
    }

    fun rename(cloneId: String, newName: String): CloneProfile? =
        update(cloneId) { it.copy(displayName = newName.ifBlank { it.displayName }) }

    fun setBadgeColor(cloneId: String, argb: Int) = update(cloneId) { it.copy(badgeColorArgb = argb) }
    fun setGroup(cloneId: String, group: String?) =
        update(cloneId) { it.copy(group = group?.trim()?.ifEmpty { null }) }
    fun setFavorite(cloneId: String, favorite: Boolean) = update(cloneId) { it.copy(favorite = favorite) }
    fun setHidden(cloneId: String, hidden: Boolean) = update(cloneId) { it.copy(hidden = hidden) }
    fun freeze(cloneId: String) = update(cloneId) {
        if (it.state == CloneState.GUEST) it else it.copy(state = CloneState.FROZEN)
    }
    fun unfreeze(cloneId: String) = update(cloneId) {
        if (it.state == CloneState.FROZEN) it.copy(state = CloneState.ACTIVE) else it
    }
    fun touch(cloneId: String) = update(cloneId) { it.copy(lastUsedAtMillis = System.currentTimeMillis()) }

    fun search(query: String, includeHidden: Boolean = false): List<CloneProfile> {
        val q = query.trim().lowercase()
        return list().filter { includeHidden || !it.hidden }.filter {
            q.isEmpty() || it.displayName.lowercase().contains(q) ||
                it.sourcePackage.lowercase().contains(q) ||
                (it.group?.lowercase()?.contains(q) == true)
        }
    }

    fun groups(): List<String> = list().mapNotNull { it.group }.distinct().sorted()
    fun favorites(): List<CloneProfile> = list().filter { it.favorite && !it.hidden }
    fun recent(limit: Int = 10): List<CloneProfile> =
        list().filter { !it.hidden }.sortedByDescending { it.lastUsedAtMillis }.take(limit)

    /** Deletes the record and its whole isolated tree. Irreversible. */
    fun delete(cloneId: String) {
        save(list().filterNot { it.id == cloneId })
        paths.deleteTree(cloneId)
    }

    /** Guest clone exit: wipe tree and record so nothing remains. */
    fun endGuestSession(cloneId: String) {
        val clone = byId(cloneId) ?: return
        require(clone.state == CloneState.GUEST) { "Not a guest clone" }
        delete(cloneId)
    }

    fun storageBytes(cloneId: String): Long = paths.treeSizeBytes(cloneId)
    fun cloneRoot(cloneId: String): File = paths.cloneRoot(cloneId)

    /** Repair step: clear only cache, keep all clone data. Returns bytes freed. */
    fun clearCache(cloneId: String): Long {
        val cache = paths.resolveInside(cloneId, "cache")
        val before = cache.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        cache.deleteRecursively(); cache.mkdirs()
        return before
    }

    /**
     * Explicit user-initiated copy between clone trees: the only path by
     * which data crosses the isolation boundary.
     */
    fun copyData(fromCloneId: String, toCloneId: String, overwrite: Boolean = false): Int {
        require(fromCloneId != toCloneId) { "Source and target clone are the same" }
        val from = paths.cloneRoot(fromCloneId)
        var copied = 0
        from.walkTopDown().filter { it.isFile }.forEach { file ->
            val target = paths.resolveInside(toCloneId, file.relativeTo(from).path)
            if (overwrite || !target.exists()) {
                target.parentFile?.mkdirs()
                file.copyTo(target, overwrite = true)
                copied++
            }
        }
        return copied
    }

    private fun save(profiles: List<CloneProfile>) {
        val array = JSONArray()
        profiles.forEach { array.put(it.toJson()) }
        val temp = File(registryFile.parentFile, "clones.json.tmp")
        temp.writeText(array.toString())
        check(temp.renameTo(registryFile)) { "Could not save clone registry" }
    }
}
