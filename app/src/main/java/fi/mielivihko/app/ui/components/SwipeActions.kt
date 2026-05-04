package fi.mielivihko.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

private const val DISMISS_THRESHOLD = 0.33f
private val PinColor = Color(0xFFB57EDC)

@Composable
fun SwipeActions(
    onArchive: () -> Unit,
    onTogglePin: () -> Unit,
    isPinned: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val onArchiveLatest by rememberUpdatedState(onArchive)
    val onTogglePinLatest by rememberUpdatedState(onTogglePin)
    val haptic = LocalHapticFeedback.current
    var thresholdHapticFired by remember { mutableStateOf(false) }

    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onArchiveLatest()
                    true
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTogglePinLatest()
                    false // do not dismiss; pin keeps the card visible
                }
                else -> false
            }
        },
        positionalThreshold = { totalDistance -> totalDistance * DISMISS_THRESHOLD },
    )

    val progress = state.progress.coerceIn(0f, 1f)
    val direction = state.dismissDirection

    LaunchedEffect(progress, direction) {
        val crossed = direction != SwipeToDismissBoxValue.Settled && progress >= DISMISS_THRESHOLD
        if (crossed && !thresholdHapticFired) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            thresholdHapticFired = true
        } else if (!crossed) {
            thresholdHapticFired = false
        }
    }

    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            ActionBackground(
                direction = direction,
                progress = progress,
                isPinned = isPinned,
            )
        },
    ) {
        content()
    }
}

@Composable
private fun ActionBackground(
    direction: SwipeToDismissBoxValue,
    progress: Float,
    isPinned: Boolean,
) {
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = when (direction) {
        SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.primary
        SwipeToDismissBoxValue.StartToEnd -> PinColor
        else -> baseColor
    }
    val color = lerp(baseColor, activeColor, progress)

    val icon: ImageVector = when (direction) {
        SwipeToDismissBoxValue.EndToStart -> Icons.Rounded.Archive
        SwipeToDismissBoxValue.StartToEnd -> Icons.Rounded.PushPin
        else -> Icons.Rounded.Archive
    }
    val alignment = when (direction) {
        SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
        else -> Alignment.CenterEnd
    }
    val iconAlpha = (progress * 1.4f).coerceIn(0f, 1f)
    val iconScale = 0.6f + (progress * 0.6f).coerceIn(0f, 0.6f)
    val iconTint = lerp(
        MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.onPrimary,
        progress.coerceIn(0f, 1f),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(color),
        contentAlignment = alignment,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .size(28.dp)
                .scale(iconScale)
                .alpha(iconAlpha),
        )
    }
}
