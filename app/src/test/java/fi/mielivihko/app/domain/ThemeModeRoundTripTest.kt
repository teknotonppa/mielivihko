package fi.mielivihko.app.domain

import org.junit.Test
import org.junit.Assert.assertEquals

class ThemeModeRoundTripTest {

    @Test fun `fromString returns AUTO for null`() {
        assertEquals(ThemeMode.AUTO, ThemeMode.fromString(null))
    }

    @Test fun `fromString returns AUTO for blank`() {
        assertEquals(ThemeMode.AUTO, ThemeMode.fromString(""))
    }

    @Test fun `fromString returns AUTO for unknown`() {
        assertEquals(ThemeMode.AUTO, ThemeMode.fromString("PURPLE"))
    }

    @Test fun `fromString round-trip LIGHT`() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromString("LIGHT"))
    }

    @Test fun `fromString round-trip DARK`() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromString("DARK"))
    }

    @Test fun `all entries round trip via name`() {
        ThemeMode.entries.forEach { mode ->
            assertEquals(mode, ThemeMode.fromString(mode.name))
        }
    }
}
