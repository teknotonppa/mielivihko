package fi.mielivihko.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteColor
import fi.mielivihko.app.domain.NoteType
import fi.mielivihko.app.ui.theme.MielivihkoColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteRow(
    note: Note,
    compact: Boolean,
    onRowClick: (Note) -> Unit,
    onTrailingClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    selected: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = if (pressed) 80 else 120),
        label = "row-scale",
    )
    val isDark = isSystemInDarkTheme()
    val verticalPad = if (compact) 6.dp else 10.dp
    val minHeight = if (compact) 48.dp else 56.dp

    val rowBg = if (selectionMode && selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .scale(scale)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = { onRowClick(note) },
                onLongClick = { onLongClick(note) },
            )
            .defaultMinSize(minHeight = minHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorStripe(note.color, isDark)
        Spacer(Modifier.width(if (note.color == NoteColor.NONE) 16.dp else 12.dp))
        if (selectionMode) {
            SelectionBullet(selected = selected)
        } else {
            Bullet(note = note)
        }
        Spacer(Modifier.width(12.dp))
        RowText(
            note = note,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = verticalPad),
        )
        Spacer(Modifier.width(8.dp))
        if (!selectionMode) {
            TrailingArea(note = note, onClick = { onTrailingClick(note) })
            Spacer(Modifier.width(8.dp))
        } else {
            Spacer(Modifier.width(16.dp))
        }
    }
}

@Composable
private fun SelectionBullet(selected: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier.size(36.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = outline,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ColorStripe(color: NoteColor, isDark: Boolean) {
    if (color == NoteColor.NONE) return
    Box(
        modifier = Modifier
            .width(3.dp)
            .fillMaxHeight()
            .background(stripeColor(color, isDark)),
    )
}

@Composable
private fun stripeColor(color: NoteColor, isDark: Boolean): Color = when (color) {
    NoteColor.NONE -> Color.Transparent
    NoteColor.PEACH -> if (isDark) MielivihkoColors.NoteColorPeachDark else MielivihkoColors.NoteColorPeach
    NoteColor.SAGE -> if (isDark) MielivihkoColors.NoteColorSageDark else MielivihkoColors.NoteColorSage
    NoteColor.SKY -> if (isDark) MielivihkoColors.NoteColorSkyDark else MielivihkoColors.NoteColorSky
    NoteColor.OFFWHITE -> if (isDark) MielivihkoColors.NoteColorOffWhiteDark else MielivihkoColors.NoteColorOffWhite
}

@Composable
private fun Bullet(note: Note) {
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier.size(36.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            note.type == NoteType.CHECKLIST -> Icon(
                imageVector = Icons.Rounded.Checklist,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(22.dp),
            )
            note.done -> Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
            else -> Icon(
                imageVector = Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = outline,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun RowText(note: Note, modifier: Modifier) {
    val displayText = when (note.type) {
        NoteType.CHECKLIST -> note.body.ifEmpty { "Lista" }
        NoteType.TEXT -> note.body
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (note.pinned && !note.done) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = displayText,
            style = MaterialTheme.typography.bodyLarge.copy(
                textDecoration = if (note.done) TextDecoration.LineThrough else null,
            ),
            color = if (note.done) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TrailingArea(note: Note, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
    ) {
        if (note.type == NoteType.CHECKLIST && note.checklistItems.isNotEmpty()) {
            val done = note.checklistItems.count { it.checked }
            val total = note.checklistItems.size
            Text(
                text = "$done/$total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(6.dp))
        }
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(44.dp),
        ) {
            if (note.done) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Poista",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Muokkaa",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
