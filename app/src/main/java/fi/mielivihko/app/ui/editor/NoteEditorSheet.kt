package fi.mielivihko.app.ui.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.ui.appViewModel
import fi.mielivihko.app.ui.components.NoteActionSheet
import fi.mielivihko.app.util.BulletContinuation
import fi.mielivihko.app.util.RelativeTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorSheet(
    noteId: String,
    onDismiss: () -> Unit,
    viewModel: NoteEditorViewModel = appViewModel { NoteEditorViewModel(it.noteRepository) },
) {
    val state by viewModel.state.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var pendingDelete by rememberSaveable { mutableStateOf(false) }
    var actionSheetOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(noteId) { viewModel.load(noteId) }

    val handleClose: () -> Unit = {
        scope.launch {
            when (viewModel.saveOrDelete()) {
                is SaveResult.NeedsConfirmDelete -> pendingDelete = true
                SaveResult.Saved, SaveResult.NoChange -> {
                    sheetState.hide()
                    onDismiss()
                }
            }
        }
    }

    if (pendingDelete) {
        AlertDialog(
            onDismissRequest = { pendingDelete = false },
            title = { Text("Poista muistio?") },
            text = { Text("Tyhjensit muistion sisällön. Haluatko poistaa sen?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = false
                    scope.launch {
                        viewModel.confirmDelete()
                        sheetState.hide()
                        onDismiss()
                    }
                }) { Text("Poista") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = false }) { Text("Peruuta") }
            },
        )
    }

    if (actionSheetOpen) {
        state.original?.let { original ->
            NoteActionSheet(
                note = original,
                onDismiss = { actionSheetOpen = false },
                onTogglePin = { scope.launch { viewModel.togglePin() } },
                onColorPick = { color -> scope.launch { viewModel.setColor(color) } },
                onSetDone = { newDone ->
                    scope.launch {
                        viewModel.setDone(newDone)
                        sheetState.hide()
                        onDismiss()
                    }
                },
                onShare = {
                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, formatForShare(original, state.body))
                    }
                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Jaa muistio"))
                },
                onArchive = {
                    scope.launch {
                        viewModel.archiveCurrent()
                        sheetState.hide()
                        onDismiss()
                    }
                },
                onDelete = {
                    scope.launch {
                        viewModel.softDeleteCurrent()
                        sheetState.hide()
                        onDismiss()
                    }
                },
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = handleClose,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxHeight(),
    ) {
        EditorContent(
            state = state,
            onBodyChange = viewModel::onBodyChange,
            onClose = handleClose,
            onMoreActions = { actionSheetOpen = true },
        )
    }
}

@Composable
private fun EditorContent(
    state: NoteEditorUiState,
    onBodyChange: (String) -> Unit,
    onClose: () -> Unit,
    onMoreActions: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Local TextFieldValue mirrors VM body but lets us seed selection (cursor at end).
    var fieldValue by remember(state.isLoaded) {
        mutableStateOf(TextFieldValue(text = state.body, selection = TextRange(state.body.length)))
    }

    LaunchedEffect(state.isLoaded) {
        if (state.isLoaded) {
            delay(100)
            runCatching {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Sulje")
            }
            Spacer(Modifier.weight(1f))
            state.original?.let { original ->
                val createdLabel = RelativeTime.format(original.createdAt)
                val edited = original.updatedAt - original.createdAt > 60_000
                Text(
                    text = if (edited) "$createdLabel · muokattu ${RelativeTime.format(original.updatedAt)}" else createdLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp),
                )
                IconButton(onClick = onMoreActions) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Toiminnot")
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            BasicTextField(
                value = fieldValue,
                onValueChange = { newValue ->
                    val adjusted = BulletContinuation.apply(fieldValue, newValue)
                    fieldValue = adjusted
                    if (adjusted.text != state.body) onBodyChange(adjusted.text)
                },
                modifier = Modifier.fillMaxSize().focusRequester(focusRequester),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences,
                ),
            )
        }
    }
}

private fun formatForShare(note: Note, currentBody: String): String = buildString {
    if (currentBody.isNotBlank()) appendLine(currentBody)
    if (note.checklistItems.isNotEmpty()) {
        if (currentBody.isNotBlank()) appendLine()
        note.checklistItems.forEach { item ->
            val mark = if (item.checked) "[x]" else "[ ]"
            appendLine("$mark ${item.text}")
        }
    }
}.trimEnd()
