package ai.victorious.notes.core.reminders

import ai.victorious.notes.core.store.AtomicJsonFile
import ai.victorious.notes.core.time.QuietHours
import ai.victorious.notes.core.time.Recurrence
import ai.victorious.notes.core.time.RecurrenceMath
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

/** What to do when an alarm wakes the app. */
sealed class AlarmDecision {
    /** Show a notification for [reminder] (already updated and saved). [late] = shown after the grace time. */
    data class Show(val reminder: Reminder, val plannedForMillis: Long, val late: Boolean) : AlarmDecision()
    /** Inside quiet hours: held until [untilMillis]. Schedule again. */
    data class Held(val reminder: Reminder, val untilMillis: Long) : AlarmDecision()
    /** Nothing to show (deleted, paused, already shown, or woke too early). */
    data class Skip(val reason: String) : AlarmDecision()
}

data class RecoveryResult(val toShow: List<AlarmDecision.Show>, val missed: List<ReminderEvent>)

/**
 * The reminder state machine. Pure Kotlin plus one JSON file, so every rule here is unit-tested
 * without Android. The Android side only turns [Reminder.dueAtMillis] into alarms and shows
 * notifications.
 */
class ReminderEngine(
    file: File,
    private val clock: () -> Long = System::currentTimeMillis,
    private val deviceZone: () -> ZoneId = ZoneId::systemDefault,
) {
    private val store = AtomicJsonFile(file)
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = false }
    private var cache: RemindersFile? = null

    companion object {
        /** An alarm shown up to this late still counts as on time. Later ones are reported as missed. */
        const val GRACE_MILLIS = 15 * 60 * 1000L
        /** Alarms that arrive a little early (inexact delivery) still fire. */
        const val EARLY_TOLERANCE_MILLIS = 60 * 1000L
        const val MAX_HISTORY = 500
    }

    @Synchronized fun all(): List<Reminder> = load().reminders
    @Synchronized fun get(id: String): Reminder? = load().reminders.firstOrNull { it.id == id }
    @Synchronized fun history(): List<ReminderEvent> = load().history
    @Synchronized fun quietHours(): QuietHours = load().quietHours
    @Synchronized fun setQuietHours(q: QuietHours) { save(load().copy(quietHours = q)) }

    /** Enabled reminders with a planned time, soonest first. */
    @Synchronized
    fun upcoming(): List<Reminder> = load().reminders.filter { it.dueAtMillis != null }.sortedBy { it.dueAtMillis }

    fun zoneOf(r: Reminder): ZoneId = r.zoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: deviceZone()

    private fun anchorOf(r: Reminder): ZonedDateTime = LocalDateTime.parse(r.anchorLocal).atZone(zoneOf(r))

    /** First planned time at or after [fromMillis]. */
    private fun planFrom(r: Reminder, fromMillis: Long): Long? {
        val anchor = anchorOf(r)
        if (anchor.toInstant().toEpochMilli() >= fromMillis) return anchor.toInstant().toEpochMilli()
        val rule = r.recurrence ?: return null
        return RecurrenceMath.nextAfter(anchor, rule, Instant.ofEpochMilli(fromMillis - 1))?.toInstant()?.toEpochMilli()
    }

    @Synchronized
    fun create(
        title: String,
        at: LocalDateTime,
        recurrence: Recurrence? = null,
        pinZone: ZoneId? = null,
        body: String = "",
        taskId: String? = null,
    ): Reminder {
        val clean = title.trim()
        require(clean.isNotEmpty()) { "A reminder needs a title" }
        val now = clock()
        val draft = Reminder(
            id = UUID.randomUUID().toString(), title = clean, body = body.trim(), taskId = taskId,
            anchorLocal = at.withSecond(0).withNano(0).toString(), zoneId = pinZone?.id,
            recurrence = recurrence, createdAtMillis = now,
        )
        val next = planFrom(draft, now) ?: throw IllegalArgumentException("That time is already in the past")
        val r = draft.copy(nextAtMillis = next)
        val f = load()
        save(f.copy(reminders = f.reminders + r, history = addEvent(f.history, r, ReminderEventKind.CREATED, now, next)))
        return r
    }

    /** Change time, repeat or text. Re-plans from now. */
    @Synchronized
    fun edit(id: String, title: String, at: LocalDateTime, recurrence: Recurrence?, body: String = ""): Reminder {
        val now = clock()
        return mutate(id, ReminderEventKind.EDITED) { r ->
            val changed = r.copy(title = title.trim().ifEmpty { r.title }, body = body.trim(), anchorLocal = at.withSecond(0).withNano(0).toString(), recurrence = recurrence, snoozedUntilMillis = null, enabled = true)
            val next = planFrom(changed, now) ?: throw IllegalArgumentException("That time is already in the past")
            changed.copy(nextAtMillis = next)
        }
    }

    @Synchronized
    fun setEnabled(id: String, enabled: Boolean): Reminder {
        val now = clock()
        return mutate(id, if (enabled) ReminderEventKind.RESUMED else ReminderEventKind.PAUSED) { r ->
            if (!enabled) r.copy(enabled = false, snoozedUntilMillis = null)
            else r.copy(enabled = true, snoozedUntilMillis = null, nextAtMillis = planFrom(r, now))
        }
    }

    @Synchronized
    fun snooze(id: String, minutes: Long): Reminder {
        require(minutes in 1..(7 * 24 * 60)) { "Snooze must be between 1 minute and 7 days" }
        val now = clock()
        return mutate(id, ReminderEventKind.SNOOZED) { it.copy(snoozedUntilMillis = now + minutes * 60_000, enabled = true) }
    }

    /** The user closed the notification. Logged; the plan was already moved on when it fired. */
    @Synchronized
    fun dismiss(id: String): Reminder? = get(id)?.let { mutate(id, ReminderEventKind.DISMISSED) { r -> r } }

    @Synchronized
    fun markDone(id: String): Reminder? = get(id)?.let { mutate(id, ReminderEventKind.DONE) { r -> r.copy(snoozedUntilMillis = null) } }

    @Synchronized
    fun delete(id: String): Boolean {
        val f = load()
        val r = f.reminders.firstOrNull { it.id == id } ?: return false
        save(f.copy(reminders = f.reminders - r, history = addEvent(f.history, r, ReminderEventKind.DELETED, clock(), null)))
        return true
    }

    /**
     * Called when an alarm for [id] goes off. Decides once per planned time, so the same
     * occurrence is never shown twice even if Android delivers the alarm twice.
     */
    @Synchronized
    fun onAlarm(id: String): AlarmDecision {
        val now = clock()
        val r = get(id) ?: return AlarmDecision.Skip("deleted")
        val due = r.dueAtMillis ?: return AlarmDecision.Skip("nothing planned")
        if (due > now + EARLY_TOLERANCE_MILLIS) return AlarmDecision.Skip("too early")
        if (r.snoozedUntilMillis == null && r.lastHandledMillis != null && r.lastHandledMillis >= due) return AlarmDecision.Skip("already shown")
        val q = quietHours()
        val zone = zoneOf(r)
        val held = q.adjust(Instant.ofEpochMilli(now), zone).toEpochMilli()
        if (held > now) {
            val updated = mutate(id, ReminderEventKind.HELD_QUIET) { it.copy(snoozedUntilMillis = held) }
            return AlarmDecision.Held(updated, held)
        }
        val updated = mutate(id, ReminderEventKind.FIRED, plannedFor = due) { advance(it, due, now) }
        return AlarmDecision.Show(updated, due, late = now - due > GRACE_MILLIS)
    }

    private fun advance(r: Reminder, due: Long, now: Long): Reminder {
        val wasSnooze = r.snoozedUntilMillis != null
        val planned = r.nextAtMillis
        val next = if (wasSnooze && planned != null && planned > now) planned
        else r.recurrence?.let { planFrom(r, maxOf(now, planned ?: due) + 1) }
        return r.copy(
            snoozedUntilMillis = null,
            nextAtMillis = next,
            lastHandledMillis = maxOf(r.lastHandledMillis ?: 0, planned ?: due),
            firedCount = r.firedCount + 1,
            enabled = next != null,
        )
    }

    /**
     * Run after reboot, app update, time change or time-zone change. Reminders that are due now
     * (within the grace time) are returned to show; older ones are logged as missed once and moved
     * to their next time, so a phone that was off for a week does not flood you.
     */
    @Synchronized
    fun recover(): RecoveryResult {
        val now = clock()
        val show = mutableListOf<AlarmDecision.Show>()
        val missed = mutableListOf<ReminderEvent>()
        // Floating reminders follow the phone's zone, so re-plan future times first.
        val f0 = load()
        save(f0.copy(reminders = f0.reminders.map { r ->
            if (r.enabled && r.snoozedUntilMillis == null && r.zoneId == null && (r.nextAtMillis ?: 0) > now) {
                val replanned = planFrom(r, maxOf(now, (r.lastHandledMillis ?: 0) + 1))
                r.copy(nextAtMillis = replanned ?: r.nextAtMillis)
            } else r
        }))
        for (r in load().reminders) {
            val due = r.dueAtMillis ?: continue
            if (due > now) continue
            if (now - due <= GRACE_MILLIS) {
                (onAlarm(r.id) as? AlarmDecision.Show)?.let { show += it }
            } else {
                mutate(r.id, ReminderEventKind.MISSED, plannedFor = due) { advance(it, due, now) }
                missed += ReminderEvent(r.id, r.title, ReminderEventKind.MISSED, now, due)
            }
        }
        return RecoveryResult(show, missed)
    }

    @Synchronized
    fun invalidate() { cache = null }

    private fun mutate(id: String, kind: ReminderEventKind, plannedFor: Long? = null, edit: (Reminder) -> Reminder): Reminder {
        val f = load()
        val i = f.reminders.indexOfFirst { it.id == id }
        require(i >= 0) { "No reminder $id" }
        val cur = f.reminders[i]
        val next = edit(cur).copy(id = cur.id, createdAtMillis = cur.createdAtMillis, revision = cur.revision + 1)
        val list = f.reminders.toMutableList().also { it[i] = next }
        save(f.copy(reminders = list, history = addEvent(f.history, next, kind, clock(), plannedFor ?: next.dueAtMillis)))
        return next
    }

    private fun addEvent(h: List<ReminderEvent>, r: Reminder, kind: ReminderEventKind, at: Long, planned: Long?): List<ReminderEvent> =
        (h + ReminderEvent(r.id, r.title, kind, at, planned)).takeLast(MAX_HISTORY)

    private fun load(): RemindersFile {
        cache?.let { return it }
        val res = store.read { json.decodeFromString(RemindersFile.serializer(), it) }
        val f = res.value ?: RemindersFile()
        cache = f
        return f
    }

    private fun save(f: RemindersFile) {
        store.write(json.encodeToString(RemindersFile.serializer(), f))
        cache = f
    }
}
