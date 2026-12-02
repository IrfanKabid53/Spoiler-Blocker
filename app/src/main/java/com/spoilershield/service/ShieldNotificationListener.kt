package com.spoilershield.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.spoilershield.R
import com.spoilershield.ShieldApplication
import com.spoilershield.data.Detection
import com.spoilershield.data.NotifMode
import com.spoilershield.engine.KeywordMatcher
import com.spoilershield.engine.ProtectionPolicy

/**
 * Scans title/text/expanded text of notifications from protected apps. Android does not let a listener
 * edit another app's notification, so "Hide previews" dismisses the original and posts a neutral
 * replacement that opens the original app's own intent. Nothing is dismissed unless the user chose
 * Hide previews or Block, and the notification text is never stored.
 */
class ShieldNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val repo = (application as ShieldApplication).repo
        val st = repo.state.value
        val now = System.currentTimeMillis()
        if (!ProtectionPolicy.isRunning(st.settings, now)) return
        val mode = st.settings.notifMode
        if (mode == NotifMode.ALLOW) return
        val live = ProtectionPolicy.liveProfiles(st, now).filter { sbn.packageName in it.packages }
        if (live.isEmpty()) return

        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val e = n.extras
        val text = buildString {
            listOf(Notification.EXTRA_TITLE, Notification.EXTRA_TEXT, Notification.EXTRA_BIG_TEXT,
                Notification.EXTRA_SUB_TEXT, Notification.EXTRA_SUMMARY_TEXT).forEach { k ->
                e.getCharSequence(k)?.let { append(it).append(' ') }
            }
            e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { append(it).append(' ') }
        }
        if (text.isBlank()) return
        val hits = KeywordMatcher(live, st.settings.wholeWord).match(text)
        if (hits.isEmpty()) return

        val label = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString() }
            .getOrDefault(sbn.packageName)
        hits.first().terms.take(2).forEach { repo.recordDetection(Detection(now, label, hits.first().profileName, it, "notification")) }

        val canPost = NotificationManagerCompat.from(this).areNotificationsEnabled()
        val protectedOngoing = n.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) != 0
        when (mode) {
            NotifMode.WARN -> if (canPost) post(sbn.key.hashCode(), "Possible spoiler from $label",
                "For ${hits.first().profileName}. Open $label only if you are ready.", null)
            NotifMode.HIDE_PREVIEW -> if (canPost && !protectedOngoing) {
                post(sbn.key.hashCode(), "Possible spoiler hidden", "From $label · tap to open", n.contentIntent)
                cancelNotification(sbn.key)
            }
            NotifMode.BLOCK -> if (!protectedOngoing) cancelNotification(sbn.key)
            NotifMode.ALLOW -> Unit
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun post(id: Int, title: String, body: String, intent: android.app.PendingIntent?) {
        val b = NotificationCompat.Builder(this, ShieldApplication.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title).setContentText(body)
            .setAutoCancel(true).setOnlyAlertOnce(true)
        if (intent != null) b.setContentIntent(intent)
        runCatching { NotificationManagerCompat.from(this).notify(id, b.build()) }
    }
}
