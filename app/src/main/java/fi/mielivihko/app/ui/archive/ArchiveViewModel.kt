package fi.mielivihko.app.ui.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArchiveViewModel(
    private val repo: NoteRepository,
) : ViewModel() {

    val archived: StateFlow<List<Note>> = repo.observeArchived()
        .map { it.sortedByDescending { n -> n.archivedAt ?: 0L } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    fun unarchive(id: String) {
        viewModelScope.launch { repo.unarchive(id) }
    }

    fun hardDelete(id: String) {
        viewModelScope.launch { repo.hardDelete(id) }
    }
}
