package fi.mielivihko.app.ui.listdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ListDetailViewModel(
    private val repo: NoteRepository,
    private val noteId: String,
) : ViewModel() {

    val note: StateFlow<Note?> = repo.observeById(noteId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null,
        )

    fun renameTitle(newTitle: String) {
        if (newTitle.trim().isEmpty()) return
        viewModelScope.launch { repo.renameList(noteId, newTitle) }
    }

    fun addItem(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch { repo.addItem(noteId, cleaned) }
    }

    fun addSubItem(parentItemId: String, text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch { repo.addSubItem(noteId, parentItemId, cleaned) }
    }

    fun toggleItem(itemId: String) {
        viewModelScope.launch { repo.toggleItem(noteId, itemId) }
    }

    fun updateItemText(itemId: String, text: String) {
        viewModelScope.launch { repo.updateItemText(noteId, itemId, text) }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch { repo.deleteItem(noteId, itemId) }
    }
}
