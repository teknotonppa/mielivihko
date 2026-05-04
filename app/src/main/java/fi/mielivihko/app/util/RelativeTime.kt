package fi.mielivihko.app.util

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object RelativeTime {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val sameYearFormatter = DateTimeFormatter.ofPattern("d.M.")
    private val fullFormatter = DateTimeFormatter.ofPattern("d.M.yyyy")

    fun format(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        if (timestamp > now - 60_000) return "juuri nyt"

        val zone = ZoneId.systemDefault()
        val nowDt = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone)
        val tsDt = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), zone)
        val nowDate = nowDt.toLocalDate()
        val tsDate = tsDt.toLocalDate()
        val diffMillis = now - timestamp

        if (diffMillis < 60 * 60 * 1000 && diffMillis >= 60_000) {
            val mins = diffMillis / 60_000
            return "$mins min sitten"
        }
        if (tsDate == nowDate) {
            return "tänään ${tsDt.format(timeFormatter)}"
        }
        if (tsDate == nowDate.minusDays(1)) {
            return "eilen ${tsDt.format(timeFormatter)}"
        }

        val daysAgo = ChronoUnit.DAYS.between(tsDate, nowDate)
        if (daysAgo in 2..6) {
            val weekdayLabel = when (tsDt.dayOfWeek.value) {
                1 -> "Ma"; 2 -> "Ti"; 3 -> "Ke"; 4 -> "To"; 5 -> "Pe"; 6 -> "La"; 7 -> "Su"
                else -> ""
            }
            return "$weekdayLabel ${tsDt.format(timeFormatter)}"
        }

        return if (tsDate.year == nowDate.year) {
            tsDt.format(sameYearFormatter)
        } else {
            tsDt.format(fullFormatter)
        }
    }
}
