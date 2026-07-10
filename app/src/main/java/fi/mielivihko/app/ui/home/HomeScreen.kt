package fi.mielivihko.app.ui.home

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.mielivihko.app.R
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteType
import fi.mielivihko.app.ui.appViewModel
import fi.mielivihko.app.ui.components.BottomCaptureBar
import fi.mielivihko.app.ui.components.CoachmarkOverlay
import fi.mielivihko.app.ui.components.ConfettiOverlay
import fi.mielivihko.app.ui.components.EmptyStateHero
import fi.mielivihko.app.ui.components.NoteActionSheet
import fi.mielivihko.app.ui.components.NoteCard
import fi.mielivihko.app.ui.components.NoteRow
import fi.mielivihko.app.ui.components.SkeletonNoteCard
import fi.mielivihko.app.ui.components.SortBottomSheet
import fi.mielivihko.app.ui.components.SwipeActions
import fi.mielivihko.app.ui.components.ThrowbackCard
import fi.mielivihko.app.ui.editor.NoteEditorSheet
import fi.mielivihko.app.ui.theme.MielivihkoColors
import fi.mielivihko.app.util.DateGroup
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCaptureClick: () -> Unit,
    onChecklistOpen: (Note) -> Unit = {},
    onSettingsClick: () -> Unit = {},
    viewModel: HomeViewModel = appViewModel { HomeViewModel(it.noteRepository, it.userPrefsRepository) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val isScrolled = listState.firstVisibleItemScrollOffset > 4 ||
        listState.firstVisibleItemIndex > 0

    val archivedLabel = stringResource(R.string.snackbar_archived)
    val undoLabel = stringResource(R.string.snackbar_undo)
    var actionSheetNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    var sortSheetOpen by rememberSaveable { mutableStateOf(false) }
    // Plain remember (not rememberSaveable): if the device rotates mid-confetti, the
    // 1.2s animation won't replay — that's fine, snackbar already shown the milestone.
    var milestoneVisible by remember { mutableStateOf(false) }

    var confirmDeleteSelected by rememberSaveable { mutableStateOf(false) }

    val onNoteClick: (Note) -> Unit = { note ->
        if (state.selectionMode) {
            viewModel.toggleSelected(note.id)
        } else if (note.type == NoteType.CHECKLIST) {
            onChecklistOpen(note)
        } else {
            editorNoteId = note.id
        }
    }
    val onLongClickNote: (Note) -> Unit = { note ->
        if (state.selectionMode) {
            viewModel.toggleSelected(note.id)
        } else {
            actionSheetNoteId = note.id
        }
    }

    BackHandler(enabled = state.selectionMode) {
        viewModel.exitSelectionMode()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.Archived -> {
                    val result = snackbarHostState.showSnackbar(
                        message = archivedLabel,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Long,
                        withDismissAction = false,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.unarchive(event.id)
                    }
                }
                is HomeEvent.Pinned -> Unit
                is HomeEvent.Milestone -> {
                    milestoneVisible = true
                    snackbarHostState.showSnackbar("🎉 ${event.count} muistiota tallessa!")
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                if (state.selectionMode) {
                    SelectActionBar(
                        count = state.selectedIds.size,
                        onCancel = { viewModel.exitSelectionMode() },
                        onSelectAll = { viewModel.selectAllVisible() },
                        onArchive = {
                            viewModel.archiveSelected()
                        },
                        onDelete = { confirmDeleteSelected = true },
                    )
                } else {
                    HomeTopBar(
                        searchQuery = state.searchQuery,
                        onSearchChange = viewModel::setSearchQuery,
                        activeTag = state.activeTag,
                        onClearTag = { viewModel.setActiveTag(null) },
                        isScrolled = isScrolled,
                        onSortClick = { sortSheetOpen = true },
                        onSelectClick = { viewModel.enterSelectionMode() },
                        onSettingsClick = onSettingsClick,
                    )
                }
            },
            contentWindowInsets = WindowInsets.systemBars,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        actionColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    )
                }
            },
            bottomBar = {
                if (!state.selectionMode) {
                    BottomCaptureBar(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.markCoachmarkSeen()
                        onCaptureClick()
                    })
                }
            },
        ) { padding ->
            when {
                state.searchResults != null && state.searchResults!!.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.search_no_results),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                state.isInitialLoad -> {
                    var showSkeleton by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(120)
                        showSkeleton = true
                    }
                    if (showSkeleton) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Spacer(Modifier.height(8.dp))
                            repeat(4) { SkeletonNoteCard() }
                        }
                    }
                }
                state.isEmpty -> EmptyStateHero(modifier = Modifier.padding(padding))
                else -> Feed(
                    pinned = state.pinned,
                    sections = state.sections,
                    doneSection = state.doneSection,
                    throwback = state.throwback,
                    contentPadding = padding,
                    listState = listState,
                    compact = state.compactMode,
                    selectionMode = state.selectionMode,
                    selectedIds = state.selectedIds,
                    onArchive = viewModel::archive,
                    onTogglePin = viewModel::togglePin,
                    onSoftDelete = viewModel::softDelete,
                    onNoteClick = onNoteClick,
                    onLongClick = onLongClickNote,
                    onThrowbackDismiss = viewModel::dismissThrowback,
                    onChecklistOpen = onChecklistOpen,
                    onTextEditorOpen = { editorNoteId = it.id },
                )
            }
        }
        CoachmarkOverlay(
            visible = state.isEmpty && !state.coachmarkSeen,
            onDismiss = { viewModel.markCoachmarkSeen() },
        )
        ConfettiOverlay(
            visible = milestoneVisible,
            onFinished = { milestoneVisible = false },
        )
    }

    actionSheetNoteId?.let { id ->
        val note = (state.pinned + state.sections.flatMap { it.notes } + state.doneSection)
            .firstOrNull { it.id == id }
        if (note != null) {
            NoteActionSheet(
                note = note,
                onDismiss = { actionSheetNoteId = null },
                onTogglePin = { viewModel.togglePin(note.id) },
                onColorPick = { color -> viewModel.setColor(note.id, color) },
                onSetDone = { newDone -> viewModel.setDone(note.id, newDone) },
                onShare = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, formatForShare(note))
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Jaa muistio"))
                },
                onArchive = { viewModel.archive(note.id) },
                onDelete = { viewModel.softDelete(note.id) },
                onStartMultiSelect = { viewModel.enterSelectionMode(note.id) },
            )
        } else {
            // Note no longer in list (deleted/archived) — clear sheet
            actionSheetNoteId = null
        }
    }

    editorNoteId?.let { id ->
        NoteEditorSheet(
            noteId = id,
            onDismiss = { editorNoteId = null },
        )
    }

    if (sortSheetOpen) {
        SortBottomSheet(
            current = state.sortOrder,
            onSelect = { order ->
                viewModel.setSortOrder(order)
                sortSheetOpen = false
            },
            onDismiss = { sortSheetOpen = false },
        )
    }

    if (confirmDeleteSelected) {
        val count = state.selectedIds.size
        AlertDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            title = { Text(stringResource(R.string.confirm_delete_selected_title)) },
            text = { Text(stringResource(R.string.confirm_delete_selected_message, count)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.softDeleteSelected()
                    confirmDeleteSelected = false
                }) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSelected = false }) {
                    Text(stringResource(R.string.cta_cancel))
                }
            },
        )
    }
}

