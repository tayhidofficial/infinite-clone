package com.infiniteclone.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Clone list and creation flow.
 *
 * Creating a clone registers its profile and isolated space. Launching the
 * cloned app itself requires the Phase 2 virtual runtime (see
 * docs/PHASE_PLAN.md); this screen says so plainly instead of pretending.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var store: CloneStore
    private lateinit var listView: ListView
    private var clones: List<CloneProfile> = emptyList()
    private var query: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = CloneStore(this)
        title = getString(R.string.app_name)

        val search = EditText(this).apply {
            hint = "Search clones"
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { query = s.toString(); refresh() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(Button(context).apply {
                text = "+ Clone an app"
                setOnClickListener { showAppPicker() }
            })
            addView(Button(context).apply {
                text = "Backup"
                setOnClickListener { shareBackup() }
            })
            addView(Button(context).apply {
                text = "Restore"
                setOnClickListener { showRestore() }
            })
        }
        listView = ListView(this)
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(search)
            addView(actions)
            addView(listView)
        })

        listView.setOnItemClickListener { _, _, position, _ -> onCloneTapped(clones[position]) }
        listView.setOnItemLongClickListener { _, _, position, _ ->
            showCloneActions(clones[position]); true
        }
        refresh()
    }

    private fun refresh() {
        clones = store.list().filterNot { it.hidden }
            .filter {
                query.isBlank() || it.displayName.contains(query, true) ||
                    it.sourcePackage.contains(query, true) ||
                    (it.group?.contains(query, true) == true)
            }
            .sortedWith(compareByDescending<CloneProfile> { it.favorite }.thenBy { it.createdAtMillis })
        val labels = clones.map { clone ->
            val star = if (clone.favorite) "★ " else ""
            val group = clone.group?.let { " · $it" } ?: ""
            val state = if (clone.state == CloneState.ACTIVE) "" else " · ${clone.state.name.lowercase()}"
            "$star${clone.displayName}\n${clone.sourcePackage} · ${formatBytes(store.storageBytes(clone.id))} isolated$group$state"
        }
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / 1048576.0)
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }

    private fun onCloneTapped(clone: CloneProfile) {
        Toast.makeText(
            this,
            "${clone.displayName}: isolated space ready. " +
                "In-space launch arrives with the virtual runtime.",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun showAppPicker() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(launcherIntent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        val names = apps.map { it.loadLabel(packageManager).toString() }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Clone an app")
            .setItems(names) { _, which ->
                val app = apps[which]
                val clone = store.create(
                    sourcePackage = app.activityInfo.packageName,
                    displayName = app.loadLabel(packageManager).toString(),
                )
                Toast.makeText(this, "Clone created: ${clone.displayName}", Toast.LENGTH_SHORT).show()
                refresh()
            }
            .show()
    }

    private fun showCloneActions(clone: CloneProfile) {
        val items = arrayOf(
            "Rename",
            if (clone.favorite) "Remove favorite" else "Add favorite",
            if (clone.state == CloneState.FROZEN) "Unfreeze" else "Freeze",
            if (clone.state == CloneState.GUEST) "Guest mode off" else "Guest mode on",
            "Hide clone",
            "Set group",
            "Change badge color",
            "Clear cache",
            "Clear data",
            "Delete clone and its data",
        )
        AlertDialog.Builder(this)
            .setTitle(clone.displayName)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> showRename(clone)
                    1 -> store.update(clone.id) { it.copy(favorite = !it.favorite) }
                    2 -> store.update(clone.id) {
                        it.copy(state = if (it.state == CloneState.FROZEN) CloneState.ACTIVE else CloneState.FROZEN)
                    }
                    3 -> store.update(clone.id) {
                        it.copy(state = if (it.state == CloneState.GUEST) CloneState.ACTIVE else CloneState.GUEST)
                    }
                    4 -> store.update(clone.id) { it.copy(hidden = true) }
                    5 -> showGroup(clone)
                    6 -> store.update(clone.id) { it.copy(badgeColorArgb = nextBadgeColor(it.badgeColorArgb)) }
                    7 -> { store.clearCache(clone.id); toast("Cache cleared") }
                    8 -> { store.clearData(clone.id); toast("Clone data cleared") }
                    9 -> { store.delete(clone.id); toast("Clone deleted") }
                }
                refresh()
            }
            .show()
    }

    private fun nextBadgeColor(current: Int): Int {
        val colors = listOf(0xFF3F51B5, 0xFF009688, 0xFFE91E63, 0xFFFF9800, 0xFF9C27B0, 0xFF4CAF50)
            .map { it.toInt() }
        val index = colors.indexOf(current)
        return colors[(index + 1).mod(colors.size)]
    }

    private fun showRename(clone: CloneProfile) {
        val input = EditText(this).apply { setText(clone.displayName) }
        AlertDialog.Builder(this)
            .setTitle("Rename clone")
            .setView(input)
            .setPositiveButton("Save") { _, _ -> store.rename(clone.id, input.text.toString()); refresh() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showGroup(clone: CloneProfile) {
        val input = EditText(this).apply {
            setText(clone.group ?: "")
            hint = "Group name (empty = none)"
        }
        AlertDialog.Builder(this)
            .setTitle("Set group")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                store.update(clone.id) { it.copy(group = input.text.toString().trim().ifEmpty { null }) }
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun shareBackup() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Infinite Clone backup")
            putExtra(Intent.EXTRA_TEXT, store.exportBackup())
        }
        startActivity(Intent.createChooser(intent, "Share clone backup"))
    }

    private fun showRestore() {
        val input = EditText(this).apply { hint = "Paste backup JSON" }
        AlertDialog.Builder(this)
            .setTitle("Restore clones")
            .setView(input)
            .setPositiveButton("Restore") { _, _ ->
                runCatching { store.importBackup(input.text.toString()) }
                    .onSuccess { toast("Restored $it clone(s)"); refresh() }
                    .onFailure { toast("Invalid backup") }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
