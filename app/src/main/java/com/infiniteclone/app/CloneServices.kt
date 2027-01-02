package com.infiniteclone.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build

/** Pinned home-screen shortcut that opens Infinite Clone at one clone. */
object CloneShortcuts {
    fun requestPin(context: Context, clone: CloneProfile): String {
        val manager = context.getSystemService(ShortcutManager::class.java)
            ?: return "Shortcuts are not available on this device."
        if (!manager.isRequestPinShortcutSupported) {
            return "This launcher does not support pinned shortcuts."
        }
        val intent = Intent(context, CloneLaunchActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .putExtra(CloneLaunchActivity.EXTRA_CLONE_ID, clone.id)
        val info = ShortcutInfo.Builder(context, "clone-${clone.id}")
            .setShortLabel(clone.disguiseLabel ?: clone.displayName)
            .setLongLabel(clone.displayName)
            .setIcon(Icon.createWithResource(context, android.R.drawable.sym_def_app_icon))
            .setIntent(intent)
            .build()
        return if (manager.requestPinShortcut(info, null)) {
            "Shortcut requested for ${clone.displayName}."
        } else {
            "Launcher refused the shortcut request."
        }
    }
}

/**
 * Separate notifications per clone: each clone gets its own notification
 * channel and ID space, so clone notifications never merge. Intercepting a
 * running cloned app's notifications is a Phase 2 runtime duty; this layer
 * posts and manages the per-clone channels honestly.
 */
object CloneNotifications {
    fun channelId(cloneId: String): String = "clone-$cloneId"

    fun ensureChannel(context: Context, clone: CloneProfile) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(channelId(clone.id)) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId(clone.id),
                    clone.displayName,
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = "Notifications for clone ${clone.displayName}" }
            )
        }
    }

    fun post(context: Context, clone: CloneProfile, title: String, text: String): Boolean {
        if (!clone.notificationsEnabled) return false
        ensureChannel(context, clone)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val notification: Notification = Notification.Builder(context, channelId(clone.id))
            .setSmallIcon(android.R.drawable.sym_def_app_icon)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        // Stable per-clone ID space: clones cannot overwrite each other.
        manager.notify(clone.id.hashCode(), notification)
        return true
    }

    fun removeChannel(context: Context, cloneId: String) {
        context.getSystemService(NotificationManager::class.java)
            ?.deleteNotificationChannel(channelId(cloneId))
    }
}

/** Split-screen entry: opens the clone screen in multi-window where supported. */
object SplitScreen {
    fun intent(context: Context, clone: CloneProfile): Intent =
        Intent(context, CloneLaunchActivity::class.java)
            .putExtra(CloneLaunchActivity.EXTRA_CLONE_ID, clone.id)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            )

    /** Multi-window exists from Android 7; actual side-by-side layout is
     * decided by the device and, for clones, by the Phase 2 runtime. */
    fun supported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
}
