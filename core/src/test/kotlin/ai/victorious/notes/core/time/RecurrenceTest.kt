package ai.victorious.notes.core.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class RecurrenceTest {
    private val ny = ZoneId.of("America/New_York")

    @Test fun monthlyOn31stDoesNotDrift() {
        val anchor = LocalDateTime.of(2027, 1, 31, 9, 0).atZone(ny)
        val rule = Recurrence(RepeatUnit.MONTHLY)
        val feb = RecurrenceMath.nextAfter(anchor, rule, anchor.toInstant())!!
        assertEquals(LocalDate.of(2027, 2, 28), feb.toLocalDate())
        val mar = RecurrenceMath.nextAfter(anchor, rule, feb.toInstant())!!
        assertEquals(LocalDate.of(2027, 3, 31), mar.toLocalDate())
    }

    @Test fun dailyKeepsWallClockAcrossSpringForward() {
        // US DST starts 2027-03-14 at 02:00 local.
        val anchor = LocalDateTime.of(2027, 3, 12, 9, 0).atZone(ny)
        val rule = Recurrence(RepeatUnit.DAILY)
        var t = anchor
        repeat(4) { t = RecurrenceMath.nextAfter(anchor, rule, t.toInstant())!! }
        assertEquals(LocalDate.of(2027, 3, 16), t.toLocalDate())
        assertEquals(LocalTime.of(9, 0), t.toLocalTime())
    }

    @Test fun dailyInsideDstGapMovesForward() {
        // 02:30 does not exist on 2027-03-14 in New York.
        val anchor = LocalDateTime.of(2027, 3, 13, 2, 30).atZone(ny)
        val next = RecurrenceMath.nextAfter(anchor, Recurrence(RepeatUnit.DAILY), anchor.toInstant())!!
        assertEquals(LocalDate.of(2027, 3, 14), next.toLocalDate())
        assertEquals(LocalTime.of(3, 30), next.toLocalTime())
        val after = RecurrenceMath.nextAfter(anchor, Recurrence(RepeatUnit.DAILY), next.toInstant())!!
        assertEquals(LocalTime.of(2, 30), after.toLocalTime())
    }

    @Test fun hourlyCountsRealHoursAcrossFallBack() {
        // US DST ends 2027-11-07 at 02:00 local; 01:00-02:00 happens twice.
        val anchor = LocalDateTime.of(2027, 11, 7, 0, 0).atZone(ny)
        val rule = Recurrence(RepeatUnit.HOURLY, interval = 1)
        val third = RecurrenceMath.occurrence(anchor, rule, 3)
        assertEquals(3 * 3600L, third.toEpochSecond() - anchor.toEpochSecond())
        assertEquals(LocalTime.of(2, 0), third.toLocalTime())
    }

    @Test fun nextAfterFarFutureIsFastAndCorrect() {
        val anchor = LocalDateTime.of(2020, 1, 1, 8, 0).atZone(ny)
        val now = LocalDateTime.of(2030, 6, 15, 12, 0).atZone(ny).toInstant()
        val next = RecurrenceMath.nextAfter(anchor, Recurrence(RepeatUnit.WEEKLY, interval = 2), now)!!
        assertTrue(next.toInstant().isAfter(now))
        assertFalse(next.minusWeeks(2).toInstant().isAfter(now))
        assertEquals(anchor.dayOfWeek, next.dayOfWeek)
    }

    @Test fun untilStopsTheRule() {
        val anchor = LocalDateTime.of(2027, 1, 1, 9, 0).atZone(ny)
        val rule = Recurrence(RepeatUnit.DAILY, until = "2027-01-03")
        val third = RecurrenceMath.nextAfter(anchor, rule, LocalDateTime.of(2027, 1, 2, 10, 0).atZone(ny).toInstant())
        assertEquals(LocalDate.of(2027, 1, 3), third!!.toLocalDate())
        assertNull(RecurrenceMath.nextAfter(anchor, rule, third.toInstant()))
    }

    @Test fun anchorInFutureIsFirstOccurrence() {
        val anchor = LocalDateTime.of(2030, 1, 1, 9, 0).atZone(ny)
        assertEquals(anchor, RecurrenceMath.nextAfter(anchor, Recurrence(RepeatUnit.YEARLY), Instant.parse("2026-01-01T00:00:00Z")))
    }

    @Test fun yearlyOnLeapDay() {
        val next = RecurrenceMath.nextDate(LocalDate.of(2028, 2, 29), Recurrence(RepeatUnit.YEARLY))
        assertEquals(LocalDate.of(2029, 2, 28), next)
    }

    @Test fun labels() {
        assertEquals("Every day", Recurrence(RepeatUnit.DAILY).label())
        assertEquals("Every 2 weeks", Recurrence(RepeatUnit.WEEKLY, 2).label())
    }
}
