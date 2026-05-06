package fi.mielivihko.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteColor
import fi.mielivihko.app.domain.NoteRepository
import fi.mielivihko.app.domain.SortOrder
import fi.mielivihko.app.domain.UserPrefsRepository
import fi.mielivihko.app.util.DateGroup
import fi.mielivihko.app.util.DateGrouper
import fi.mielivihko.app.util.NoteSorting
import fi.mielivihko.app.util.Throwback
import fi.mielivihko.app.util.pickThrowback
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val pinned: List<Note> = emptyList(),
    val sections: List<FeedSection> = emptyList(),
    val doneSection: List<Note> = emptyList(),
    val throwback: Throwback? = null,
    val isEmpty: Boolean = true,
    val activeTag: String? = null,
    val searchQuery: String = "",
    val searchResults: List<Note>? = null,
    val sortOrder: SortOrder = SortOrder.UPDATED_NEWEST,
    val isInitialLoad: Boolean = true,
    val compactMode: Boolean = false,
    val coachmarkSeen: Boolean = false,
    val selectionMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
)

data class FeedSection(
    val group: DateGroup,
    val notes: List<Note>,
)

data class HomeFeed(
    val pinned: List<Note>,
    val sections: List<FeedSection>,
    val doneSection: List<Note>,
)

object HomeFeedBuilder {
    fun build(visibleNotes: List<Note>, sortOrder: SortOrder): HomeFeed {
        val sortedAll = NoteSorting.sort(visibleNotes, sortOrder)
        val openNotes = sortedAll.filterNot { it.done }
        val doneNotes = sortedAll.filter { it.done }

        val pinned = openNotes.filter { it.pinned }
            .sortedBy { it.pinnedOrder ?: Int.MAX_VALUE }
        val unpinned = openNotes.filterNot { it.pinned }

        val groupingTimestamp: (Note) -> Long = when (sortOrder) {
            SortOrder.CREATED_NEWEST, SortOrder.CREATED_OLDEST -> { n -> n.createdAt }
            SortOrder.UPDATED_NEWEST -> { n -> n.updatedAt }
        }

        val sections = unpinned
            .groupBy { DateGrouper.groupOf(groupingTimestamp(it)) }
            .toSortedMap(compareBy { it.ordinal })
            .map { (group, notes) -> FeedSection(group, notes) }

        val doneSorted = doneNotes.sortedByDescending { it.doneAt ?: 0L }

        return HomeFeed(
            pinned = pinned,
            sections = sections,
            doneSection = doneSorted,
        )
    }
}

sealed interface HomeEvent {
    data class Archived(val id: String) : HomeEvent
    data class Pinned(val id: String, val isPinned: Boolean) : HomeEvent
    data class Milestone(val count: Int) : HomeEvent
}

