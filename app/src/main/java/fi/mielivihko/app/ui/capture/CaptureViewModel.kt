package fi.mielivihko.app.ui.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.mielivihko.app.domain.ChecklistItem
import fi.mielivihko.app.domain.NoteRepository
import kotlinx.coroutines.launch
import java.util.UUID

class CaptureViewModel(
    private val repo: NoteRepository,
) : ViewModel() {

    fun saveText(body: String) {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repo.saveText(trimmed)
        }
    }

    fun saveList(title: String, items: List<String>) {
        val cleanedTitle = title.trim()
        val cleanedItems = items.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanedTitle.isEmpty() && cleanedItems.isEmpty()) return
        val checklistItems = cleanedItems.mapIndexed { index, text ->
            ChecklistItem(
                id = UUID.randomUUID().toString(),
                text = text,
                checked = false,
                order = index,
            )
        }
        viewModelScope.launch {
            repo.saveList(title = cleanedTitle.ifEmpty { "Lista" }, items = checklistItems)
        }
    }
}
