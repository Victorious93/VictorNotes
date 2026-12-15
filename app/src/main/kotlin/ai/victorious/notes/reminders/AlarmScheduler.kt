package ai.victorious.notes.reminders

import ai.victorious.notes.core.reminders.Reminder
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Turns planned reminder times into AlarmManager alarms, one per reminder.
 *
 * - With "Alarms and reminders" access, alarms are exact (setExactAndAllowWhileIdle).
 * - Without it, alarms are inexact (setAndAllowWhileIdle). Android may then deliver them several
 *   minutes late, and the app says so. We never claim exact timing we don't have.
 */
class AlarmScheduler(private val context: Context) {
    private val am = context.getSystemService(AlarmManager::class.java)

    fun canExact(): Boolean = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()

    private fun pending(id: String, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context, id.hashCode(),
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_FIRE).putExtra(ReminderReceiver.EXTRA_ID, id),
            flags or PendingIntent.FLAG_IMMUTABLE,
        )

    fun schedule(r: Reminder) {
        val at = r.dueAtMillis
        if (at == null) { cancel(r.id); return }
        val pi = pending(r.id, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        try {
            if (canExact()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel(id: String) {
        pending(id, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
    }

    fun scheduleAll(list: List<Reminder>) = list.forEach { schedule(it) }
}
