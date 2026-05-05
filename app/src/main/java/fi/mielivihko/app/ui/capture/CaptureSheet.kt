package fi.mielivihko.app.ui.capture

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
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fi.mielivihko.app.R
import fi.mielivihko.app.ui.appViewModel
import fi.mielivihko.app.util.BulletContinuation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class CaptureMode { TEXT, LIST }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureSheet(
    onDismiss: () -> Unit,
    viewModel: CaptureViewModel = appViewModel { CaptureViewModel(it.noteRepository) },
) {
    var mode by rememberSaveable { mutableStateOf(CaptureMode.TEXT) }
    var body by rememberSaveable { mutableStateOf("") }
    var listTitle by rememberSaveable { mutableStateOf("") }
    val listItems = remember { mutableStateListOf<String>() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val saveCurrent: () -> Boolean = {
        when (mode) {
            CaptureMode.TEXT -> if (body.isNotBlank()) {
                viewModel.saveText(body)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                true
            } else false
            CaptureMode.LIST -> if (listTitle.isNotBlank() || listItems.isNotEmpty()) {
                viewModel.saveList(listTitle, listItems.toList())
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                true
            } else false
        }
    }

    val saveAndDismiss: () -> Unit = {
        saveCurrent()
        scope.launch {
            sheetState.hide()
            onDismiss()
        }
    }

    val saveAndContinue: () -> Unit = {
        if (saveCurrent()) {
            // Reset capture state for the next entry, stay in sheet.
            body = ""
            listTitle = ""
            listItems.clear()
        }
    }

    val cancelAndDismiss: () -> Unit = {
        scope.launch {
            sheetState.hide()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = saveAndDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxHeight(),
    ) {
        CaptureContent(
            mode = mode,
            onModeChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                mode = it
            },
            body = body,
            onBodyChange = { body = it },
            listTitle = listTitle,
            onListTitleChange = { listTitle = it },
            listItems = listItems,
            onAddItem = { text ->
                val cleaned = text.trim()
                if (cleaned.isNotEmpty()) {
                    listItems.add(cleaned)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
            onCancel = cancelAndDismiss,
            onSave = saveAndDismiss,
            onAddAnother = saveAndContinue,
        )
    }
}

@Composable
private fun CaptureContent(
    mode: CaptureMode,
    onModeChange: (CaptureMode) -> Unit,
    body: String,
    onBodyChange: (String) -> Unit,
    listTitle: String,
    onListTitleChange: (String) -> Unit,
    listItems: List<String>,
    onAddItem: (String) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onAddAnother: () -> Unit,
) {
    val dateLabel = remember {
        SimpleDateFormat("d.M.yyyy HH:mm", Locale.getDefault()).format(Date())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 8.dp),
    ) {
        CaptureHeader(
            mode = mode,
            onModeChange = onModeChange,
            dateLabel = dateLabel,
            onCancel = onCancel,
            onSave = onSave,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when (mode) {
                CaptureMode.TEXT -> TextModeBody(
                    body = body,
                    onBodyChange = onBodyChange,
                )
                CaptureMode.LIST -> ListModeBody(
                    title = listTitle,
                    onTitleChange = onListTitleChange,
                    items = listItems,
                    onAddItem = onAddItem,
                )
            }
        }

        CaptureFooter(onAddAnother = onAddAnother)
    }
}

@Composable
private fun CaptureFooter(onAddAnother: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onAddAnother,
            modifier = Modifier.height(48.dp),
        ) {
            Text(
                text = stringResource(R.string.cta_add_another),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CaptureHeader(
    mode: CaptureMode,
    onModeChange: (CaptureMode) -> Unit,
    dateLabel: String,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCancel) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cta_discard),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp),
            )

            TextButton(onClick = onSave) {
                Text(
                    text = stringResource(R.string.cta_save),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        ModeSegmented(
            mode = mode,
            onModeChange = onModeChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeSegmented(
    mode: CaptureMode,
    onModeChange: (CaptureMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        SegmentedButton(
            selected = mode == CaptureMode.TEXT,
            onClick = { if (mode != CaptureMode.TEXT) onModeChange(CaptureMode.TEXT) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            icon = {},
        ) {
            Text(stringResource(R.string.capture_mode_text))
        }
        SegmentedButton(
            selected = mode == CaptureMode.LIST,
            onClick = { if (mode != CaptureMode.LIST) onModeChange(CaptureMode.LIST) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            icon = {},
        ) {
            Text(stringResource(R.string.capture_mode_list))
        }
    }
}

@Composable
private fun TextModeBody(
    body: String,
    onBodyChange: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(text = body, selection = TextRange(body.length)))
    }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        BasicTextField(
            value = fieldValue,
            onValueChange = { newValue ->
                val adjusted = BulletContinuation.apply(fieldValue, newValue)
                fieldValue = adjusted
                if (adjusted.text != body) onBodyChange(adjusted.text)
            },
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester),
            textStyle = LocalTextStyle.current.merge(
                MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            decorationBox = { inner ->
                if (fieldValue.text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.capture_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            },
        )
    }
}

@Composable
private fun ListModeBody(
    title: String,
    onTitleChange: (String) -> Unit,
    items: List<String>,
    onAddItem: (String) -> Unit,
) {
    val titleFocus = remember { FocusRequester() }
    val itemFocus = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var draftItem by rememberSaveable { mutableStateOf("") }
    var titleConfirmed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!titleConfirmed) {
            delay(150)
            runCatching {
                titleFocus.requestFocus()
                keyboardController?.show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
    ) {
        BasicTextField(
            value = title,
            onValueChange = onTitleChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(titleFocus)
                .padding(vertical = 12.dp),
            textStyle = MaterialTheme.typography.headlineMedium.copy(
                color = MaterialTheme.colorScheme.onBackground,
            ),
            singleLine = true,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Next,
                capitalization = KeyboardCapitalization.Sentences,
            ),
            keyboardActions = KeyboardActions(
                onNext = {
                    titleConfirmed = true
                    itemFocus.requestFocus()
                },
            ),
            decorationBox = { inner ->
                if (title.isEmpty()) {
                    Text(
                        text = stringResource(R.string.capture_list_title_placeholder),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            },
        )

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(items = items) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(end = 8.dp),
                    )
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = draftItem,
                onValueChange = { draftItem = it },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(itemFocus),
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
                        if (draftItem.isNotBlank()) {
                            onAddItem(draftItem)
                            draftItem = ""
                            itemFocus.requestFocus()
                        }
                    },
                ),
                decorationBox = { inner ->
                    if (draftItem.isEmpty()) {
                        Text(
                            text = stringResource(R.string.capture_list_add_item),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                },
            )
        }
    }
}
