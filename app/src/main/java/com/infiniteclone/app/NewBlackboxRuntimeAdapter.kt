package com.infiniteclone.app

import android.content.Context
import java.io.File

/**
 * Fallback adapter for the NewBlackbox spike. This is original code: it
 * contains no NewBlackbox/BlackBox code and links no engine AAR.
 *
 * Integration is on HOLD (docs/NEWBLACKBOX_SPIKE_EVIDENCE.md): root
 * LICENSE at the pinned commit is Apache-2.0, but bundled native/hook
 * components have no in-repo license text and there is no NOTICE file,
 * and the engine requires host targetSdk 28 while this app targets 34.
 * Until the gate passes this adapter honestly reports unavailable and
 * delegates nothing; [RuntimeProvider] keeps [UnavailableVirtualRuntime].
 */
class NewBlackboxRuntimeAdapter(
    private val fallback: VirtualRuntime = UnavailableVirtualRuntime(),
) : VirtualRuntime {
    override val engineName: String = "NewBlackbox (spike, on hold)"

    /** Engine is never available from this stub. */
    override fun isAvailable(): Boolean = false

    override fun launch(context: Context, clone: CloneProfile, cloneRoot: File): RuntimeResult =
        RuntimeResult.Unavailable(HOLD_REASON)

    override fun stop(clone: CloneProfile): RuntimeResult =
        RuntimeResult.Unavailable(HOLD_REASON)

    override fun isRunning(clone: CloneProfile): Boolean = false

    companion object {
        const val PINNED_COMMIT = "89b59836c66f173756a4ae258cf379a957649820"
        const val PINNED_COMMIT_DATE = "2026-07-18T21:47:07Z"
        const val ENGINE_TARGET_SDK = 28
        const val HOLD_REASON =
            "NewBlackbox integration is on hold: bundled-component licenses " +
                "are not documented at pinned commit $PINNED_COMMIT and the " +
                "engine requires targetSdk $ENGINE_TARGET_SDK. See " +
                "docs/NEWBLACKBOX_SPIKE_EVIDENCE.md."
    }
}
