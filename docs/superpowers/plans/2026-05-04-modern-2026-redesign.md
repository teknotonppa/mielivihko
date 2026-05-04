# Mielivihko Modern 2026 Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Nostaa Mielivihko v0.2:sta "vuoden 2026 paras suomalainen muistio": tap-edit, sort, päiväykset, Inter-fontti, pehmeät kortit, Material You opt-in, skeleton, blur, confetti, coachmark, asetukset.

**Architecture:** Compose-only UI, manuaalinen DI (`AppContainer` + `LocalAppContainer`), DataStore Preferences kaikkeen persistointiin. Lisätään uusi `UserPrefsRepository` (asetukset, sort, theme) erilliselle DataStorelle, joka ei häiritse `notes`-DataStorea. Featuret rakennetaan vaiheittain niin että jokaisen jälkeen build menee läpi ja sovellus käynnistyy A34:lla.

**Tech Stack:** Kotlin 2.2.10, Jetpack Compose (BOM 2024.12.01), Material 3, AGP 9.2.0, Gradle 9.4.1, DataStore Preferences, org.json. **Ei Hiltiä, ei Roomia, ei KSP-annotation processoreita** (rikkoutuvat lintterin pumppauksesta).

**Build & deploy** (Petteri, Windows + Samsung A34):
```powershell
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
.\gradlew installDebug
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb shell am force-stop fi.mielivihko.app.debug
& $adb shell monkey -p fi.mielivihko.app.debug -c android.intent.category.LAUNCHER 1
```

**Spec-viittaus**: [docs/superpowers/specs/2026-05-04-modern-2026-redesign-design.md](../specs/2026-05-04-modern-2026-redesign-design.md)

---

## File Structure

### Uudet tiedostot
```
domain/
├── SortOrder.kt                              (T1.1, enum)
├── UserPreferences.kt                        (T1.2, data class + ThemeMode-enum)
└── UserPrefsRepository.kt                    (T1.3, interface)

data/repository/
└── UserPrefsRepositoryImpl.kt                (T1.4, DataStore Preferences)

util/
└── RelativeTime.kt                           (T1.6, formatointi)

ui/editor/
├── NoteEditorSheet.kt                        (T2.2, ModalBottomSheet)
└── NoteEditorViewModel.kt                    (T2.1, save/update/delete)

ui/components/
├── SortBottomSheet.kt                        (T2.4, sort-valikko)
├── SkeletonNoteCard.kt                       (T4.2, shimmer placeholder)
├── ConfettiOverlay.kt                        (T5.1, particles)
└── CoachmarkOverlay.kt                       (T5.3, tooltip)

ui/settings/
├── SettingsScreen.kt                         (T6.2, M3 ListItems)
└── SettingsViewModel.kt                      (T6.1)

res/font/
├── inter_variable.ttf                        (T3.1, Inter Variable -fontti)
└── inter.xml                                 (T3.1, FontFamily-määrittely)

src/test/.../util/
├── RelativeTimeTest.kt                       (T1.6, 12 testiä)
└── SortOrderTest.kt                          (T2.5, 4 testiä)
```

### Muokattavat tiedostot
```
AppContainer.kt                               — userPrefsRepository (T1.5)
ui/MielivihkoApp.kt                           — Material You + navigaatio (T5.5, T6.3)
ui/theme/Color.kt                             — surface-tasot, scrim, accent-soft (T3.3)
ui/theme/Type.kt                              — Inter Variable -tyyli (T3.2)
ui/theme/Theme.kt                             — dynamicColor + ThemeMode (T5.5)
ui/home/HomeScreen.kt                         — sort/settings ikoni, blur, skeleton, coachmark, tap → editor (T2.3, T2.4, T4.1, T4.2, T5.4, T6.3)
ui/home/HomeViewModel.kt                      — sortOrder + isInitialLoad + milestone (T2.5, T4.2, T5.2)
ui/components/NoteCard.kt                     — 18dp radius, shadow, päiväykset, tap-scale, compact (T2.6, T3.4, T4.4)
ui/components/BottomCaptureBar.kt             — tap-scale 0.96 (T3.5)
```

---

## Vaihe 1 — Foundation (arkkitehtuuri valmiiksi)

### Task 1.1: SortOrder-enum

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/domain/SortOrder.kt`

- [ ] **Step 1: Luo enum**

```kotlin
package fi.mielivihko.app.domain

enum class SortOrder {
    UPDATED_NEWEST,
    CREATED_NEWEST,
    CREATED_OLDEST;

    companion object {
        fun fromString(name: String?): SortOrder =
            values().firstOrNull { it.name == name } ?: UPDATED_NEWEST
    }
}
```

- [ ] **Step 2: Build varmistus**

Run: `.\gradlew :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/domain/SortOrder.kt
git commit -m "feat: add SortOrder enum"
```

---

### Task 1.2: UserPreferences + ThemeMode

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/domain/UserPreferences.kt`

- [ ] **Step 1: Luo data class + enum**

```kotlin
package fi.mielivihko.app.domain

data class UserPreferences(
    val sortOrder: SortOrder = SortOrder.UPDATED_NEWEST,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val dynamicColor: Boolean = false,
    val compactMode: Boolean = false,
    val coachmarkSeen: Boolean = false,
    val milestonesSeen: Set<Int> = emptySet(),
)

enum class ThemeMode {
    AUTO, LIGHT, DARK;

    companion object {
        fun fromString(name: String?): ThemeMode =
            values().firstOrNull { it.name == name } ?: AUTO
    }
}
```

- [ ] **Step 2: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/domain/UserPreferences.kt
git commit -m "feat: add UserPreferences + ThemeMode"
```

---

### Task 1.3: UserPrefsRepository-interface

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/domain/UserPrefsRepository.kt`

- [ ] **Step 1: Luo interface**

```kotlin
package fi.mielivihko.app.domain

import kotlinx.coroutines.flow.Flow

interface UserPrefsRepository {
    fun observe(): Flow<UserPreferences>
    suspend fun setSortOrder(order: SortOrder)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setCompactMode(enabled: Boolean)
    suspend fun markCoachmarkSeen()
    suspend fun addMilestone(count: Int)
}
```

- [ ] **Step 2: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/domain/UserPrefsRepository.kt
git commit -m "feat: add UserPrefsRepository interface"
```

---

### Task 1.4: UserPrefsRepositoryImpl (DataStore)

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/data/repository/UserPrefsRepositoryImpl.kt`

- [ ] **Step 1: Implementoi**

```kotlin
package fi.mielivihko.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import fi.mielivihko.app.domain.SortOrder
import fi.mielivihko.app.domain.ThemeMode
import fi.mielivihko.app.domain.UserPreferences
import fi.mielivihko.app.domain.UserPrefsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPrefsRepositoryImpl(private val context: Context) : UserPrefsRepository {

    private object Keys {
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
        val COACHMARK_SEEN = booleanPreferencesKey("coachmark_seen")
        val MILESTONES_SEEN = stringPreferencesKey("milestones_seen") // CSV
    }

    override fun observe(): Flow<UserPreferences> =
        context.userPrefsDataStore.data.map { p ->
            UserPreferences(
                sortOrder = SortOrder.fromString(p[Keys.SORT_ORDER]),
                themeMode = ThemeMode.fromString(p[Keys.THEME_MODE]),
                dynamicColor = p[Keys.DYNAMIC_COLOR] ?: false,
                compactMode = p[Keys.COMPACT_MODE] ?: false,
                coachmarkSeen = p[Keys.COACHMARK_SEEN] ?: false,
                milestonesSeen = (p[Keys.MILESTONES_SEEN] ?: "")
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .toSet(),
            )
        }

    override suspend fun setSortOrder(order: SortOrder) {
        context.userPrefsDataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.userPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setCompactMode(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.COMPACT_MODE] = enabled }
    }

    override suspend fun markCoachmarkSeen() {
        context.userPrefsDataStore.edit { it[Keys.COACHMARK_SEEN] = true }
    }

    override suspend fun addMilestone(count: Int) {
        context.userPrefsDataStore.edit { p ->
            val current = (p[Keys.MILESTONES_SEEN] ?: "")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toMutableSet()
            current.add(count)
            p[Keys.MILESTONES_SEEN] = current.sorted().joinToString(",")
        }
    }
}
```

- [ ] **Step 2: Build varmistus**

Run: `.\gradlew :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/data/repository/UserPrefsRepositoryImpl.kt
git commit -m "feat: add UserPrefsRepositoryImpl with DataStore"
```

