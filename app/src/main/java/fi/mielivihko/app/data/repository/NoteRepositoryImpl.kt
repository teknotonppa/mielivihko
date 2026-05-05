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
import org.json.JSONArray
import org.json.JSONObject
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
            _notes.value = parseNotes(raw)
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
        val updated = note.copy(
            updatedAt = System.currentTimeMillis(),
            derivedTitle = if (note.type == NoteType.CHECKLIST) note.body else deriveTitle(note.body),
            tags = tagParser.parse(note.body),
        )
        mutate { list -> list.map { if (it.id == updated.id) updated else it } }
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
        context.notesDataStore.edit { it[NOTES_KEY] = serialize(updated) }
    }

    private fun serialize(notes: List<Note>): String {
        val arr = JSONArray()
        notes.forEach { n ->
            val o = JSONObject()
            o.put("id", n.id)
            o.put("body", n.body)
            o.put("derivedTitle", n.derivedTitle ?: JSONObject.NULL)
            o.put("createdAt", n.createdAt)
            o.put("updatedAt", n.updatedAt)
            o.put("archivedAt", n.archivedAt ?: JSONObject.NULL)
            o.put("deletedAt", n.deletedAt ?: JSONObject.NULL)
            o.put("pinned", n.pinned)
            o.put("pinnedOrder", n.pinnedOrder ?: JSONObject.NULL)
            o.put("color", n.color.name)
            o.put("tags", JSONArray(n.tags))
            o.put("type", n.type.name)
            val itemsArr = JSONArray()
            n.checklistItems.forEach { item ->
                val io = JSONObject()
                io.put("id", item.id)
                io.put("text", item.text)
                io.put("checked", item.checked)
                io.put("order", item.order)
                io.put("parentId", item.parentId ?: JSONObject.NULL)
                itemsArr.put(io)
            }
            o.put("checklistItems", itemsArr)
            o.put("done", n.done)
            o.put("doneAt", n.doneAt ?: JSONObject.NULL)
            arr.put(o)
        }
        return arr.toString()
    }

    private fun parseNotes(raw: String): List<Note> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tagsArr = o.getJSONArray("tags")
                val itemsArr = o.optJSONArray("checklistItems") ?: JSONArray()
                Note(
                    id = o.getString("id"),
                    body = o.getString("body"),
                    derivedTitle = o.optString("derivedTitle").takeIf { it.isNotEmpty() && !o.isNull("derivedTitle") },
                    createdAt = o.getLong("createdAt"),
                    updatedAt = o.getLong("updatedAt"),
                    archivedAt = if (o.isNull("archivedAt")) null else o.getLong("archivedAt"),
                    deletedAt = if (o.isNull("deletedAt")) null else o.getLong("deletedAt"),
                    pinned = o.getBoolean("pinned"),
                    pinnedOrder = if (o.isNull("pinnedOrder")) null else o.getInt("pinnedOrder"),
                    color = runCatching { NoteColor.valueOf(o.getString("color")) }.getOrDefault(NoteColor.NONE),
                    tags = (0 until tagsArr.length()).map { tagsArr.getString(it) },
                    type = runCatching { NoteType.valueOf(o.getString("type")) }.getOrDefault(NoteType.TEXT),
                    checklistItems = (0 until itemsArr.length()).map { idx ->
                        val io = itemsArr.getJSONObject(idx)
                        ChecklistItem(
                            id = io.getString("id"),
                            text = io.getString("text"),
                            checked = io.getBoolean("checked"),
                            order = io.optInt("order", idx),
                            parentId = if (io.isNull("parentId")) null else io.optString("parentId").takeIf { it.isNotEmpty() },
                        )
                    }.sortedBy { it.order },
                    done = o.optBoolean("done", false),
                    doneAt = if (o.isNull("doneAt")) null else o.optLong("doneAt").takeIf { it != 0L },
                )
            }
        }.getOrDefault(emptyList())
    }
}
