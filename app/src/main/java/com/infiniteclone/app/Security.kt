package com.infiniteclone.app

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.view.WindowManager
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Salted PBKDF2 PIN hashing. The PIN itself is never stored. */
object PinHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    data class StoredPin(val saltBase64: String, val hashBase64: String)

    fun hash(pin: String): StoredPin {
        require(pin.length in 4..12 && pin.all { it.isDigit() }) { "PIN must be 4-12 digits" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return StoredPin(
            Base64.getEncoder().encodeToString(salt),
            Base64.getEncoder().encodeToString(derive(pin, salt)),
        )
    }

    fun verify(pin: String, stored: StoredPin): Boolean {
        val salt = Base64.getDecoder().decode(stored.saltBase64)
        val expected = Base64.getDecoder().decode(stored.hashBase64)
        return MessageDigest.isEqual(expected, derive(pin, salt))
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)).encoded
}

/** Per-clone (or app-wide, cloneId = null) PIN storage in private prefs. */
class PinStore(context: Context) {
    private val prefs = context.getSharedPreferences("clone_pins", Context.MODE_PRIVATE)
    private fun key(cloneId: String?) = cloneId ?: "__app__"

    fun setPin(cloneId: String?, pin: String) {
        val stored = PinHasher.hash(pin)
        prefs.edit().putString(key(cloneId), "${stored.saltBase64}:${stored.hashBase64}").apply()
    }

    fun hasPin(cloneId: String?): Boolean = prefs.contains(key(cloneId))
    fun clearPin(cloneId: String?) = prefs.edit().remove(key(cloneId)).apply()

    fun verify(cloneId: String?, pin: String): Boolean {
        val raw = prefs.getString(key(cloneId), null) ?: return false
        val parts = raw.split(":", limit = 2)
        if (parts.size != 2) return false
        return PinHasher.verify(pin, PinHasher.StoredPin(parts[0], parts[1]))
    }
}

/**
 * Fingerprint/biometric gate using the framework BiometricPrompt (API 28+).
 * On older Android or devices without enrolled biometrics it reports
 * unavailable and the caller falls back to PIN; it never bypasses the lock.
 */
object BiometricGate {
    fun isAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val manager = context.getSystemService(BiometricManager::class.java) ?: return false
        return manager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: Activity,
        title: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Biometrics require Android 9 or newer; use PIN.")
            return
        }
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setNegativeButton("Use PIN", activity.mainExecutor) { _, _ -> onError("PIN selected") }
            .build()
        prompt.authenticate(
            CancellationSignal(), activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
                override fun onAuthenticationError(code: Int, message: CharSequence) = onError(message.toString())
            },
        )
    }
}

/** Screenshot / screen-recording block for Infinite Clone's own screens. */
object ScreenshotBlock {
    fun apply(activity: Activity, enabled: Boolean) {
        if (enabled) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

/**
 * Intruder-selfie hook. Failed-unlock attempts are always logged with a
 * timestamp in the clone's isolated tree. Photo capture itself needs the
 * CAMERA permission and a foreground capture activity; until that screen is
 * wired and permission is granted, [capture] records the attempt and
 * reports that no photo was taken. It never captures silently in the
 * background.
 */
interface IntruderSelfieCapture {
    fun onFailedUnlock(clone: CloneProfile): String
}

class AttemptLogIntruderCapture(private val store: CloneStore) : IntruderSelfieCapture {
    override fun onFailedUnlock(clone: CloneProfile): String {
        if (!clone.intruderSelfie) return "Intruder selfie is off for this clone."
        val log = File(store.cloneRoot(clone.id), "intruder_attempts.log")
        log.parentFile?.mkdirs()
        log.appendText("${System.currentTimeMillis()} failed unlock\n")
        return "Failed unlock logged. Photo capture requires camera permission " +
            "and the capture screen; no photo was taken."
    }
}