---

### Task 1.5: AppContainer-laajennus

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/AppContainer.kt`

- [ ] **Step 1: Lue nykyinen AppContainer**

Run: avaa `AppContainer.kt` ja varmista nykyisen `noteRepository`-sijoittelun rakenne.

- [ ] **Step 2: Lisää userPrefsRepository**

Lisää `AppContainer`-luokkaan (tai sen factoryyn) field:

```kotlin
val userPrefsRepository: UserPrefsRepository by lazy {
    UserPrefsRepositoryImpl(context)
}
```

Importit:
```kotlin
import fi.mielivihko.app.data.repository.UserPrefsRepositoryImpl
import fi.mielivihko.app.domain.UserPrefsRepository
```

- [ ] **Step 3: Build varmistus**

Run: `.\gradlew :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/AppContainer.kt
git commit -m "feat: wire UserPrefsRepository to AppContainer"
```

---

### Task 1.6: RelativeTime-util + 12 yksikkötestiä

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/util/RelativeTime.kt`
- Create: `app/src/test/java/fi/mielivihko/app/util/RelativeTimeTest.kt`

- [ ] **Step 1: Kirjoita testit ENNEN implementaatiota**

```kotlin
package fi.mielivihko.app.util

import org.junit.Test
import org.junit.Assert.assertEquals
import java.time.LocalDateTime
import java.time.ZoneId

class RelativeTimeTest {
    private val now = LocalDateTime.of(2026, 5, 4, 14, 30, 0)
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun tsAgo(daysBack: Long = 0, hoursBack: Long = 0, minutesBack: Long = 0): Long =
        now - (daysBack * 24 * 60 * 60 * 1000) - (hoursBack * 60 * 60 * 1000) - (minutesBack * 60 * 1000)

    @Test fun `juuri nyt under 60 sec`() {
        assertEquals("juuri nyt", RelativeTime.format(now - 30_000, now))
    }

    @Test fun `30 min sitten`() {
        assertEquals("30 min sitten", RelativeTime.format(tsAgo(minutesBack = 30), now))
    }

    @Test fun `tanaan with time`() {
        val t = LocalDateTime.of(2026, 5, 4, 9, 5)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("tänään 09:05", RelativeTime.format(t, now))
    }

    @Test fun `eilen with time`() {
        val t = LocalDateTime.of(2026, 5, 3, 21, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("eilen 21:00", RelativeTime.format(t, now))
    }

    @Test fun `weekday Ma kun 2 paivaa sitten`() {
        // 2026-05-04 = ma, 2026-05-02 = la → "La 14:30"
        val t = LocalDateTime.of(2026, 5, 2, 14, 30)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("La 14:30", RelativeTime.format(t, now))
    }

    @Test fun `same year shorter format`() {
        val t = LocalDateTime.of(2026, 1, 15, 10, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("15.1.", RelativeTime.format(t, now))
    }

    @Test fun `previous year full format`() {
        val t = LocalDateTime.of(2024, 12, 31, 23, 59)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("31.12.2024", RelativeTime.format(t, now))
    }

    @Test fun `5 sekuntia sitten on juuri nyt`() {
        assertEquals("juuri nyt", RelativeTime.format(now - 5_000, now))
    }

    @Test fun `59 sekuntia sitten on juuri nyt`() {
        assertEquals("juuri nyt", RelativeTime.format(now - 59_000, now))
    }

    @Test fun `60 sekuntia sitten on 1 min`() {
        assertEquals("1 min sitten", RelativeTime.format(now - 60_000, now))
    }

    @Test fun `59 min sitten`() {
        assertEquals("59 min sitten", RelativeTime.format(tsAgo(minutesBack = 59), now))
    }

    @Test fun `tulevaisuus palautuu juuri nyt`() {
        // edge: jos kello eteenpäin
        assertEquals("juuri nyt", RelativeTime.format(now + 5_000, now))
    }
}
```

- [ ] **Step 2: Aja testit, varmista että FAILataan**

Run: `.\gradlew :app:testDebugUnitTest --tests "fi.mielivihko.app.util.RelativeTimeTest"`
Expected: FAIL — `RelativeTime` ei ole olemassa.

- [ ] **Step 3: Implementoi RelativeTime**

```kotlin
package fi.mielivihko.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object RelativeTime {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val sameYearFormatter = DateTimeFormatter.ofPattern("d.M.")
    private val fullFormatter = DateTimeFormatter.ofPattern("d.M.yyyy")

    fun format(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        if (timestamp >= now - 60_000) return "juuri nyt"

        val zone = ZoneId.systemDefault()
        val nowDt = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone)
        val tsDt = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), zone)
        val nowDate = nowDt.toLocalDate()
        val tsDate = tsDt.toLocalDate()
        val diffMillis = now - timestamp

        if (diffMillis < 60 * 60 * 1000 && diffMillis >= 60_000) {
            val mins = diffMillis / 60_000
            return "$mins min sitten"
        }
        if (tsDate == nowDate) {
            return "tänään ${tsDt.format(timeFormatter)}"
        }
        if (tsDate == nowDate.minusDays(1)) {
            return "eilen ${tsDt.format(timeFormatter)}"
        }

        val daysAgo = ChronoUnit.DAYS.between(tsDate, nowDate)
        if (daysAgo in 2..6) {
            val weekdayLabel = when (tsDt.dayOfWeek.value) {
                1 -> "Ma"; 2 -> "Ti"; 3 -> "Ke"; 4 -> "To"; 5 -> "Pe"; 6 -> "La"; 7 -> "Su"
                else -> ""
            }
            return "$weekdayLabel ${tsDt.format(timeFormatter)}"
        }

        return if (tsDate.year == nowDate.year) {
            tsDt.format(sameYearFormatter)
        } else {
            tsDt.format(fullFormatter)
        }
    }
}
```

- [ ] **Step 4: Aja testit uudelleen**

Run: `.\gradlew :app:testDebugUnitTest --tests "fi.mielivihko.app.util.RelativeTimeTest"`
Expected: 12/12 PASS.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/util/RelativeTime.kt app/src/test/java/fi/mielivihko/app/util/RelativeTimeTest.kt
git commit -m "feat: RelativeTime util with 12 unit tests"
```

---

## Vaihe 2 — Kriittiset puutteet (tap-edit, sort, päiväykset)

### Task 2.1: NoteEditorViewModel

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/ui/editor/NoteEditorViewModel.kt`

- [ ] **Step 1: Implementoi**

```kotlin
package fi.mielivihko.app.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteRepository
import fi.mielivihko.app.domain.deriveTitle
import fi.mielivihko.app.util.TagParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NoteEditorUiState(
    val original: Note? = null,
    val body: String = "",
    val isLoaded: Boolean = false,
)

class NoteEditorViewModel(
    private val repo: NoteRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(NoteEditorUiState())
    val state: StateFlow<NoteEditorUiState> = _state.asStateFlow()

    fun load(noteId: String) {
        viewModelScope.launch {
            val note = repo.getById(noteId) ?: return@launch
            _state.value = NoteEditorUiState(
                original = note,
                body = note.body,
                isLoaded = true,
            )
        }
    }

    fun onBodyChange(newBody: String) {
        _state.value = _state.value.copy(body = newBody)
    }

    /**
     * Returns true if note still exists after save (false if deleted because both old & new were empty -> auto-delete).
     */
    suspend fun saveOrDelete(): SaveResult {
        val s = _state.value
        val original = s.original ?: return SaveResult.NoChange
        val newBody = s.body
        return when {
            newBody.isBlank() && original.body.isBlank() -> SaveResult.NoChange
            newBody.isBlank() -> SaveResult.NeedsConfirmDelete(original.id)
            newBody == original.body -> SaveResult.NoChange
            else -> {
                val updated = original.copy(
                    body = newBody,
                    derivedTitle = deriveTitle(newBody),
                    tags = TagParser.parse(newBody),
                    updatedAt = System.currentTimeMillis(),
                )
                repo.update(updated)
                SaveResult.Saved
            }
        }
    }

    suspend fun confirmDelete() {
        val id = _state.value.original?.id ?: return
        repo.softDelete(id)
    }
}

sealed interface SaveResult {
    object Saved : SaveResult
    object NoChange : SaveResult
    data class NeedsConfirmDelete(val id: String) : SaveResult
}
```

- [ ] **Step 2: Tarkista että `TagParser.parse` ja `deriveTitle` ovat olemassa**

