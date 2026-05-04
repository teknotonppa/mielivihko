package fi.mielivihko.app.util

import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.SortOrder

object NoteSorting {
    fun sort(notes: List<Note>, order: SortOrder): List<Note> = when (order) {
        SortOrder.UPDATED_NEWEST -> notes.sortedByDescending { it.updatedAt }
        SortOrder.CREATED_NEWEST -> notes.sortedByDescending { it.createdAt }
        SortOrder.CREATED_OLDEST -> notes.sortedBy { it.createdAt }
    }
}
