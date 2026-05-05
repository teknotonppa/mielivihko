# Mielivihko — Ruksattavat muistio-rivit (List Mode) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Korvata etusivun korttinäkymä rivinäkymällä, jossa jokainen text-muistio on ruksattava. Tehdyt liukuvat omaan osioon, lista-muistiot säilyvät ja deriveävät done-tilansa sub-itemeistä. Tiheys 4 → 9–11 muistiota näkyvissä.

**Architecture:** Lisätään `Note.done` + `doneAt`, repository-metodi `setDone` (TEXT) + `recomputeListDone` (CHECKLIST), HomeViewModel splittaa `open` + `done`, uusi `NoteRow`-komposiitti korvaa `NoteCard` etusivulla. JSON-store backward-compat.

**Tech Stack:** Kotlin 2.2.10, Jetpack Compose (BOM 2024.12.01), Material 3, DataStore Preferences, org.json. **Ei Hiltiä, ei Roomia.**

**Build & deploy** (Petteri, Windows + Samsung A34):
```powershell
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
.\gradlew installDebug
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb shell am force-stop fi.mielivihko.app.debug
& $adb shell monkey -p fi.mielivihko.app.debug -c android.intent.category.LAUNCHER 1
```

**Spec-viittaus:** [docs/superpowers/specs/2026-05-05-checkable-notes-row-design.md](../specs/2026-05-05-checkable-notes-row-design.md)

---

## File Structure

### Uudet tiedostot
```
ui/components/
└── NoteRow.kt                                  (T6, korvaa NoteCardin etusivulla)

src/test/.../domain/
├── NoteJsonRoundTripTest.kt                    (T4, done/doneAt persistointi)
├── RecomputeListDoneTest.kt                    (T3, derive-logiikka)
└── HomeViewModelDoneSplitTest.kt               (T5, open/done split + auto-unpin)
```

### Muokattavat tiedostot
```
domain/
├── Note.kt                                     (T1, +done, +doneAt)
└── NoteRepository.kt                           (T2, +setDone)

data/repository/
└── NoteRepositoryImpl.kt                       (T3, T4, setDone + recomputeListDone + JSON)

ui/home/
├── HomeViewModel.kt                            (T5, doneSection, auto-unpin)
└── HomeScreen.kt                               (T7, NoteRow + Tehdyt sticky)

ui/components/
└── NoteActionSheet.kt                          (T8, "Merkitse tehdyksi")

res/values/
└── strings.xml                                 (T9, 6 uutta stringiä)
res/values-en/
└── strings.xml                                 (T9, jos olemassa)
```

### Pidetään ennallaan
- `NoteCard.kt` säilyy referenssinä — ei poisteta vielä, jos editor/preview tarvitsee
- `ListDetailScreen.kt` ei muutu (toggle-logiikka on repository-tasolla)
- `NoteEditorSheet.kt` ei suoraan, mutta NoteActionSheet-käytöstä saa "Merkitse tehdyksi"

---

## Task 1: Lisää `done` ja `doneAt` Note-malliin

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/domain/Note.kt`

- [ ] **Step 1.1: Päivitä Note data class**

```kotlin
data class Note(
    val id: String,
    val body: String,
    val derivedTitle: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val archivedAt: Long? = null,
    val deletedAt: Long? = null,
    val pinned: Boolean = false,
    val pinnedOrder: Int? = null,
    val color: NoteColor = NoteColor.NONE,
    val tags: List<String> = emptyList(),
    val type: NoteType = NoteType.TEXT,
    val checklistItems: List<ChecklistItem> = emptyList(),
    val done: Boolean = false,
    val doneAt: Long? = null,
)
```

- [ ] **Step 1.2: Compile & confirm — ei rikkoja**

Run: `.\gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL. Olemassa olevien call siteiden ei tarvitse tietää uusista kentistä (oletukset hoitavat).

- [ ] **Step 1.3: Aja olemassa olevat testit (regressio-tarkistus)**

Run: `.\gradlew testDebugUnitTest`
Expected: 41/41 tests pass.

- [ ] **Step 1.4: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/domain/Note.kt
git commit -m "feat(domain): add done + doneAt fields to Note"
```

---

## Task 2: Lisää `setDone` repository-rajapintaan

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/domain/NoteRepository.kt`

- [ ] **Step 2.1: Lisää interface-metodi**

Lisää `togglePin`-metodin viereen:

```kotlin
suspend fun setDone(id: String, done: Boolean)
```

Lopullinen tiedosto:

```kotlin
package fi.mielivihko.app.domain

import kotlinx.coroutines.flow.Flow

interface NoteRepository {
    fun observeActive(): Flow<List<Note>>
    fun observeArchived(): Flow<List<Note>>
    fun observeById(id: String): Flow<Note?>
    suspend fun getById(id: String): Note?

    suspend fun saveText(body: String): Note
    suspend fun saveList(title: String, items: List<ChecklistItem>): Note

    suspend fun update(note: Note)
    suspend fun renameList(id: String, newTitle: String)
    suspend fun addItem(noteId: String, text: String): ChecklistItem
    suspend fun addSubItem(noteId: String, parentItemId: String, text: String): ChecklistItem
    suspend fun toggleItem(noteId: String, itemId: String)
    suspend fun updateItemText(noteId: String, itemId: String, text: String)
    suspend fun deleteItem(noteId: String, itemId: String)

    suspend fun archive(id: String)
    suspend fun unarchive(id: String)
    suspend fun softDelete(id: String)
    suspend fun hardDelete(id: String)

    suspend fun togglePin(id: String)
    suspend fun setColor(id: String, color: NoteColor)
    suspend fun setDone(id: String, done: Boolean)
}
```

- [ ] **Step 2.2: Compile — odotettava virhe**

Run: `.\gradlew compileDebugKotlin`
Expected: FAIL — `NoteRepositoryImpl` ei toteuta `setDone`. Tämä on tarkoituksellista, korjataan T3:ssa.

---

## Task 3: Toteuta `setDone` ja `recomputeListDone` (TDD)

**Files:**
- Create: `app/src/test/java/fi/mielivihko/app/domain/RecomputeListDoneTest.kt`
- Modify: `app/src/main/java/fi/mielivihko/app/data/repository/NoteRepositoryImpl.kt`

Lähestymistapa: kapseloi derive-logiikka erikseen testattavaksi, sitten kutsu sitä `toggleItem`- ja muista listaan vaikuttavista metodeista.

- [ ] **Step 3.1: Kirjoita falliva testi derive-puhtaaseen funktioon**

Luo `app/src/test/java/fi/mielivihko/app/domain/RecomputeListDoneTest.kt`:

```kotlin
package fi.mielivihko.app.domain

import fi.mielivihko.app.util.recomputeListDone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class RecomputeListDoneTest {

    private fun listNote(items: List<ChecklistItem>, done: Boolean = false, doneAt: Long? = null): Note =
        Note(
            id = "n1",
            body = "Lista",
            derivedTitle = "Lista",
            createdAt = 1_000L,
            updatedAt = 1_000L,
            type = NoteType.CHECKLIST,
            checklistItems = items,
            done = done,
            doneAt = doneAt,
        )

    @Test fun `empty list stays open`() {
        val note = listNote(emptyList())
        val result = recomputeListDone(note, now = 5_000L)
        assertEquals(false, result.done)
        assertNull(result.doneAt)
    }

    @Test fun `all items checked sets done with doneAt`() {
        val items = listOf(
            ChecklistItem(id = "a", text = "Maito", checked = true),
            ChecklistItem(id = "b", text = "Juusto", checked = true),
        )
        val result = recomputeListDone(listNote(items), now = 5_000L)
        assertEquals(true, result.done)
        assertEquals(5_000L, result.doneAt)
    }

    @Test fun `one unchecked item flips list back to open and clears doneAt`() {
        val items = listOf(
            ChecklistItem(id = "a", text = "Maito", checked = true),
            ChecklistItem(id = "b", text = "Juusto", checked = false),
        )
        val result = recomputeListDone(
            listNote(items, done = true, doneAt = 4_000L),
            now = 5_000L,
        )
        assertEquals(false, result.done)
        assertNull(result.doneAt)
    }

    @Test fun `already-done list stays done with same doneAt when nothing changes`() {
        val items = listOf(ChecklistItem(id = "a", text = "Maito", checked = true))
        val result = recomputeListDone(
            listNote(items, done = true, doneAt = 4_000L),
            now = 5_000L,
        )
        assertEquals(true, result.done)
        assertEquals(4_000L, result.doneAt)
    }

    @Test fun `text-type note is returned unchanged`() {
        val text = Note(
            id = "t1",
            body = "Hei",
            derivedTitle = "Hei",
            createdAt = 1_000L,
            updatedAt = 1_000L,
            type = NoteType.TEXT,
        )
        val result = recomputeListDone(text, now = 5_000L)
        assertEquals(text, result)
    }

    @Test fun `list flipping to done auto-unpins`() {
        val items = listOf(ChecklistItem(id = "a", text = "Maito", checked = true))
        val pinnedNote = listNote(items).copy(pinned = true, pinnedOrder = 0)
        val result = recomputeListDone(pinnedNote, now = 5_000L)
        assertEquals(true, result.done)
        assertEquals(false, result.pinned)
        assertNull(result.pinnedOrder)
    }
}
```

- [ ] **Step 3.2: Aja testi — odotettava fail**

Run: `.\gradlew testDebugUnitTest --tests "fi.mielivihko.app.domain.RecomputeListDoneTest"`
Expected: COMPILATION FAIL — `recomputeListDone` ei ole olemassa.

- [ ] **Step 3.3: Toteuta `recomputeListDone` puhtaana funktiona**

Luo uusi tiedosto `app/src/main/java/fi/mielivihko/app/util/RecomputeListDone.kt`:

```kotlin
package fi.mielivihko.app.util

import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteType

fun recomputeListDone(note: Note, now: Long): Note {
    if (note.type != NoteType.CHECKLIST) return note
    val allDone = note.checklistItems.isNotEmpty() &&
        note.checklistItems.all { it.checked }
    return when {
        allDone && !note.done -> note.copy(
            done = true,
            doneAt = now,
            pinned = false,
            pinnedOrder = null,
        )
        !allDone && note.done -> note.copy(
            done = false,
            doneAt = null,
        )
        else -> note
    }
}
```

- [ ] **Step 3.4: Aja testi — passaa**

Run: `.\gradlew testDebugUnitTest --tests "fi.mielivihko.app.domain.RecomputeListDoneTest"`
Expected: PASS, 6/6.

- [ ] **Step 3.5: Toteuta `setDone` repository-impl:ssä**

Avaa `NoteRepositoryImpl.kt` ja lisää `setColor`-metodin viereen:

```kotlin
override suspend fun setDone(id: String, done: Boolean) {
    val now = System.currentTimeMillis()
    mutate { list ->
        list.map { note ->
            if (note.id != id) return@map note
            require(note.type == NoteType.TEXT) {
                "setDone is only supported for TEXT notes; CHECKLIST done is derived"
            }
            if (done) {
                note.copy(
                    done = true,
                    doneAt = now,
                    pinned = false,
                    pinnedOrder = null,
                    updatedAt = now,
                )
            } else {
                note.copy(
                    done = false,
                    doneAt = null,
                    updatedAt = now,
                )
            }
        }
    }
}
```

- [ ] **Step 3.6: Wirea `recomputeListDone` jokaiseen lista-mutaatioon**

Muokkaa `toggleItem`, `addItem`, `addSubItem`, `updateItemText`, `deleteItem`, `saveList` käyttämään `recomputeListDone`. Lisää import:

```kotlin
import fi.mielivihko.app.util.recomputeListDone
```

`saveList` (rivit 77–93): laske done-tila kun lista luodaan (oletuksena false, koska uudet itemit eivät ole checked):

```kotlin
override suspend fun saveList(title: String, items: List<ChecklistItem>): Note {
    val now = System.currentTimeMillis()
    val cleanedTitle = title.trim().ifEmpty { "Lista" }
    val orderedItems = items.mapIndexed { idx, it -> it.copy(order = idx) }
    val rawNote = Note(
        id = UUID.randomUUID().toString(),
        body = cleanedTitle,
        derivedTitle = cleanedTitle,
        createdAt = now,
        updatedAt = now,
        type = NoteType.CHECKLIST,
        checklistItems = orderedItems,
        tags = tagParser.parse(cleanedTitle),
    )
    val note = recomputeListDone(rawNote, now)
    mutate { it + note }
    return note
}
```

`toggleItem` (rivit 161–175):

```kotlin
override suspend fun toggleItem(noteId: String, itemId: String) {
    val now = System.currentTimeMillis()
    mutate { list ->
        list.map { note ->
            if (note.id == noteId && note.type == NoteType.CHECKLIST) {
                val updated = note.copy(
                    checklistItems = note.checklistItems.map {
                        if (it.id == itemId) it.copy(checked = !it.checked) else it
                    },
                    updatedAt = now,
                )
                recomputeListDone(updated, now)
            } else note
        }
    }
}
```

Toista sama kaava `addItem`, `addSubItem`, `updateItemText`, `deleteItem`-metodeille: kääri lopullinen `note.copy(...)` `recomputeListDone(updated, now)`-kutsuun.

`addItem` (rivit 116–136):