@Composable
private fun SelectActionBar(
    count: Int,
    onCancel: () -> Unit,
    onSelectAll: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    val enabled = count > 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCancel) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cta_cancel),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.size(8.dp))
        Text(
            text = if (count == 0) stringResource(R.string.select_pick_notes)
            else stringResource(R.string.select_count, count),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onSelectAll) {
            Icon(
                imageVector = Icons.Rounded.DoneAll,
                contentDescription = stringResource(R.string.cta_select_all),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onArchive, enabled = enabled) {
            Icon(
                imageVector = Icons.Rounded.Archive,
                contentDescription = stringResource(R.string.action_archive),
                tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            )
        }
        IconButton(onClick = onDelete, enabled = enabled) {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = stringResource(R.string.action_delete),
                tint = if (enabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    activeTag: String?,
    onClearTag: () -> Unit,
    isScrolled: Boolean,
    onSortClick: () -> Unit,
    onSelectClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val topBarBg = if (isScrolled) {
        if (isDark) MielivihkoColors.ScrimBlurDark else MielivihkoColors.ScrimBlurLight
    } else MaterialTheme.colorScheme.background
    val searchFocus = remember { FocusRequester() }
    var searchFieldEnabled by remember { mutableStateOf(false) }

    // Enable focus only when user taps the search area. Auto-disable when query is cleared.
    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotEmpty()) {
            searchFieldEnabled = true
            delay(200)
            searchFocus.requestFocus()
        } else {
            searchFieldEnabled = false
            searchFocus.freeFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(topBarBg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                )
                .clickable(onClick = {
                    searchFieldEnabled = true
                    searchFocus.requestFocus()
                })
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.size(12.dp))
            BasicTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(searchFocus)
                    .focusProperties { canFocus = searchFieldEnabled },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                singleLine = true,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                decorationBox = { inner ->
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                },
            )
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchChange("") },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.filter_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.size(4.dp))
            IconButton(
                onClick = onSortClick,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = "Järjestys",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onSelectClick,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DoneAll,
                    contentDescription = stringResource(R.string.cta_select_multiple),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Asetukset",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = activeTag != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            if (activeTag != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable(onClick = onClearTag)
                            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "#$activeTag",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.size(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.filter_clear),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Feed(
    pinned: List<Note>,
    sections: List<FeedSection>,
    doneSection: List<Note>,
    throwback: fi.mielivihko.app.util.Throwback?,
    contentPadding: PaddingValues,
    listState: LazyListState,
    compact: Boolean,
    selectionMode: Boolean,
    selectedIds: Set<String>,
    onArchive: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onSoftDelete: (String) -> Unit,
    onNoteClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    onThrowbackDismiss: () -> Unit,
    onChecklistOpen: (Note) -> Unit,
    onTextEditorOpen: (Note) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        if (throwback != null) {
            item(key = "throwback-${throwback.note.id}") {
                ThrowbackCard(
                    throwback = throwback,
                    onDismiss = onThrowbackDismiss,
                    onClick = { onNoteClick(throwback.note) },
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .animateItem(),
                )
            }
        }

        if (pinned.isNotEmpty()) {
            stickyHeader(key = "header-pinned") {
                FeedHeader(text = stringResource(R.string.pinned_section))
            }
            items(items = pinned, key = { "pin-${it.id}" }) { note ->
                NoteRowItem(
                    note = note,
                    compact = compact,
                    selectionMode = selectionMode,
                    selected = note.id in selectedIds,
                    onArchive = onArchive,
                    onTogglePin = onTogglePin,
                    onRowClick = onNoteClick,
                    onTrailingClick = trailingClickHandler(
                        note = note,
                        onSoftDelete = onSoftDelete,
                        onChecklistOpen = onChecklistOpen,
                        onTextEditorOpen = onTextEditorOpen,
                    ),
                    onLongClick = onLongClick,
                    modifier = Modifier.animateItem(),
                )
            }
        }

        sections.forEach { section ->
            stickyHeader(key = "header-${section.group.name}") {
                FeedHeader(text = labelFor(section.group))
            }
            items(items = section.notes, key = { it.id }) { note ->
                NoteRowItem(
                    note = note,
                    compact = compact,
                    selectionMode = selectionMode,
                    selected = note.id in selectedIds,
                    onArchive = onArchive,
                    onTogglePin = onTogglePin,
                    onRowClick = onNoteClick,
                    onTrailingClick = trailingClickHandler(
                        note = note,
                        onSoftDelete = onSoftDelete,
                        onChecklistOpen = onChecklistOpen,
                        onTextEditorOpen = onTextEditorOpen,
                    ),
                    onLongClick = onLongClick,
                    modifier = Modifier.animateItem(),
                )
            }
        }

        if (doneSection.isNotEmpty()) {
            stickyHeader(key = "header-done") {
                FeedHeader(text = stringResource(R.string.section_done))
            }
            items(items = doneSection, key = { it.id }) { note ->
                NoteRowItem(
                    note = note,
                    compact = compact,
                    selectionMode = selectionMode,
                    selected = note.id in selectedIds,
                    onArchive = onArchive,
                    onTogglePin = onTogglePin,
                    onRowClick = onNoteClick,
                    onTrailingClick = trailingClickHandler(
                        note = note,
                        onSoftDelete = onSoftDelete,
                        onChecklistOpen = onChecklistOpen,
                        onTextEditorOpen = onTextEditorOpen,
                    ),
                    onLongClick = onLongClick,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

private fun trailingClickHandler(
    note: Note,
    onSoftDelete: (String) -> Unit,
    onChecklistOpen: (Note) -> Unit,
    onTextEditorOpen: (Note) -> Unit,
): (Note) -> Unit = { _ ->
    when {
        note.type == NoteType.CHECKLIST -> onChecklistOpen(note)
        else -> onTextEditorOpen(note)
    }
}

@Composable
private fun FeedHeader(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 12.dp, bottom = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NoteRowItem(
    note: Note,
    compact: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onArchive: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onRowClick: (Note) -> Unit,
    onTrailingClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (selectionMode) {
        NoteRow(
            note = note,
            compact = compact,
            onRowClick = onRowClick,
            onTrailingClick = onTrailingClick,
            onLongClick = onLongClick,
            modifier = modifier,
            selectionMode = true,
            selected = selected,
        )
    } else {
        SwipeActions(
            onArchive = { onArchive(note.id) },
            onTogglePin = { onTogglePin(note.id) },
            isPinned = note.pinned,
            modifier = modifier,
        ) {
            NoteRow(
                note = note,
                compact = compact,
                onRowClick = onRowClick,
                onTrailingClick = onTrailingClick,
                onLongClick = onLongClick,
            )
        }
    }
}

@Composable
private fun labelFor(group: DateGroup): String = when (group) {
    DateGroup.TODAY -> stringResource(R.string.group_today)
    DateGroup.YESTERDAY -> stringResource(R.string.group_yesterday)
    DateGroup.THIS_WEEK -> stringResource(R.string.group_this_week)
    DateGroup.EARLIER -> stringResource(R.string.group_earlier)
}

private fun formatForShare(note: Note): String = buildString {
    if (note.body.isNotBlank()) appendLine(note.body)
    if (note.checklistItems.isNotEmpty()) {
        if (note.body.isNotBlank()) appendLine()
        note.checklistItems.forEach { item ->
            val mark = if (item.checked) "[x]" else "[ ]"
            appendLine("$mark ${item.text}")
        }
    }
}.trimEnd()
