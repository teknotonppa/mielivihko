package fi.mielivihko.app.util

import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.SortOrder
import org.junit.Test
import org.junit.Assert.assertEquals

class SortOrderTest {
    private fun n(id: String, created: Long, updated: Long) = Note(
        id = id, body = id, derivedTitle = id, createdAt = created, updatedAt = updated,
    )

    @Test fun `updated newest`() {
        val list = listOf(n("a", 1, 10), n("b", 2, 30), n("c", 3, 20))
        val sorted = NoteSorting.sort(list, SortOrder.UPDATED_NEWEST)
        assertEquals(listOf("b", "c", "a"), sorted.map { it.id })
    }

    @Test fun `created newest`() {
        val list = listOf(n("a", 1, 100), n("b", 2, 50), n("c", 3, 25))
        val sorted = NoteSorting.sort(list, SortOrder.CREATED_NEWEST)
        assertEquals(listOf("c", "b", "a"), sorted.map { it.id })
    }

    @Test fun `created oldest`() {
        val list = listOf(n("a", 5, 100), n("b", 2, 50), n("c", 8, 25))
        val sorted = NoteSorting.sort(list, SortOrder.CREATED_OLDEST)
        assertEquals(listOf("b", "a", "c"), sorted.map { it.id })
    }

    @Test fun `empty input`() {
        assertEquals(emptyList<Note>(), NoteSorting.sort(emptyList(), SortOrder.UPDATED_NEWEST))
    }
}
