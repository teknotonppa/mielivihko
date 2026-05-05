package fi.mielivihko.app.domain

import fi.mielivihko.app.data.repository.NoteJson
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteJsonRoundTripTest {

    private val baseNote = Note(
        id = "n1",
        body = "Maito",
        derivedTitle = "Maito",
        createdAt = 1_000L,
        updatedAt = 2_000L,
        type = NoteType.TEXT,
    )

    @Test fun `round-trip preserves done = false default`() {
        val notes = listOf(baseNote)
        val json = NoteJson.serialize(notes)
        val parsed = NoteJson.parse(json)
        assertEquals(false, parsed[0].done)
        assertEquals(null, parsed[0].doneAt)
    }

    @Test fun `round-trip preserves done = true with doneAt`() {
        val notes = listOf(baseNote.copy(done = true, doneAt = 5_000L))
        val json = NoteJson.serialize(notes)
        val parsed = NoteJson.parse(json)
        assertEquals(true, parsed[0].done)
        assertEquals(5_000L, parsed[0].doneAt)
    }

    @Test fun `parses old JSON without done fields as open`() {
        val oldJson = """[{
            "id":"n1","body":"Maito","derivedTitle":"Maito",
            "createdAt":1000,"updatedAt":2000,
            "archivedAt":null,"deletedAt":null,
            "pinned":false,"pinnedOrder":null,
            "color":"NONE","tags":[],"type":"TEXT",
            "checklistItems":[]
        }]""".trimIndent()
        val parsed = NoteJson.parse(oldJson)
        assertEquals(1, parsed.size)
        assertEquals(false, parsed[0].done)
        assertEquals(null, parsed[0].doneAt)
    }

    @Test fun `serialize then parse identity for checklist with done`() {
        val item = ChecklistItem(id = "i1", text = "Maito", checked = true)
        val list = baseNote.copy(
            id = "l1",
            type = NoteType.CHECKLIST,
            checklistItems = listOf(item),
            done = true,
            doneAt = 9_000L,
        )
        val json = NoteJson.serialize(listOf(list))
        val parsed = NoteJson.parse(json)
        assertEquals(true, parsed[0].done)
        assertEquals(9_000L, parsed[0].doneAt)
        assertEquals(true, parsed[0].checklistItems[0].checked)
    }
}
