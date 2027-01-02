package com.infiniteclone.app

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.SearchView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlin.concurrent.thread

/**
 * Clone list and management. Every registry-layer feature is reachable
 * here; runtime-dependent actions state the Phase 2 gate plainly.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var store: CloneStore
    private lateinit var listView: ListView
    private var clones: List<CloneProfile> = emptyList()
    private var searchQuery: String = ""
    private var showHidden: Boolean = false
    private var pendingBackupClone: CloneProfile? = null
    private var pendingRestoreClone: CloneProfile? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = CloneStore(this)
        title = getString(R.string.app_name)

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val search = SearchView(this).apply {
            queryHint = "Search clones, groups, packages"
            setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(text: String?) = true
                override fun onQueryTextChange(text: String?): Boolean {
                    searchQuery = text.orEmpty()
                    refresh()
                    return true
                }
            })
        }
        listView = ListView(this)
        root.addView(search)
        root.addView(listView)
        setContentView(root)
        refresh()
    }

    private fun refresh() {
        clones = store.search(searchQuery, includeHidden = showHidden)
        val labels = clones.map { clone ->
            val badges = buildString {
                if (clone.favorite) append(" ★")
                if (clone.state == CloneState.FROZEN) append(" · frozen")
                if (clone.state == CloneState.GUEST) append(" · guest")
                if (clone.hidden) append(" · hidden")
                if (clone.liteMode) append(" · lite")
                clone.group?.let { append(" · $it") }
            }
            "${clone.displayName}$badges\n${clone.sourcePackage} · " +
                "${StorageManager.formatBytes(store.storageBytes(clone.id))} isolated"
        } + listOf(
            "+ Clone an app",
            "+ Batch clone",
            "+ Guest clone",
            if (showHidden) "Hide hidden clones" else "Show hidden clones",
            "Storage manager",
            "Usage report",
            "Battery / RAM (measured)",
            "Presets",
            "Check for updates (GitHub)",
        )
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        listView.setOnItemClickListener { _, _, position, _ ->
            when {
                position < clones.size -> openClone(clones[position])
                else -> onFooterAction(position - clones.size)
            }
        }
        listView.setOnItemLongClickListener { _, _, position, _ ->
            if (position < clones.size) {
                showCloneActions(clones[position])
                true
            } else false
        }
    }

    private fun onFooterAction(index: Int) {
        when (index) {
            0 -> showAppPicker(guest = false)
            1 -> showBatchPicker()
            2 -> showAppPicker(guest = true)
            3 -> { showHidden = !showHidden; refresh() }
            4 -> showStorageManager()
            5 -> showTextDialog("Usage report", UsageTracker.report(store).joinToString("\n")
                .ifEmpty { "No clones yet." })
            6 -> showProcessStats()
            7 -> showPresets()
            8 -> checkGitHubUpdate()
        }
    }

    private fun openClone(clone: CloneProfile) {
        startActivity(
            Intent(this, CloneLaunchActivity::class.java)
                .putExtra(CloneLaunchActivity.EXTRA_CLONE_ID, clone.id)
        )
    }

    private fun launchableApps(): List<Pair<String, String>> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }

    private fun showAppPicker(guest: Boolean) {
        val apps = launchableApps()
        AlertDialog.Builder(this)
            .setTitle(if (guest) "Guest clone of" else "Clone an app")
            .setItems(apps.map { it.second }.toTypedArray()) { _, which ->
                val (pkg, name) = apps[which]
                val clone = store.create(
                    pkg, name,
                    sourceVersionCode = CloneMaintenance.installedVersionCode(this, pkg) ?: 0L,
                    guest = guest,
                )
                toast("Clone created: ${clone.displayName} (isolated space ready)")
                refresh()
            }
            .show()
    }

    private fun showBatchPicker() {
        val apps = launchableApps()
        val checked = BooleanArray(apps.size)
        AlertDialog.Builder(this)
            .setTitle("Batch clone")
            .setMultiChoiceItems(apps.map { it.second }.toTypedArray(), checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton("Create") { _, _ ->
                val requests = apps.filterIndexed { i, _ -> checked[i] }
                val created = store.createBatch(requests)
                toast("${created.size} clones created")
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCloneActions(clone: CloneProfile) {
        val actions = arrayOf(
            "Open", "Open in split screen", "Rename", "Badge color", "Group",
            if (clone.favorite) "Remove favorite" else "Mark favorite",
            if (clone.hidden) "Unhide" else "Hide",
            if (clone.state == CloneState.FROZEN) "Unfreeze" else "Freeze",
            "Add shortcut", "Set PIN", "Remove PIN",
            "Disguise / fake crash", "Notifications on/off", "Lite Mode on/off",
            "Keep-alive on/off", "Screenshot block on/off", "Intruder selfie on/off",
            "Network policy", "Force dark / language / font", "Usage limit",
            "Save as preset", "Apply preset",
            "Backup (zip)", "Restore (zip)", "Copy data to another clone",
            "Update / repair", "Storage", "Delete clone and its data",
        )
        AlertDialog.Builder(this)
            .setTitle(clone.displayName)
            .setItems(actions) { _, which -> onCloneAction(clone, actions[which]) }
            .show()
    }

    private fun onCloneAction(clone: CloneProfile, action: String) {
        when (action) {
            "Open" -> openClone(clone)
            "Open in split screen" -> {
                toast("Split screen: drag to arrange. Runtime windowing is Phase 2.")
                startActivity(SplitScreen.intent(this, clone))
            }
            "Rename" -> promptText("Rename clone", clone.displayName) {
                store.rename(clone.id, it); refresh()
            }
            "Badge color" -> showBadgePicker(clone)
            "Group" -> promptText("Group (empty = none)", clone.group.orEmpty()) {
                store.setGroup(clone.id, it); refresh()
            }
            "Mark favorite" -> { store.setFavorite(clone.id, true); refresh() }
            "Remove favorite" -> { store.setFavorite(clone.id, false); refresh() }
            "Hide" -> { store.setHidden(clone.id, true); refresh() }
            "Unhide" -> { store.setHidden(clone.id, false); refresh() }
            "Freeze" -> {
                store.freeze(clone.id)
                toast("Frozen. Stopping live clone processes needs the Phase 2 runtime.")
                refresh()
            }
            "Unfreeze" -> { store.unfreeze(clone.id); refresh() }
            "Add shortcut" -> toast(CloneShortcuts.requestPin(this, clone))
            "Set PIN" -> promptPin(clone)
            "Remove PIN" -> { PinStore(this).clearPin(clone.id); toast("PIN removed") }
            "Disguise / fake crash" -> showDisguise(clone)
            "Notifications on/off" -> toggle(clone) { it.copy(notificationsEnabled = !it.notificationsEnabled) }
            "Lite Mode on/off" -> {
                toggle(clone) { it.copy(liteMode = !it.liteMode) }
                toast("Lite Mode flag saved; reduced execution is a Phase 2 runtime behaviour.")
            }
            "Keep-alive on/off" -> {
                val updated = toggle(clone) { it.copy(keepAlive = !it.keepAlive) }
                if (updated?.keepAlive == true) KeepAliveService.start(this)
                else if (store.list().none { it.keepAlive }) KeepAliveService.stop(this)
            }
            "Screenshot block on/off" -> toggle(clone) { it.copy(screenshotBlock = !it.screenshotBlock) }
            "Intruder selfie on/off" -> {
                toggle(clone) { it.copy(intruderSelfie = !it.intruderSelfie) }
                toast("Failed unlocks are logged; photo capture needs camera permission and the capture screen.")
            }
            "Network policy" -> showNetworkPolicy(clone)
            "Force dark / language / font" -> showConfigOverride(clone)
            "Usage limit" -> promptText(
                "Daily limit in minutes (0 = no limit)",
                clone.usageLimitMinutesPerDay.toString(),
            ) { text ->
                store.update(clone.id) {
                    it.copy(usageLimitMinutesPerDay = text.toIntOrNull()?.coerceAtLeast(0) ?: 0)
                }
                refresh()
            }
            "Save as preset" -> promptText("Preset name", clone.displayName) { name ->
                PresetStore(this).save(
                    ClonePreset.fromClone("preset-${System.currentTimeMillis()}", name, clone)
                )
                toast("Preset saved: $name")
            }
            "Apply preset" -> showApplyPreset(clone)
            "Backup (zip)" -> {
                pendingBackupClone = clone
                startActivityForResult(
                    Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .setType("application/zip")
                        .putExtra(Intent.EXTRA_TITLE, "${clone.displayName}-backup.zip"),
                    REQUEST_BACKUP,
                )
            }
            "Restore (zip)" -> {
                pendingRestoreClone = clone
                startActivityForResult(
                    Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/zip"),
                    REQUEST_RESTORE,
                )
            }
            "Copy data to another clone" -> showCopyTarget(clone)
            "Update / repair" -> showUpdateRepair(clone)
            "Storage" -> {
                val entry = StorageManager.report(store).firstOrNull { it.clone.id == clone.id }
                showTextDialog(
                    "Storage: ${clone.displayName}",
                    "Total: ${StorageManager.formatBytes(entry?.totalBytes ?: 0)}\n" +
                        "Cache: ${StorageManager.formatBytes(entry?.cacheBytes ?: 0)}",
                )
            }
            "Delete clone and its data" -> confirmDelete(clone)
        }
    }

    private fun toggle(clone: CloneProfile, transform: (CloneProfile) -> CloneProfile): CloneProfile? {
        val updated = store.update(clone.id, transform)
        refresh()
        return updated
    }

    private fun showBadgePicker(clone: CloneProfile) {
        val colors = listOf(
            "Indigo" to 0xFF3F51B5.toInt(), "Teal" to 0xFF009688.toInt(),
            "Orange" to 0xFFFF9800.toInt(), "Pink" to 0xFFE91E63.toInt(),
            "Green" to 0xFF4CAF50.toInt(), "Purple" to 0xFF9C27B0.toInt(),
        )
        AlertDialog.Builder(this)
            .setTitle("Badge color")
            .setItems(colors.map { it.first }.toTypedArray()) { _, which ->
                store.setBadgeColor(clone.id, colors[which].second)
                refresh()
            }
            .show()
    }

    private fun promptPin(clone: CloneProfile) {
        val input = EditText(this).apply {
            hint = "4-12 digit PIN"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle("Set PIN for ${clone.displayName}")
            .setMessage(
                if (BiometricGate.isAvailable(this)) {
                    "Fingerprint unlock is available on this device and will be offered with the PIN."
                } else {
                    "Biometric unlock is not available on this device; PIN will be used."
                }
            )
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                runCatching { PinStore(this).setPin(clone.id, input.text.toString()) }
                    .onSuccess { toast("PIN saved (stored only as a salted hash)") }
                    .onFailure { toast(it.message ?: "Invalid PIN") }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDisguise(clone: CloneProfile) {
        val items = arrayOf(
            "Set disguise label", "Clear disguise label",
            if (clone.fakeCrashOnOpen) "Turn fake-crash screen off" else "Turn fake-crash screen on",
        )
        AlertDialog.Builder(this)
            .setTitle("Disguise / fake crash")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> promptText("Disguise label", clone.disguiseLabel.orEmpty()) { label ->
                        store.update(clone.id) { it.copy(disguiseLabel = label.ifEmpty { null }) }
                        refresh()
                    }
                    1 -> { store.update(clone.id) { it.copy(disguiseLabel = null) }; refresh() }
                    2 -> toggle(clone) { it.copy(fakeCrashOnOpen = !it.fakeCrashOnOpen) }
                }
            }
            .show()
    }

    private fun showNetworkPolicy(clone: CloneProfile) {
        val policies = NetworkPolicy.values()
        AlertDialog.Builder(this)
            .setTitle("Network policy (enforced by Phase 2 runtime)")
            .setItems(policies.map { it.name }.toTypedArray()) { _, which ->
                store.update(clone.id) { it.copy(networkPolicy = policies[which]) }
                toast("Policy saved: ${policies[which]}")
                refresh()
            }
            .show()
    }

    private fun showConfigOverride(clone: CloneProfile) {
        val items = arrayOf(
            if (clone.forceDark) "Force dark: on (tap to turn off)" else "Force dark: off (tap to turn on)",
            "Language tag (for example en, bn)",
            "Font scale (0.7 - 1.6)",
        )
        AlertDialog.Builder(this)
            .setTitle("Display overrides (applied by Phase 2 runtime)")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> toggle(clone) { it.copy(forceDark = !it.forceDark) }
                    1 -> promptText("Language tag", clone.languageTag.orEmpty()) { tag ->
                        store.update(clone.id) { it.copy(languageTag = tag.ifEmpty { null }) }
                        refresh()
                    }
                    2 -> promptText("Font scale", clone.fontScale.toString()) { text ->
                        store.update(clone.id) {
                            it.copy(fontScale = (text.toFloatOrNull() ?: 1.0f).coerceIn(0.7f, 1.6f))
                        }
                        refresh()
                    }
                }
            }
            .show()
    }

    private fun showApplyPreset(clone: CloneProfile) {
        val presets = PresetStore(this).list()
        if (presets.isEmpty()) {
            toast("No presets saved yet.")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Apply preset")
            .setItems(presets.map { it.name }.toTypedArray()) { _, which ->
                store.update(clone.id) { presets[which].applyTo(it) }
                toast("Preset applied: ${presets[which].name}")
                refresh()
            }
            .show()
    }

    private fun showPresets() {
        val presets = PresetStore(this).list()
        showTextDialog(
            "Presets",
            if (presets.isEmpty()) {
                "No presets yet. Long-press a clone and choose \"Save as preset\"."
            } else {
                presets.joinToString("\n") { "${it.name} · ${it.networkPolicy} · lite=${it.liteMode}" }
            },
        )
    }

    private fun showCopyTarget(source: CloneProfile) {
        val targets = store.list().filter { it.id != source.id }
        if (targets.isEmpty()) {
            toast("Create another clone first.")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Copy data from ${source.displayName} to")
            .setItems(targets.map { it.displayName }.toTypedArray()) { _, which ->
                val copied = store.copyData(source.id, targets[which].id)
                toast("$copied files copied to ${targets[which].displayName}")
                refresh()
            }
            .show()
    }

    private fun showUpdateRepair(clone: CloneProfile) {
        val state = CloneMaintenance.updateState(this, clone)
        val message = when (state) {
            is CloneMaintenance.UpdateState.UpToDate -> "Source app version ${state.versionCode}: up to date."
            is CloneMaintenance.UpdateState.SourceUpdated ->
                "Source app updated: ${state.recorded} -> ${state.installed}."
            CloneMaintenance.UpdateState.SourceMissing -> "Source app is no longer installed."
        }
        AlertDialog.Builder(this)
            .setTitle("Update / repair")
            .setMessage(message)
            .setPositiveButton("Apply update") { _, _ ->
                toast(CloneMaintenance.applyUpdate(this, store, clone)); refresh()
            }
            .setNeutralButton("Repair (clear cache)") { _, _ ->
                toast(CloneMaintenance.repair(store, clone)); refresh()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showStorageManager() {
        val lines = StorageManager.report(store).map {
            "${it.clone.displayName}: ${StorageManager.formatBytes(it.totalBytes)} " +
                "(cache ${StorageManager.formatBytes(it.cacheBytes)})"
        }
        showTextDialog("Storage manager", lines.joinToString("\n").ifEmpty { "No clones yet." })
    }

    private fun showProcessStats() {
        val stats = ProcessStats.read(this)
        showTextDialog(
            "Battery / RAM (measured)",
            "Infinite Clone RAM (PSS): ${stats.ownProcessPssKb / 1024} MB\n" +
                "Device RAM free: ${StorageManager.formatBytes(stats.deviceAvailableRamBytes)} " +
                "of ${StorageManager.formatBytes(stats.deviceTotalRamBytes)}\n" +
                "Battery: ${stats.batteryPercent}%${if (stats.charging) " (charging)" else ""}\n\n" +
                stats.note,
        )
    }

    private fun checkGitHubUpdate() {
        toast("Checking GitHub releases…")
        thread {
            val release = runCatching { GitHubUpdateChecker.latestRelease() }.getOrNull()
            runOnUiThread {
                when {
                    release == null -> toast("No release found or network unavailable.")
                    GitHubUpdateChecker.isNewer(release.tag, CURRENT_VERSION) ->
                        showTextDialog(
                            "Update available",
                            "${release.name} (${release.tag})\n${release.url}\n\n" +
                                "Download and install manually; nothing is auto-installed.",
                        )
                    else -> toast("Infinite Clone $CURRENT_VERSION is up to date (${release.tag}).")
                }
            }
        }
    }

    private fun confirmDelete(clone: CloneProfile) {
        AlertDialog.Builder(this)
            .setTitle("Delete ${clone.displayName}?")
            .setMessage("The clone and all of its isolated data will be deleted.")
            .setPositiveButton("Delete") { _, _ ->
                CloneNotifications.removeChannel(this, clone.id)
                store.delete(clone.id)
                toast("Clone deleted")
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun promptText(title: String, initial: String, onSave: (String) -> Unit) {
        val input = EditText(this).apply { setText(initial) }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Save") { _, _ -> onSave(input.text.toString().trim()) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showTextDialog(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Close", null)
            .show()
    }

    @Deprecated("Activity result for document picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri: Uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        when (requestCode) {
            REQUEST_BACKUP -> pendingBackupClone?.let { clone ->
                val count = contentResolver.openOutputStream(uri)?.use { out ->
                    BackupRestore.export(store.cloneRoot(clone.id), out)
                } ?: 0
                toast("Backup written: $count files")
            }
            REQUEST_RESTORE -> pendingRestoreClone?.let { clone ->
                runCatching {
                    contentResolver.openInputStream(uri)?.use { input ->
                        BackupRestore.importInto(store.cloneRoot(clone.id), input)
                    } ?: 0
                }.onSuccess { toast("Restore done: $it files"); refresh() }
                    .onFailure { toast("Restore failed: ${it.message}") }
            }
        }
        pendingBackupClone = null
        pendingRestoreClone = null
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    companion object {
        const val CURRENT_VERSION = "0.2.0"
        private const val REQUEST_BACKUP = 41
        private const val REQUEST_RESTORE = 42
    }
}
