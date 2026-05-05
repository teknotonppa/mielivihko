package fi.mielivihko.app.domain

import fi.mielivihko.app.util.recomputeListDone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecomputeListDoneTest {

    private fun listNote(items: List<ChecklistItem>, done: Boolean = false, doneAt: Long? = null): Note =
        Note(
            id = "n1",
            body = "Lista",
            derivedTitle = "Lista",
            createdAt = 1_000L,
            updatedAt = 1_000L,
            type = NoteType.CHECKLIST,
            checklistItems = items,
            done = done,
            doneAt = doneAt,
        )

    @Test fun `empty list stays open`() {
        val note = listNote(emptyList())
        val result = recomputeListDone(note, now = 5_000L)
        assertEquals(false, result.done)
        assertNull(result.doneAt)
    }

    @Test fun `all items checked sets done with doneAt`() {
        val items = listOf(
            ChecklistItem(id = "a", text = "Maito", checked = true),
            ChecklistItem(id = "b", text = "Juusto", checked = true),
        )
        val result = recomputeListDone(listNote(items), now = 5_000L)
        assertEquals(true, result.done)
        assertEquals(5_000L, result.doneAt)
    }

    @Test fun `one unchecked item flips list back to open and clears doneAt`() {
        val items = listOf(
            ChecklistItem(id = "a", text = "Maito", checked = true),
            ChecklistItem(id = "b", text = "Juusto", checked = false),
        )
        val result = recomputeListDone(
            listNote(items, done = true, doneAt = 4_000L),
            now = 5_000L,
        )
        assertEquals(false, result.done)
        assertNull(result.doneAt)
    }

    @Test fun `already-done list stays done with same doneAt when nothing changes`() {
        val items = listOf(ChecklistItem(id = "a", text = "Maito", checked = true))
        val result = recomputeListDone(
            listNote(items, done = true, doneAt = 4_000L),
            now = 5_000L,
        )
        assertEquals(true, result.done)
        assertEquals(4_000L, result.doneAt)
    }

    @Test fun `text-type note is returned unchanged`() {
        val text = Note(
            id = "t1",
            body = "Hei",
            derivedTitle = "Hei",
            createdAt = 1_000L,
            updatedAt = 1_000L,
            type = NoteType.TEXT,
        )
        val result = recomputeListDone(text, now = 5_000L)
        assertEquals(text, result)
    }

    @Test fun `list flipping to done auto-unpins`() {
        val items = listOf(ChecklistItem(id = "a", text = "Maito", checked = true))
        val pinnedNote = listNote(items).copy(pinned = true, pinnedOrder = 0)
        val result = recomputeListDone(pinnedNote, now = 5_000L)
        assertEquals(true, result.done)
        assertEquals(false, result.pinned)
        assertNull(result.pinnedOrder)
    }
}
