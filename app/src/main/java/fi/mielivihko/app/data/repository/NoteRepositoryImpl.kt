package fi.mielivihko.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import fi.mielivihko.app.domain.ChecklistItem
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteColor
import fi.mielivihko.app.domain.NoteRepository
import fi.mielivihko.app.domain.NoteType
import fi.mielivihko.app.domain.deriveTitle
import fi.mielivihko.app.util.TagParser
import fi.mielivihko.app.util.recomputeListDone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

private val Context.notesDataStore by preferencesDataStore(name = "notes_store")
private val NOTES_KEY = stringPreferencesKey("notes_json")

class NoteRepositoryImpl(
    private val context: Context,
    private val tagParser: TagParser,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : NoteRepository {

    private val _notes = MutableStateFlow<List<Note>>(emptyList())

    init {
        scope.launch {
            val raw = context.notesDataStore.data.map { it[NOTES_KEY] ?: "[]" }.first()
            _notes.value = NoteJson.parse(raw)
        }
    }

    override fun observeActive(): Flow<List<Note>> =
        _notes.asStateFlow().map { list ->
            list.filter { it.archivedAt == null && it.deletedAt == null }
                .sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.updatedAt })
        }

    override fun observeArchived(): Flow<List<Note>> =
        _notes.asStateFlow().map { list ->
            list.filter { it.archivedAt != null && it.deletedAt == null }
                .sortedByDescending { it.archivedAt }
        }

    override fun observeById(id: String): Flow<Note?> =
        _notes.asStateFlow().map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getById(id: String): Note? = _notes.value.firstOrNull { it.id == id }

    override suspend fun saveText(body: String): Note {
        val now = System.currentTimeMillis()
        val note = Note(
            id = UUID.randomUUID().toString(),
            body = body,
            derivedTitle = deriveTitle(body),
            createdAt = now,
            updatedAt = now,
            tags = tagParser.parse(body),
            type = NoteType.TEXT,
        )
        mutate { it + note }
        return note
    }

    override suspend fun saveList(title: String, items: List<ChecklistItem>): Note {
        val now = System.currentTimeMillis()
        val cleanedTitle = title.trim().ifEmpty { "Lista" }
        val orderedItems = items.mapIndexed { idx, it -> it.copy(order = idx) }
        val rawNote = Note(
            id = UUID.randomUUID().toString(),
            body = cleanedTitle,
            derivedTitle = cleanedTitle,
            createdAt = now,
            updatedAt = now,
            type = NoteType.CHECKLIST,
            checklistItems = orderedItems,
            tags = tagParser.parse(cleanedTitle),
        )
        val note = recomputeListDone(rawNote, now)
        mutate { it + note }
        return note
    }

    override suspend fun update(note: Note) {
        val now = System.currentTimeMillis()
        val updated = note.copy(
            updatedAt = now,
            derivedTitle = if (note.type == NoteType.CHECKLIST) note.body else deriveTitle(note.body),
            tags = tagParser.parse(note.body),
        )
        val recomputed = recomputeListDone(updated, now)
        mutate { list -> list.map { if (it.id == recomputed.id) recomputed else it } }
    }

    override suspend fun renameList(id: String, newTitle: String) {
        val cleaned = newTitle.trim().ifEmpty { return }
        val now = System.currentTimeMillis()
        mutate { list ->
            list.map {
                if (it.id == id && it.type == NoteType.CHECKLIST) {
                    it.copy(body = cleaned, derivedTitle = cleaned, updatedAt = now)
                } else it
            }
        }
    }

    override suspend fun addItem(noteId: String, text: String): ChecklistItem {
        val cleaned = text.trim()
        val newItem = ChecklistItem(
            id = UUID.randomUUID().toString(),
            text = cleaned,
            checked = false,
        )
        val now = System.currentTimeMillis()
        mutate { list ->
            list.map { note ->
                if (note.id == noteId && note.type == NoteType.CHECKLIST) {
                    val nextOrder = (note.checklistItems.maxOfOrNull { it.order } ?: -1) + 1
                    val updated = note.copy(
                        checklistItems = note.checklistItems + newItem.copy(order = nextOrder),
                        updatedAt = now,
                    )
                    recomputeListDone(updated, now)
                } else note
            }
        }
        return newItem
    }

    override suspend fun addSubItem(noteId: String, parentItemId: String, text: String): ChecklistItem {
        val cleaned = text.trim()
        val newItem = ChecklistItem(
            id = UUID.randomUUID().toString(),
            text = cleaned,
            checked = false,
            parentId = parentItemId,
        )
        val now = System.currentTimeMillis()
        mutate { list ->
            list.map { note ->
                if (note.id == noteId && note.type == NoteType.CHECKLIST) {
                    val nextOrder = (note.checklistItems.maxOfOrNull { it.order } ?: -1) + 1
                    val updated = note.copy(
                        checklistItems = note.checklistItems + newItem.copy(order = nextOrder),
                        updatedAt = now,
                    )
                    recomputeListDone(updated, now)
                } else note
            }
        }
        return newItem
    }

    override suspend fun toggleItem(noteId: String, itemId: String) {
        val now = System.currentTimeMillis()
        mutate { list ->
            list.map { note ->
                if (note.id == noteId && note.type == NoteType.CHECKLIST) {
                    val updated = note.copy(
                        checklistItems = note.checklistItems.map {
                            if (it.id == itemId) it.copy(checked = !it.checked) else it
                        },
                        updatedAt = now,
                    )
                    recomputeListDone(updated, now)
                } else note
            }
        }
    }

    override suspend fun updateItemText(noteId: String, itemId: String, text: String) {
        val now = System.currentTimeMillis()
        mutate { list ->
            list.map { note ->
                if (note.id == noteId && note.type == NoteType.CHECKLIST) {
                    val updated = note.copy(
                        checklistItems = note.checklistItems.map {
                            if (it.id == itemId) it.copy(text = text) else it
                        },
                        updatedAt = now,
                    )
                    recomputeListDone(updated, now)
                } else note
            }
        }
    }

    override suspend fun deleteItem(noteId: String, itemId: String) {
        val now = System.currentTimeMillis()
        mutate { list ->
            list.map { note ->
                if (note.id == noteId && note.type == NoteType.CHECKLIST) {
                    val updated = note.copy(
                        checklistItems = note.checklistItems.filterNot { it.id == itemId }
                            .mapIndexed { idx, it -> it.copy(order = idx) },
                        updatedAt = now,
                    )
                    recomputeListDone(updated, now)
                } else note
            }
        }
    }

    override suspend fun archive(id: String) = mutate { list ->
        val now = System.currentTimeMillis()
        list.map { if (it.id == id) it.copy(archivedAt = now, updatedAt = now) else it }
    }

    override suspend fun unarchive(id: String) = mutate { list ->
        val now = System.currentTimeMillis()
        list.map { if (it.id == id) it.copy(archivedAt = null, updatedAt = now) else it }
    }

    override suspend fun softDelete(id: String) = mutate { list ->
        val now = System.currentTimeMillis()
        list.map { if (it.id == id) it.copy(deletedAt = now, updatedAt = now) else it }
    }

    override suspend fun hardDelete(id: String) = mutate { list -> list.filterNot { it.id == id } }

    override suspend fun togglePin(id: String) {
        val now = System.currentTimeMillis()
        mutate { list ->
            val target = list.firstOrNull { it.id == id } ?: return@mutate list
            if (target.pinned) {
                list.map {
                    if (it.id == id) it.copy(pinned = false, pinnedOrder = null, updatedAt = now)
                    else it
                }
            } else {
                val currentPinned = list.filter { it.pinned }.sortedBy { it.pinnedOrder ?: Int.MAX_VALUE }
                val toUnpin = if (currentPinned.size >= MAX_PINS) {
                    currentPinned.first().id
                } else null
                val nextOrder = (currentPinned.maxOfOrNull { it.pinnedOrder ?: -1 } ?: -1) + 1
                list.map { note ->
                    when (note.id) {
                        id -> note.copy(pinned = true, pinnedOrder = nextOrder, updatedAt = now)
                        toUnpin -> note.copy(pinned = false, pinnedOrder = null, updatedAt = now)
                        else -> note
                    }
                }
            }
        }
    }

    override suspend fun setColor(id: String, color: NoteColor) {
        val now = System.currentTimeMillis()
        mutate { list ->
            list.map { if (it.id == id) it.copy(color = color, updatedAt = now) else it }
        }
    }

    override suspend fun setDone(id: String, done: Boolean) {
        val now = System.currentTimeMillis()
        mutate { list ->
            list.map { note ->
                if (note.id != id) return@map note
                require(note.type == NoteType.TEXT) {
                    "setDone is only supported for TEXT notes; CHECKLIST done is derived"
                }
                if (done) {
                    note.copy(
                        done = true,
                        doneAt = now,
                        pinned = false,
                        pinnedOrder = null,
                        updatedAt = now,
                    )
                } else {
                    note.copy(
                        done = false,
                        doneAt = null,
                        updatedAt = now,
                    )
                }
            }
        }
    }

    private companion object {
        const val MAX_PINS = 5
    }

    private suspend fun mutate(transform: (List<Note>) -> List<Note>) {
        val updated = transform(_notes.value)
        _notes.value = updated
        context.notesDataStore.edit { it[NOTES_KEY] = NoteJson.serialize(updated) }
    }
}
