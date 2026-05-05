package fi.mielivihko.app.domain

import java.util.UUID

data class Note(
    val id: String,
    val body: String,
    val derivedTitle: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val archivedAt: Long? = null,
    val deletedAt: Long? = null,
    val pinned: Boolean = false,
    val pinnedOrder: Int? = null,
    val color: NoteColor = NoteColor.NONE,
    val tags: List<String> = emptyList(),
    val type: NoteType = NoteType.TEXT,
    val checklistItems: List<ChecklistItem> = emptyList(),
    val done: Boolean = false,
    val doneAt: Long? = null,
)

data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val checked: Boolean = false,
    val order: Int = 0,
    val parentId: String? = null,
)

enum class NoteColor { NONE, PEACH, SAGE, SKY, OFFWHITE }

enum class NoteType { TEXT, CHECKLIST }

fun deriveTitle(body: String): String? {
    val firstLine = body.lineSequence().firstOrNull { it.isNotBlank() } ?: return null
    return firstLine.take(60)
}
