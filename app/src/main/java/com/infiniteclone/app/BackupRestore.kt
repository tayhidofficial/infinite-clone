package com.infiniteclone.app

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Explicit backup/restore of one clone's isolated tree as a zip.
 * Restore rejects entries that would escape the clone root (zip-slip).
 * No encryption: excluded by the product brief.
 */
object BackupRestore {

    fun export(cloneRoot: File, out: OutputStream): Int {
        var count = 0
        ZipOutputStream(out).use { zip ->
            cloneRoot.walkTopDown().filter { it.isFile }.forEach { file ->
                zip.putNextEntry(ZipEntry(file.relativeTo(cloneRoot).path.replace(File.separatorChar, '/')))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                count++
            }
        }
        return count
    }

    fun importInto(cloneRoot: File, input: InputStream): Int {
        val root = cloneRoot.canonicalFile
        var count = 0
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val target = File(root, entry.name).canonicalFile
                require(target.path.startsWith(root.path + File.separator)) {
                    "Backup entry escapes clone isolation: ${entry.name}"
                }
                if (entry.isDirectory) {
                    target.mkdirs()
                } else {
                    target.parentFile?.mkdirs()
                    target.outputStream().use { zip.copyTo(it) }
                    count++
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return count
    }
}
