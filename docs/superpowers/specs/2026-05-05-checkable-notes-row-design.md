# Mielivihko — Ruksattavat muistio-rivit (List Mode)

**Päivämäärä**: 2026-05-05
**Tila**: hyväksyttäväksi
**Edeltävä spec**: `2026-05-04-modern-2026-redesign-design.md` (Modern 2026 valmis HEAD `94db37c`)

## Tavoite

Korvata etusivun korttinäkymä **rivinäkymällä**, jossa jokainen muistio on ruksattava "asia". Nostaa scan-tiheys 4 → ~10 muistiota näkyvissä ja nostaa Mielivihko muistiopaperista *kevyeksi to-do-listaksi* — capture-lupauksen luonteva jatke ("kirjoita 2s, ruksaa kun tehty").

## Periaatteet (säilytettävät lupaukset)

1. **<2s capture-lupaus pysyy.** Mikään lisäys ei lisää kylmäkäynnistys → kursori-aikaa.
2. **Logo + amber `#E8A33D`-värimaailma säilyy.** Brändi-identiteetti on lukittu.
3. **Ei Hilttiä, ei Roomia, ei annotation processoreita.** DataStore JSON laajennetaan kahdella kentällä.
4. **Strategy-NO:t pysyvät.** Ei pilveä, ei tilejä, ei push-notifikaatioita.
5. **Modern 2026 design system säilyy** (Inter Variable, surface-tasot, scrim-blur, confetti, coachmark).

---

## 1. Domain-malli

### 1.1 Note-laajennus

```kotlin
data class Note(
    // ...nykyiset kentät...
    val done: Boolean = false,
    val doneAt: Long? = null,
)
```

**Migraatio**: ei muutosta storeen. JSON-parsiminen lisää oletukset puuttuville kentille (`done = false`, `doneAt = null`). Olemassa olevat muistiot näkyvät avoimina.

### 1.2 Tilamääritelmä

| Note-tyyppi | `done` lähde |
|-------------|--------------|
| `NoteType.TEXT` | Käyttäjä asettaa manuaalisesti (rivi-tap, editorin actionsheet) |
| `NoteType.CHECKLIST` | **Johdettu**: `done = items.isNotEmpty() && items.all { it.checked }`. Repository päivittää `done` ja `doneAt` aina kun checklistItem togglaa. |

**Pin + done -interaktio**: kun muistio merkitään tehdyksi, se **auto-unpinataan** (`pinned = false`, `pinnedOrder = null`). Un-done ei automaattisesti palauta pinnausta. Periaate: tehty asia ei tarvitse näkyä korotettuna.

### 1.3 Repository-rajapinta

Lisättävät metodit `NoteRepository`:
```kotlin
suspend fun setDone(id: String, done: Boolean)
```
Implementaatio:
- TEXT: asettaa `done = true/false`, `doneAt = now()/null`, jos `done == true` myös `pinned = false, pinnedOrder = null`
- CHECKLIST: ei manuaalinen kutsu vaan johdettu — heitetään `IllegalStateException` jos kutsutaan suoraan listalle (paljastaa bugit)

`setChecklistItemChecked` kutsuu sisäisesti `recomputeListDone()` joka päivittää listan `done`-tilan ja `doneAt`-aikaleiman atomicly.

---

## 2. Sort & ryhmittely

### 2.1 Sektioiden järjestys

```
1. PINNED (vain avoimet pinnatut, sortByPinnedOrder)
2. AVOIMET (DateGroup-ryhmät: Tänään / Eilen / Tällä viikolla / Aiemmin, prefs.sortOrder)
3. TEHDYT (sticky-header, sort: doneAt DESC)
```

`HomeViewModel` päivitykset:
- Suodata `visibleNotes` kahteen jonoon: `open = filterNot { it.done }`, `done = filter { it.done }`
- `pinned`-list rakennetaan vain `open`-jonosta
- `sections` (DateGroup) rakennetaan vain `open`-jonosta minus pinned
- Uusi kenttä `HomeUiState.doneSection: List<Note>` — sortattu `doneAt DESC`

