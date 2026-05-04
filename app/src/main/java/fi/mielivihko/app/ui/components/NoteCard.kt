package fi.mielivihko.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteColor
import fi.mielivihko.app.domain.NoteType
import fi.mielivihko.app.ui.theme.MielivihkoColors
import fi.mielivihko.app.util.RelativeTime

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: Note,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = if (pressed) 80 else 120),
        label = "card-scale",
    )
    val isDark = isSystemInDarkTheme()

    val cardModifier = modifier
        .fillMaxWidth()
        .let {
            if (onClick != null || onLongClick != null) {
                it.combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick ?: {},
                    onLongClick = onLongClick,
                )
            } else it
        }

    Card(
        modifier = cardModifier.scale(scale),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            ColorEdge(color = note.color)

            Column(
                modifier = Modifier
                    .padding(if (compact) 12.dp else 18.dp)
                    .weight(1f),
            ) {
                CardHeader(note = note)

                when (note.type) {
                    NoteType.TEXT -> TextNoteContent(note, compact)
                    NoteType.CHECKLIST -> ChecklistNoteContent(note)
                }

                if (note.tags.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    TagRow(tags = note.tags, compact = compact, onTagClick = onTagClick)
                }

                DateLabel(note = note)
            }
        }
    }
}

@Composable
private fun DateLabel(note: Note) {
    val createdLabel = RelativeTime.format(note.createdAt)
    val edited = note.updatedAt - note.createdAt > 60_000
    val text = if (edited) {
        val updatedLabel = RelativeTime.format(note.updatedAt)
        "$createdLabel · muokattu $updatedLabel"
    } else createdLabel

    Spacer(Modifier.height(6.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ColorEdge(color: NoteColor) {
    val edgeColor = colorOf(color)
    if (edgeColor != null) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(edgeColor),
        )
    }
}

@Composable
private fun CardHeader(note: Note) {
    if (note.pinned) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Kiinnitetty",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun TextNoteContent(note: Note, compact: Boolean) {
    Text(
        text = note.body,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = if (compact) 4 else 6,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ChecklistNoteContent(note: Note) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.Checklist,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(18.dp)
                .padding(end = 6.dp),
        )
        Text(
            text = note.body.ifEmpty { "Lista" },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (note.checklistItems.isNotEmpty()) {
            val done = note.checklistItems.count { it.checked }
            val total = note.checklistItems.size
            Text(
                text = "$done / $total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (note.checklistItems.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        note.checklistItems.take(4).forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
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
                    modifier = Modifier
                        .size(18.dp)
                        .padding(end = 8.dp),
                )
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                    ),
                    color = if (item.checked) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (note.checklistItems.size > 4) {
            Text(
                text = "+${note.checklistItems.size - 4} riviä",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, start = 26.dp),
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TagRow(
    tags: List<String>,
    compact: Boolean,
    onTagClick: ((String) -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tags.take(if (compact) 3 else 5).forEach { tag ->
            val tagModifier = if (onTagClick != null) {
                Modifier
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                    )
                    .combinedClickable(onClick = { onTagClick(tag) })
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            } else {
                Modifier
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            }
            Text(
                text = "#$tag",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = tagModifier,
            )
        }
    }
}

private fun colorOf(c: NoteColor): Color? = when (c) {
    NoteColor.NONE -> null
    NoteColor.PEACH -> MielivihkoColors.NoteColorPeach
    NoteColor.SAGE -> MielivihkoColors.NoteColorSage
    NoteColor.SKY -> MielivihkoColors.NoteColorSky
    NoteColor.OFFWHITE -> MielivihkoColors.NoteColorOffWhite
}
