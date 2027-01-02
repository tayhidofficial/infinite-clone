package com.infiniteclone.app

import java.io.File

/**
 * Per-clone isolated directory layout.
 *
 * Every clone owns exactly one tree: <root>/<cloneId>/ with the standard
 * Android private-storage subdirectories. Resolved paths are verified to
 * stay inside the clone root, so no clone can address another clone's data
 * through a crafted relative path.
 */
class IsolationPaths(private val clonesRoot: File) {

    fun cloneRoot(cloneId: String): File {
        require(CLONE_ID_PATTERN.matches(cloneId)) { "Invalid clone id" }
        return File(clonesRoot, cloneId)
    }

    /** Creates the full isolated tree for a new clone and returns its root. */
    fun createTree(cloneId: String): File {
        val root = cloneRoot(cloneId)
        for (name in SUBDIRECTORIES) {
            File(root, name).mkdirs()
        }
        return root
    }

    /** Resolves [relativePath] inside one clone, rejecting escapes. */
    fun resolveInside(cloneId: String, relativePath: String): File {
        val root = cloneRoot(cloneId).canonicalFile
        val target = File(root, relativePath).canonicalFile
        require(target.path == root.path || target.path.startsWith(root.path + File.separator)) {
            "Path escapes clone isolation"
        }
        return target
    }

    fun deleteTree(cloneId: String): Boolean = cloneRoot(cloneId).deleteRecursively()

    fun treeSizeBytes(cloneId: String): Long =
        cloneRoot(cloneId).walkTopDown().filter { it.isFile }.sumOf { it.length() }

    companion object {
        val SUBDIRECTORIES = listOf("data", "cache", "files", "shared_prefs", "databases")
        private val CLONE_ID_PATTERN = Regex("[a-z0-9][a-z0-9-]{7,63}")
    }
}
