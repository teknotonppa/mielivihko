package fi.mielivihko.app.ui.listdetail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.mielivihko.app.R
import fi.mielivihko.app.domain.ChecklistItem
import fi.mielivihko.app.ui.appViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListDetailScreen(
    noteId: String,
    onDismiss: () -> Unit,
    viewModel: ListDetailViewModel = appViewModel(key = "list-$noteId") {
        ListDetailViewModel(it.noteRepository, noteId)
    },
) {
    val note by viewModel.note.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxHeight(),
    ) {
        note?.let {
            ListDetailContent(
                title = it.body,
                items = it.checklistItems,
                onRename = viewModel::renameTitle,
                onAdd = viewModel::addItem,
                onAddSub = viewModel::addSubItem,
                onToggle = viewModel::toggleItem,
                onUpdateItemText = viewModel::updateItemText,
                onDeleteItem = viewModel::deleteItem,
                onClose = onDismiss,
            )
        } ?: Box(modifier = Modifier.fillMaxSize())
    }

    BackHandler(enabled = true) { onDismiss() }
}

@Composable
private fun ListDetailContent(
    title: String,
    items: List<ChecklistItem>,
    onRename: (String) -> Unit,
    onAdd: (String) -> Unit,
    onAddSub: (String, String) -> Unit,
    onToggle: (String) -> Unit,
    onUpdateItemText: (String, String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClose: () -> Unit,
) {
    var titleDraft by rememberSaveable(title) { mutableStateOf(title) }
    var newItemDraft by rememberSaveable { mutableStateOf("") }
    var addingSubFor by rememberSaveable { mutableStateOf<String?>(null) }
    var subItemDraft by rememberSaveable { mutableStateOf("") }
    var editingRowId by rememberSaveable { mutableStateOf<String?>(null) }
    val newItemFocus = remember { FocusRequester() }
    val subItemFocus = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val topLevelItems = items.filter { it.parentId == null }.sortedBy { it.order }
    val childrenByParent = items.filter { it.parentId != null }.groupBy { it.parentId!! }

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
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Done,
                capitalization = KeyboardCapitalization.Sentences,
            ),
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
            topLevelItems.forEach { parent ->
                val children = childrenByParent[parent.id]?.sortedBy { it.order } ?: emptyList()
                item(key = parent.id) {
                    ChecklistRow(
                        item = parent,
                        isEditing = editingRowId == parent.id,
                        onStartEdit = { editingRowId = parent.id },
                        onFinishEdit = { editingRowId = null },
                        childrenCount = children.size,
                        childrenChecked = children.count { it.checked },
                        onToggle = { onToggle(parent.id) },
                        onTextChange = { newText -> onUpdateItemText(parent.id, newText) },
                        onDelete = { onDeleteItem(parent.id) },
                        onLongPress = {
                            addingSubFor = parent.id
                            subItemDraft = ""
                        },
                        indent = false,
                    )
                }

                items(items = children, key = { it.id }) { child ->
                    ChecklistRow(
                        item = child,
                        isEditing = editingRowId == child.id,
                        onStartEdit = { editingRowId = child.id },
                        onFinishEdit = { editingRowId = null },
                        childrenCount = 0,
                        childrenChecked = 0,
                        onToggle = { onToggle(child.id) },
                        onTextChange = { newText -> onUpdateItemText(child.id, newText) },
                        onDelete = { onDeleteItem(child.id) },
                        onLongPress = { /* no nested sub-items */ },
                        indent = true,
                    )
                }

                if (addingSubFor == parent.id) {
                    item(key = "sub-input-${parent.id}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 32.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(end = 12.dp),
                            )
                            BasicTextField(
                                value = subItemDraft,
                                onValueChange = { subItemDraft = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(subItemFocus),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onBackground,
                                ),
                                singleLine = true,
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(
                                    imeAction = ImeAction.Done,
                                    capitalization = KeyboardCapitalization.Sentences,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (subItemDraft.isNotBlank()) {
                                            onAddSub(parent.id, subItemDraft)
                                            subItemDraft = ""
                                            subItemFocus.requestFocus()
                                            keyboardController?.show()
                                        } else {
                                            addingSubFor = null
                                        }
                                    },
                                ),
                                decorationBox = { inner ->
                                    if (subItemDraft.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.list_detail_add_sub_placeholder),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    inner()
                                },
                            )
                            IconButton(
                                onClick = {
                                    addingSubFor = null
                                    subItemDraft = ""
                                },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.list_detail_delete),
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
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
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    capitalization = KeyboardCapitalization.Sentences,
                ),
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

    LaunchedEffect(addingSubFor) {
        if (addingSubFor != null) {
            kotlinx.coroutines.delay(80)
            subItemFocus.requestFocus()
            keyboardController?.show()
        }
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120)
        if (addingSubFor == null) {
            newItemFocus.requestFocus()
            keyboardController?.show()
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ChecklistRow(
    item: ChecklistItem,
    isEditing: Boolean,
    onStartEdit: () -> Unit,
    onFinishEdit: () -> Unit,
    childrenCount: Int,
    childrenChecked: Int,
    onToggle: () -> Unit,
    onTextChange: (String) -> Unit,
    onDelete: () -> Unit,
    onLongPress: () -> Unit,
    indent: Boolean,
) {
    val haptic = LocalHapticFeedback.current
    var draft by rememberSaveable(item.id) { mutableStateOf(item.text) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indent) 32.dp else 0.dp)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                },
            )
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
            val bulletSize = if (indent) 20.dp else 22.dp
            if (item.checked) {
                Box(
                    modifier = Modifier
                        .size(bulletSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(bulletSize - 8.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(bulletSize),
                )
            }
        }

        if (isEditing) {
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            BasicTextField(
                value = draft,
                onValueChange = {
                    draft = it
                    onTextChange(it)
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
                    .focusRequester(focusRequester),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                    color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    capitalization = KeyboardCapitalization.Sentences,
                ),
                keyboardActions = KeyboardActions(onDone = { onFinishEdit() }),
            )
        } else {
            Text(
                text = item.text.ifEmpty { " " },
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                    color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggle()
                    }
                    .padding(vertical = 4.dp),
            )
        }

        if (childrenCount > 0) {
            Text(
                text = "$childrenChecked / $childrenCount",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp),
            )
        }

        if (!isEditing) {
            if (item.checked) {
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.list_detail_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                IconButton(
                    onClick = onStartEdit,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Muokkaa",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