```kotlin
override suspend fun addItem(noteId: String, text: String): ChecklistItem {
    val cleaned = text.trim()
    val newItem = ChecklistItem(
        id = UUID.randomUUID().toString(),
        text = cleaned,
        checked = false,
    )
    val now = System.currentTimeMillis()
    mutate { list ->
        list.map { note ->
            if (note.id == noteId && note.type == NoteType.CHECKLIST) {
                val nextOrder = (note.checklistItems.maxOfOrNull { it.order } ?: -1) + 1
                val updated = note.copy(
                    checklistItems = note.checklistItems + newItem.copy(order = nextOrder),
                    updatedAt = now,
                )
                recomputeListDone(updated, now)
            } else note
        }
    }
    return newItem
}
```

`addSubItem` (rivit 138–159):

```kotlin
override suspend fun addSubItem(noteId: String, parentItemId: String, text: String): ChecklistItem {
    val cleaned = text.trim()
    val newItem = ChecklistItem(
        id = UUID.randomUUID().toString(),
        text = cleaned,
        checked = false,
        parentId = parentItemId,
    )
    val now = System.currentTimeMillis()
    mutate { list ->
        list.map { note ->
            if (note.id == noteId && note.type == NoteType.CHECKLIST) {
                val nextOrder = (note.checklistItems.maxOfOrNull { it.order } ?: -1) + 1
                val updated = note.copy(
                    checklistItems = note.checklistItems + newItem.copy(order = nextOrder),
                    updatedAt = now,
                )
                recomputeListDone(updated, now)
            } else note
        }
    }
    return newItem
}
```

`updateItemText` (rivit 177–191):

```kotlin
override suspend fun updateItemText(noteId: String, itemId: String, text: String) {
    val now = System.currentTimeMillis()
    mutate { list ->
        list.map { note ->
            if (note.id == noteId && note.type == NoteType.CHECKLIST) {
                val updated = note.copy(
                    checklistItems = note.checklistItems.map {
                        if (it.id == itemId) it.copy(text = text) else it
                    },
                    updatedAt = now,
                )
                recomputeListDone(updated, now)
            } else note
        }
    }
}
```

`deleteItem` (rivit 193–206):

```kotlin
override suspend fun deleteItem(noteId: String, itemId: String) {
    val now = System.currentTimeMillis()
    mutate { list ->
        list.map { note ->
            if (note.id == noteId && note.type == NoteType.CHECKLIST) {
                val updated = note.copy(
                    checklistItems = note.checklistItems.filterNot { it.id == itemId }
                        .mapIndexed { idx, it -> it.copy(order = idx) },
                    updatedAt = now,
                )
                recomputeListDone(updated, now)
            } else note
        }
    }
}
```

- [ ] **Step 3.7: Compile + kaikki testit**

Run: `.\gradlew testDebugUnitTest`
Expected: PASS, 41 + 6 = 47 testiä.

- [ ] **Step 3.8: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/domain/NoteRepository.kt `
        app/src/main/java/fi/mielivihko/app/util/RecomputeListDone.kt `
        app/src/main/java/fi/mielivihko/app/data/repository/NoteRepositoryImpl.kt `
        app/src/test/java/fi/mielivihko/app/domain/RecomputeListDoneTest.kt
git commit -m "feat(repo): setDone for TEXT, recomputeListDone for CHECKLIST"
```

---

## Task 4: JSON-persistointi `done` + `doneAt`

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/data/repository/NoteRepositoryImpl.kt` (`serialize` + `parseNotes`)
- Create: `app/src/test/java/fi/mielivihko/app/domain/NoteJsonRoundTripTest.kt`

- [ ] **Step 4.1: Kirjoita falliva round-trip-testi**

Luo `app/src/test/java/fi/mielivihko/app/domain/NoteJsonRoundTripTest.kt`. Koska `serialize` ja `parseNotes` ovat `private`, testaamme persistoinnin epäsuorasti — eksposoimme JSON-helperit erilliseen util-tiedostoon T4.2:ssa. Vaihtoehtoisesti testaa `NoteRepositoryImpl`-instanssin kautta, mutta se vaatii Android-Contextin → robolectric. Yksinkertaisempi: tee `NoteJson`-objektista internal helper.

```kotlin
package fi.mielivihko.app.domain

import fi.mielivihko.app.data.repository.NoteJson
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteJsonRoundTripTest {

    private val baseNote = Note(
        id = "n1",
        body = "Maito",
        derivedTitle = "Maito",
        createdAt = 1_000L,
        updatedAt = 2_000L,
        type = NoteType.TEXT,
    )

    @Test fun `round-trip preserves done = false default`() {
        val notes = listOf(baseNote)
        val json = NoteJson.serialize(notes)
        val parsed = NoteJson.parse(json)
        assertEquals(false, parsed[0].done)
        assertEquals(null, parsed[0].doneAt)
    }

    @Test fun `round-trip preserves done = true with doneAt`() {
        val notes = listOf(baseNote.copy(done = true, doneAt = 5_000L))
        val json = NoteJson.serialize(notes)
        val parsed = NoteJson.parse(json)
        assertEquals(true, parsed[0].done)
        assertEquals(5_000L, parsed[0].doneAt)
    }

    @Test fun `parses old JSON without done fields as open`() {
        val oldJson = """[{
            "id":"n1","body":"Maito","derivedTitle":"Maito",
            "createdAt":1000,"updatedAt":2000,
            "archivedAt":null,"deletedAt":null,
            "pinned":false,"pinnedOrder":null,
            "color":"NONE","tags":[],"type":"TEXT",
            "checklistItems":[]
        }]""".trimIndent()
        val parsed = NoteJson.parse(oldJson)
        assertEquals(1, parsed.size)
        assertEquals(false, parsed[0].done)
        assertEquals(null, parsed[0].doneAt)
    }

    @Test fun `serialize then parse identity for checklist with done`() {
        val item = ChecklistItem(id = "i1", text = "Maito", checked = true)
        val list = baseNote.copy(
            id = "l1",
            type = NoteType.CHECKLIST,
            checklistItems = listOf(item),
            done = true,
            doneAt = 9_000L,
        )
        val json = NoteJson.serialize(listOf(list))
        val parsed = NoteJson.parse(json)
        assertEquals(true, parsed[0].done)
        assertEquals(9_000L, parsed[0].doneAt)
        assertEquals(true, parsed[0].checklistItems[0].checked)
    }
}
```

- [ ] **Step 4.2: Aja testi — odotettava fail**

Run: `.\gradlew testDebugUnitTest --tests "fi.mielivihko.app.domain.NoteJsonRoundTripTest"`
Expected: COMPILATION FAIL — `NoteJson` ei ole olemassa.

- [ ] **Step 4.3: Eristä JSON-helper omaan tiedostoonsa**

Luo `app/src/main/java/fi/mielivihko/app/data/repository/NoteJson.kt` (siirrä `serialize` + `parseNotes` tästä `NoteRepositoryImpl.kt`:stä):

```kotlin
package fi.mielivihko.app.data.repository

import fi.mielivihko.app.domain.ChecklistItem
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteColor
import fi.mielivihko.app.domain.NoteType
import org.json.JSONArray
import org.json.JSONObject

