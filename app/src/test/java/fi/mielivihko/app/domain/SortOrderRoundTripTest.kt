package fi.mielivihko.app.domain

import org.junit.Test
import org.junit.Assert.assertEquals

class SortOrderRoundTripTest {

    @Test fun `fromString returns UPDATED_NEWEST for null`() {
        assertEquals(SortOrder.UPDATED_NEWEST, SortOrder.fromString(null))
    }

    @Test fun `fromString returns UPDATED_NEWEST for blank`() {
        assertEquals(SortOrder.UPDATED_NEWEST, SortOrder.fromString(""))
    }

    @Test fun `fromString returns UPDATED_NEWEST for unknown`() {
        assertEquals(SortOrder.UPDATED_NEWEST, SortOrder.fromString("BANANA"))
    }

    @Test fun `fromString round-trip CREATED_NEWEST`() {
        val original = SortOrder.CREATED_NEWEST
        assertEquals(original, SortOrder.fromString(original.name))
    }

    @Test fun `fromString round-trip CREATED_OLDEST`() {
        val original = SortOrder.CREATED_OLDEST
        assertEquals(original, SortOrder.fromString(original.name))
    }

    @Test fun `fromString round-trip UPDATED_NEWEST`() {
        val original = SortOrder.UPDATED_NEWEST
        assertEquals(original, SortOrder.fromString(original.name))
    }

    @Test fun `all entries round trip via name`() {
        SortOrder.entries.forEach { order ->
            assertEquals(order, SortOrder.fromString(order.name))
        }
    }
}
