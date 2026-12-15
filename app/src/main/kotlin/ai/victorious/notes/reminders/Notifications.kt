package ai.victorious.notes.reminders

import ai.victorious.notes.R
import ai.victorious.notes.core.reminders.Reminder
import ai.victorious.notes.core.reminders.ReminderEvent
import ai.victorious.notes.ui.MainActivity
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
import androidx.core.content.ContextCompat

object Notifications {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_MISSED = "missed"
    private const val MISSED_ID = 0x5EED

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL_REMINDERS, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH).apply {
            description = context.getString(R.string.channel_reminders_desc)
        })
        nm.createNotificationChannel(NotificationChannel(CHANNEL_MISSED, context.getString(R.string.channel_missed), NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = context.getString(R.string.channel_missed_desc)
        })
    }

    fun allowed(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Stable per reminder, so a repeat delivery replaces the old notification instead of adding one. */
    fun idFor(reminderId: String): Int = reminderId.hashCode() and 0x7FFFFFFF

    private fun openApp(context: Context, code: Int): PendingIntent =
        PendingIntent.getActivity(context, code, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, "reminders"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun show(context: Context, r: Reminder, late: Boolean) {
        if (!allowed(context)) return
        val id = idFor(r.id)
        val text = buildString {
            if (late) append("Late: shown after the planned time. ")
            append(r.body.ifBlank { "Reminder" })
        }
        val n = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(r.title)
            .setContentText(text)
            .setColor(0xFF00E5FF.toInt())
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, id))
            .setDeleteIntent(ReminderActionReceiver.intent(context, r.id, ReminderActionReceiver.ACTION_DISMISS))
            .addAction(0, "Snooze 10 min", ReminderActionReceiver.intent(context, r.id, ReminderActionReceiver.ACTION_SNOOZE))
            .addAction(0, "Done", ReminderActionReceiver.intent(context, r.id, ReminderActionReceiver.ACTION_DONE))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, n) }
    }

    /** One summary for everything missed while the phone was off, instead of a flood. */
    fun showMissed(context: Context, missed: List<ReminderEvent>) {
        if (missed.isEmpty() || !allowed(context)) return
        val lines = missed.take(5).joinToString("\n") { "• " + it.title }
        val more = if (missed.size > 5) "\n+" + (missed.size - 5) + " more" else ""
        val n = NotificationCompat.Builder(context, CHANNEL_MISSED)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(if (missed.size == 1) "1 missed reminder" else "" + missed.size + " missed reminders")
            .setContentText(missed.first().title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines + more))
            .setColor(0xFFFF2BD6.toInt())
            .setAutoCancel(true)
            .setContentIntent(openApp(context, MISSED_ID))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(MISSED_ID, n) }
    }

    fun cancel(context: Context, reminderId: String) = NotificationManagerCompat.from(context).cancel(idFor(reminderId))
}