Run: avaa `util/TagParser.kt` ja `domain/Note.kt`. Jos `parse` ei ole olemassa tai signatuuri eri, mukauta yllä.

- [ ] **Step 3: Build varmistus**

Run: `.\gradlew :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/editor/NoteEditorViewModel.kt
git commit -m "feat: NoteEditorViewModel with save/delete logic"
```

---

### Task 2.2: NoteEditorSheet UI

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/ui/editor/NoteEditorSheet.kt`

- [ ] **Step 1: Implementoi composable**

```kotlin
package fi.mielivihko.app.ui.editor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import fi.mielivihko.app.ui.appViewModel
import fi.mielivihko.app.util.RelativeTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorSheet(
    noteId: String,
    onDismiss: () -> Unit,
    viewModel: NoteEditorViewModel = appViewModel { NoteEditorViewModel(it.noteRepository) },
) {
    val state by viewModel.state.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) { viewModel.load(noteId) }

    val handleClose: () -> Unit = {
        scope.launch {
            when (val result = viewModel.saveOrDelete()) {
                is SaveResult.NeedsConfirmDelete -> pendingDelete = true
                SaveResult.Saved, SaveResult.NoChange -> {
                    sheetState.hide()
                    onDismiss()
                }
            }
        }
    }

    if (pendingDelete) {
        AlertDialog(
            onDismissRequest = { pendingDelete = false },
            title = { Text("Poista muistio?") },
            text = { Text("Tyhjensit muistion sisällön. Haluatko poistaa sen?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = false
                    scope.launch {
                        viewModel.confirmDelete()
                        sheetState.hide()
                        onDismiss()
                    }
                }) { Text("Poista") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = false }) { Text("Peruuta") }
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = handleClose,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxHeight(),
    ) {
        EditorContent(
            state = state,
            onBodyChange = viewModel::onBodyChange,
            onClose = handleClose,
        )
    }
}

