package fi.mielivihko.app.domain

import kotlinx.coroutines.flow.Flow

interface NoteRepository {
    fun observeActive(): Flow<List<Note>>
    fun observeArchived(): Flow<List<Note>>
    fun observeById(id: String): Flow<Note?>
    suspend fun getById(id: String): Note?

    suspend fun saveText(body: String): Note
    suspend fun saveList(title: String, items: List<ChecklistItem>): Note

    suspend fun update(note: Note)
    suspend fun renameList(id: String, newTitle: String)
    suspend fun addItem(noteId: String, text: String): ChecklistItem
    suspend fun addSubItem(noteId: String, parentItemId: String, text: String): ChecklistItem
    suspend fun toggleItem(noteId: String, itemId: String)
    suspend fun updateItemText(noteId: String, itemId: String, text: String)
    suspend fun deleteItem(noteId: String, itemId: String)

    suspend fun archive(id: String)
    suspend fun unarchive(id: String)
    suspend fun softDelete(id: String)
    suspend fun hardDelete(id: String)

    suspend fun togglePin(id: String)
    suspend fun setColor(id: String, color: NoteColor)
    suspend fun setDone(id: String, done: Boolean)
}
