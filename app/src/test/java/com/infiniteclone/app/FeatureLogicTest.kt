package com.infiniteclone.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FeatureLogicTest {

    @Test
    fun pinHashVerifiesAndRejectsWrongPin() {
        val stored = PinHasher.hash("2468")
        assertTrue(PinHasher.verify("2468", stored))
        assertFalse(PinHasher.verify("1357", stored))
    }

    @Test
    fun networkPolicyDecisions() {
        assertTrue(NetworkControl.isAllowed(NetworkPolicy.ALLOW_ALL, NetworkControl.Transport.WIFI))
        assertFalse(NetworkControl.isAllowed(NetworkPolicy.WIFI_ONLY, NetworkControl.Transport.MOBILE))
        assertTrue(NetworkControl.isAllowed(NetworkPolicy.MOBILE_ONLY, NetworkControl.Transport.MOBILE))
        assertFalse(NetworkControl.isAllowed(NetworkPolicy.BLOCK_ALL, NetworkControl.Transport.WIFI))
        assertFalse(NetworkControl.isAllowed(NetworkPolicy.ALLOW_ALL, NetworkControl.Transport.NONE))
    }

    @Test
    fun githubVersionCompare() {
        assertTrue(GitHubUpdateChecker.isNewer("v0.3.0", "0.2.0"))
        assertFalse(GitHubUpdateChecker.isNewer("v0.2.0", "0.2.0"))
        assertFalse(GitHubUpdateChecker.isNewer("v0.1.9", "0.2.0"))
    }

    @Test
    fun backupRoundTripAndZipSlipRejected() {
        val root = Files.createTempDirectory("clone").toFile()
        File(root, "files").mkdirs()
        File(root, "files/note.txt").writeText("isolated")
        val bytes = ByteArrayOutputStream()
        assertEquals(1, BackupRestore.export(root, bytes))

        val restored = Files.createTempDirectory("clone2").toFile()
        assertEquals(1, BackupRestore.importInto(restored, ByteArrayInputStream(bytes.toByteArray())))
        assertEquals("isolated", File(restored, "files/note.txt").readText())

        val evil = ByteArrayOutputStream()
        ZipOutputStream(evil).use { zip ->
            zip.putNextEntry(ZipEntry("../escape.txt"))
            zip.write(1)
            zip.closeEntry()
        }
        try {
            BackupRestore.importInto(restored, ByteArrayInputStream(evil.toByteArray()))
            fail("Zip-slip entry must be rejected")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun usageLimitDecision() {
        val today = java.time.LocalDate.now().toEpochDay()
        val clone = CloneProfile(
            id = "clone-test1234", sourcePackage = "com.example",
            displayName = "Example", createdAtMillis = 0L,
            usageLimitMinutesPerDay = 30, usageMinutesToday = 30, usageDayEpochDay = today,
        )
        assertTrue(UsageTracker.limitReached(clone))
        assertFalse(UsageTracker.limitReached(clone.copy(usageLimitMinutesPerDay = 0)))
        assertFalse(UsageTracker.limitReached(clone.copy(usageDayEpochDay = today - 1)))
    }

    @Test
    fun profileJsonRoundTrip() {
        val clone = CloneProfile(
            id = "clone-test1234", sourcePackage = "com.example",
            displayName = "Example 2", createdAtMillis = 5L,
            group = "Work", favorite = true, liteMode = true,
            networkPolicy = NetworkPolicy.WIFI_ONLY, forceDark = true,
            languageTag = "bn", fontScale = 1.2f,
        )
        val back = CloneProfile.fromJson(clone.toJson())
        assertEquals(clone, back)
    }
}
