// Background work: everything about the notification itself: its channel, whether Android lets us
// show it, and the message. It is apart from the Worker because the app (channel at startup) and
// the detail screen (is it allowed?) use it too.
package com.anthony.sentiero.reminder

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.anthony.sentiero.MainActivity
import com.anthony.sentiero.R
import com.anthony.sentiero.domain.ReminderContent

private const val CHANNEL_ID = "hike_reminders"

/** Called at every app start; creating the same channel again is safe and keeps the user's settings. */
fun createReminderChannel(context: Context) {
    val channel = NotificationChannel(
        CHANNEL_ID, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT,
    ).apply { description = context.getString(R.string.reminder_channel_description) }
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

/** False when notifications are turned off in settings and, on Android 13+, when the permission isn't granted. */
fun canNotify(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

@SuppressLint("MissingPermission") // ReminderWorker checks canNotify() first
fun showHikeReminder(context: Context, hikeId: String, content: ReminderContent) {
    // The tap opens the app: on Upcoming, or where the user left it if it is still open, so a half-filled
    // form is never lost (decision 10: no link to the hike itself). IMMUTABLE: no other app can change the intent.
    val openApp = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
    )
    val text = if (content.itemsLeft == 0) {
        context.getString(R.string.reminder_all_packed)
    } else {
        context.resources.getQuantityString(R.plurals.reminder_items_left, content.itemsLeft, content.itemsLeft)
    }
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_hiking)
        .setContentTitle(context.getString(R.string.reminder_title, content.routeName))
        .setContentText(text)
        .setContentIntent(openApp)
        .setAutoCancel(true)
        .build()
    NotificationManagerCompat.from(context).notify(hikeId.hashCode(), notification)
}
