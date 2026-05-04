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
import fi.mielivihko.app.ui.home.HomeViewModel
import fi.mielivihko.app.ui.listdetail.ListDetailScreen

@Composable
fun MielivihkoApp() {
    var showCapture by remember { mutableStateOf(false) }
    var openListNoteId by rememberSaveable { mutableStateOf<String?>(null) }

    val homeViewModel: HomeViewModel = appViewModel {
        HomeViewModel(it.noteRepository, it.userPrefsRepository)
    }

    HomeScreen(
        onCaptureClick = { showCapture = true },
        onChecklistOpen = { note ->
            if (note.type == NoteType.CHECKLIST) {
                openListNoteId = note.id
            }
        },
        viewModel = homeViewModel,
    )

    if (showCapture) {
        CaptureSheet(onDismiss = {
            showCapture = false
            homeViewModel.checkMilestone()
        })
    }

    val openId = openListNoteId
    if (openId != null) {
        ListDetailScreen(
            noteId = openId,
            onDismiss = { openListNoteId = null },
        )
    }
}