object NoteJson {

    fun serialize(notes: List<Note>): String {
        val arr = JSONArray()
        notes.forEach { n ->
            val o = JSONObject()
            o.put("id", n.id)
            o.put("body", n.body)
            o.put("derivedTitle", n.derivedTitle ?: JSONObject.NULL)
            o.put("createdAt", n.createdAt)
            o.put("updatedAt", n.updatedAt)
            o.put("archivedAt", n.archivedAt ?: JSONObject.NULL)
            o.put("deletedAt", n.deletedAt ?: JSONObject.NULL)
            o.put("pinned", n.pinned)
            o.put("pinnedOrder", n.pinnedOrder ?: JSONObject.NULL)
            o.put("color", n.color.name)
            o.put("tags", JSONArray(n.tags))
            o.put("type", n.type.name)
            o.put("done", n.done)
            o.put("doneAt", n.doneAt ?: JSONObject.NULL)
            val itemsArr = JSONArray()
            n.checklistItems.forEach { item ->
                val io = JSONObject()
                io.put("id", item.id)
                io.put("text", item.text)
                io.put("checked", item.checked)
                io.put("order", item.order)
                io.put("parentId", item.parentId ?: JSONObject.NULL)
                itemsArr.put(io)
            }
            o.put("checklistItems", itemsArr)
            arr.put(o)
        }
        return arr.toString()
    }

    fun parse(raw: String): List<Note> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tagsArr = o.getJSONArray("tags")
                val itemsArr = o.optJSONArray("checklistItems") ?: JSONArray()
                Note(
                    id = o.getString("id"),
                    body = o.getString("body"),
                    derivedTitle = o.optString("derivedTitle").takeIf { it.isNotEmpty() && !o.isNull("derivedTitle") },
                    createdAt = o.getLong("createdAt"),
                    updatedAt = o.getLong("updatedAt"),
                    archivedAt = if (o.isNull("archivedAt")) null else o.getLong("archivedAt"),
                    deletedAt = if (o.isNull("deletedAt")) null else o.getLong("deletedAt"),
                    pinned = o.getBoolean("pinned"),
                    pinnedOrder = if (o.isNull("pinnedOrder")) null else o.getInt("pinnedOrder"),
                    color = runCatching { NoteColor.valueOf(o.getString("color")) }.getOrDefault(NoteColor.NONE),
                    tags = (0 until tagsArr.length()).map { tagsArr.getString(it) },
                    type = runCatching { NoteType.valueOf(o.getString("type")) }.getOrDefault(NoteType.TEXT),
                    done = o.optBoolean("done", false),
                    doneAt = if (o.has("doneAt") && !o.isNull("doneAt")) o.getLong("doneAt") else null,
                    checklistItems = (0 until itemsArr.length()).map { idx ->
                        val io = itemsArr.getJSONObject(idx)
                        ChecklistItem(
                            id = io.getString("id"),
                            text = io.getString("text"),
                            checked = io.getBoolean("checked"),
                            order = io.optInt("order", idx),
                            parentId = if (io.isNull("parentId")) null else io.optString("parentId").takeIf { it.isNotEmpty() },
                        )
                    }.sortedBy { it.order },
                )
            }
        }.getOrDefault(emptyList())
    }
}
```

- [ ] **Step 4.4: Korvaa `NoteRepositoryImpl`:ssä private-funktiot kutsuilla `NoteJson`:iin**

Avaa `NoteRepositoryImpl.kt`. Poista rivit 268–334 (private `serialize` + `parseNotes` + tarvittavat importit `org.json.JSONArray`, `org.json.JSONObject`). Korvaa `mutate`-funktion `serialize`-kutsu:

```kotlin
private suspend fun mutate(transform: (List<Note>) -> List<Note>) {
    val updated = transform(_notes.value)
    _notes.value = updated
    context.notesDataStore.edit { it[NOTES_KEY] = NoteJson.serialize(updated) }
}
```

Ja `init`-blokin `parseNotes`-kutsu:

```kotlin
init {
    scope.launch {
        val raw = context.notesDataStore.data.map { it[NOTES_KEY] ?: "[]" }.first()
        _notes.value = NoteJson.parse(raw)
    }
}
```

Poista turhat importit `org.json.JSONArray`, `org.json.JSONObject` `NoteRepositoryImpl.kt`:stä.

- [ ] **Step 4.5: Aja round-trip + kaikki testit**

Run: `.\gradlew testDebugUnitTest`
Expected: PASS, 47 + 4 = 51 testiä.

- [ ] **Step 4.6: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/data/repository/NoteJson.kt `
        app/src/main/java/fi/mielivihko/app/data/repository/NoteRepositoryImpl.kt `
        app/src/test/java/fi/mielivihko/app/domain/NoteJsonRoundTripTest.kt
git commit -m "feat(data): persist done + doneAt with backward-compat for old JSON"
```

---

## Task 5: HomeViewModel — open/done split + auto-unpin (TDD)

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt`
- Create: `app/src/test/java/fi/mielivihko/app/domain/HomeViewModelDoneSplitTest.kt`

Käytetään puhdasfunktiotestausta `HomeUiState`-rakentamiselle: irroita feed-rakentaminen omaan funktioon `buildHomeFeed(visibleNotes, prefs.sortOrder, ...)` jonka voi testata ilman ViewModelin coroutineja.

- [ ] **Step 5.1: Kirjoita falliva testi**

Luo `app/src/test/java/fi/mielivihko/app/domain/HomeViewModelDoneSplitTest.kt`:

```kotlin
package fi.mielivihko.app.domain

