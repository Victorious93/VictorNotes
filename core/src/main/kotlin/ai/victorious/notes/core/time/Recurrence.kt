package ai.victorious.notes.core.time

import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

@Serializable
enum class RepeatUnit { HOURLY, DAILY, WEEKLY, MONTHLY, YEARLY }

/**
 * A repeat rule. Occurrences are counted from a fixed start (the anchor), never from the last
 * occurrence, so "every month on the 31st" gives Jan 31, Feb 28/29, Mar 31 (no drift).
 *
 * Hourly repeats count real elapsed hours. Daily and longer repeats keep the same wall-clock time
 * in the given time zone, across daylight-saving changes. If that time does not exist on a
 * given day (spring-forward gap), java.time moves it forward by the gap length.
 */
@Serializable
data class Recurrence(
    val unit: RepeatUnit,
    val interval: Int = 1,
    /** Last allowed date (inclusive, ISO yyyy-MM-dd), or null for no end. */
    val until: String? = null,
) {
    init { require(interval >= 1) { "interval must be 1 or more" } }

    fun label(): String {
        val base = when (unit) {
            RepeatUnit.HOURLY -> "hour"
            RepeatUnit.DAILY -> "day"
            RepeatUnit.WEEKLY -> "week"
            RepeatUnit.MONTHLY -> "month"
            RepeatUnit.YEARLY -> "year"
        }
        val every = if (interval == 1) "Every $base" else "Every $interval ${base}s"
        return if (until != null) "$every until $until" else every
    }
}

object RecurrenceMath {
    /** The n-th occurrence (n = 0 is the anchor itself). */
    fun occurrence(anchor: ZonedDateTime, rule: Recurrence, n: Long): ZonedDateTime {
        val step = n * rule.interval
        return when (rule.unit) {
            RepeatUnit.HOURLY -> ZonedDateTime.ofInstant(anchor.toInstant().plus(Duration.ofHours(step)), anchor.zone)
            RepeatUnit.DAILY -> anchor.plusDays(step)
            RepeatUnit.WEEKLY -> anchor.plusWeeks(step)
            RepeatUnit.MONTHLY -> anchor.plusMonths(step)
            RepeatUnit.YEARLY -> anchor.plusYears(step)
        }
    }

    private fun chrono(unit: RepeatUnit) = when (unit) {
        RepeatUnit.HOURLY -> ChronoUnit.HOURS
        RepeatUnit.DAILY -> ChronoUnit.DAYS
        RepeatUnit.WEEKLY -> ChronoUnit.WEEKS
        RepeatUnit.MONTHLY -> ChronoUnit.MONTHS
        RepeatUnit.YEARLY -> ChronoUnit.YEARS
    }

    /**
     * First occurrence strictly after [after], or null when the rule has ended.
     * Runs in constant time even when the anchor is years in the past.
     */
    fun nextAfter(anchor: ZonedDateTime, rule: Recurrence, after: Instant): ZonedDateTime? {
        val untilEnd: Instant? = rule.until?.let {
            LocalDate.parse(it).plusDays(1).atStartOfDay(anchor.zone).toInstant()
        }
        if (anchor.toInstant().isAfter(after)) {
            return anchor.takeIf { untilEnd == null || it.toInstant().isBefore(untilEnd) }
        }
        val afterZoned = ZonedDateTime.ofInstant(after, anchor.zone)
        val units = if (rule.unit == RepeatUnit.HOURLY) {
            Duration.between(anchor.toInstant(), after).toHours()
        } else {
            chrono(rule.unit).between(anchor.toLocalDateTime(), afterZoned.toLocalDateTime())
        }
        var n = (units / rule.interval - 1).coerceAtLeast(0)
        var cand = occurrence(anchor, rule, n)
        var guard = 0
        while (!cand.toInstant().isAfter(after)) {
            n++
            cand = occurrence(anchor, rule, n)
            if (++guard > 10_000) return null
        }
        if (untilEnd != null && !cand.toInstant().isBefore(untilEnd)) return null
        return cand
    }

    /** Next due date for a repeating dated task, starting from its current due date. */
    fun nextDate(due: LocalDate, rule: Recurrence, zone: ZoneId = ZoneId.of("UTC")): LocalDate? {
        val anchor = due.atStartOfDay(zone)
        val next = nextAfter(anchor, rule.copy(unit = if (rule.unit == RepeatUnit.HOURLY) RepeatUnit.DAILY else rule.unit), anchor.toInstant())
        return next?.toLocalDate()
    }
}