### 2.2 Tehdyt-osion otsikko

Sticky-header `R.string.section_done` ("Tehdyt"). Ei alaryhmittelyä päivämäärän mukaan — pelkkä krono­loginen lista.

Jos `doneSection.isEmpty()`, otsikkoa ei näytetä lainkaan (ei tyhjää headeria).

---

## 3. UI — NoteRow (uusi komponentti)

### 3.1 Layout

Korvaa `NoteCard.kt` etusivun käyttötilanteissa. NoteCard säilyy referenssinä mutta `HomeScreen.Feed` käyttää uutta `NoteRow`-komponenttia.

```
[stripe 3dp][12dp][bullet 24dp][12dp][text weight=1f][8dp][trailing 24dp][16dp]
```

**Korkeus**: 56dp single-line, max 76dp (2-line). Vertical padding 10dp.
**Compact mode**: vertical padding 6dp, `maxLines = 1`, korkeus 48dp.
**Rivien välinen jakaja**: 0.5dp `outlineVariant`-väri, full width (kuten referenssikuva). Pinned-rivien välissä ei jakajia.

### 3.2 Vasen värijuova (NoteColor)

- `NoteColor.NONE`: ei juovaa, vasemmasta reunasta 16dp padding
- Muut värit: 3dp leveä pystyjuova full-row, väri = `cardContainerColor(noteColor, isDark)` saturoidumpana (alpha 1.0 — ei tinttausta vaan kiinteä juova)

CHECKLIST-tyypin amber-reuna (entinen 1.5dp BorderStroke koko kortin ympäri) **poistetaan** — listan tunnistettavuus tulee 📋-ikonista bullet-paikassa.

### 3.3 Bullet (vasen ikoni, 24dp slot, klikkialue 36dp)

| Tila | Visuaalinen |
|------|-------------|
| TEXT, open | Ympyrä `Icons.Rounded.RadioButtonUnchecked`, 22dp, stroke `outline`-väri, ei täyttöä |
| TEXT, done | Täytetty ympyrä amber-primary + valkea checkmark `Icons.Rounded.Check` 14dp keskitettynä |
| CHECKLIST (avoin tai tehty) | `Icons.Rounded.Checklist` 22dp, amber-primary tint. **Ei toggle-tilaa** (klikki avaa detail-näkymän, ks. 3.6) |

### 3.4 Teksti (keski, weight=1f)

- Style `bodyLarge` (17sp Inter)
- TEXT-muistio: `note.body` (1–2 riviä, `TextOverflow.Ellipsis`)
- CHECKLIST-muistio: `note.body.ifEmpty { "Lista" }` + 1 rivi
- Done-tila: `textDecoration = LineThrough`, `color = onSurfaceVariant` (dim)
- Pinned + ei done: pieni amber 📌-ikoni 14dp leading + 4dp gap ennen tekstiä (ei erillistä riviä, sama rivi)

### 3.5 Trailing-ikoni (oikea, 24dp slot, klikkialue 44dp)

| Tila | Ikoni | Toiminto |
|------|-------|----------|
| TEXT, open | `Icons.Rounded.Edit` amber-primary | Avaa `NoteEditorSheet` |
| TEXT, done | `Icons.Rounded.DeleteOutline` `onSurfaceVariant` | `softDelete(id)` (ei vahvistusta — undo-snackbar 5s) |
| CHECKLIST, open | `Icons.Rounded.Edit` amber + leading "X/Y"-progress chip | Avaa `ListDetailScreen` |
| CHECKLIST, done | `Icons.Rounded.DeleteOutline` + "X/X"-chip | `softDelete(id)` |

CHECKLIST-progress chip: `bodySmall`, "$done/$total", 6dp gap ennen ikonia.

### 3.6 Klikit ja eleet

- **Tap rivi (ei trailing-aluetta)**:
  - TEXT-muistio: togglaa `done` (kutsuu `setDone(id, !note.done)`)
  - CHECKLIST-muistio: avaa `ListDetailScreen` (NÄKYMÄN avaaminen, ei toggle — listalla on oma ruksauslogiikka detail-näkymässä)
