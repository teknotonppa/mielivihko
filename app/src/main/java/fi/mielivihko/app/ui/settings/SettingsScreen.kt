package fi.mielivihko.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.mielivihko.app.R
import fi.mielivihko.app.domain.SortOrder
import fi.mielivihko.app.domain.ThemeMode
import fi.mielivihko.app.ui.appViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onArchiveClick: () -> Unit,
    viewModel: SettingsViewModel = appViewModel { SettingsViewModel(it.userPrefsRepository) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var themePickerOpen by remember { mutableStateOf(false) }
    var sortPickerOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = true) { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Asetukset") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cta_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            ListItem(
                headlineContent = { Text("Teema") },
                supportingContent = { Text(themeLabel(state.themeMode)) },
                modifier = Modifier.clickable { themePickerOpen = true },
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("Käytä järjestelmän väriä") },
                supportingContent = { Text("Material You · Android 12+") },
                trailingContent = {
                    Switch(checked = state.dynamicColor, onCheckedChange = viewModel::setDynamicColor)
                },
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("Tiivis tila") },
                supportingContent = { Text("Pienempi paddingi, lyhyempi esikatselu") },
                trailingContent = {
                    Switch(checked = state.compactMode, onCheckedChange = viewModel::setCompactMode)
                },
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("Järjestys") },
                supportingContent = { Text(sortLabel(state.sortOrder)) },
                modifier = Modifier.clickable { sortPickerOpen = true },
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text(stringResource(R.string.archive_title)) },
                supportingContent = { Text(stringResource(R.string.archive_subtitle)) },
                modifier = Modifier.clickable(onClick = onArchiveClick),
            )
            HorizontalDivider()
            Spacer(Modifier.weight(1f))
            ListItem(
                headlineContent = { Text("Mielivihko v0.3 · suomalaista käsityötä") },
                supportingContent = { Text("Tehty Suomessa") },
            )
        }
    }

    if (themePickerOpen) {
        AlertDialog(
            onDismissRequest = { themePickerOpen = false },
            title = { Text("Teema") },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setThemeMode(mode)
                                    themePickerOpen = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = state.themeMode == mode, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(themeLabel(mode))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { themePickerOpen = false }) { Text("Sulje") }
            },
        )
    }

    if (sortPickerOpen) {
        AlertDialog(
            onDismissRequest = { sortPickerOpen = false },
            title = { Text("Järjestys") },
            text = {
                Column {
                    SortOrder.entries.forEach { order ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setSortOrder(order)
                                    sortPickerOpen = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = state.sortOrder == order, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(sortLabel(order))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sortPickerOpen = false }) { Text("Sulje") }
            },
        )
    }
}

private fun themeLabel(mode: ThemeMode) = when (mode) {
    ThemeMode.AUTO -> "Järjestelmän mukainen"
    ThemeMode.LIGHT -> "Vaalea"
    ThemeMode.DARK -> "Tumma"
}

private fun sortLabel(order: SortOrder) = when (order) {
    SortOrder.UPDATED_NEWEST -> "Viimeksi muokattu"
    SortOrder.CREATED_NEWEST -> "Uusin ensin (luotu)"
    SortOrder.CREATED_OLDEST -> "Vanhin ensin (luotu)"
}
