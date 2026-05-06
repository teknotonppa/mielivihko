package fi.mielivihko.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fi.mielivihko.app.R
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteColor
import fi.mielivihko.app.domain.NoteType
import fi.mielivihko.app.ui.theme.MielivihkoColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteActionSheet(
    note: Note,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onColorPick: (NoteColor) -> Unit,
    onSetDone: (Boolean) -> Unit,
    onShare: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onStartMultiSelect: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Text(
                text = note.body.take(40).ifBlank { "Muistio" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 8.dp),
            )

            if (note.type == NoteType.TEXT) {
                ActionRow(
                    icon = if (note.done) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.CheckCircle,
                    label = stringResource(
                        if (note.done) R.string.action_mark_open else R.string.action_mark_done,
                    ),
                    onClick = { onSetDone(!note.done); onDismiss() },
                )
            }

            ActionRow(
                icon = Icons.Rounded.PushPin,
                label = stringResource(
                    if (note.pinned) R.string.action_unpin else R.string.action_pin,
                ),
                onClick = { onTogglePin(); onDismiss() },
            )

            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.action_color),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
            )
            ColorPickerRow(
                current = note.color,
                onPick = { color -> onColorPick(color); onDismiss() },
            )

            Spacer(Modifier.height(8.dp))

            ActionRow(
                icon = Icons.Rounded.Share,
                label = stringResource(R.string.action_share),
                onClick = { onShare(); onDismiss() },
            )
            if (onStartMultiSelect != null) {
                ActionRow(
                    icon = Icons.Rounded.DoneAll,
                    label = stringResource(R.string.cta_select_multiple),
                    onClick = { onStartMultiSelect(); onDismiss() },
                )
            }
            ActionRow(
                icon = Icons.Rounded.Archive,
                label = stringResource(R.string.action_archive),
                onClick = { onArchive(); onDismiss() },
            )
            ActionRow(
                icon = Icons.Rounded.Delete,
                label = stringResource(R.string.action_delete),
                tint = MaterialTheme.colorScheme.error,
                onClick = { onDelete(); onDismiss() },
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
        )
    }
}

@Composable
private fun ColorPickerRow(
    current: NoteColor,
    onPick: (NoteColor) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val colors = listOf(
        NoteColor.NONE to null,
        NoteColor.PEACH to MielivihkoColors.NoteColorPeach,
        NoteColor.SAGE to MielivihkoColors.NoteColorSage,
        NoteColor.SKY to MielivihkoColors.NoteColorSky,
        NoteColor.OFFWHITE to MielivihkoColors.NoteColorOffWhite,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        colors.forEach { (color, swatch) ->
            ColorSwatch(
                color = color,
                swatchColor = swatch,
                selected = color == current,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPick(color)
                },
            )
        }
    }
}

@Composable
private fun ColorSwatch(
    color: NoteColor,
    swatchColor: Color?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val displayColor = swatchColor ?: MaterialTheme.colorScheme.surface
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    Box(
        modifier = Modifier
            .size(36.dp)
            .background(displayColor, CircleShape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (color == NoteColor.NONE) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    ),
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