@Composable
private fun EditorContent(
    state: NoteEditorUiState,
    onBodyChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(state.isLoaded) {
        if (state.isLoaded) {
            delay(100)
            runCatching {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Sulje")
            }
            Spacer(Modifier.weight(1f))
            state.original?.let { original ->
                val createdLabel = RelativeTime.format(original.createdAt)
                val edited = original.updatedAt - original.createdAt > 60_000
                Text(
                    text = if (edited) "$createdLabel · muokattu ${RelativeTime.format(original.updatedAt)}" else createdLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            BasicTextField(
                value = state.body,
                onValueChange = onBodyChange,
                modifier = Modifier.fillMaxSize().focusRequester(focusRequester),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
```

- [ ] **Step 2: Build**

Run: `.\gradlew :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/editor/NoteEditorSheet.kt
git commit -m "feat: NoteEditorSheet UI"
```

---

### Task 2.3: HomeScreen tap → NoteEditor

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt`

- [ ] **Step 1: Lisää editor-state HomeScreeniin**

Etsi `var actionSheetNote by remember { mutableStateOf<Note?>(null) }` ja lisää sen alle:

```kotlin
var editorNoteId by remember { mutableStateOf<String?>(null) }
```

- [ ] **Step 2: Korvaa NoteRow:n tap-logiikka**

Etsi `NoteRow`-funktio (rivit n. 384-408). Korvaa `onClick = if (note.type == NoteType.CHECKLIST) { ... } else { ... }`-kohta:

```kotlin
NoteCard(
    note = note,
    onClick = if (note.type == NoteType.CHECKLIST) {
        { onNoteClick(note) }
    } else {
        { onNoteClick(note) } // tap text note → editor
    },
    onLongClick = { onLongClick(note) },
    onTagClick = onTagClick,
)
```

ja päivitä `Feed`-funktion `onNoteClick`-callback HomeScreenissä erottamaan tyypin mukaan. Tämä toteutetaan `MielivihkoApp.kt`:ssa nav-routerina (T6.3 määrittää lopullisen reitin); tässä taskissa lisätään vain editor-sheet:

Lisää HomeScreen-Composable-funktion loppuun (`actionSheetNote?.let { ... }`-kohdan jälkeen):

```kotlin
editorNoteId?.let { id ->
    NoteEditorSheet(
        noteId = id,
        onDismiss = { editorNoteId = null },
    )
}
```

- [ ] **Step 3: Päivitä `onNoteClick`-parametri ja Feed-callback**

Vaihda `HomeScreen`-funktion onNoteClick-parametri lambdaksi joka erottaa text/checklist:

```kotlin
fun HomeScreen(
    onCaptureClick: () -> Unit,
    onChecklistOpen: (Note) -> Unit = {},
    viewModel: HomeViewModel = appViewModel { HomeViewModel(it.noteRepository) },
) {
    ...
    val onNoteClick: (Note) -> Unit = { note ->
        if (note.type == NoteType.CHECKLIST) onChecklistOpen(note)
        else editorNoteId = note.id
    }
    ...
}
```

Lisää tarvittava import:
```kotlin
import fi.mielivihko.app.ui.editor.NoteEditorSheet
```

- [ ] **Step 4: Päivitä MielivihkoApp.kt-kutsu**

`MielivihkoApp.kt`-tiedostossa: korvaa `onNoteClick` → `onChecklistOpen`. Etsi nykyinen kutsu `HomeScreen(onCaptureClick = ..., onNoteClick = ...)` ja vaihda `onNoteClick` → `onChecklistOpen`.

- [ ] **Step 5: Build + asenna A34:lle**

```powershell
.\gradlew installDebug
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb shell am force-stop fi.mielivihko.app.debug
& $adb shell monkey -p fi.mielivihko.app.debug -c android.intent.category.LAUNCHER 1
```

Manuaalitesti:
1. Avaa text-muistio tap'illa → editor pitää aueta, kursori loppuun
2. Kirjoita "lisää teksti", paina back → tallentuu, takaisin feediin, "muokattu"-leima ilmestyy korttiin (T2.6 jälkeen)
3. Tap eri muistioon → editor aukeaa
4. Tyhjennä body, paina back → "Poista muistio?" -dialogi

- [ ] **Step 6: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt app/src/main/java/fi/mielivihko/app/ui/MielivihkoApp.kt
git commit -m "feat: tap text note opens NoteEditorSheet"
```

---

### Task 2.4: SortBottomSheet-komponentti

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/ui/components/SortBottomSheet.kt`

- [ ] **Step 1: Implementoi**

```kotlin
package fi.mielivihko.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fi.mielivihko.app.domain.SortOrder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortBottomSheet(
    current: SortOrder,
    onSelect: (SortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                "Järjestys",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 12.dp),
            )
            SortOption("Viimeksi muokattu", SortOrder.UPDATED_NEWEST, current, onSelect)
            SortOption("Uusin ensin (luotu)", SortOrder.CREATED_NEWEST, current, onSelect)
            SortOption("Vanhin ensin (luotu)", SortOrder.CREATED_OLDEST, current, onSelect)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SortOption(
    label: String,
    value: SortOrder,
    current: SortOrder,
    onSelect: (SortOrder) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(value) }
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (value == current) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
```

- [ ] **Step 2: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/components/SortBottomSheet.kt
git commit -m "feat: SortBottomSheet component"
```

---

### Task 2.5: HomeViewModel sort + 4 yksikkötestiä

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt`
- Create: `app/src/test/java/fi/mielivihko/app/util/SortOrderTest.kt`

- [ ] **Step 1: Kirjoita yksikkötestit erilliselle util-funktiolle**

Lisää uusi util-funktio joka sortataan listan SortOrderin mukaan:

```kotlin
// util/NoteSorting.kt
package fi.mielivihko.app.util

import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.SortOrder

object NoteSorting {
    fun sort(notes: List<Note>, order: SortOrder): List<Note> = when (order) {
        SortOrder.UPDATED_NEWEST -> notes.sortedByDescending { it.updatedAt }
        SortOrder.CREATED_NEWEST -> notes.sortedByDescending { it.createdAt }
        SortOrder.CREATED_OLDEST -> notes.sortedBy { it.createdAt }
    }
}
```

Testit:

```kotlin
// src/test/.../SortOrderTest.kt
package fi.mielivihko.app.util

import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.SortOrder
import org.junit.Test
import org.junit.Assert.assertEquals

class SortOrderTest {
    private fun n(id: String, created: Long, updated: Long) = Note(
        id = id, body = id, derivedTitle = id, createdAt = created, updatedAt = updated,
    )

    @Test fun `updated newest`() {
        val list = listOf(n("a", 1, 10), n("b", 2, 30), n("c", 3, 20))
        val sorted = NoteSorting.sort(list, SortOrder.UPDATED_NEWEST)
        assertEquals(listOf("b", "c", "a"), sorted.map { it.id })
    }

    @Test fun `created newest`() {
        val list = listOf(n("a", 1, 100), n("b", 2, 50), n("c", 3, 25))
        val sorted = NoteSorting.sort(list, SortOrder.CREATED_NEWEST)
        assertEquals(listOf("c", "b", "a"), sorted.map { it.id })
    }

    @Test fun `created oldest`() {
        val list = listOf(n("a", 5, 100), n("b", 2, 50), n("c", 8, 25))
        val sorted = NoteSorting.sort(list, SortOrder.CREATED_OLDEST)
        assertEquals(listOf("b", "a", "c"), sorted.map { it.id })
    }

    @Test fun `empty input`() {
        assertEquals(emptyList<Note>(), NoteSorting.sort(emptyList(), SortOrder.UPDATED_NEWEST))
    }
}
```

- [ ] **Step 2: Aja testit, varmista FAIL**

Run: `.\gradlew :app:testDebugUnitTest --tests "fi.mielivihko.app.util.SortOrderTest"`
Expected: FAIL — `NoteSorting` ei olemassa.

- [ ] **Step 3: Implementoi NoteSorting (yllä)**

Kirjoita `app/src/main/java/fi/mielivihko/app/util/NoteSorting.kt` taskin Step 1:n koodilla.

- [ ] **Step 4: Aja testit uudelleen**

Run: `.\gradlew :app:testDebugUnitTest --tests "fi.mielivihko.app.util.SortOrderTest"`
Expected: 4/4 PASS.

- [ ] **Step 5: Päivitä HomeViewModel käyttämään sortia**

Avaa `HomeViewModel.kt`. Tämä on isompi muutos:

1. Lisää konstruktoriin `userPrefsRepository: UserPrefsRepository`
2. Korvaa `combine(repo.observeActive(), _searchQuery, _activeTag, _throwbackDismissed)` →
   `combine(repo.observeActive(), userPrefsRepository.observe(), _searchQuery, _activeTag, _throwbackDismissed)`
3. Käytä prefs.sortOrder sortaamaan ennen ryhmittelyä

Korvaa `state`-flown määrittely:

```kotlin
val state: StateFlow<HomeUiState> = combine(
    repo.observeActive(),
    userPrefsRepository.observe(),
    _searchQuery,
    _activeTag,
    _throwbackDismissed,
) { allActive, prefs, query, tag, throwbackDismissed ->
    val q = query.trim().lowercase()

    val tagFiltered = if (tag != null) {
        allActive.filter { it.tags.contains(tag) }
    } else allActive

    val searchResults: List<Note>? = if (q.isNotEmpty()) {
        tagFiltered.filter { note ->
            note.body.lowercase().contains(q) ||
                note.tags.any { it.lowercase().contains(q) } ||
                note.checklistItems.any { it.text.lowercase().contains(q) }
        }
    } else null

    val visibleNotes = searchResults ?: tagFiltered
    val sorted = NoteSorting.sort(visibleNotes, prefs.sortOrder)

    val pinned = sorted.filter { it.pinned }.sortedBy { it.pinnedOrder ?: Int.MAX_VALUE }
    val unpinned = sorted.filterNot { it.pinned }

    val sections = unpinned
        .groupBy { DateGrouper.groupOf(when (prefs.sortOrder) {
            SortOrder.CREATED_NEWEST, SortOrder.CREATED_OLDEST -> it.createdAt
            else -> it.updatedAt
        }) }
        .toSortedMap(compareBy { it.ordinal })
        .map { (group, notes) -> FeedSection(group, notes) }

    val throwback = if (!throwbackDismissed && q.isEmpty() && tag == null) {
        pickThrowback(allActive)
    } else null

    HomeUiState(
        pinned = pinned,
        sections = sections,
        throwback = throwback,
        isEmpty = visibleNotes.isEmpty(),
        activeTag = tag,
        searchQuery = query,
        searchResults = searchResults,
        sortOrder = prefs.sortOrder,
    )
}.stateIn(...)
```

Lisää `HomeUiState`:hen kenttä:
```kotlin
val sortOrder: SortOrder = SortOrder.UPDATED_NEWEST,
```

Lisää funktio:
```kotlin
fun setSortOrder(order: SortOrder) {
    viewModelScope.launch { userPrefsRepository.setSortOrder(order) }
}
```

Importit:
```kotlin
import fi.mielivihko.app.domain.SortOrder
import fi.mielivihko.app.domain.UserPrefsRepository
import fi.mielivihko.app.util.NoteSorting
```

- [ ] **Step 6: Päivitä HomeViewModel-factory `appViewModel`-kutsussa**

`HomeScreen.kt:81`:
```kotlin
viewModel: HomeViewModel = appViewModel { HomeViewModel(it.noteRepository, it.userPrefsRepository) },
```

- [ ] **Step 7: Build varmistus**

Run: `.\gradlew :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 8: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/util/NoteSorting.kt app/src/test/java/fi/mielivihko/app/util/SortOrderTest.kt app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt
git commit -m "feat: sort order with UserPrefs persistence"
```

---

### Task 2.6: NoteCard päivämäärälabel

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/components/NoteCard.kt`

- [ ] **Step 1: Lisää DateLabel-komponentti**

Avaa `NoteCard.kt`. Lisää `Card`-bodyn loppuun (tagien jälkeen, ennen `Column`-sulkua):

```kotlin
DateLabel(note = note)
```

Ja lisää composable-funktio tiedoston alaosaan:

```kotlin
@Composable
private fun DateLabel(note: Note) {
    val createdLabel = fi.mielivihko.app.util.RelativeTime.format(note.createdAt)
    val edited = note.updatedAt - note.createdAt > 60_000
    val text = if (edited) {
        val updatedLabel = fi.mielivihko.app.util.RelativeTime.format(note.updatedAt)
        "$createdLabel · muokattu $updatedLabel"
    } else createdLabel

    Spacer(Modifier.height(6.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
```

- [ ] **Step 2: Build + install A34**

```powershell
.\gradlew installDebug
& $adb shell am force-stop fi.mielivihko.app.debug
& $adb shell monkey -p fi.mielivihko.app.debug -c android.intent.category.LAUNCHER 1
```

Manuaalitesti:
1. Vanhassa muistiossa näkyy luontipäivä (esim "12.5.")
2. Tänään luotuun "Tänään HH:mm"
3. Muokkauksen jälkeen "·muokattu"-leima ilmestyy
4. Eri vuoden muistioon "12.5.2024"

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/components/NoteCard.kt
git commit -m "feat: show created + edited dates in NoteCard"
```

---

## Vaihe 3 — Visual System v2

### Task 3.1: Inter Variable -fontti bundling

**Files:**
- Create: `app/src/main/res/font/inter_variable.ttf` (lataa)
- Create: `app/src/main/res/font/inter.xml`

- [ ] **Step 1: Lataa Inter Variable**

```powershell
$fontDir = "app\src\main\res\font"
New-Item -ItemType Directory -Force -Path $fontDir | Out-Null
Invoke-WebRequest -Uri "https://github.com/rsms/inter/raw/v4.0/docs/font-files/InterVariable.ttf" -OutFile "$fontDir\inter_variable.ttf"
```

Varmista että tiedosto on suunnilleen 700-800 KB.

- [ ] **Step 2: Luo FontFamily-määrittelytiedosto**

`app/src/main/res/font/inter.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<font-family xmlns:android="http://schemas.android.com/apk/res/android">
    <font
        android:font="@font/inter_variable"
        android:fontStyle="normal"
        android:fontWeight="400" />
    <font
        android:font="@font/inter_variable"
        android:fontStyle="normal"
        android:fontWeight="500" />
    <font
        android:font="@font/inter_variable"
        android:fontStyle="normal"
        android:fontWeight="600" />
</font-family>
```

- [ ] **Step 3: Build varmistus**

Run: `.\gradlew :app:compileDebugKotlin :app:processDebugResources`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/res/font/
git commit -m "feat: bundle Inter Variable font"
```

---

### Task 3.2: Type.kt — Inter-typografia

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/theme/Type.kt`

- [ ] **Step 1: Korvaa Type.kt**

```kotlin
package fi.mielivihko.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import fi.mielivihko.app.R

val InterFamily = FontFamily(
    Font(R.font.inter_variable, FontWeight.Normal),
    Font(R.font.inter_variable, FontWeight.Medium),
    Font(R.font.inter_variable, FontWeight.SemiBold),
)

val MielivihkoTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Medium,
        fontSize = 16.sp, lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Normal,
        fontSize = 17.sp, lineHeight = 26.sp, letterSpacing = 0.1.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Medium,
        fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = InterFamily, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp,
    ),
)
```

- [ ] **Step 2: Build + install**

```powershell
.\gradlew installDebug
& $adb shell am force-stop fi.mielivihko.app.debug
& $adb shell monkey -p fi.mielivihko.app.debug -c android.intent.category.LAUNCHER 1
```

Manuaalitesti:
1. Käynnistä → kirjasimien pitää olla Inter (huomaa "I" ja "f" eri kuin Roboto)
2. Cold start mitattava: <2s (käytä `adb shell am start -W`)

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/theme/Type.kt
git commit -m "feat: switch to Inter Variable typography"
```

---

### Task 3.3: Color.kt — surface-tasot ja scrim

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/theme/Color.kt`

- [ ] **Step 1: Lisää värit**

```kotlin
package fi.mielivihko.app.ui.theme

import androidx.compose.ui.graphics.Color

object MielivihkoColors {
    val BackgroundLight = Color(0xFFFAFAF7)
    val SurfaceLight = Color(0xFFFFFFFF)
    val SurfaceLowLight = Color(0xFFF7F6F1)
    val SurfaceContainerHighLight = Color(0xFFFCFBF7)
    val OnBackgroundLight = Color(0xFF1A1A1B)
    val OnSurfaceVariantLight = Color(0xFF6B6B70)
    val OutlineLight = Color(0x14000000)
    val ScrimBlurLight = Color(0xCCFAFAF7)

    val BackgroundDark = Color(0xFF0B0B0E)
    val SurfaceDark = Color(0xFF1A1A1D)
    val SurfaceLowDark = Color(0xFF18181B)
    val SurfaceContainerHighDark = Color(0xFF22222A)
    val OnBackgroundDark = Color(0xFFEAEAEA)
    val OnSurfaceVariantDark = Color(0xFF9A9AA0)
    val OutlineDark = Color(0x14FFFFFF) // pehmeämpi kuin ennen (oli 0x1F)
    val ScrimBlurDark = Color(0xCC0B0B0E)

    val Accent = Color(0xFFE8A33D)
    val OnAccent = Color(0xFF1A1A1B)
    val AccentSoft = Color(0x1FE8A33D)
    val AccentRipple = Color(0x33E8A33D)

    val Success = Color(0xFF3D8B6B)
    val Danger = Color(0xFFC5544A)

    val NoteColorPeach = Color(0xFFF5D7C2)
    val NoteColorSage = Color(0xFFD0DEC9)
    val NoteColorSky = Color(0xFFC9D9E8)
    val NoteColorOffWhite = Color(0xFFF1EEE6)
}
```

- [ ] **Step 2: Build varmistus**

Run: `.\gradlew :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/theme/Color.kt
git commit -m "feat: extend color system with surface levels and scrim"
```

---

### Task 3.4: NoteCard — pehmeät kortit + tap-scale + 18dp

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/components/NoteCard.kt`

- [ ] **Step 1: Päivitä Card-määrittely**

Etsi `Card`-kutsu (rivit 62-71). Korvaa:

```kotlin
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.scale

// composable runkoon:
val interactionSource = remember { MutableInteractionSource() }
val pressed by interactionSource.collectIsPressedAsState()
val scale by animateFloatAsState(
    targetValue = if (pressed) 0.98f else 1f,
    animationSpec = tween(durationMillis = if (pressed) 80 else 120),
    label = "card-scale",
)
val isDark = isSystemInDarkTheme()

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
    ...
}
```

Päivitä myös `combinedClickable`-kutsu lisäämään `interactionSource = interactionSource, indication = ripple()`:

```kotlin
import androidx.compose.material3.ripple

it.combinedClickable(
    interactionSource = interactionSource,
    indication = ripple(),
    onClick = onClick ?: {},
    onLongClick = onLongClick,
)
```

Päivitä myös `Column`-padding 16.dp → 18.dp.

- [ ] **Step 2: Build + install**

Manuaalitesti:
1. Tap-paine → kortti pienenee hieman ja palautuu
2. Light-modessa: ei border, kevyt varjo
3. Dark-modessa: border näkyvissä, ei varjoa

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/components/NoteCard.kt
git commit -m "feat: NoteCard 18dp radius, tap-scale, soft shadow in light mode"
```

---

### Task 3.5: BottomCaptureBar tap-scale

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/components/BottomCaptureBar.kt`

- [ ] **Step 1: Lisää scale-animaatio**

Korvaa `Button`-kutsun ympäristö:

```kotlin
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.scale

val interactionSource = remember { MutableInteractionSource() }
val pressed by interactionSource.collectIsPressedAsState()
val scale by animateFloatAsState(
    targetValue = if (pressed) 0.96f else 1f,
    animationSpec = tween(if (pressed) 80 else 140),
    label = "fab-scale",
)

Button(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .height(56.dp)
        .scale(scale),
    ...
)
```

- [ ] **Step 2: Build + commit**

```powershell
.\gradlew :app:compileDebugKotlin
git add app/src/main/java/fi/mielivihko/app/ui/components/BottomCaptureBar.kt
git commit -m "feat: BottomCaptureBar tap-scale 0.96"
```

---

### Task 3.6: Spacing-päivitykset feedissä

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt`

- [ ] **Step 1: Päivitä Feed:n LazyColumn**

`Feed`-funktion `verticalArrangement = Arrangement.spacedBy(8.dp)` → `10.dp`.

- [ ] **Step 2: Build + commit**

```powershell
.\gradlew :app:compileDebugKotlin
git add app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt
git commit -m "feat: increase feed item spacing to 10dp"
```

---

## Vaihe 4 — Modernit lisäykset

### Task 4.1: Top-bar blur scrollatessa

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt`

- [ ] **Step 1: Lisää blur HomeTopBariin**

Vaadittavat importit:
```kotlin
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
```

Päivitä `HomeScreen`-funktio: lisää `LazyListState` ja siirrä Feed-`LazyColumn` käyttämään sitä, sekä välitä `firstVisibleItemScrollOffset` HomeTopBariin parametrina.

```kotlin
// HomeScreen-Composable runkoon, ennen Scaffoldia:
val listState = androidx.compose.foundation.lazy.rememberLazyListState()
val isScrolled = listState.firstVisibleItemScrollOffset > 4 ||
    listState.firstVisibleItemIndex > 0
```

Päivitä `HomeTopBar(searchQuery = ..., onSearchChange = ..., activeTag = ..., onClearTag = ..., isScrolled = isScrolled)` ja `Feed(... listState = listState, ...)`.

`HomeTopBar`-funktiossa:

```kotlin
@Composable
private fun HomeTopBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    activeTag: String?,
    onClearTag: () -> Unit,
    isScrolled: Boolean,
) {
    val isDark = isSystemInDarkTheme()
    val scrim = if (isDark) MielivihkoColors.ScrimBlurDark else MielivihkoColors.ScrimBlurLight
    val topBarBg = if (isScrolled) {
        if (isDark) MielivihkoColors.SurfaceContainerHighDark else MielivihkoColors.SurfaceContainerHighLight
    } else MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(topBarBg)
            .let { mod ->
                if (isScrolled && Build.VERSION.SDK_INT >= 31) {
                    mod.graphicsLayer {
                        renderEffect = RenderEffect
                            .createBlurEffect(8f, 8f, Shader.TileMode.CLAMP)
                            .asComposeRenderEffect()
                    }
                } else mod
            }
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) { ... }
```

`Feed`-funktiossa:

```kotlin
private fun Feed(
    ...
    listState: LazyListState,
) {
    LazyColumn(
        state = listState,
        ...
    )
}
```

Importit (HomeScreen.kt yläosa):
```kotlin
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import fi.mielivihko.app.ui.theme.MielivihkoColors
```

- [ ] **Step 2: Build + install A34**

Manuaalitesti:
1. Käynnistä → top bar saman taustan kanssa kuin background
2. Scrollaa alas → top bar saa blur-efektin (Android 12+)
3. Scrollaa takaisin ylös → tausta palautuu

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt
git commit -m "feat: top bar blur on scroll (Android 12+)"
```

---

### Task 4.2: SkeletonNoteCard + isInitialLoad

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/ui/components/SkeletonNoteCard.kt`
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt`
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt`

- [ ] **Step 1: Luo SkeletonNoteCard**

```kotlin
package fi.mielivihko.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun SkeletonNoteCard(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton-alpha",
    )
    val base = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha * 0.3f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(18.dp),
    ) {
        Box(Modifier.fillMaxWidth(0.7f).height(18.dp).clip(RoundedCornerShape(4.dp)).background(base))
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp)).background(base))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(0.5f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(base))
    }
}
```

- [ ] **Step 2: Lisää isInitialLoad HomeUiStateen**

`HomeViewModel.kt`:

```kotlin
data class HomeUiState(
    val pinned: List<Note> = emptyList(),
    val sections: List<FeedSection> = emptyList(),
    val throwback: Throwback? = null,
    val isEmpty: Boolean = true,
    val activeTag: String? = null,
    val searchQuery: String = "",
    val searchResults: List<Note>? = null,
    val sortOrder: SortOrder = SortOrder.UPDATED_NEWEST,
    val isInitialLoad: Boolean = true,
)
```

`combine`-blockin sisällä, palauttamisessa: `isInitialLoad = false`. Initial value `combine`:n alussa: `HomeUiState(isInitialLoad = true)` (jo ok).

- [ ] **Step 3: Lisää 120ms viive HomeScreen-renderissä**

`HomeScreen`:n `when {}`-blockiin uusi haara:

```kotlin
state.isInitialLoad -> {
    var showSkeleton by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120)
        showSkeleton = true
    }
    if (showSkeleton) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            repeat(4) { SkeletonNoteCard() }
        }
    }
}
```

Aseta tämä BEFORE `state.isEmpty`-haaran (muuten tyhjä alkutila ei näytä skeletonia ennenkuin data tulee).

- [ ] **Step 4: Build + install**

Manuaalitesti: cold start → näkyykö hetkellinen skeleton (jos data lataus on hidas; A34:lla saattaa olla niin nopea ettei näy).

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/components/SkeletonNoteCard.kt app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt
git commit -m "feat: skeleton loading with 120ms gate"
```

