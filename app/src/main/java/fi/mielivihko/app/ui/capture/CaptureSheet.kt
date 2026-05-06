package fi.mielivihko.app.ui.capture

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fi.mielivihko.app.R
import fi.mielivihko.app.ui.appViewModel
import fi.mielivihko.app.util.BulletContinuation
import fi.mielivihko.app.util.CaptureDetector
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureSheet(
    onDismiss: () -> Unit,
    viewModel: CaptureViewModel = appViewModel { CaptureViewModel(it.noteRepository) },
) {
    var bodyText by rememberSaveable { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var burstKey by remember { mutableIntStateOf(0) }

    val saveCurrent: () -> Boolean = save@{
        when (val detected = CaptureDetector.detect(bodyText)) {
            CaptureDetector.Detected.Empty -> false
            is CaptureDetector.Detected.Text -> {
                viewModel.saveText(detected.body)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                true
            }
            is CaptureDetector.Detected.List -> {
                viewModel.saveList(detected.title, detected.items)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                true
            }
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
            bodyText = ""
            burstKey += 1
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
            bodyText = bodyText,
            onBodyChange = { bodyText = it },
            isContentEmpty = CaptureDetector.detect(bodyText) is CaptureDetector.Detected.Empty,
            burstKey = burstKey,
            onCancel = cancelAndDismiss,
            onSaveAndContinue = saveAndContinue,
            onSaveAndDismiss = saveAndDismiss,
        )
    }
}

@Composable
private fun CaptureContent(
    bodyText: String,
    onBodyChange: (String) -> Unit,
    isContentEmpty: Boolean,
    burstKey: Int,
    onCancel: () -> Unit,
    onSaveAndContinue: () -> Unit,
    onSaveAndDismiss: () -> Unit,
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
            dateLabel = dateLabel,
            onCancel = onCancel,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            CaptureBody(
                text = bodyText,
                onTextChange = onBodyChange,
            )
            CheckBurst(burstKey = burstKey)
        }

        CaptureImeToolbar(
            isContentEmpty = isContentEmpty,
            onListToggle = {
                // List-toggle inserts "- " at start of current line. Cursor handled inside body via state hoist.
                // Implemented by transforming the bodyText: find a "natural" insert point (start of last line if cursor unknown).
                onBodyChange(toggleListPrefixOnLastLine(bodyText))
            },
            onSaveAndContinue = onSaveAndContinue,
            onSaveAndDismiss = onSaveAndDismiss,
        )
    }
}

@Composable
private fun CaptureHeader(
    dateLabel: String,
    onCancel: () -> Unit,
) {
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
            modifier = Modifier.padding(end = 12.dp),
        )
    }
}

@Composable
private fun CaptureBody(
    text: String,
    onTextChange: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var fieldValue by remember(Unit) {
        mutableStateOf(TextFieldValue(text = text, selection = TextRange(text.length)))
    }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    // Push externally-driven text changes (e.g. clear after save, list-toggle insert) into fieldValue.
    // Cursor goes to end since the change came from a button, not typing.
    LaunchedEffect(text) {
        if (text != fieldValue.text) {
            fieldValue = TextFieldValue(text = text, selection = TextRange(text.length))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        BasicTextField(
            value = fieldValue,
            onValueChange = { newValue ->
                val adjusted = BulletContinuation.apply(fieldValue, newValue)
                fieldValue = adjusted
                if (adjusted.text != text) onTextChange(adjusted.text)
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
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
                    Column {
                        Text(
                            text = stringResource(R.string.capture_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.capture_hint_list_syntax),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
                inner()
            },
        )
    }
}

@Composable
private fun CaptureImeToolbar(
    isContentEmpty: Boolean,
    onListToggle: () -> Unit,
    onSaveAndContinue: () -> Unit,
    onSaveAndDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onListToggle) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                    contentDescription = stringResource(R.string.capture_toolbar_list),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.weight(1f))

            IconButton(
                onClick = onSaveAndContinue,
                enabled = !isContentEmpty,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddCircle,
                    contentDescription = stringResource(R.string.capture_toolbar_add_another),
                    tint = if (isContentEmpty) {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }

            IconButton(
                onClick = onSaveAndDismiss,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.capture_toolbar_done),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun CheckBurst(burstKey: Int) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(burstKey) {
        if (burstKey == 0) return@LaunchedEffect
        visible = true
        delay(420)
        visible = false
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.6f, animationSpec = tween(180)),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 1.1f, animationSpec = tween(180)),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp),
                )
            }
        }
    }
}

/**
 * Toggle bullet prefix on the last (or only) line. Used by the `📋` toolbar button.
 *
 * Heuristic: operate on the current focus line — but since the cursor isn't hoisted to
 * this level, we operate on the LAST line (where the user is most likely typing). If
 * the last line already has a bullet marker, strip it; otherwise prepend "- ".
 */
internal fun toggleListPrefixOnLastLine(text: String): String {
    val lastNewline = text.lastIndexOf('\n')
    val lineStart = if (lastNewline == -1) 0 else lastNewline + 1
    val before = text.substring(0, lineStart)
    val line = text.substring(lineStart)

    val bulletMatch = Regex("^(\\s*)([-*•]|\\d+\\.)\\s+").find(line)
    return if (bulletMatch != null) {
        before + line.substring(bulletMatch.value.length)
    } else {
        before + "- " + line
    }
}
