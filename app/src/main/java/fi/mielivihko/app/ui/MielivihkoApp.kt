package fi.mielivihko.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.mielivihko.app.domain.NoteType
import fi.mielivihko.app.domain.UserPreferences
import fi.mielivihko.app.ui.capture.CaptureSheet
import fi.mielivihko.app.ui.home.HomeScreen
import fi.mielivihko.app.ui.home.HomeViewModel
import fi.mielivihko.app.ui.listdetail.ListDetailScreen
import fi.mielivihko.app.ui.archive.ArchiveScreen
import fi.mielivihko.app.ui.settings.SettingsScreen
import fi.mielivihko.app.ui.theme.MielivihkoTheme

@Composable
fun MielivihkoApp() {
    val container = LocalAppContainer.current
    val prefs by container.userPrefsRepository.observe()
        .collectAsStateWithLifecycle(initialValue = UserPreferences())

    MielivihkoTheme(
        themeMode = prefs.themeMode,
        dynamicColor = prefs.dynamicColor,
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            MielivihkoAppContent()
        }
    }
}

@Composable
private fun MielivihkoAppContent() {
    var showCapture by remember { mutableStateOf(false) }
    var openListNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showArchive by rememberSaveable { mutableStateOf(false) }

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
        onSettingsClick = { showSettings = true },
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

    if (showSettings) {
        SettingsScreen(
            onBack = { showSettings = false },
            onArchiveClick = { showSettings = false; showArchive = true },
        )
    }

    if (showArchive) {
        ArchiveScreen(onBack = { showArchive = false })
    }
}
