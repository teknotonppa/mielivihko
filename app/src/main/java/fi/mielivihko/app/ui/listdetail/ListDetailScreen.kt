package fi.mielivihko.app.ui.listdetail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.mielivihko.app.R
import fi.mielivihko.app.domain.ChecklistItem
import fi.mielivihko.app.ui.appViewModel

@Composable
fun ListDetailScreen(
    noteId: String,
    onDismiss: () -> Unit,
    viewModel: ListDetailViewModel = appViewModel { ListDetailViewModel(it.noteRepository, noteId) },
) {
    val note by viewModel.note.collectAsStateWithLifecycle()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars),
            color = MaterialTheme.colorScheme.background,
        ) {
            note?.let {
                ListDetailContent(
                    title = it.body,
                    items = it.checklistItems,
                    onRename = viewModel::renameTitle,
                    onAdd = viewModel::addItem,
                    onToggle = viewModel::toggleItem,
                    onUpdateItemText = viewModel::updateItemText,
                    onDeleteItem = viewModel::deleteItem,
                    onClose = onDismiss,
                )
            } ?: Box(modifier = Modifier.fillMaxSize())
        }
    }

    BackHandler(enabled = true) { onDismiss() }
}

@Composable
private fun ListDetailContent(
    title: String,
    items: List<ChecklistItem>,
    onRename: (String) -> Unit,
    onAdd: (String) -> Unit,
    onToggle: (String) -> Unit,
    onUpdateItemText: (String, String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClose: () -> Unit,
) {
    var titleDraft by rememberSaveable(title) { mutableStateOf(title) }
    var newItemDraft by rememberSaveable { mutableStateOf("") }
    val newItemFocus = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                if (titleDraft != title && titleDraft.isNotBlank()) onRename(titleDraft)
                onClose()
            }) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cta_back),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        BasicTextField(
            value = titleDraft,
            onValueChange = { titleDraft = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            textStyle = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
            ),
            singleLine = true,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (titleDraft.isNotBlank() && titleDraft != title) onRename(titleDraft)
                },
            ),
        )

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(items = items, key = { it.id }) { item ->
                ChecklistRow(
                    item = item,
                    onToggle = { onToggle(item.id) },
                    onTextChange = { newText -> onUpdateItemText(item.id, newText) },
                    onDelete = { onDeleteItem(item.id) },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckBoxOutlineBlank,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .size(20.dp)
                    .padding(end = 12.dp),
            )
            BasicTextField(
                value = newItemDraft,
                onValueChange = { newItemDraft = it },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(newItemFocus),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                singleLine = true,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (newItemDraft.isNotBlank()) {
                            onAdd(newItemDraft)
                            newItemDraft = ""
                            newItemFocus.requestFocus()
                            keyboardController?.show()
                        }
                    },
                ),
                decorationBox = { inner ->
                    if (newItemDraft.isEmpty()) {
                        Text(
                            text = stringResource(R.string.list_detail_add_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                },
            )
        }
    }

    LaunchedEffect(items.size) {
        if (items.isEmpty()) {
            newItemFocus.requestFocus()
            keyboardController?.show()
        }
    }
}

@Composable
private fun ChecklistRow(
    item: ChecklistItem,
    onToggle: () -> Unit,
    onTextChange: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var draft by rememberSaveable(item.id) { mutableStateOf(item.text) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            },
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = if (item.checked) {
                    Icons.Rounded.CheckBox
                } else {
                    Icons.Rounded.CheckBoxOutlineBlank
                },
                contentDescription = null,
                tint = if (item.checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                modifier = Modifier.size(22.dp),
            )
        }

        BasicTextField(
            value = draft,
            onValueChange = {
                draft = it
                onTextChange(it)
            },
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                color = if (item.checked) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { /* commit on focus loss */ }),
        )

        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.list_detail_delete),
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