class HomeViewModel(
    private val repo: NoteRepository,
    private val userPrefsRepository: UserPrefsRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _activeTag = MutableStateFlow<String?>(null)
    val activeTag: StateFlow<String?> = _activeTag

    private val _throwbackDismissed = MutableStateFlow(false)
    private val _selectionMode = MutableStateFlow(false)
    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())

    private data class FeedInputs(
        val allActive: List<Note>,
        val query: String,
        val tag: String?,
        val throwbackDismissed: Boolean,
        val prefs: fi.mielivihko.app.domain.UserPreferences,
    )

    private val feedInputs: Flow<FeedInputs> = combine(
        repo.observeActive(),
        _searchQuery,
        _activeTag,
        _throwbackDismissed,
        userPrefsRepository.observe(),
    ) { allActive, query, tag, throwbackDismissed, prefs ->
        FeedInputs(allActive, query, tag, throwbackDismissed, prefs)
    }

    val state: StateFlow<HomeUiState> = combine(
        feedInputs,
        _selectionMode,
        _selectedIds,
    ) { inputs, selectionMode, selectedIds ->
        val allActive = inputs.allActive
        val query = inputs.query
        val tag = inputs.tag
        val throwbackDismissed = inputs.throwbackDismissed
        val prefs = inputs.prefs
        val q = query.trim().lowercase()

        val tagFiltered = if (tag != null) {
            allActive.filter { it.tags.contains(tag) }
        } else {
            allActive
        }

        val searchResults: List<Note>? = if (q.isNotEmpty()) {
            tagFiltered.filter { note ->
                note.body.lowercase().contains(q) ||
                    note.tags.any { it.lowercase().contains(q) } ||
                    note.checklistItems.any { it.text.lowercase().contains(q) }
            }
        } else {
            null
        }

        val visibleNotes = searchResults ?: tagFiltered
        val feed = HomeFeedBuilder.build(visibleNotes, prefs.sortOrder)

        val throwback = if (!throwbackDismissed && q.isEmpty() && tag == null) {
            pickThrowback(allActive)
        } else null

        // Drop selected ids that no longer exist in the visible feed (e.g. after delete).
        val visibleIds = (feed.pinned + feed.sections.flatMap { it.notes } + feed.doneSection)
            .map { it.id }
            .toSet()
        val cleanedSelection = selectedIds.intersect(visibleIds)

        HomeUiState(
            pinned = feed.pinned,
            sections = feed.sections,
            doneSection = feed.doneSection,
            throwback = if (selectionMode) null else throwback,
            isEmpty = visibleNotes.isEmpty(),
            activeTag = tag,
            searchQuery = query,
            searchResults = searchResults,
            sortOrder = prefs.sortOrder,
            isInitialLoad = false,
            compactMode = prefs.compactMode,
            coachmarkSeen = prefs.coachmarkSeen,
            selectionMode = selectionMode,
            selectedIds = cleanedSelection,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(),
    )

    private val _events = Channel<HomeEvent>(capacity = Channel.BUFFERED)
    val events: Flow<HomeEvent> = _events.receiveAsFlow()

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setActiveTag(tag: String?) {
        _activeTag.value = tag
    }

    fun dismissThrowback() {
        _throwbackDismissed.value = true
    }

    fun archive(id: String) {
        viewModelScope.launch {
            repo.archive(id)
            _events.send(HomeEvent.Archived(id))
        }
    }

    fun unarchive(id: String) {
        viewModelScope.launch { repo.unarchive(id) }
    }

    fun togglePin(id: String) {
        viewModelScope.launch {
            val before = repo.getById(id)
            repo.togglePin(id)
            val after = repo.getById(id)
            if (before != null && after != null) {
                _events.send(HomeEvent.Pinned(id, after.pinned))
            }
        }
    }

    fun setColor(id: String, color: NoteColor) {
        viewModelScope.launch { repo.setColor(id, color) }
    }

    fun setDone(id: String, done: Boolean) {
        viewModelScope.launch { repo.setDone(id, done) }
    }

    fun softDelete(id: String) {
        viewModelScope.launch { repo.softDelete(id) }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { userPrefsRepository.setSortOrder(order) }
    }

    fun checkMilestone() {
        viewModelScope.launch {
            val activeCount = repo.observeActive().first().size
            if (activeCount in MILESTONES) {
                val newlyAdded = userPrefsRepository.addMilestone(activeCount)
                if (newlyAdded) {
                    _events.send(HomeEvent.Milestone(activeCount))
                }
            }
        }
    }

    fun markCoachmarkSeen() {
        viewModelScope.launch { userPrefsRepository.markCoachmarkSeen() }
    }

    fun enterSelectionMode(initialId: String? = null) {
        _selectionMode.value = true
        _selectedIds.value = if (initialId != null) setOf(initialId) else emptySet()
    }

    fun toggleSelected(id: String) {
        val current = _selectedIds.value
        _selectedIds.value = if (id in current) current - id else current + id
    }

    fun exitSelectionMode() {
        _selectionMode.value = false
        _selectedIds.value = emptySet()
    }

    fun selectAllVisible() {
        val s = state.value
        val all = (s.pinned + s.sections.flatMap { it.notes } + s.doneSection).map { it.id }.toSet()
        _selectedIds.value = all
    }

    fun archiveSelected() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { repo.archive(it) }
            exitSelectionMode()
        }
    }

    fun softDeleteSelected() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { repo.softDelete(it) }
            exitSelectionMode()
        }
    }

    private companion object {
        val MILESTONES = setOf(1, 10, 50, 100, 500)
    }
}
