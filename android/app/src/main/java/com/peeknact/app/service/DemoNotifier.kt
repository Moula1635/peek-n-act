package com.peeknact.app.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.toArgb
import com.peeknact.app.MainActivity
import com.peeknact.app.PeekActivity
import com.peeknact.app.R
import com.peeknact.app.data.AppCategory
import com.peeknact.app.data.PeekItem
import com.peeknact.app.ui.components.color

/**
 * Posts the demo inbox as real Android notifications. Tap opens the (demo) app as usual;
 * the "Peek" button opens the floating Peek card over whatever is on screen.
 */
object DemoNotifier {
    fun canPost(context: Context): Boolean = runCatching {
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    }.getOrDefault(false)

    fun notificationId(itemId: String) = itemId.hashCode()

    private fun channelId(c: AppCategory) = "demo_${c.name.lowercase()}"

    private fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        AppCategory.entries.forEach { c ->
            nm.createNotificationChannel(
                NotificationChannel(channelId(c), "Demo · ${c.label}", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Sample ${c.label.lowercase()} notifications for the Peek n Act demo"
                },
            )
        }
    }

    fun post(context: Context, items: List<PeekItem>) {
        if (!canPost(context)) return
        ensureChannels(context)
        val nm = NotificationManagerCompat.from(context)
        items.forEachIndexed { i, item ->
            val open = PendingIntent.getActivity(
                context, 1000 + i,
                Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_ITEM, item.id)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val peek = PendingIntent.getActivity(
                context, 2000 + i,
                Intent(context, PeekActivity::class.java).putExtra(PeekActivity.EXTRA_ITEM, item.id)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val b = NotificationCompat.Builder(context, channelId(item.category))
                .setSmallIcon(R.drawable.ic_notif)
                .setColor(item.category.color().toArgb())
                .setSubText(item.category.appName)
                .setContentTitle(if (item.category == AppCategory.MAIL) item.sender else item.title)
                .setContentText(if (item.category == AppCategory.MAIL) item.title else item.body)
                .setContentIntent(open)
                .setAutoCancel(true)
                .setWhen(System.currentTimeMillis() - item.minutesAgo * 60_000L)
                .setShowWhen(true)
                .addAction(R.drawable.ic_peek, "Peek", peek)
            if (item.category == AppCategory.MESSAGES && item.thread.isNotEmpty()) {
                val me = Person.Builder().setName("You").build()
                val style = NotificationCompat.MessagingStyle(me)
                item.thread.takeLast(5).forEach { line ->
                    style.addMessage(line.text, System.currentTimeMillis(), if (line.mine) null else Person.Builder().setName(item.sender).build())
                }
                b.setStyle(style)
            } else {
                b.setStyle(NotificationCompat.BigTextStyle().bigText(if (item.category == AppCategory.MAIL) "${item.title}\n${item.body}" else item.body))
            }
            try { nm.notify(notificationId(item.id), b.build()) } catch (_: SecurityException) { }
        }
    }

    fun cancel(context: Context, itemId: String) = NotificationManagerCompat.from(context).cancel(notificationId(itemId))
}