---

### Task 4.3: Compact mode integraatio NoteCardiin

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/components/NoteCard.kt`
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt`
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt`

- [ ] **Step 1: Lisää compactMode HomeUiState:hen**

```kotlin
val compactMode: Boolean = false,
```

ja `combine`-blokissa: `compactMode = prefs.compactMode`.

- [ ] **Step 2: Päivitä NoteCard ottamaan compact-parametri**

```kotlin
@Composable
fun NoteCard(
    note: Note,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
) {
    ...
    Column(
        modifier = Modifier.padding(if (compact) 12.dp else 18.dp).weight(1f),
    ) { ... }
    ...
}
```

`TextNoteContent` ottaa myös:

```kotlin
@Composable
private fun TextNoteContent(note: Note, compact: Boolean) {
    Text(
        text = note.body,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = if (compact) 4 else 6,
        overflow = TextOverflow.Ellipsis,
    )
}
```

`TagRow`:

```kotlin
tags.take(if (compact) 3 else 5).forEach { ... }
```

- [ ] **Step 3: Välitä compact NoteRowista**

Korvaa `NoteCard(...)`-kutsu HomeScreen.kt:n `NoteRow`-funktiossa lisäämään `compact = compact`. NoteRow saa parametriin `compact`.

`Feed`-funktioon parametri `compact: Boolean` ja sieltä jokainen `NoteRow`-kutsu saa sen.

`HomeScreen`-funktiossa:

```kotlin
Feed(
    ...
    compact = state.compactMode,
    ...
)
```

`LazyColumn`-`verticalArrangement` myös reagoi:

```kotlin
verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
```

- [ ] **Step 4: Build varmistus**

Run: `.\gradlew :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/components/NoteCard.kt app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt
git commit -m "feat: compact mode reduces padding, lines, tag count"
```

---

## Vaihe 5 — WOW-hetket

### Task 5.1: ConfettiOverlay-komponentti

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/ui/components/ConfettiOverlay.kt`

