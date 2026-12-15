package ai.victorious.notes.core.reminders

import ai.victorious.notes.core.time.QuietHours
import ai.victorious.notes.core.time.Recurrence
import ai.victorious.notes.core.time.RepeatUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderEngineTest {
    private val ny = ZoneId.of("America/New_York")
    private var zone: ZoneId = ny
    private var now = ms(LocalDateTime.of(2027, 5, 1, 8, 0))
    private val file = File(Files.createTempDirectory("vn-rem").toFile(), "reminders.json")
    private val engine = ReminderEngine(file, clock = { now }, deviceZone = { zone })

    private fun ms(t: LocalDateTime, z: ZoneId = ny) = t.atZone(z).toInstant().toEpochMilli()

    @Test fun oneTimeFiresOnceThenStops() {
        val r = engine.create("Call vet", LocalDateTime.of(2027, 5, 1, 9, 0))
        assertEquals(ms(LocalDateTime.of(2027, 5, 1, 9, 0)), r.dueAtMillis)
        assertTrue(engine.onAlarm(r.id) is AlarmDecision.Skip) // too early
        now = ms(LocalDateTime.of(2027, 5, 1, 9, 0, 30))
        val shown = engine.onAlarm(r.id) as AlarmDecision.Show
        assertFalse(shown.late)
        assertNull(shown.reminder.dueAtMillis)
        assertTrue(engine.onAlarm(r.id) is AlarmDecision.Skip) // duplicate delivery
        assertEquals(1, engine.history().count { it.kind == ReminderEventKind.FIRED })
    }

    @Test fun pastOneTimeIsRejected() {
        try { engine.create("x", LocalDateTime.of(2027, 4, 1, 9, 0)); throw AssertionError("expected failure") }
        catch (_: IllegalArgumentException) { }
    }

    @Test fun dailyMovesToNextDay() {
        val r = engine.create("Pills", LocalDateTime.of(2027, 5, 1, 9, 0), Recurrence(RepeatUnit.DAILY))
        now = ms(LocalDateTime.of(2027, 5, 1, 9, 0))
        val shown = engine.onAlarm(r.id) as AlarmDecision.Show
        assertEquals(ms(LocalDateTime.of(2027, 5, 2, 9, 0)), shown.reminder.dueAtMillis)
        assertTrue(engine.onAlarm(r.id) is AlarmDecision.Skip)
    }

    @Test fun snoozeShowsAgainAndKeepsPlan() {
        val r = engine.create("Pills", LocalDateTime.of(2027, 5, 1, 9, 0), Recurrence(RepeatUnit.DAILY))
        now = ms(LocalDateTime.of(2027, 5, 1, 9, 0))
        engine.onAlarm(r.id)
        val s = engine.snooze(r.id, 10)
        assertEquals(now + 600_000, s.dueAtMillis)
        now += 600_000
        val again = engine.onAlarm(r.id) as AlarmDecision.Show
        assertEquals(ms(LocalDateTime.of(2027, 5, 2, 9, 0)), again.reminder.dueAtMillis)
    }

    @Test fun quietHoursHoldUntilMorning() {
        engine.setQuietHours(QuietHours(true, 22 * 60, 7 * 60))
        now = ms(LocalDateTime.of(2027, 5, 1, 21, 0))
        val r = engine.create("Late", LocalDateTime.of(2027, 5, 1, 23, 0))
        now = ms(LocalDateTime.of(2027, 5, 1, 23, 0))
        val held = engine.onAlarm(r.id) as AlarmDecision.Held
        assertEquals(ms(LocalDateTime.of(2027, 5, 2, 7, 0)), held.untilMillis)
        now = held.untilMillis
        assertTrue(engine.onAlarm(r.id) is AlarmDecision.Show)
    }

    @Test fun recoveryMarksOldOnesMissedOnceAndShowsRecentOnes() {
        val daily = engine.create("Daily", LocalDateTime.of(2027, 5, 1, 9, 0), Recurrence(RepeatUnit.DAILY))
        val recent = engine.create("Recent", LocalDateTime.of(2027, 5, 5, 11, 50))
        now = ms(LocalDateTime.of(2027, 5, 5, 12, 0)) // phone was off for days
        val res = engine.recover()
        assertEquals(listOf(recent.id), res.toShow.map { it.reminder.id })
        assertEquals(listOf(daily.id), res.missed.map { it.reminderId })
        assertEquals(ms(LocalDateTime.of(2027, 5, 6, 9, 0)), engine.get(daily.id)!!.dueAtMillis)
        val second = engine.recover()
        assertTrue(second.toShow.isEmpty() && second.missed.isEmpty())
    }

    @Test fun floatingReminderFollowsNewTimeZone() {
        val r = engine.create("Wake", LocalDateTime.of(2027, 5, 2, 9, 0), Recurrence(RepeatUnit.DAILY))
        zone = ZoneId.of("Europe/London")
        engine.recover()
        assertEquals(ms(LocalDateTime.of(2027, 5, 2, 9, 0), zone), engine.get(r.id)!!.dueAtMillis)
    }

    @Test fun pinnedReminderKeepsItsZone() {
        val r = engine.create("Meeting", LocalDateTime.of(2027, 5, 2, 9, 0), pinZone = ny)
        zone = ZoneId.of("Europe/London")
        engine.recover()
        assertEquals(ms(LocalDateTime.of(2027, 5, 2, 9, 0), ny), engine.get(r.id)!!.dueAtMillis)
    }

    @Test fun pauseResumeDeleteAndPersist() {
        val r = engine.create("P", LocalDateTime.of(2027, 5, 3, 9, 0), Recurrence(RepeatUnit.WEEKLY))
        assertNull(engine.setEnabled(r.id, false).dueAtMillis)
        assertEquals(ms(LocalDateTime.of(2027, 5, 3, 9, 0)), engine.setEnabled(r.id, true).dueAtMillis)
        val reloaded = ReminderEngine(file, clock = { now }, deviceZone = { zone })
        assertEquals(1, reloaded.all().size)
        assertTrue(reloaded.delete(r.id))
        assertTrue(reloaded.all().isEmpty())
        assertEquals(ReminderEventKind.DELETED, reloaded.history().last().kind)
    }
}
