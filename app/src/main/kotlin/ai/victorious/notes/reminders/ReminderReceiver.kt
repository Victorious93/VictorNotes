package ai.victorious.notes.reminders

import ai.victorious.notes.core.reminders.AlarmDecision
import ai.victorious.notes.graph
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Runs [work] off the main thread and keeps the receiver alive until it finishes. */
internal fun BroadcastReceiver.runAsync(work: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try { work() } finally { pending.finish() }
    }
}

/** An alarm went off. The engine decides; this only shows the notification and books the next alarm. */
class ReminderReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_FIRE = "ai.victorious.notes.action.REMINDER_FIRE"
        const val EXTRA_ID = "reminder_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val id = intent.getStringExtra(EXTRA_ID) ?: return
        runAsync {
            val g = context.graph
            g.reminders.invalidate()
            when (val d = g.reminders.onAlarm(id)) {
                is AlarmDecision.Show -> { Notifications.show(context, d.reminder, d.late); g.alarms.schedule(d.reminder) }
                is AlarmDecision.Held -> g.alarms.schedule(d.reminder)
                is AlarmDecision.Skip -> g.reminders.get(id)?.let { g.alarms.schedule(it) }
            }
        }
    }
}

/** Snooze / Done / swipe-away from the notification. */
class ReminderActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_SNOOZE = "ai.victorious.notes.action.SNOOZE"
        const val ACTION_DONE = "ai.victorious.notes.action.DONE"
        const val ACTION_DISMISS = "ai.victorious.notes.action.DISMISS"

        fun intent(context: Context, id: String, action: String): PendingIntent =
            PendingIntent.getBroadcast(
                context, (id + action).hashCode(),
                Intent(context, ReminderActionReceiver::class.java).setAction(action).putExtra(ReminderReceiver.EXTRA_ID, id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(ReminderReceiver.EXTRA_ID) ?: return
        val action = intent.action ?: return
        runAsync {
            val g = context.graph
            g.reminders.invalidate()
            if (g.reminders.get(id) == null) return@runAsync
            when (action) {
                ACTION_SNOOZE -> { Notifications.cancel(context, id); g.alarms.schedule(g.reminders.snooze(id, 10)) }
                ACTION_DONE -> { Notifications.cancel(context, id); g.reminders.markDone(id) }
                ACTION_DISMISS -> g.reminders.dismiss(id)
            }
        }
    }
}

/**
 * Reboot, app update, clock change or time-zone change: Android drops or shifts alarms, so recover
 * missed reminders (one summary notification) and book every alarm again.
 */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync {
            val g = context.graph
            g.reminders.invalidate()
            val res = g.reminders.recover()
            res.toShow.forEach { Notifications.show(context, it.reminder, it.late) }
            Notifications.showMissed(context, res.missed)
            g.alarms.scheduleAll(g.reminders.all())
        }
    }
}