- [ ] **Step 1: Implementoi simple particle overlay**

```kotlin
package fi.mielivihko.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import fi.mielivihko.app.ui.theme.MielivihkoColors
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ConfettiOverlay(visible: Boolean, onFinished: () -> Unit) {
    if (!visible) return

    val particles = remember {
        List(24) {
            Particle(
                color = listOf(
                    MielivihkoColors.Accent,
                    MielivihkoColors.NoteColorSage,
                    MielivihkoColors.NoteColorSky,
                ).random(),
                angleDeg = Random.nextFloat() * 360f,
                speed = Random.nextFloat() * 600f + 400f,
                rotationSpeed = Random.nextFloat() * 720f - 360f,
                size = Random.nextFloat() * 6f + 4f,
            )
        }
    }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(1200, easing = LinearOutSlowInEasing))
        onFinished()
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val centerX = size.width / 2
        val centerY = size.height * 0.55f
        particles.forEach { p ->
            val rad = Math.toRadians(p.angleDeg.toDouble())
            val t = progress.value
            val gravityPull = 0.5f * 1500f * t * t
            val px = centerX + (cos(rad) * p.speed * t).toFloat()
            val py = centerY + (sin(rad) * p.speed * t).toFloat() + gravityPull
            val alpha = (1f - t * t).coerceIn(0f, 1f)
            rotate(degrees = p.rotationSpeed * t, pivot = Offset(px, py)) {
                drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(px - p.size / 2, py - p.size / 2),
                    size = Size(p.size, p.size * 1.5f),
                )
            }
        }
    }
}

private data class Particle(
    val color: Color,
    val angleDeg: Float,
    val speed: Float,
    val rotationSpeed: Float,
    val size: Float,
)
```

- [ ] **Step 2: Build varmistus**

Run: `.\gradlew :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/components/ConfettiOverlay.kt
git commit -m "feat: ConfettiOverlay with 24 particles"
```

---

### Task 5.2: HomeViewModel milestone-detection

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt`

- [ ] **Step 1: Lisää milestone-event ja flow**

```kotlin
sealed interface HomeEvent {
    data class Archived(val id: String) : HomeEvent
    data class Pinned(val id: String, val isPinned: Boolean) : HomeEvent
    data class Milestone(val count: Int) : HomeEvent
}
```

Lisää funktio:

```kotlin
private val MILESTONES = setOf(1, 10, 50, 100, 500)

fun checkMilestone() {
    viewModelScope.launch {
        val activeCount = repo.observeActive().first().size
        val seen = userPrefsRepository.observe().first().milestonesSeen
        if (activeCount in MILESTONES && activeCount !in seen) {
            userPrefsRepository.addMilestone(activeCount)
            _events.send(HomeEvent.Milestone(activeCount))
        }
    }
}
```

Importit:
```kotlin
import kotlinx.coroutines.flow.first
```

- [ ] **Step 2: Triggeröi capturen jälkeen**

`MielivihkoApp.kt` — kun CaptureSheet sulkeutuu, kutsu `homeViewModel.checkMilestone()`.

```kotlin
// MielivihkoApp.kt
val homeVm: HomeViewModel = appViewModel { HomeViewModel(it.noteRepository, it.userPrefsRepository) }

CaptureSheet(
    onDismiss = {
        showCapture = false
        homeVm.checkMilestone()
    },
)
```

(Mukauta käytäväksi nykyisen App-rakenteen mukaan; jos rakenne eri, sijoita kutsu CaptureSheet `onDismiss`-kallbäkin yhteyteen.)

- [ ] **Step 3: Build + commit**

```powershell
.\gradlew :app:compileDebugKotlin
git add app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt app/src/main/java/fi/mielivihko/app/ui/MielivihkoApp.kt
git commit -m "feat: milestone detection at 1, 10, 50, 100, 500"
```

---

### Task 5.3: CoachmarkOverlay-komponentti

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/ui/components/CoachmarkOverlay.kt`

- [ ] **Step 1: Implementoi**

```kotlin
package fi.mielivihko.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun BoxScope.CoachmarkOverlay(visible: Boolean, onDismiss: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            delay(1500)
            show = true
        } else show = false
    }

    AnimatedVisibility(
        visible = show,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(150)),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.inverseSurface)
                .clickable { show = false; onDismiss() }
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Text(
                text = "Aloita tästä → Kirjoita ensimmäinen muistio",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}
```