import fi.mielivihko.app.ui.home.HomeFeedBuilder
import fi.mielivihko.app.util.DateGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelDoneSplitTest {

    private fun textNote(
        id: String,
        body: String = "x",
        updatedAt: Long = 1_000L,
        done: Boolean = false,
        doneAt: Long? = null,
        pinned: Boolean = false,
    ) = Note(
        id = id,
        body = body,
        derivedTitle = body,
        createdAt = updatedAt,
        updatedAt = updatedAt,
        type = NoteType.TEXT,
        done = done,
        doneAt = doneAt,
        pinned = pinned,
    )

    @Test fun `open notes go to sections, done notes go to doneSection`() {
        val notes = listOf(
            textNote("a", done = false),
            textNote("b", done = true, doneAt = 2_000L),
            textNote("c", done = true, doneAt = 3_000L),
        )
        val feed = HomeFeedBuilder.build(notes, SortOrder.UPDATED_NEWEST)
        val openIds = feed.sections.flatMap { it.notes }.map { it.id }
        val doneIds = feed.doneSection.map { it.id }
        assertEquals(listOf("a"), openIds)
        assertEquals(listOf("c", "b"), doneIds)
    }

    @Test fun `doneSection sorted by doneAt DESC`() {
        val notes = listOf(
            textNote("old", done = true, doneAt = 1_000L),
            textNote("new", done = true, doneAt = 5_000L),
            textNote("mid", done = true, doneAt = 3_000L),
        )
        val feed = HomeFeedBuilder.build(notes, SortOrder.UPDATED_NEWEST)
        assertEquals(listOf("new", "mid", "old"), feed.doneSection.map { it.id })
    }

    @Test fun `pinned-and-done note appears in doneSection not pinned`() {
        val notes = listOf(
            textNote("a", pinned = true, done = true, doneAt = 5_000L),
        )
        val feed = HomeFeedBuilder.build(notes, SortOrder.UPDATED_NEWEST)
        assertTrue("pinned should be empty", feed.pinned.isEmpty())
        assertEquals(1, feed.doneSection.size)
        assertEquals("a", feed.doneSection[0].id)
    }

    @Test fun `pinned open note appears in pinned not in sections`() {
        val notes = listOf(
            textNote("p", pinned = true, done = false),
            textNote("o", pinned = false, done = false),
        )
        val feed = HomeFeedBuilder.build(notes, SortOrder.UPDATED_NEWEST)
        assertEquals(listOf("p"), feed.pinned.map { it.id })
        assertEquals(listOf("o"), feed.sections.flatMap { it.notes }.map { it.id })
    }

    @Test fun `empty doneSection when all notes are open`() {
        val notes = listOf(textNote("a"), textNote("b"))
        val feed = HomeFeedBuilder.build(notes, SortOrder.UPDATED_NEWEST)
        assertTrue(feed.doneSection.isEmpty())
    }
}
```

- [ ] **Step 5.2: Aja testi — odotettava fail**

Run: `.\gradlew testDebugUnitTest --tests "fi.mielivihko.app.domain.HomeViewModelDoneSplitTest"`
Expected: COMPILATION FAIL — `HomeFeedBuilder` ei ole olemassa.

- [ ] **Step 5.3: Toteuta `HomeFeedBuilder` ja päivitä `HomeUiState`**

Avaa `HomeViewModel.kt`. Lisää tiedoston yläosaan:

```kotlin
data class HomeFeed(
    val pinned: List<Note>,
    val sections: List<FeedSection>,
    val doneSection: List<Note>,
)

object HomeFeedBuilder {
    fun build(visibleNotes: List<Note>, sortOrder: SortOrder): HomeFeed {
        val sortedAll = NoteSorting.sort(visibleNotes, sortOrder)
        val openNotes = sortedAll.filterNot { it.done }
        val doneNotes = sortedAll.filter { it.done }

        val pinned = openNotes.filter { it.pinned }
            .sortedBy { it.pinnedOrder ?: Int.MAX_VALUE }
        val unpinned = openNotes.filterNot { it.pinned }

        val groupingTimestamp: (Note) -> Long = when (sortOrder) {
            SortOrder.CREATED_NEWEST, SortOrder.CREATED_OLDEST -> { n -> n.createdAt }
            SortOrder.UPDATED_NEWEST -> { n -> n.updatedAt }
        }

        val sections = unpinned
            .groupBy { DateGrouper.groupOf(groupingTimestamp(it)) }
            .toSortedMap(compareBy { it.ordinal })
            .map { (group, notes) -> FeedSection(group, notes) }

        val doneSorted = doneNotes.sortedByDescending { it.doneAt ?: 0L }

        return HomeFeed(
            pinned = pinned,
            sections = sections,
            doneSection = doneSorted,
        )
    }
}
```

Päivitä `HomeUiState`:

```kotlin
data class HomeUiState(
    val pinned: List<Note> = emptyList(),
    val sections: List<FeedSection> = emptyList(),
    val doneSection: List<Note> = emptyList(),
    val throwback: Throwback? = null,
    val isEmpty: Boolean = true,
    val activeTag: String? = null,
    val searchQuery: String = "",
    val searchResults: List<Note>? = null,
    val sortOrder: SortOrder = SortOrder.UPDATED_NEWEST,
    val isInitialLoad: Boolean = true,
    val compactMode: Boolean = false,
    val coachmarkSeen: Boolean = false,
)
```

Päivitä `state`-flow käyttämään `HomeFeedBuilder`:ia (rivit 64–127):

```kotlin
val state: StateFlow<HomeUiState> = combine(
    repo.observeActive(),
    _searchQuery,
    _activeTag,
    _throwbackDismissed,
    userPrefsRepository.observe(),
) { allActive, query, tag, throwbackDismissed, prefs ->
    val q = query.trim().lowercase()

    val tagFiltered = if (tag != null) {
        allActive.filter { it.tags.contains(tag) }
    } else {
        allActive
    }

    val searchResults: List<Note>? = if (q.isNotEmpty()) {
        tagFiltered.filter { note ->
            note.body.lowercase().contains(q) ||
                note.tags.any { it.lowercase().contains(q) } ||
                note.checklistItems.any { it.text.lowercase().contains(q) }
        }
    } else {
        null
    }

    val visibleNotes = searchResults ?: tagFiltered
    val feed = HomeFeedBuilder.build(visibleNotes, prefs.sortOrder)

    val throwback = if (!throwbackDismissed && q.isEmpty() && tag == null) {
        pickThrowback(allActive)
    } else null

    HomeUiState(
        pinned = feed.pinned,
        sections = feed.sections,
        doneSection = feed.doneSection,
        throwback = throwback,
        isEmpty = visibleNotes.isEmpty(),
        activeTag = tag,
        searchQuery = query,
        searchResults = searchResults,
        sortOrder = prefs.sortOrder,
        isInitialLoad = false,
        compactMode = prefs.compactMode,
        coachmarkSeen = prefs.coachmarkSeen,
    )
}.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000L),
    initialValue = HomeUiState(),
)
```

- [ ] **Step 5.4: Lisää `setDone` ViewModel-metodi**

Lisää muiden mutaatio-metodien (`archive`, `softDelete`, `togglePin`) perään:

```kotlin
fun setDone(id: String, done: Boolean) {
    viewModelScope.launch { repo.setDone(id, done) }
}
```

- [ ] **Step 5.5: Aja kaikki testit**

Run: `.\gradlew testDebugUnitTest`
Expected: PASS, 51 + 5 = 56 testiä.

- [ ] **Step 5.6: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/home/HomeViewModel.kt `
        app/src/test/java/fi/mielivihko/app/domain/HomeViewModelDoneSplitTest.kt
