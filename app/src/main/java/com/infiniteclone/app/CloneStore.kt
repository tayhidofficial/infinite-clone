package com.infiniteclone.app

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.util.UUID

/**
 * Clone registry: profiles persisted as JSON in private storage, with each
 * clone's isolated directory tree created and removed alongside its record.
 * There is no cap on clone count; device storage is the only limit.
 */
class CloneStore(context: Context) {

    private val registryFile = File(context.filesDir, "clones.json")
    private val paths = IsolationPaths(File(context.filesDir, "clones"))

    fun list(): List<CloneProfile> {
        if (!registryFile.exists()) return emptyList()
        val array = JSONArray(registryFile.readText())
        return List(array.length()) { CloneProfile.fromJson(array.getJSONObject(it)) }
            .sortedBy { it.createdAtMillis }
    }

    fun create(sourcePackage: String, displayName: String): CloneProfile {
        val profile = CloneProfile(
            id = "clone-" + UUID.randomUUID().toString(),
            sourcePackage = sourcePackage,
            displayName = displayName.ifBlank { sourcePackage },
            createdAtMillis = System.currentTimeMillis(),
        )
        paths.createTree(profile.id)
        save(list() + profile)
        return profile
    }

    fun rename(cloneId: String, newName: String): CloneProfile? {
        val updated = list().map {
            if (it.id == cloneId) it.copy(displayName = newName.ifBlank { it.displayName }) else it
        }
        save(updated)
        return updated.firstOrNull { it.id == cloneId }
    }

    fun delete(cloneId: String) {
        save(list().filterNot { it.id == cloneId })
        paths.deleteTree(cloneId)
    }

    fun storageBytes(cloneId: String): Long = paths.treeSizeBytes(cloneId)

    fun update(cloneId: String, transform: (CloneProfile) -> CloneProfile): CloneProfile? {
        val updated = list().map { if (it.id == cloneId) transform(it) else it }
        save(updated)
        return updated.firstOrNull { it.id == cloneId }
    }

    fun clearCache(cloneId: String) {
        paths.resolveInside(cloneId, "cache").deleteRecursively()
        paths.resolveInside(cloneId, "cache").mkdirs()
    }

    fun clearData(cloneId: String) {
        paths.deleteTree(cloneId)
        paths.createTree(cloneId)
    }

    fun exportBackup(): String {
        val array = JSONArray()
        list().forEach { array.put(it.toJson()) }
        return array.toString()
    }

    fun importBackup(json: String): Int {
        val array = JSONArray(json)
        val existing = list().map { it.id }.toSet()
        val imported = List(array.length()) { CloneProfile.fromJson(array.getJSONObject(it)) }
            .filterNot { it.id in existing }
        imported.forEach { paths.createTree(it.id) }
        save(list() + imported)
        return imported.size
    }

    private fun save(profiles: List<CloneProfile>) {
        val array = JSONArray()
        profiles.forEach { array.put(it.toJson()) }
        val temp = File(registryFile.parentFile, "clones.json.tmp")
        temp.writeText(array.toString())
        check(temp.renameTo(registryFile)) { "Could not save clone registry" }
    }
}