- [ ] **Step 2: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/components/CoachmarkOverlay.kt
git commit -m "feat: CoachmarkOverlay tooltip"
```

---

### Task 5.4: Coachmark + Confetti integraatio HomeScreeniin

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt`
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt`

- [ ] **Step 1: Lisää HomeUiStateen coachmarkSeen**

`HomeUiState`:

```kotlin
val coachmarkSeen: Boolean = false,
```

`combine`-blokissa: `coachmarkSeen = prefs.coachmarkSeen`.

Lisää funktio:
```kotlin
fun markCoachmarkSeen() {
    viewModelScope.launch { userPrefsRepository.markCoachmarkSeen() }
}
```

- [ ] **Step 2: Integroi HomeScreeniin**

`HomeScreen`-Composable-funktion lopussa, ennen `actionSheetNote?.let`:

```kotlin
var milestoneVisible by remember { mutableStateOf(false) }

LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
        when (event) {
            is HomeEvent.Archived -> { /* ... existing ... */ }
            is HomeEvent.Pinned -> Unit
            is HomeEvent.Milestone -> {
                milestoneVisible = true
                snackbarHostState.showSnackbar("🎉 ${event.count} muistiota tallessa!")
            }
        }
    }
}
```

Wrap Scaffoldin sisältö Boxiin overlayille:

```kotlin
Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(...) { ... }

    CoachmarkOverlay(
        visible = state.isEmpty && !state.coachmarkSeen,
        onDismiss = { viewModel.markCoachmarkSeen() },
    )

    ConfettiOverlay(
        visible = milestoneVisible,
        onFinished = { milestoneVisible = false },
    )
}
```

Importit:
```kotlin
import fi.mielivihko.app.ui.components.CoachmarkOverlay
import fi.mielivihko.app.ui.components.ConfettiOverlay
```

- [ ] **Step 3: Markkaa coachmark seen kun käyttäjä tap-painaa captureen**

`BottomCaptureBar(onClick = { ... })` callbackissa:
```kotlin
viewModel.markCoachmarkSeen()
```

- [ ] **Step 4: Build + install A34**

Manuaalitesti:
1. Tyhjennä DataStore (poista app, asenna uudelleen)
2. Käynnistä → 1.5s viiveellä coachmark näkyviin
3. Tap captureen → coachmark katoaa, ei tule takaisin
4. Luo 1. muistio → confetti + snackbar "🎉 1 muistiota tallessa!"

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt
git commit -m "feat: integrate confetti + coachmark in HomeScreen"
```

---

### Task 5.5: Theme.kt — dynamicColor + ThemeMode

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/theme/Theme.kt`

- [ ] **Step 1: Päivitä Theme**

```kotlin
package fi.mielivihko.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import fi.mielivihko.app.domain.ThemeMode
import fi.mielivihko.app.ui.theme.MielivihkoColors as MC

private val LightScheme = lightColorScheme(
    primary = MC.Accent, onPrimary = MC.OnAccent,
    primaryContainer = MC.AccentSoft, onPrimaryContainer = MC.OnBackgroundLight,
    background = MC.BackgroundLight, onBackground = MC.OnBackgroundLight,
    surface = MC.SurfaceLight, onSurface = MC.OnBackgroundLight,
    surfaceVariant = MC.SurfaceLight, onSurfaceVariant = MC.OnSurfaceVariantLight,
    outline = MC.OutlineLight,
    error = MC.Danger, onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = MC.Accent, onPrimary = MC.OnAccent,
    primaryContainer = MC.AccentSoft, onPrimaryContainer = MC.OnBackgroundDark,
    background = MC.BackgroundDark, onBackground = MC.OnBackgroundDark,
    surface = MC.SurfaceDark, onSurface = MC.OnBackgroundDark,
    surfaceVariant = MC.SurfaceDark, onSurfaceVariant = MC.OnSurfaceVariantDark,
    outline = MC.OutlineDark,
    error = MC.Danger, onError = Color.White,
)

@Composable
fun MielivihkoTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.AUTO -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val ctx = LocalContext.current
    val baseColors = when {
        dynamicColor && Build.VERSION.SDK_INT >= 31 -> {
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkScheme
        else -> LightScheme
    }

    // Säilytä amber-aksentti FAB:ssa ja pin-ikoneissa vaikka käyttäjä valitsisi Material You:n
    val colors = baseColors.copy(
        primary = MC.Accent,
        onPrimary = MC.OnAccent,
        primaryContainer = MC.AccentSoft,
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colors,
        typography = MielivihkoTypography,
        content = content,
    )
}
```

- [ ] **Step 2: Päivitä MielivihkoApp.kt-call**

`ui/MielivihkoApp.kt`:n teema-wrappauksessa hae `prefs`-flow ja välitä `themeMode` ja `dynamicColor`. Esim:

```kotlin
val prefs by appContainer.userPrefsRepository.observe()
    .collectAsStateWithLifecycle(initialValue = UserPreferences())

MielivihkoTheme(
    themeMode = prefs.themeMode,
    dynamicColor = prefs.dynamicColor,
) { ... }
```

Importti:
```kotlin
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.mielivihko.app.domain.UserPreferences
```

- [ ] **Step 3: Build + commit**

```powershell
.\gradlew :app:compileDebugKotlin
git add app/src/main/java/fi/mielivihko/app/ui/theme/Theme.kt app/src/main/java/fi/mielivihko/app/ui/MielivihkoApp.kt
git commit -m "feat: dynamic color + ThemeMode support"
```

---

## Vaihe 6 — Asetukset-näyttö

### Task 6.1: SettingsViewModel

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/ui/settings/SettingsViewModel.kt`

- [ ] **Step 1: Implementoi**

```kotlin
package fi.mielivihko.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.mielivihko.app.domain.SortOrder
import fi.mielivihko.app.domain.ThemeMode
import fi.mielivihko.app.domain.UserPreferences
import fi.mielivihko.app.domain.UserPrefsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val prefs: UserPrefsRepository,
) : ViewModel() {

    val state: StateFlow<UserPreferences> = prefs.observe().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = UserPreferences(),
    )

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { prefs.setDynamicColor(enabled) }
    fun setCompactMode(enabled: Boolean) = viewModelScope.launch { prefs.setCompactMode(enabled) }
    fun setSortOrder(order: SortOrder) = viewModelScope.launch { prefs.setSortOrder(order) }
}
```

- [ ] **Step 2: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/settings/SettingsViewModel.kt
git commit -m "feat: SettingsViewModel"
```

---

### Task 6.2: SettingsScreen UI

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/ui/settings/SettingsScreen.kt`

- [ ] **Step 1: Implementoi M3 ListItem-näkymä**

```kotlin
package fi.mielivihko.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.mielivihko.app.domain.SortOrder
import fi.mielivihko.app.domain.ThemeMode
import fi.mielivihko.app.ui.appViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = appViewModel { SettingsViewModel(it.userPrefsRepository) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var themePickerOpen by remember { mutableStateOf(false) }
    var sortPickerOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Asetukset") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Takaisin")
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
            Spacer(Modifier.weight(1f))
            ListItem(
                headlineContent = { Text("Mielivihko v0.3 · suomalaista käsityötä") },
                supportingContent = { Text("Tehty Suomessa Petteri Scaevolan toimesta") },
            )
        }
    }

    if (themePickerOpen) {
        AlertDialog(
            onDismissRequest = { themePickerOpen = false },
            title = { Text("Teema") },
            text = {
                Column {
                    ThemeMode.values().forEach { mode ->
                        Row(modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setThemeMode(mode)
                                themePickerOpen = false
                            }
                            .padding(vertical = 12.dp),
                        ) {
                            RadioButton(
                                selected = state.themeMode == mode,
                                onClick = null,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(themeLabel(mode))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { themePickerOpen = false }) { Text("OK") }
            },
        )
    }

    if (sortPickerOpen) {
        AlertDialog(
            onDismissRequest = { sortPickerOpen = false },
            title = { Text("Järjestys") },
            text = {
                Column {
                    SortOrder.values().forEach { order ->
                        Row(modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setSortOrder(order)
                                sortPickerOpen = false
                            }
                            .padding(vertical = 12.dp),
                        ) {
                            RadioButton(selected = state.sortOrder == order, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(sortLabel(order))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sortPickerOpen = false }) { Text("OK") }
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
```