git commit -m "feat(home-vm): split open/done sections, expose setDone"
```

---

## Task 6: Luo `NoteRow`-komposiitti

**Files:**
- Create: `app/src/main/java/fi/mielivihko/app/ui/components/NoteRow.kt`

Komposiitti vastaa rivin renderöinnistä — bullet, teksti, color stripe, trailing icon. Kutsuja antaa kaikki click-callbackit (toggle, edit, delete, long-press). Komposiitti ei tiedä ViewModelista mitään.

- [ ] **Step 6.1: Kirjoita NoteRow-komposiitti**

Luo `app/src/main/java/fi/mielivihko/app/ui/components/NoteRow.kt`:

```kotlin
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

    Row(
        modifier = modifier
            .fillMaxWidth()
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
        Bullet(note = note)
        Spacer(Modifier.width(12.dp))
        RowText(
            note = note,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = verticalPad),
        )
        Spacer(Modifier.width(8.dp))
        TrailingArea(note = note, onClick = { onTrailingClick(note) })
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
private fun ColorStripe(color: NoteColor, isDark: Boolean) {
    if (color == NoteColor.NONE) return
    Box(
        modifier = Modifier
            .width(3.dp)
            .fillMaxHeight()
            .height(56.dp)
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
```

- [ ] **Step 6.2: Compile**

Run: `.\gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6.3: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/components/NoteRow.kt
git commit -m "feat(ui): add NoteRow composable with bullet/stripe/trailing-icon"
```

---

## Task 7: HomeScreen — käytä NoteRowia, lisää Tehdyt-osio

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt`

- [ ] **Step 7.1: Päivitä `Feed`-kutsu antamaan doneSection ja toggle-callback**

Avaa `HomeScreen.kt`. Muokkaa `HomeScreen`-funktion `else -> Feed(...)` -haaraa (rivi 208–222):

```kotlin
else -> Feed(
    pinned = state.pinned,
    sections = state.sections,
    doneSection = state.doneSection,
    throwback = state.throwback,
    contentPadding = padding,
    listState = listState,
    compact = state.compactMode,
    onArchive = viewModel::archive,
    onTogglePin = viewModel::togglePin,
    onSetDone = viewModel::setDone,
    onSoftDelete = viewModel::softDelete,
    onNoteClick = onNoteClick,
    onLongClick = onLongClickNote,
    onTagClick = { tag -> viewModel.setActiveTag(tag) },
    onThrowbackDismiss = viewModel::dismissThrowback,
    onChecklistOpen = onChecklistOpen,
    onTextEditorOpen = { editorNoteId = it.id },
)
```

Päivitä `onNoteClick` ja `onLongClickNote` (rivit 113–116) — toggle-logiikka erotetaan:

```kotlin
val onNoteClick: (Note) -> Unit = { note ->
    if (note.type == NoteType.CHECKLIST) onChecklistOpen(note) else viewModel.setDone(note.id, !note.done)
}
val onLongClickNote: (Note) -> Unit = { note -> actionSheetNoteId = note.id }
```

- [ ] **Step 7.2: Korvaa `Feed`-komposiitin sisältö**

Korvaa koko `Feed`-funktio + `NoteRow`-helper rivit 417–532:

```kotlin
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Feed(
    pinned: List<Note>,
    sections: List<FeedSection>,
    doneSection: List<Note>,
    throwback: fi.mielivihko.app.util.Throwback?,
    contentPadding: PaddingValues,
    listState: LazyListState,
    compact: Boolean,
    onArchive: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onSetDone: (String, Boolean) -> Unit,
    onSoftDelete: (String) -> Unit,
    onNoteClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    onTagClick: (String) -> Unit,
    onThrowbackDismiss: () -> Unit,
    onChecklistOpen: (Note) -> Unit,
    onTextEditorOpen: (Note) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        if (throwback != null) {
            item(key = "throwback-${throwback.note.id}") {
                ThrowbackCard(
                    throwback = throwback,
                    onDismiss = onThrowbackDismiss,
                    onClick = { onNoteClick(throwback.note) },
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .animateItem(),
                )
            }
        }

        if (pinned.isNotEmpty()) {
            stickyHeader(key = "header-pinned") {
                FeedHeader(text = stringResource(R.string.pinned_section))
            }
            items(items = pinned, key = { "pin-${it.id}" }) { note ->
                NoteRowItem(
                    note = note,
                    compact = compact,
                    onArchive = onArchive,
                    onTogglePin = onTogglePin,
                    onRowClick = onNoteClick,
                    onTrailingClick = trailingClickHandler(
                        note = note,
                        onSetDone = onSetDone,
                        onSoftDelete = onSoftDelete,
                        onChecklistOpen = onChecklistOpen,
                        onTextEditorOpen = onTextEditorOpen,
                    ),
                    onLongClick = onLongClick,
                    modifier = Modifier.animateItem(),
                )
            }
        }

        sections.forEach { section ->
            stickyHeader(key = "header-${section.group.name}") {
                FeedHeader(text = labelFor(section.group))
            }
            items(items = section.notes, key = { it.id }) { note ->
                NoteRowItem(
                    note = note,
                    compact = compact,
                    onArchive = onArchive,
                    onTogglePin = onTogglePin,
                    onRowClick = onNoteClick,
                    onTrailingClick = trailingClickHandler(
                        note = note,
                        onSetDone = onSetDone,
                        onSoftDelete = onSoftDelete,
                        onChecklistOpen = onChecklistOpen,
                        onTextEditorOpen = onTextEditorOpen,
                    ),
                    onLongClick = onLongClick,
                    modifier = Modifier.animateItem(),
                )
            }
        }

        if (doneSection.isNotEmpty()) {
            stickyHeader(key = "header-done") {
                FeedHeader(text = stringResource(R.string.section_done))
            }
            items(items = doneSection, key = { it.id }) { note ->
                NoteRowItem(
                    note = note,
                    compact = compact,
                    onArchive = onArchive,
                    onTogglePin = onTogglePin,
                    onRowClick = onNoteClick,
                    onTrailingClick = trailingClickHandler(
                        note = note,
                        onSetDone = onSetDone,
                        onSoftDelete = onSoftDelete,
                        onChecklistOpen = onChecklistOpen,
                        onTextEditorOpen = onTextEditorOpen,
                    ),
                    onLongClick = onLongClick,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

private fun trailingClickHandler(
    note: Note,
    onSetDone: (String, Boolean) -> Unit,
    onSoftDelete: (String) -> Unit,
    onChecklistOpen: (Note) -> Unit,
    onTextEditorOpen: (Note) -> Unit,
): (Note) -> Unit = { _ ->
    when {
        note.done -> onSoftDelete(note.id)
        note.type == fi.mielivihko.app.domain.NoteType.CHECKLIST -> onChecklistOpen(note)
        else -> onTextEditorOpen(note)
    }
}

@Composable
private fun NoteRowItem(
    note: Note,
    compact: Boolean,
    onArchive: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onRowClick: (Note) -> Unit,
    onTrailingClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
) {
    SwipeActions(
        onArchive = { onArchive(note.id) },
        onTogglePin = { onTogglePin(note.id) },
        isPinned = note.pinned,
        modifier = modifier,
    ) {
        NoteRow(
            note = note,
            compact = compact,
            onRowClick = onRowClick,
            onTrailingClick = onTrailingClick,
            onLongClick = onLongClick,
        )
    }
}
```

Tarkista että `NoteRow` tuotuu (rivi 78):

```kotlin
import fi.mielivihko.app.ui.components.NoteRow
```

- [ ] **Step 7.3: Päivitä SwipeActions-komposiitti tukemaan Modifier-parametria (jos puuttuu)**

Tarkista `app/src/main/java/fi/mielivihko/app/ui/components/SwipeActions.kt` ottaa `modifier: Modifier = Modifier`. Jos ei, lisää se signature ja sovella `Box`/Row root-modifieriin. Älä riko olemassa olevaa käyttöä.

```kotlin
@Composable
fun SwipeActions(
    onArchive: () -> Unit,
    onTogglePin: () -> Unit,
    isPinned: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // ... lisää modifier root-elementtiin
}
```

- [ ] **Step 7.4: Lisää `section_done`-stringi**

Avaa `app/src/main/res/values/strings.xml` ja lisää:

```xml
<string name="section_done">Tehdyt</string>
```

Jos `app/src/main/res/values-en/strings.xml` on olemassa, lisää sinne:

```xml
<string name="section_done">Done</string>
```

- [ ] **Step 7.5: Compile**

Run: `.\gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 7.6: Asenna ja testaa A34:lla**

```powershell
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
.\gradlew installDebug
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb shell am force-stop fi.mielivihko.app.debug
& $adb shell monkey -p fi.mielivihko.app.debug -c android.intent.category.LAUNCHER 1
```

Manuaali-sanity:
1. Lisää 3 muistiota — näkyvät riveinä, ei korttinä
2. Tap rivi → liukuu Tehdyt-osioon ✓
3. Tap done-rivi → palaa avoimiin
4. Tap done-rivin 🗑 → poistuu undo-snackbar -ehdolla

Jos jotain on rikki, **ÄLÄ commit** — debuggaa ennen.

- [ ] **Step 7.7: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt `
        app/src/main/java/fi/mielivihko/app/ui/components/SwipeActions.kt `
        app/src/main/res/values/strings.xml `
        app/src/main/res/values-en/strings.xml
git commit -m "feat(home): NoteRow + Tehdyt section on home feed"
```

---

## Task 8: NoteActionSheet — "Merkitse tehdyksi"

**Files:**
- Modify: `app/src/main/java/fi/mielivihko/app/ui/components/NoteActionSheet.kt`
- Modify: `app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt`

- [ ] **Step 8.1: Lue NoteActionSheet ja päätä insert-paikka**

Run (lue tiedosto): tarkista nykyinen action-rakenne. Lisää uusi action ENSIMMÄISEKSI ennen pin/color/share/archive/delete-rivejä.

- [ ] **Step 8.2: Päivitä NoteActionSheet-signature**

Lisää uusi `onSetDone`-callback ja näytä sheet-action sen pohjalta:

```kotlin
@Composable
fun NoteActionSheet(
    note: Note,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onColorPick: (NoteColor) -> Unit,
    onShare: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onSetDone: (Boolean) -> Unit,
) {
    // ...

    // ENSIMMÄISENÄ action-listassa (TEXT-tyypille):
    if (note.type == NoteType.TEXT) {
        ActionRow(
            icon = if (note.done) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.CheckCircle,
            label = if (note.done) stringResource(R.string.action_mark_open)
                    else stringResource(R.string.action_mark_done),
            onClick = {
                onSetDone(!note.done)
                onDismiss()
            },
        )
    }

    // ... olemassa olevat pin/color/share/archive/delete
}
```

Tarvittavat importit:

```kotlin
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.ui.res.stringResource
import fi.mielivihko.app.R
import fi.mielivihko.app.domain.NoteType
```

Tarkista että `ActionRow` on jo olemassa NoteActionSheetissa — jos ei, käytä paikallista pattern-rakennetta jonka näet tiedoston nykyisestä koodista.

- [ ] **Step 8.3: Päivitä HomeScreenin NoteActionSheet-call site**

Avaa `HomeScreen.kt`, etsi `NoteActionSheet(...)`-kutsu (rivit 237–251) ja lisää `onSetDone`:

```kotlin
NoteActionSheet(
    note = note,
    onDismiss = { actionSheetNoteId = null },
    onTogglePin = { viewModel.togglePin(note.id) },
    onColorPick = { color -> viewModel.setColor(note.id, color) },
    onShare = {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, formatForShare(note))
        }
        context.startActivity(Intent.createChooser(shareIntent, "Jaa muistio"))
    },
    onArchive = { viewModel.archive(note.id) },
    onDelete = { viewModel.softDelete(note.id) },
    onSetDone = { newDone -> viewModel.setDone(note.id, newDone) },
)
```

- [ ] **Step 8.4: Päivitä NoteEditorSheetin kebab-actionsheet (jos käyttää NoteActionSheetia)**

Avaa `NoteEditorSheet.kt` ja etsi `NoteActionSheet`-kutsu. Lisää sama `onSetDone`-callback:

```kotlin
onSetDone = { newDone ->
    viewModel.setDone(note.id, newDone)
    onDismiss()
},
```

Jos `NoteEditorViewModel`-luokassa ei ole `setDone`-metodia, lisää:

```kotlin
fun setDone(id: String, done: Boolean) {
    viewModelScope.launch { repo.setDone(id, done) }
}
```

- [ ] **Step 8.5: Lisää uudet stringit**

`app/src/main/res/values/strings.xml`:

```xml
<string name="action_mark_done">Merkitse tehdyksi</string>
<string name="action_mark_open">Palauta avoimeksi</string>
```

`app/src/main/res/values-en/strings.xml` (jos olemassa):

```xml
<string name="action_mark_done">Mark as done</string>
<string name="action_mark_open">Reopen</string>
```

- [ ] **Step 8.6: Compile + asenna A34:lle**

```powershell
.\gradlew installDebug
& $adb shell am force-stop fi.mielivihko.app.debug
& $adb shell monkey -p fi.mielivihko.app.debug -c android.intent.category.LAUNCHER 1
```

Manuaali:
1. Long-press text-muistio → "Merkitse tehdyksi" -rivi näkyy ENSIMMÄISENÄ
2. Tap → muistio liukuu Tehdyt-osioon, sheet sulkeutuu
3. Long-press done-muistio → "Palauta avoimeksi"
4. Long-press lista-muistio → ei "Merkitse tehdyksi" (CHECKLIST done on derived)

- [ ] **Step 8.7: Commit**

```powershell
git add app/src/main/java/fi/mielivihko/app/ui/components/NoteActionSheet.kt `
        app/src/main/java/fi/mielivihko/app/ui/home/HomeScreen.kt `
        app/src/main/java/fi/mielivihko/app/ui/editor/NoteEditorSheet.kt `
        app/src/main/java/fi/mielivihko/app/ui/editor/NoteEditorViewModel.kt `
        app/src/main/res/values/strings.xml `
        app/src/main/res/values-en/strings.xml
git commit -m "feat(action-sheet): mark-done / reopen action for TEXT notes"
```