- **Tap trailing-ikoni**: ks. 3.5
- **Long-press rivi**: avaa `NoteActionSheet` (väri / pin / share / arkistointi / poisto) — sama kuin nyt
- **Swipe** (`SwipeActions`): pidetään ennallaan (vasemmalle = arkistoi, oikealle = togglaa pin)

### 3.7 Animaatiot

- **Bullet tap**: 200ms scale-pulse (1.0 → 0.92 → 1.0) + ripple
- **Toggle on**: bullet täyttyy keskeltä (radial fill 220ms `FastOutSlowIn`), checkmark fade-in
- **Toggle off**: käänteinen
- **Slide-to-Tehdyt**: `LazyColumn.animateItem()` hoitaa siirron ilmaiseksi (oletusvi­ivakehys `tween(300, FastOutSlowIn)`)
- **Strikethrough fade**: 150ms cross-fade kun lineThrough syttyy

### 3.8 Press-scale

Koko rivi 0.98-scale pressed-tilassa (sama spec kuin Modern 2026 -kortilla). Säilytä Modern 2026 designin tunnetta.

---

## 4. NoteEditorSheet — "Merkitse tehdyksi"

`NoteActionSheet` (kebab-menu) saa uuden ensimmäisen action-rivin:
- Open: "Merkitse tehdyksi" + checkmark-ikoni
- Done: "Palauta avoimeksi" + radio-button-unchecked-ikoni

Action sulkee sheetin ja editorin (palauttaa etusivulle) → muistio liukuu Tehdyt-osioon.

---

## 5. ListDetailScreen — sub-itemien toggle

Ei UX-muutoksia — ListDetailScreenin sisäinen ruksauslogiikka säilyy. Mutta **repository-callbackissa** (kun item togglataan):
1. Päivitä `ChecklistItem.checked`
2. Tarkista `recomputeListDone()`: jos kaikki itemit checked, aseta `Note.done = true, doneAt = now()`. Jos joku open, aseta `done = false, doneAt = null`.
3. Jos lista siirtyy doneksi ja oli pinned, auto-unpin.

Detail-näkymä päivittyy reaktiivisesti — käyttäjä näkee muutoksen vain palatessaan etusivulle.

---

## 6. Capture-flow

Ei muutoksia. Uudet muistiot luodaan `done = false`, `doneAt = null`. Capture-lupaus < 2s ei rikkoudu.

---

## 7. Throwback

Pidetään nykyinen `pickThrowback`-logiikka (ei suodata done-muistioita pois). Perustelu: vanha "tehty" muistio voi olla nostalgisesti relevantti. Jos käytännössä ärsyttää, suodatetaan myöhemmin.

---

## 8. EmptyState ja siivous

- **Avoimet tyhjiä, Tehdyt tyhjä**: `EmptyStateHero` näkyy (kuten nyt)
- **Avoimet tyhjiä, Tehdyt täysi**: näytetään silti `EmptyStateHero` "Capture-area" + Tehdyt-osio sen alla. Kannustaa lisäämään uutta.
- **Auto-arkistointi vanhoille tehdyille**: ei MVP:ssä. Käyttäjä siivoaa manuaalisesti (🗑 trailing-ikoni). Lisätään asetuksiin v0.5: "Arkistoi tehdyt N päivän jälkeen" (oletus pois päältä).

---

## 9. Visual mockup (luonnos)

```
╭───────────────────────────────────────────────╮
│ 🔍 Hae...                          ⇅ ⚙       │
├───────────────────────────────────────────────┤
│ Tänään                                        │
│ ┃ ○  Maito                              ✏️    │
│ ┃ ○  Juusto                             ✏️    │
│   ○  Soita pankkiin huomenna            ✏️    │
│ Eilen                                         │
│   📋 Ostokset (3/7)                     ✏️    │
│   ○  Korjaa katto                       ✏️    │
├───────────────────────────────────────────────┤
│ Tehdyt                                        │
│   ●✓ Leipä                              🗑    │
│   ●✓ Sähköposti Antille                 🗑    │
│   📋 Reissun pakkaus (8/8)              🗑    │
╰───────────────────────────────────────────────╯
                  [+ Capture]
```

