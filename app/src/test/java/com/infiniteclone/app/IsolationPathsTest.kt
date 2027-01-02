package com.infiniteclone.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class IsolationPathsTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun createTreeMakesIsolatedSubdirectories() {
        val paths = IsolationPaths(temp.newFolder("clones"))
        val root = paths.createTree("clone-12345678")
        for (name in IsolationPaths.SUBDIRECTORIES) {
            assertTrue("$name should exist", root.resolve(name).isDirectory)
        }
    }

    @Test
    fun resolveInsideRejectsEscapeToAnotherClone() {
        val paths = IsolationPaths(temp.newFolder("clones"))
        paths.createTree("clone-aaaaaaaa")
        paths.createTree("clone-bbbbbbbb")
        try {
            paths.resolveInside("clone-aaaaaaaa", "../clone-bbbbbbbb/data/secret")
            fail("Escaping the clone root must be rejected")
        } catch (expected: IllegalArgumentException) {
            // Expected: isolation holds.
        }
    }

    @Test
    fun resolveInsideAllowsOwnFiles() {
        val paths = IsolationPaths(temp.newFolder("clones"))
        val root = paths.createTree("clone-12345678")
        val file = paths.resolveInside("clone-12345678", "files/note.txt")
        assertEquals(root.canonicalFile.resolve("files/note.txt"), file)
    }
}