---

## Task 9: Manuaalinen testilista A34:lla

**Files:** ei muutoksia, vain testaus.

- [ ] **Step 9.1: Aja kaikki yksikkötestit**

Run: `.\gradlew testDebugUnitTest`
Expected: 56/56 tests pass.

- [ ] **Step 9.2: Asenna ja käynnistä**

```powershell
.\gradlew installDebug
& $adb shell am force-stop fi.mielivihko.app.debug
& $adb shell monkey -p fi.mielivihko.app.debug -c android.intent.category.LAUNCHER 1
```

- [ ] **Step 9.3: Käy läpi spec § 11.3 manuaali-testit (10 kohtaa)**

1. Tyhjä appi → EmptyStateHero näkyy
2. Lisää 5 text-muistiota → kaikki näkyvät avoimissa, uusin ylhäällä
3. Tap rivi → liukuu Tehdyt-osioon, ✏️ → 🗑, strikethrough syttyy
4. Tap rivi uudelleen → palaa avoimiin
5. Pinned + tap-done → unpin, siirtyy Tehdyt-pohjalle
6. Lista-muistio: tap rivi → avaa ListDetailScreen (ei toggle)
7. Detail-näkymässä ruksaa kaikki itemit → palaa etusivulle, lista on Tehdyt-osiossa
8. Done-rivin 🗑 → muistio poistuu (undo-snackbar 5s)
9. Compact mode toggle (Settings) → 1-line riviä, tiheys nousee
10. Tehdyt-osio tyhjä → otsikkoa ei näytetä