Tiheyslaskelma (A34 6.6", ~700dp sisältöalue):
- Header (haku) ~80dp
- Bottom capture bar ~80dp
- Riviä mahtuu: (700 - 160 - sticky-otsikot) / 56 ≈ **9–11 muistiota**

---

## 10. i18n-uudet stringit

```xml
<string name="section_done">Tehdyt</string>
<string name="action_mark_done">Merkitse tehdyksi</string>
<string name="action_mark_open">Palauta avoimeksi</string>
<string name="cd_bullet_open">Merkitse tehdyksi</string>
<string name="cd_bullet_done">Palauta avoimeksi</string>
<string name="cd_edit_note">Muokkaa muistiota</string>
<string name="cd_delete_note">Poista muistio</string>
```

---

## 11. Testaus

### 11.1 Round-trip-testit
- `NoteJsonRoundTripTest`: `done` ja `doneAt` säilyvät, vanha JSON ilman kenttiä parsitaan oletuksina
- `RecomputeListDoneTest`: toggle-itemit → lista flippaa done-tilan oikein, doneAt asetetaan/tyhjennetään

### 11.2 ViewModel-testit
- `HomeViewModelDoneSplitTest`: open- ja doneSection rakennetaan oikein
- `HomeViewModelAutoUnpinTest`: pinned-muistio merkitty doneksi → pinned = false, pinnedOrder = null
- `HomeViewModelChecklistDeriveTest`: kaikki itemit checked → lista siirtyy Tehdyt-osioon

### 11.3 UI-testit (manuaali, A34)
1. Avaa appi tyhjällä — EmptyStateHero näkyy
2. Lisää 5 muistiota — kaikki avoimissa, uusin ylhäällä
3. Tap rivi → liukuu Tehdyt-osioon, ✏️ → 🗑 muuttuu, strikethrough syttyy
4. Tap rivi uudelleen → palaa avoimiin
5. Pinned + tap-done → unpin, siirtyy Tehdyt-pohjalle
6. Lista-muistio: tap rivi → avaa ListDetailScreen (ei toggle)
7. Detail-näkymässä ruksaa kaikki → palaa etusivulle, lista on Tehdyt-osiossa
8. Done-rivin 🗑 → muistio poistuu (undo-snackbar 5s)
9. Compact mode toggle → 1-line riviä, tiheys nousee
10. Tehdyt-osio tyhjä → otsikkoa ei näytetä

---

## 12. Epävarmuudet ja jätetty hypoteettiseksi

- **Confetti done-milestoneille** (1/10/50 tehtyä): ei MVP:ssä. Nykyiset milestonet (note CREATION) säilyvät.
- **Tehdyt-osion koko-rajaus** (esim. max 50 viimeisintä): ei MVP:ssä. Suorituskykytestaus jälkikäteen.
- **Kasvatusvaihe**: jos käyttäjä toggle-spämmää (10x ruksaa-poista), animaatiot pitää voida kesken-keskeyttää. `animateItem` hoitaa.

---

## 13. Pois jätetty (myöhempiä iteraatioita)

- Auto-arkistointi (v0.5)
- Sub-task-listat etusivulla expandattavina (NoteType.CHECKLIST säilyy detail-näkymänä)
- Done-milestonet (confetti)
- Toistuvat muistiot ("ruksaa, palaa avoimeksi huomenna")
- Päivämäärä-deadlinet
- Drag-to-reorder etusivulla

---

## 14. Lopputulos

- 4 muistiota näkyvissä → **9–11 muistiota näkyvissä**
- Capture-lupaus säilyy (< 2s)
- Uusi pää-verbi: **ruksaa = käsitelty**
- Lista-muistiot säilyvät, eivät kilpaile single-line-muistioiden kanssa
- Modern 2026 -ilme säilyy (Inter, amber, scrim, confetti, press-scale)
