package fi.mielivihko.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class DateGroup { TODAY, YESTERDAY, THIS_WEEK, EARLIER }

object DateGrouper {
    fun groupOf(epochMs: Long, now: LocalDate = LocalDate.now()): DateGroup {
        val date = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()
        val daysBetween = ChronoUnit.DAYS.between(date, now)
        return when {
            daysBetween <= 0L -> DateGroup.TODAY
            daysBetween == 1L -> DateGroup.YESTERDAY
            daysBetween < 7L -> DateGroup.THIS_WEEK
            else -> DateGroup.EARLIER
        }
    }
}
