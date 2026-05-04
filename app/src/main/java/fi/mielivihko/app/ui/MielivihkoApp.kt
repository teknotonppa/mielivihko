package fi.mielivihko.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import fi.mielivihko.app.domain.NoteType
import fi.mielivihko.app.ui.capture.CaptureSheet
import fi.mielivihko.app.ui.home.HomeScreen
import fi.mielivihko.app.ui.listdetail.ListDetailScreen

@Composable
fun MielivihkoApp() {
    var showCapture by remember { mutableStateOf(false) }
    var openListNoteId by rememberSaveable { mutableStateOf<String?>(null) }

    HomeScreen(
        onCaptureClick = { showCapture = true },
        onChecklistOpen = { note ->
            if (note.type == NoteType.CHECKLIST) {
                openListNoteId = note.id
            }
        },
    )

    if (showCapture) {
        CaptureSheet(onDismiss = { showCapture = false })
    }

    val openId = openListNoteId
    if (openId != null) {
        ListDetailScreen(
            noteId = openId,
            onDismiss = { openListNoteId = null },
        )
    }
}
