package com.infiniteclone.app

import android.app.AlertDialog
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Entry point for opening one clone (from the list or a pinned shortcut).
 * Enforces freeze, usage limit and PIN/biometric lock, applies screenshot
 * block and disguise/fake-crash settings, then asks the virtual runtime to
 * launch. Until the Phase 2 engine is integrated the runtime reports
 * unavailable and this screen shows that plainly; it never fakes a launch.
 */
class CloneLaunchActivity : AppCompatActivity() {

    private lateinit var store: CloneStore
    private lateinit var clone: CloneProfile
    private var biometricFailureCaptured: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = CloneStore(this)
        val cloneId = intent.getStringExtra(EXTRA_CLONE_ID)
        val found = cloneId?.let { store.byId(it) }
        if (found == null) {
            toast("Clone not found.")
            finish()
            return
        }
        clone = found
        title = clone.disguiseLabel ?: clone.displayName
        ScreenshotBlock.apply(this, clone.screenshotBlock)

        if (clone.fakeCrashOnOpen) {
            showFakeCrash()
            return
        }
        if (clone.state == CloneState.FROZEN) {
            showMessage("${clone.displayName} is frozen. Unfreeze it to open.")
            return
        }
        if (UsageTracker.limitReached(clone)) {
            showMessage("Daily usage limit reached for ${clone.displayName}.")
            return
        }
        val pinStore = PinStore(this)
        if (pinStore.hasPin(clone.id) || pinStore.hasPin(null)) {
            showUnlock(pinStore)
        } else {
            openClone()
        }
    }

    private fun showUnlock(pinStore: PinStore) {
        val input = EditText(this).apply {
            hint = "PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Unlock ${clone.displayName}")
            .setView(input)
            .setPositiveButton("Unlock") { _, _ ->
                val pin = input.text.toString()
                if (pinStore.verify(clone.id, pin) || pinStore.verify(null, pin)) {
                    openClone()
                } else {
                    // Stay in the foreground until capture finishes so the
                    // camera is never used from the background.
                    IntruderSelfie.onFailedUnlock(this, store, clone, "wrong PIN") { note ->
                        toast("Wrong PIN. $note")
                        finish()
                    }
                }
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .setCancelable(false)
            .show()
        if (BiometricGate.isAvailable(this)) {
            BiometricGate.authenticate(
                this, "Unlock ${clone.displayName}",
                onSuccess = { dialog.dismiss(); openClone() },
                onError = { /* PIN entry remains available */ },
                onFailedAttempt = {
                    // One photo per unlock screen, however many failed tries.
                    if (!biometricFailureCaptured) {
                        biometricFailureCaptured = true
                        IntruderSelfie.onFailedUnlock(
                            this, store, clone, "failed biometric unlock",
                        ) { note -> toast(note) }
                    }
                },
            )
        }
    }

    private fun openClone() {
        store.touch(clone.id)
        val transport = NetworkControl.currentTransport(this)
        if (!NetworkControl.isAllowed(clone.networkPolicy, transport)) {
            showMessage(
                "Network policy for ${clone.displayName} (${clone.networkPolicy}) " +
                    "does not allow the current connection ($transport)."
            )
            return
        }
        when (val result = RuntimeProvider.runtime.launch(this, clone, store.cloneRoot(clone.id))) {
            is RuntimeResult.Started -> showMessage("${clone.displayName} started.")
            is RuntimeResult.Unavailable -> showMessage(result.reason)
            is RuntimeResult.Failed -> showMessage("Launch failed: ${result.reason}")
        }
    }

    /** Disguise screen: looks like a stopped app, exits on tap. The device
     * owner set this up; it is never shown to deceive the owner. */
    private fun showFakeCrash() {
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        layout.addView(TextView(this).apply {
            text = "${clone.disguiseLabel ?: clone.displayName} has stopped"
            textSize = 18f
        })
        layout.addView(Button(this).apply {
            text = "Close app"
            setOnClickListener { finish() }
        })
        setContentView(layout)
    }

    private fun showMessage(message: String) {
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        layout.addView(TextView(this).apply { text = message; textSize = 16f })
        if (clone.state == CloneState.GUEST) {
            layout.addView(Button(this).apply {
                text = "End guest session and wipe data"
                setOnClickListener {
                    store.endGuestSession(clone.id)
                    toast("Guest clone wiped.")
                    finish()
                }
            })
        }
        layout.addView(Button(this).apply {
            text = "Close"
            setOnClickListener { finish() }
        })
        setContentView(layout)
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    companion object {
        const val EXTRA_CLONE_ID = "clone_id"
    }
}
