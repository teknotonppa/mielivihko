package fi.mielivihko.app.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteColor
import fi.mielivihko.app.domain.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NoteEditorUiState(
    val original: Note? = null,
    val body: String = "",
    val isLoaded: Boolean = false,
)

class NoteEditorViewModel(
    private val repo: NoteRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(NoteEditorUiState())
    val state: StateFlow<NoteEditorUiState> = _state.asStateFlow()

    fun load(noteId: String) {
        viewModelScope.launch {
            val note = repo.getById(noteId) ?: return@launch
            _state.value = NoteEditorUiState(original = note, body = note.body, isLoaded = true)
        }
    }

    fun onBodyChange(newBody: String) {
        _state.value = _state.value.copy(body = newBody)
    }

    suspend fun saveOrDelete(): SaveResult {
        val s = _state.value
        val original = s.original ?: return SaveResult.NoChange
        val newBody = s.body
        return when {
            newBody.isBlank() && original.body.isBlank() -> SaveResult.NoChange
            newBody.isBlank() -> SaveResult.NeedsConfirmDelete(original.id)
            newBody == original.body -> SaveResult.NoChange
            else -> {
                // repo.update() re-derives title/tags and stamps updatedAt internally.
                repo.update(original.copy(body = newBody))
                SaveResult.Saved
            }
        }
    }

    suspend fun confirmDelete() {
        val id = _state.value.original?.id ?: return
        repo.softDelete(id)
    }

    suspend fun togglePin() {
        val original = _state.value.original ?: return
        repo.togglePin(original.id)
    }

    suspend fun setColor(color: NoteColor) {
        val original = _state.value.original ?: return
        repo.setColor(original.id, color)
    }

    suspend fun setDone(done: Boolean) {
        val original = _state.value.original ?: return
        repo.setDone(original.id, done)
    }

    suspend fun archiveCurrent() {
        val original = _state.value.original ?: return
        repo.archive(original.id)
    }

    suspend fun softDeleteCurrent() {
        val original = _state.value.original ?: return
        repo.softDelete(original.id)
    }
}

sealed interface SaveResult {
    object Saved : SaveResult
    object NoChange : SaveResult
    data class NeedsConfirmDelete(val id: String) : SaveResult
}
