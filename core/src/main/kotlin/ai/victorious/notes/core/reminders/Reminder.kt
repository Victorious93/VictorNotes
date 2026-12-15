package ai.victorious.notes.core.reminders

import ai.victorious.notes.core.time.QuietHours
import ai.victorious.notes.core.time.Recurrence
import kotlinx.serialization.Serializable

/**
 * One reminder. Plain local reminder: no AI, no network, no account.
 *
 * Time zones: when [zoneId] is null the reminder "floats" and keeps its wall-clock time in
 * whatever zone the phone is in (9:00 stays 9:00 after travel). When set, it is pinned to that zone.
 */
@Serializable
data class Reminder(
    val id: String,
    val title: String,
    val body: String = "",
    /** Optional link to an app task (`Task.id`). */
    val taskId: String? = null,
    /** First time, as wall-clock fields saved as ISO local date-time (yyyy-MM-ddTHH:mm). */
    val anchorLocal: String,
    val zoneId: String? = null,
    val recurrence: Recurrence? = null,
    /** Next planned time (epoch millis), or null when nothing is left to fire. */
    val nextAtMillis: Long? = null,
    val snoozedUntilMillis: Long? = null,
    val enabled: Boolean = true,
    /** Planned time of the last occurrence that was shown or marked missed. Used to stop duplicates. */
    val lastHandledMillis: Long? = null,
    val firedCount: Int = 0,
    val createdAtMillis: Long,
    val revision: Long = 1,
) {
    /** When the alarm should go off next, or null when nothing is planned. */
    val dueAtMillis: Long? get() = if (!enabled) null else snoozedUntilMillis ?: nextAtMillis
}

@Serializable
enum class ReminderEventKind { CREATED, FIRED, MISSED, SNOOZED, HELD_QUIET, DISMISSED, DONE, EDITED, PAUSED, RESUMED, DELETED }

@Serializable
data class ReminderEvent(
    val reminderId: String,
    val title: String,
    val kind: ReminderEventKind,
    val atMillis: Long,
    val plannedForMillis: Long? = null,
)

@Serializable
data class RemindersFile(
    val version: Int = 1,
    val reminders: List<Reminder> = emptyList(),
    val history: List<ReminderEvent> = emptyList(),
    val quietHours: QuietHours = QuietHours(),
)
