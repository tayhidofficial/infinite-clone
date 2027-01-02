package com.infiniteclone.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntruderSelfieTest {

    @Test
    fun photoFileNameIsTimestampedJpeg() {
        val name = IntruderLogFormat.photoFileName(1_767_225_600_000L)
        assertTrue(name.startsWith("intruder-"))
        assertTrue(name.endsWith(".jpg"))
    }

    @Test
    fun logLineHasTimestampReasonResultAndPhoto() {
        val line = IntruderLogFormat.logLine(
            1_767_225_600_000L, "wrong PIN", "photo saved", "intruder-x.jpg",
        )
        val parts = line.trimEnd('\n').split('\t')
        assertEquals(5, parts.size)
        assertEquals("1767225600000", parts[0])
        assertEquals("wrong PIN", parts[2])
        assertEquals("photo saved", parts[3])
        assertEquals("intruder-x.jpg", parts[4])
    }

    @Test
    fun logLineWithoutPhotoAndSanitizesTabs() {
        val line = IntruderLogFormat.logLine(
            1_767_225_600_000L, "failed\tbiometric", "photo not taken", null,
        )
        val parts = line.trimEnd('\n').split('\t')
        assertEquals(5, parts.size)
        assertEquals("failed biometric", parts[2])
        assertEquals("-", parts[4])
    }
}
