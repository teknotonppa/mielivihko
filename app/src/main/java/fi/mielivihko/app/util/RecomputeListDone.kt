package fi.mielivihko.app.util

import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteType

fun recomputeListDone(note: Note, now: Long): Note {
    if (note.type != NoteType.CHECKLIST) return note
    val allDone = note.checklistItems.isNotEmpty() &&
        note.checklistItems.all { it.checked }
    return when {
        allDone && !note.done -> note.copy(
            done = true,
            doneAt = now,
            pinned = false,
            pinnedOrder = null,
        )
        !allDone && note.done -> note.copy(
            done = false,
            doneAt = null,
        )
        else -> note
    }
}
