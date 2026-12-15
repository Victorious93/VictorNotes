package ai.victorious.notes.core.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class QuietHoursTest {
    private val zone = ZoneId.of("America/New_York")
    private val q = QuietHours(enabled = true, startMinute = 22 * 60, endMinute = 7 * 60)

    @Test fun windowCrossesMidnight() {
        assertTrue(q.contains(LocalTime.of(23, 0)))
        assertTrue(q.contains(LocalTime.of(6, 59)))
        assertFalse(q.contains(LocalTime.of(7, 0)))
        assertFalse(q.contains(LocalTime.of(12, 0)))
    }

    @Test fun adjustMovesToEndOfWindow() {
        val late = LocalDateTime.of(2027, 5, 1, 23, 30).atZone(zone).toInstant()
        val moved = q.adjust(late, zone).atZone(zone)
        assertEquals(LocalDateTime.of(2027, 5, 2, 7, 0), moved.toLocalDateTime())
        val early = LocalDateTime.of(2027, 5, 2, 3, 0).atZone(zone).toInstant()
        assertEquals(LocalDateTime.of(2027, 5, 2, 7, 0), q.adjust(early, zone).atZone(zone).toLocalDateTime())
        val day = LocalDateTime.of(2027, 5, 2, 12, 0).atZone(zone).toInstant()
        assertEquals(day, q.adjust(day, zone))
    }

    @Test fun disabledDoesNothing() {
        assertFalse(q.copy(enabled = false).contains(LocalTime.of(23, 0)))
    }

    @Test fun parseAndFormat() {
        assertEquals(22 * 60 + 5, QuietHours.parse("22:05"))
        assertEquals("07:00", QuietHours.format(7 * 60))
        assertNull(QuietHours.parse("25:00"))
        assertNull(QuietHours.parse("7pm"))
    }
}
