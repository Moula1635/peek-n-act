package com.peeknact.app.service

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.peeknact.app.data.AppCategory
import com.peeknact.app.data.ChatLine
import com.peeknact.app.data.LiveBridge
import com.peeknact.app.data.PeekItem
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.data.SystemAction
import java.util.concurrent.ConcurrentHashMap

/**
 * Mirrors real notifications from other apps into the Peek shade, and runs their own actions
 * (PendingIntent and RemoteInput reply) when the user picks them on a Peek card.
 */
class PeekListenerService : NotificationListenerService(), LiveBridge {
    private val byKey = ConcurrentHashMap<String, StatusBarNotification>()

    override fun onListenerConnected() {
        PeekRepository.bridge = this
        runCatching { activeNotifications }.getOrNull()?.forEach(::handle)
    }

    override fun onListenerDisconnected() {
        if (PeekRepository.bridge === this) PeekRepository.bridge = null
        PeekRepository.clearLive()
        byKey.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = handle(sbn)

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        byKey.remove(sbn.key)
        PeekRepository.removeLive(ID_PREFIX + sbn.key)
    }

    private fun handle(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification
        if (sbn.isOngoing || !sbn.isClearable) return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString() ?: ""
        val messaging = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)
        val thread = messaging?.messages?.takeLast(5)?.map { m ->
            ChatLine(m.person?.name?.toString() ?: "You", m.text?.toString() ?: "", mine = m.person == null)
        } ?: emptyList()
        val appLabel = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault(sbn.packageName)
        val actions = n.actions?.mapIndexedNotNull { i, a ->
            val label = a.title?.toString() ?: return@mapIndexedNotNull null
            SystemAction(i, label, a.remoteInputs?.any { it.allowFreeFormInput } == true)
        } ?: emptyList()

        byKey[sbn.key] = sbn
        PeekRepository.upsertLive(
            PeekItem(
                id = ID_PREFIX + sbn.key,
                category = guessCategory(sbn.packageName, n.category, thread.isNotEmpty()),
                appLabel = appLabel,
                sender = title,
                title = title,
                body = text,
                minutesAgo = ((System.currentTimeMillis() - sbn.postTime) / 60_000L).toInt(),
                thread = thread,
                isLive = true,
                packageName = sbn.packageName,
                systemActions = actions,
            ),
        )
    }

    private fun sbnFor(item: PeekItem) = byKey[item.id.removePrefix(ID_PREFIX)]

    private fun sendOptions(): Bundle? =
        if (Build.VERSION.SDK_INT >= 34) ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()
        else null

    override fun runSystemAction(item: PeekItem, action: SystemAction, reply: String?): Boolean {
        val a = sbnFor(item)?.notification?.actions?.getOrNull(action.index) ?: return false
        return try {
            val inputs = a.remoteInputs
            if (reply != null && inputs != null && inputs.isNotEmpty()) {
                val fill = Intent()
                val results = Bundle().apply { inputs.forEach { putCharSequence(it.resultKey, reply) } }
                RemoteInput.addResultsToIntent(inputs, fill, results)
                a.actionIntent.send(this, 0, fill, null, null, null, sendOptions())
            } else {
                a.actionIntent.send(this, 0, null, null, null, null, sendOptions())
            }
            true
        } catch (e: PendingIntent.CanceledException) {
            false
        }
    }

    override fun dismiss(item: PeekItem) {
        sbnFor(item)?.let { cancelNotification(it.key) }
    }

    override fun snooze(item: PeekItem, millis: Long) {
        sbnFor(item)?.let { snoozeNotification(it.key, millis) }
    }

    override fun open(item: PeekItem): Boolean {
        val sbn = sbnFor(item)
        val pi = sbn?.notification?.contentIntent
        if (pi != null) {
            return try {
                pi.send(this, 0, null, null, null, null, sendOptions()); true
            } catch (e: PendingIntent.CanceledException) { false }
        }
        val launch = item.packageName?.let { packageManager.getLaunchIntentForPackage(it) } ?: return false
        startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    companion object {
        const val ID_PREFIX = "live:"

        fun guessCategory(pkg: String, category: String?, hasThread: Boolean): AppCategory {
            val p = pkg.lowercase()
            return when {
                category == Notification.CATEGORY_EMAIL || listOf("gm", "mail", "outlook").any { p.contains(it) } -> AppCategory.MAIL
                category == Notification.CATEGORY_ALARM || listOf("deskclock", "clock", "alarm").any { p.contains(it) } -> AppCategory.CLOCK
                category == Notification.CATEGORY_EVENT || p.contains("calendar") -> AppCategory.CALENDAR
                hasThread || category == Notification.CATEGORY_MESSAGE ||
                    listOf("whatsapp", "messag", "telegram", "signal", "sms", "discord", "slack").any { p.contains(it) } -> AppCategory.MESSAGES
                listOf("amazon", "ups", "fedex", "uber", "lyft", "doordash", "instacart").any { p.contains(it) } -> AppCategory.DELIVERY
                listOf("instagram", "facebook", "twitter", "reddit", "linkedin", "tiktok", "snapchat").any { p.contains(it) } -> AppCategory.SOCIAL
                else -> AppCategory.OTHER
            }
        }
    }
}
