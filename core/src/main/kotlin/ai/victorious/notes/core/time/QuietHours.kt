package ai.victorious.notes.core.time

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Quiet hours: reminders that fall inside the window are held until the window ends.
 * Minutes are counted from local midnight. A window may cross midnight (22:00 to 07:00).
 */
@Serializable
data class QuietHours(
    val enabled: Boolean = false,
    val startMinute: Int = 22 * 60,
    val endMinute: Int = 7 * 60,
) {
    fun contains(t: LocalTime): Boolean {
        if (!enabled || startMinute == endMinute) return false
        val m = t.hour * 60 + t.minute
        return if (startMinute < endMinute) m in startMinute until endMinute
        else m >= startMinute || m < endMinute
    }

    /** Returns [at] unchanged when outside quiet hours, else the end of the current quiet window. */
    fun adjust(at: Instant, zone: ZoneId): Instant {
        val local = ZonedDateTime.ofInstant(at, zone)
        if (!contains(local.toLocalTime())) return at
        val endTime = LocalTime.of(endMinute / 60, endMinute % 60)
        var end = local.with(endTime)
        if (!end.isAfter(local)) end = end.plusDays(1)
        return end.toInstant()
    }

    companion object {
        fun format(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)
        fun parse(text: String): Int? {
            val m = Regex("""^\s*(\d{1,2}):(\d{2})\s*$""").matchEntire(text) ?: return null
            val h = m.groupValues[1].toInt(); val min = m.groupValues[2].toInt()
            return if (h in 0..23 && min in 0..59) h * 60 + min else null
        }
    }
}
