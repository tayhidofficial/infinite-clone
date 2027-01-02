package com.infiniteclone.app

import android.content.Context
import java.io.File

/** Result of asking the virtual runtime to do something with a clone. */
sealed interface RuntimeResult {
    data object Started : RuntimeResult
    data class Unavailable(val reason: String) : RuntimeResult
    data class Failed(val reason: String) : RuntimeResult
}

/**
 * Boundary between the registry/app layer (this package) and the Phase 2
 * virtual-space engine that executes a cloned app inside its isolated tree.
 *
 * Everything runtime-dependent goes through this interface: launch, freeze
 * of live processes, per-clone notification interception, network
 * enforcement, configuration overrides and lite-mode execution. No code in
 * this package may claim those behaviours work until a real engine
 * implementation passes the license gate in
 * docs/PHASE2_ENGINE_EVALUATION.md and the on-device proof in
 * docs/PHASE_PLAN.md.
 */
interface VirtualRuntime {
    val engineName: String
    fun isAvailable(): Boolean
    fun launch(context: Context, clone: CloneProfile, cloneRoot: File): RuntimeResult
    fun stop(clone: CloneProfile): RuntimeResult
    fun isRunning(clone: CloneProfile): Boolean
}

/**
 * The only implementation shipped in this package. It is deliberately
 * honest: launching a cloned app is not possible yet, and the UI surfaces
 * this reason verbatim instead of faking a launch.
 */
class UnavailableVirtualRuntime : VirtualRuntime {
    override val engineName: String = "none (Phase 2 engine gate)"
    override fun isAvailable(): Boolean = false
    override fun launch(context: Context, clone: CloneProfile, cloneRoot: File): RuntimeResult =
        RuntimeResult.Unavailable(
            "Virtual runtime is not integrated yet (Phase 2 engine and license gate). " +
                "The isolated space for ${clone.displayName} is ready; in-space launch is not."
        )
    override fun stop(clone: CloneProfile): RuntimeResult =
        RuntimeResult.Unavailable("No virtual runtime is integrated, so no clone process is running.")
    override fun isRunning(clone: CloneProfile): Boolean = false
}

object RuntimeProvider {
    /** Swap point for the Phase 2 engine, after the license gate passes. */
    val runtime: VirtualRuntime = UnavailableVirtualRuntime()
}
