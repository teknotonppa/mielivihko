package fi.mielivihko.app.domain

import fi.mielivihko.app.ui.home.HomeFeedBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelDoneSplitTest {

    private fun textNote(
        id: String,
        body: String = "x",
        updatedAt: Long = 1_000L,
        done: Boolean = false,
        doneAt: Long? = null,
        pinned: Boolean = false,
    ) = Note(
        id = id,
        body = body,
        derivedTitle = body,
        createdAt = updatedAt,
        updatedAt = updatedAt,
        type = NoteType.TEXT,
        done = done,
        doneAt = doneAt,
        pinned = pinned,
    )

    @Test fun `open notes go to sections, done notes go to doneSection`() {
        val notes = listOf(
            textNote("a", done = false),
            textNote("b", done = true, doneAt = 2_000L),
            textNote("c", done = true, doneAt = 3_000L),
        )
        val feed = HomeFeedBuilder.build(notes, SortOrder.UPDATED_NEWEST)
        val openIds = feed.sections.flatMap { it.notes }.map { it.id }
        val doneIds = feed.doneSection.map { it.id }
        assertEquals(listOf("a"), openIds)
        assertEquals(listOf("c", "b"), doneIds)
    }

    @Test fun `doneSection sorted by doneAt DESC`() {
        val notes = listOf(
            textNote("old", done = true, doneAt = 1_000L),
            textNote("new", done = true, doneAt = 5_000L),
            textNote("mid", done = true, doneAt = 3_000L),
        )
        val feed = HomeFeedBuilder.build(notes, SortOrder.UPDATED_NEWEST)
        assertEquals(listOf("new", "mid", "old"), feed.doneSection.map { it.id })
    }

    @Test fun `pinned-and-done note appears in doneSection not pinned`() {
        val notes = listOf(
            textNote("a", pinned = true, done = true, doneAt = 5_000L),
        )
        val feed = HomeFeedBuilder.build(notes, SortOrder.UPDATED_NEWEST)
        assertTrue("pinned should be empty", feed.pinned.isEmpty())
        assertEquals(1, feed.doneSection.size)
        assertEquals("a", feed.doneSection[0].id)
    }

    @Test fun `pinned open note appears in pinned not in sections`() {
        val notes = listOf(
            textNote("p", pinned = true, done = false),
            textNote("o", pinned = false, done = false),
        )
        val feed = HomeFeedBuilder.build(notes, SortOrder.UPDATED_NEWEST)
        assertEquals(listOf("p"), feed.pinned.map { it.id })
        assertEquals(listOf("o"), feed.sections.flatMap { it.notes }.map { it.id })
    }

    @Test fun `empty doneSection when all notes are open`() {
        val notes = listOf(textNote("a"), textNote("b"))
        val feed = HomeFeedBuilder.build(notes, SortOrder.UPDATED_NEWEST)
        assertTrue(feed.doneSection.isEmpty())
    }
}