- [ ] **Step 9.4: Mittaa tiheys**

Avaa appi, jossa on ≥10 muistiota. Laske kuinka monta riviä mahtuu **ilman** scrollausta (search-baari + bottom-bar pois lukien).
Tavoite: ≥9 muistiota näkyvissä non-compact-tilassa.

Jos jää alle 9: tarkista että vertical padding on 10dp ja ettei rivien välille jää extra-spaceria.

- [ ] **Step 9.5: Cold-start sanity**

Tapaa: paina Home-nappia, käynnistä appi, kirjaa kuluva aika ennen kuin lista on renderöity.
Tavoite: <2s capture-lupauksen mukaisesti. Ei pitäisi muuttua, mutta varmista regressio-tarkistus.

- [ ] **Step 9.6: Backward compat — vanha JSON-store**

Jos sinulla on Android Studio Device Explorerin kautta access notes-storeen, otsikon "Mielivihko Older Notes Test":
1. Asenna vanha versio (commit `94db37c`) ja luo 3 muistiota
2. Pull notes-store JSON
3. Asenna uusi versio
4. Tarkista että vanhat muistiot näkyvät avoimissa (done = false oletuksena)

Jos device-access on hankalaa, skip — round-trip-testit (T4.1) kattavat saman.

- [ ] **Step 9.7: Päivitä memory**

Päivitä `C:\Users\tumppi\.claude\projects\d--PROJEKTIT-MIELIVIHKO\memory\project_mielivihko.md` kuvaamaan:
- HEAD: uusi commit-SHA Task 8:n jälkeen
- Status: "Ruksattavat muistio-rivit (List Mode) v0.4 valmis"
- Test count: 56/56
- Käyttäjä-flow-osioon: tap rivi togglaa done, Tehdyt-osio pohjalla, lista-muistiot avaa detail-näkymän edelleen

---

## Self-Review Notes

**Spec coverage check:**
- § 1.1 Note-laajennus → T1 ✓
- § 1.2 done-tila TEXT vs CHECKLIST → T3 (recomputeListDone + setDone) ✓
- § 1.2 pin auto-unpin → T3 (setDone sisällä) + recomputeListDone (lista-tila) ✓
- § 1.3 setDone interface → T2 ✓
- § 2.1 sektioiden järjestys → T5 (HomeFeedBuilder) ✓
- § 2.2 Tehdyt-otsikko + ei tyhjää → T7 (`if (doneSection.isNotEmpty())`) ✓
- § 3 NoteRow layout / bullet / trailing / animations → T6 ✓
- § 3.6 tap-käytös text vs checklist → T7 (`onNoteClick`) ✓
- § 3.5 trailing-ikoni done→trash, open-CHECKLIST→edit → T6 (TrailingArea) ja T7 (`trailingClickHandler`) ✓
- § 4 Editor "Merkitse tehdyksi" → T8 ✓
- § 5 ListDetailScreen sub-item-toggle päivittää done → T3.6 (toggleItem wirea recomputeListDone) ✓
- § 6 capture-flow ennallaan → ei task (ei muutosta) ✓
- § 7 throwback ennallaan → ei task ✓
- § 8 EmptyState ennallaan → ei task ✓
- § 10 i18n-uudet stringit → T7.4 (section_done) + T8.5 (action_mark_done/open). HUOM: spec § 10 listaa myös `cd_bullet_open`, `cd_bullet_done`, `cd_edit_note`, `cd_delete_note` content-description-stringeinä. NoteRow käyttää nyt suomenkielisiä literalejä ("Poista", "Muokkaa") — i18n-cleanup voidaan tehdä erillisessä tehtävässä myöhemmin (kuten muissa hardcoded-suomi-kohdissa, ks. memory `project_mielivihko.md` jatkolista #2).
- § 11 testaus → T3, T4, T5 (yksikkötestit) + T9 (manuaali) ✓
- § 12, § 13 jätetty pois — eivät MVP:ssä ✓

**Risks:**
- T7.3: SwipeActions-modifier-laajennus on oletettu — jos signature on jo `Modifier`-parametrilla, vaihe on no-op
- T8.2: NoteActionSheetin `ActionRow`-pattern oletettu — jos eri pattern, mukauta paikalliseen tyyliin
- T6 stripe-korkeus: `fillMaxHeight()` LazyColumnin sisällä voi käyttäytyä ennalta-arvaamattomasti — fallback `height(IntrinsicSize.Max)` Row-tasolla jos visuaalinen tulos vääristyy

**Type/method-name consistency:**
- `setDone(id: String, done: Boolean)` käytössä T2, T3, T5, T8 — yhdenmukainen ✓
- `recomputeListDone(note, now)` T3 sisäisesti — ei call site -ristiriitoja ✓
- `HomeFeedBuilder.build(notes, sortOrder)` T5 — testi ja impl yhtenevät ✓
- `NoteJson.serialize` / `NoteJson.parse` T4 — testi ja impl yhtenevät ✓
- `doneSection: List<Note>` T5 (HomeUiState, HomeFeed) ja T7 (Feed-parametri) — yhdenmukainen ✓
