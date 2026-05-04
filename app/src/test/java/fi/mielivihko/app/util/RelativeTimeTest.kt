package fi.mielivihko.app.util

import org.junit.Test
import org.junit.Assert.assertEquals
import java.time.LocalDateTime
import java.time.ZoneId

class RelativeTimeTest {
    private val now = LocalDateTime.of(2026, 5, 4, 14, 30, 0)
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun tsAgo(daysBack: Long = 0, hoursBack: Long = 0, minutesBack: Long = 0): Long =
        now - (daysBack * 24 * 60 * 60 * 1000) - (hoursBack * 60 * 60 * 1000) - (minutesBack * 60 * 1000)

    @Test fun `juuri nyt under 60 sec`() {
        assertEquals("juuri nyt", RelativeTime.format(now - 30_000, now))
    }

    @Test fun `30 min sitten`() {
        assertEquals("30 min sitten", RelativeTime.format(tsAgo(minutesBack = 30), now))
    }

    @Test fun `tanaan with time`() {
        val t = LocalDateTime.of(2026, 5, 4, 9, 5)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("tänään 09:05", RelativeTime.format(t, now))
    }

    @Test fun `eilen with time`() {
        val t = LocalDateTime.of(2026, 5, 3, 21, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("eilen 21:00", RelativeTime.format(t, now))
    }

    @Test fun `weekday La 2 paivaa sitten`() {
        // 2026-05-04 = Mon, 2026-05-02 = Sat
        val t = LocalDateTime.of(2026, 5, 2, 14, 30)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("La 14:30", RelativeTime.format(t, now))
    }

    @Test fun `same year shorter format`() {
        val t = LocalDateTime.of(2026, 1, 15, 10, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("15.1.", RelativeTime.format(t, now))
    }

    @Test fun `previous year full format`() {
        val t = LocalDateTime.of(2024, 12, 31, 23, 59)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("31.12.2024", RelativeTime.format(t, now))
    }

    @Test fun `5 sekuntia sitten on juuri nyt`() {
        assertEquals("juuri nyt", RelativeTime.format(now - 5_000, now))
    }

    @Test fun `59 sekuntia sitten on juuri nyt`() {
        assertEquals("juuri nyt", RelativeTime.format(now - 59_000, now))
    }

    @Test fun `60 sekuntia sitten on 1 min`() {
        assertEquals("1 min sitten", RelativeTime.format(now - 60_000, now))
    }

    @Test fun `59 min sitten`() {
        assertEquals("59 min sitten", RelativeTime.format(tsAgo(minutesBack = 59), now))
    }

    @Test fun `tulevaisuus palautuu juuri nyt`() {
        assertEquals("juuri nyt", RelativeTime.format(now + 5_000, now))
    }
}
