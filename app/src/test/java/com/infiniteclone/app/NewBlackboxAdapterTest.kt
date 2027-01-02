package com.infiniteclone.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewBlackboxAdapterTest {
    private val clone = CloneProfile(
        id = "c1", sourcePackage = "com.example.app",
        displayName = "Example", createdAtMillis = 0L,
    )

    @Test fun adapterIsHonestlyUnavailable() {
        val adapter = NewBlackboxRuntimeAdapter()
        assertFalse(adapter.isAvailable())
        assertFalse(adapter.isRunning(clone))
        // launch() needs an Android Context, so it is covered on-device;
        // here we pin the exact hold reason it returns.
        assertTrue(NewBlackboxRuntimeAdapter.HOLD_REASON.contains("on hold"))
        assertTrue(adapter.stop(clone) is RuntimeResult.Unavailable)
    }

    @Test fun pinnedEvidenceConstants() {
        assertEquals(
            "89b59836c66f173756a4ae258cf379a957649820",
            NewBlackboxRuntimeAdapter.PINNED_COMMIT,
        )
        assertEquals(28, NewBlackboxRuntimeAdapter.ENGINE_TARGET_SDK)
    }
}
