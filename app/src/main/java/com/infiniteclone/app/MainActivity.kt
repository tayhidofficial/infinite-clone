package com.infiniteclone.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = CloneStore(this)

        listView = ListView(this)
        setContentView(listView)
        title = getString(R.string.app_name)

        listView.setOnItemClickListener { _, _, position, _ ->
            val clone = clones[position]
            Toast.makeText(
                this,
                "${clone.displayName}: isolated space ready. " +
                    "In-space launch arrives with the virtual runtime.",
                Toast.LENGTH_LONG
            ).show()
        }
        listView.setOnItemLongClickListener { _, _, position, _ ->
            showCloneActions(clones[position])
            true
        }
        refresh()
        showCreateHintIfEmpty()
    }

    private fun refresh() {
        clones = store.list().filterNot { it.hidden }
        val labels = clones.map { clone ->
            val sizeKb = store.storageBytes(clone.id) / 1024
            "${clone.displayName}\n${clone.sourcePackage} · ${sizeKb} KB isolated"
        } + "+ Clone an app"
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        listView.setOnItemClickListener { _, _, position, _ ->
            if (position == clones.size) showAppPicker() else onCloneTapped(clones[position])
        }
    }

    private fun onCloneTapped(clone: CloneProfile) {
        Toast.makeText(
            this,
            "${clone.displayName}: isolated space ready. " +
                "In-space launch arrives with the virtual runtime.",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun showCreateHintIfEmpty() {
        if (clones.isEmpty()) {
            Toast.makeText(this, "Tap \"+ Clone an app\" to create your first clone.", Toast.LENGTH_LONG).show()
        }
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
        AlertDialog.Builder(this)
            .setTitle(clone.displayName)
            .setItems(arrayOf("Rename", "Delete clone and its data")) { _, which ->
                when (which) {
                    0 -> showRename(clone)
                    1 -> {
                        store.delete(clone.id)
                        Toast.makeText(this, "Clone deleted", Toast.LENGTH_SHORT).show()
                        refresh()
                    }
                }
            }
            .show()
    }

    private fun showRename(clone: CloneProfile) {
        val input = EditText(this).apply { setText(clone.displayName) }
        AlertDialog.Builder(this)
            .setTitle("Rename clone")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                store.rename(clone.id, input.text.toString())
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