- [ ] **Step 2: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/settings/SettingsScreen.kt
git commit -m "feat: SettingsScreen with theme, dynamic color, compact, sort"
```

---

### Task 6.3: Navigaatio: sort + settings -ikonit + reitti

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt`
- Modify: `app/src/main/java/fi/mielivihko/app/ui/MielivihkoApp.kt`

- [ ] **Step 1: Lisää sort + settings -ikonit hakubaariin**

`HomeTopBar`:n hakubaarin Row:hun (X-ikonin jälkeen):

```kotlin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapVert

// Row sisällössä, X:n jälkeen:
IconButton(
    onClick = onSortClick,
    modifier = Modifier.size(32.dp),
) {
    Icon(
        imageVector = Icons.Rounded.SwapVert,
        contentDescription = "Järjestys",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}
IconButton(
    onClick = onSettingsClick,
    modifier = Modifier.size(32.dp),
) {
    Icon(
        imageVector = Icons.Rounded.Settings,
        contentDescription = "Asetukset",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}
```

`HomeTopBar`-funktio saa parametrit `onSortClick` ja `onSettingsClick`. `HomeScreen` välittää ne.

- [ ] **Step 2: Sort-bottom-sheet HomeScreeniin**

```kotlin
var sortSheetOpen by remember { mutableStateOf(false) }

if (sortSheetOpen) {
    SortBottomSheet(
        current = state.sortOrder,
        onSelect = { viewModel.setSortOrder(it); sortSheetOpen = false },
        onDismiss = { sortSheetOpen = false },
    )
}
```

`HomeTopBar(onSortClick = { sortSheetOpen = true }, onSettingsClick = onSettingsClick, ...)`.

`HomeScreen`-Composable saa parametrin `onSettingsClick: () -> Unit`.

Importit:
```kotlin
import fi.mielivihko.app.ui.components.SortBottomSheet
```

- [ ] **Step 3: Lisää reitti MielivihkoApp.kt:ssä**

Tutki nykyinen navigaatio (vaiheen aikana — todennäköisesti sealed class screen-state). Lisää uusi screen:

```kotlin
sealed interface Screen {
    object Home : Screen
    object Settings : Screen
    data class ListDetail(val id: String) : Screen
}

var screen: Screen by remember { mutableStateOf(Screen.Home) }

when (val s = screen) {
    Screen.Home -> HomeScreen(
        onCaptureClick = { showCapture = true },
        onChecklistOpen = { screen = Screen.ListDetail(it.id) },
        onSettingsClick = { screen = Screen.Settings },
    )
    Screen.Settings -> SettingsScreen(onBack = { screen = Screen.Home })
    is Screen.ListDetail -> ListDetailScreen(noteId = s.id, onBack = { screen = Screen.Home })
}
```

(Mukauta nykyiseen rakenteeseen — todennäköisesti olemassaoleva navigaatio on `MielivihkoApp.kt`:ssa noinkin.)

- [ ] **Step 4: Build + install A34**

Manuaalitesti:
1. Hakubaari saa kaksi ikonia oikealla: ⇅ ja ⚙
2. Tap ⇅ → SortBottomSheet, vaihda → feed päivittyy
3. Tap ⚙ → SettingsScreen aukeaa
4. Asetuksissa: vaihda teema → toimii
5. Material You ON (Android 12+) → tausta saa tendenssin järjestelmän väristä, mutta FAB pysyy amber
6. Compact ON → kortit kompaktimmat
7. Back-nappi → palaa Homeen

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt app/src/main/java/fi/mielivihko/app/ui/MielivihkoApp.kt
git commit -m "feat: sort + settings icons in top bar with navigation"
```

---

## Vaihe 7 — QA + perinteinen regressiotesti

### Task 7.1: Cold-start mittaus

- [ ] **Step 1: Mittaa cold-start A34:lla**

```powershell
& $adb shell am force-stop fi.mielivihko.app.debug
& $adb shell am start -W -n fi.mielivihko.app.debug/fi.mielivihko.app.MainActivity
```

Toista 5 kertaa. Tarkista TotalTime ja WaitTime.
Expected: <2000ms tavoite, <1500ms hyvä tulos.

Jos >1500ms regression havaittu vrt. v0.2:ksi (joka oli <2s), tarkista:
- Inter-fontti latenssi: `adb logcat | findstr Choreographer`
- Compose-recomposition-määrä `androidx.compose.ui.tooling.preview` -tagissa

Jos cold-start regressed: harkitse Inter-fontin lazy-load (esim. ekan composen jälkeen).

---

### Task 7.2: Manuaalinen testilista (12 kohtaa Petterille)

Aja jokainen testi ja merkitse onko ok / ei. Bugiraportointi numerolla.

- [ ] **1. Tap-edit text**: tap text-muistioon → editor aukeaa, kursori loppuun, näppäimistö ylhäällä <250ms
- [ ] **2. Auto-save back**: muokkaa, paina back → tallentuu, "muokattu" -leima näkyviin korttiin
- [ ] **3. Empty body confirm**: avaa muistio, tyhjennä body, paina back → "Poista muistio?" -dialogi
- [ ] **4. Sort UPDATED_NEWEST**: oletus, viimeksi muokatut yläosassa
- [ ] **5. Sort CREATED_OLDEST**: vanhimmat yläosassa, ryhmäotsikot oikein
- [ ] **6. Asetukset → Material You ON**: Android 12+ — teeman taustasävy muuttuu järjestelmän mukaan, FAB pysyy amber
- [ ] **7. Compact mode ON**: kortit kompaktimmat, body 4 riviä, 3 tagia
- [ ] **8. Skeleton-loading**: cold start → näkyykö skeleton 120ms+ ennen ekoja kortteja
- [ ] **9. Top-bar blur**: scrollaa alas → blur näkyy hakubaarin alla (Android 12+)
- [ ] **10. Päiväykset**: vanha muistio "12.5.", tänään "Tänään 14:30", muokattu "·muokattu juuri nyt"
- [ ] **11. Confetti milestone 1**: poista kaikki, luo 1. → 🎉 partikkelit + snackbar
- [ ] **12. Coachmark**: poista app, asenna uudelleen, käynnistä → 1.5s viiveen jälkeen tooltip
- [ ] **13. Regressio: Pin/swipe/long-press**: pin toimii, swipe-arkistoi toimii, long-press → action sheet
- [ ] **14. Regressio: CHECKLIST tap**: napauta lista-muistiota → ListDetailScreen aukeaa (ei editor)
- [ ] **15. Regressio: hakua ja tagi-suodatusta**: toimivat normaalisti

---

### Task 7.3: Final commit + PR

- [ ] **Step 1: Lopeta TODO-kommenttien tarkistus**

Hae mahdolliset placeholderit:

Run: `Grep` koodin yli, etsi "TODO" tai "FIXME" tai "// since no edit yet" -merkit.

Jos löytyy → korjaa.

- [ ] **Step 2: Final commit**

```powershell
git status
# jos jotain stagaamatonta:
git add -A
git commit -m "chore: final polish for Modern 2026 redesign"
```

---

## Riippuvuudet ja järjestys

```
Vaihe 1 (Foundation)
  └─> Vaihe 2 (Tap-edit, sort, päiväykset)
       └─> Vaihe 3 (Visual System)
            └─> Vaihe 4 (Skeleton, blur, compact)
                 └─> Vaihe 5 (Confetti, coachmark, dynamic color)
                      └─> Vaihe 6 (Asetukset)
                           └─> Vaihe 7 (QA)
```

Jokainen vaihe on commitable ja installable A34:lle. Älä jatka seuraavaan vaiheeseen ennen kuin nykyinen vaihe asentuu ja perustestit menevät läpi.

---

## Self-review checklist

✅ **Spec coverage** — jokainen 12 featureista (F1-F12) sekä §1 visual system on katettu vähintään yhdellä taskilla.
✅ **Type consistency** — `SortOrder.UPDATED_NEWEST/CREATED_NEWEST/CREATED_OLDEST` käytetään johdonmukaisesti, `UserPreferences`-kentät vastaavat repository-API:a.
✅ **Placeholder-vapaa** — kaikki koodit annettu, ei "TODO" tai "implementoi myöhemmin"-rivejä.
✅ **TDD missä mahdollista** — RelativeTime ja NoteSorting kirjoitetaan testit-ensin (T1.6, T2.5).
✅ **Frequent commits** — jokainen task päättyy commit-vaiheeseen.
✅ **Build + install A34** -ohjeet jokaisessa UI-vaiheessa.
