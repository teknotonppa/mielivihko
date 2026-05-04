# Mielivihko — Pro Package (WOW) Design

**Päivämäärä**: 2026-05-02
**Tila**: hyväksytty implementaatioon
**Pakettitaso**: C (WOW) — kaikki ominaisuudet A + B + C

## Tavoite

Nostaa Mielivihko v0.1:n "minimaalisesta mutta geneerisestä" → "ammattimaiselta, yllätykselliseltä, ilahduttavalta" — rikkomatta alkuperäistä `<2s capture, ei kitkaa` -lupausta.

## Periaatteet

1. **Capture-flow saa EI hidastua.** Mikään lisäys ei kasvata kylmäkäynnistys → kursori-aikaa.
2. **Polish ei tarkoita ominaisuuksien kasvattamista.** Suurin osa muutoksista on visuaalisia tai vuorovaikutuksellisia, ei uutta toiminnallisuutta.
3. **WOW-hetket säästöllisesti.** Throwback näkyy harvoin. Värit ovat opt-in. Long-press menu vain kun käyttäjä etsii.
4. **Bleeding-edge-kompatibiliteetti**: ei tuoda Hilttiä tai Roomia takaisin. Manuaalinen DI + DataStore JSON pärjää.

---

## Paketti A — Smooth Operator (visuaalinen polish)

### A1. ModalBottomSheet capture-näkymäksi
**Nyt**: `Dialog` + `decorFitsSystemWindows = false`, fullscreen.
**Uusi**: `ModalBottomSheet` `skipPartiallyExpanded = true`, drag-handle näkyvissä, pull-down sulkee rubber-band-fysiikalla.
**Perustelu**: natiivimpi Android-kuvio, drag-handle viestii "voit vetää alas". ModalBottomSheet hoitaa myös `imePadding`-asiat paremmin.

### A2. Sticky date headers
**Nyt**: Päivämääräryhmien otsikot scrollautuvat sisällön mukana.
**Uusi**: `LazyColumnScope.stickyHeader { ... }` — "Tänään"-otsikko jää näkyviin kunnes "Eilen"-ryhmä tulee.

### A3. Hero empty state
**Nyt**: Pelkkä kaksirivinen teksti.
**Uusi**: Drawable-vektori-illustraatio (yksinkertainen viiva-tyyli muistikirja + nuoli) + lämpimämpi suomenkielinen copy + hienovarainen bounce-animaatio ensimmäisellä avauksella.

### A4. Haptiikat kaikkialla
- FAB-tap: kevyt tikitys (`TextHandleMove`)
- Save valmis: keskivahva (`LongPress`)
- Mode toggle (CaptureSheet): kevyt
- Snackbar undo tap: keskivahva
- Color picker valinta: kevyt

### A5. Kaksisuuntainen swipe (vasen=arkisto, oikea=pin)
**Nyt**: Vain vasen pyyhkäisy aktiivinen.
**Uusi**: Molemmat. Vasen→arkistoi (kuten ennen, amber bg). Oikea→pin/unpin (eri väri, esim. lämmin lila #B57EDC + pin-ikoni).
**Visuaali**: tausta paljastuu progressin mukaan, ikoni skaalautuu — sama logiikka kuin nykyinen SwipeToArchive, mutta kahteen suuntaan.

---

## Paketti B — Power User

### B1. Pin-ominaisuus
- Data: `Note.pinned: Boolean` ja `pinnedOrder: Int?` ovat jo olemassa
- Repository: `togglePin(id)` — max 5 kiinnitettyä, jos täynnä, vanhin poistuu kiinnityksestä
- Feed: oma "Kiinnitetyt"-osio yläosassa kun pinejä on
- Kortti: pieni pin-ikoni oikeassa yläkulmassa

### B2. Hakubaari ylhäällä
- Yläosaan TopAppBar: hakukenttä (collapsing-tyyli)
- Tap → expanded, IME nousee, instant-tulokset
- Hakee: `body` + checklistItem.text + tagit
- Case-insensitive `contains` (v1, voi upgradata fuzzy-rankingiin myöhemmin)
- Tyhjä tila: "Ei tuloksia haulla '...'"

### B3. Long-press action menu
- Long-press korttia → ModalBottomSheet pohjasta nousee
- Actionit: Kiinnitä/Poista kiinnitys, Väri, Jaa (intent), Poista
- Haptinen palaute long-pressissä (`LongPress`)

### B4. Tag-filtteri
- Tap `#tag`-chippiä kortilla → aktivoi tag-filterin
- TopBarissa näkyy aktiivinen filter-chip: `#tagi ✕`
- Feed näyttää vain ne muistiot joissa kyseinen tag
- Klikkaa `✕` → filteri pois

---

## Paketti C — WOW

### C1. Shared-element FAB → Sheet -transitio
- Material 3 `SharedTransitionLayout` + `SharedElement` (Compose 1.7+, opt-in)
- FAB visuaalisesti laajenee sheetiksi: ympyränmuotoinen amber-pintä venyy sheetin reunaksi
- Sheet sulkeutuessa palaa FABiksi
- Fallback (jos API rikkoutuu): kustomi container-transform animaatio (`Crossfade` + `AnimatedVisibility`)

### C2. Värit muistiolle
- Long-press menu (B3) sisältää "Väri"-actionin
- Sub-sheet: 5 vaihtoehtoa (Ei väriä, Peach, Sage, Sky, OffWhite) — domain `NoteColor` jo olemassa
- Kortin visuaali: **4dp leveä värireuna kortin vasemmassa reunassa** (ei tausta-tinttiä — pitää tekstin luettavana)

### C3. Throwback-kortti
- Logiikka: kerran päivässä, jos löytyy muistio joka on >30 päivää vanha mutta <5 vuotta, valitaan satunnainen
- Deterministinen seed = `dayOfYear` jotta sama muistio päivän ajan
- Näkyy feedin yläosassa (pinnien jälkeen) erikoisena kortilla: amber-aksentti, otsikko *"Tänään vuosi sitten kirjoitit…"*
- Voi sulkea X-ikonista, palautuu seuraavana päivänä uudella muistiolla

### C4. Sound design (lykätty v0.3:een)
Asset-monimutkaisuus + opt-in vaatii asetukset-ruudun. Ei tähän iteraatioon.

### C5. Rubber-band pull-down
A1:n ModalBottomSheet hoitaa tämän natiivisti.

---

## Arkkitehtuurin muutokset

### Uudet tiedostot
- `ui/components/CaptureBottomSheet.kt` — korvaa CaptureSheetin Dialog-käärinnän
- `ui/components/NoteActionSheet.kt` — long-press action menu
- `ui/components/ColorPickerRow.kt` — väripaletti (osa NoteActionSheettiä)
- `ui/components/ThrowbackCard.kt` — special card
- `ui/components/SwipeActions.kt` — korvaa SwipeToArchiven, kaksi suuntaa
- `ui/components/SearchBar.kt` — TopAppBarin sisällä oleva hakukenttä
- `ui/components/EmptyStateHero.kt` — illustroitu tyhjä tila
- `util/Throwback.kt` — deterministinen muistion valinta päivän mukaan
- `res/drawable/empty_state_illustration.xml` — vector

### Päivitetyt tiedostot
- `domain/NoteRepository.kt` — `togglePin(id)`, `setColor(id, color)`
- `data/repository/NoteRepositoryImpl.kt` — toteutukset (max-5-pin-logiikka)
- `ui/components/NoteCard.kt` — värireuna, pin-ikoni, long-press hook
- `ui/home/HomeViewModel.kt` — `searchQuery: StateFlow<String>`, `activeTag: StateFlow<String?>`, derived filtered state
- `ui/home/HomeScreen.kt` — TopAppBar, search-overlay, sticky headers, throwback, action-sheet
- `ui/MielivihkoApp.kt` — SharedTransitionLayout-wrapper FAB+sheet -transition
- `ui/capture/CaptureSheet.kt` — Dialog → ModalBottomSheet refaktori

### Poistettavat
- `ui/components/SwipeToArchive.kt` (korvataan SwipeActions.kt:lla)

## Datamalli

Ei muutoksia. Kaikki tarvittavat kentät ovat jo olemassa:
- `Note.pinned: Boolean`
- `Note.pinnedOrder: Int?`
- `Note.color: NoteColor` (NONE / PEACH / SAGE / SKY / OFFWHITE)

JSON-serialisointi käsittelee jo kaikkia näitä — `serialize()` ja `parseNotes()` muuttumattomat.

## UI-tilat

```
HomeUiState (laajennettu):
- pinnedSection: List<Note>            (uusi)
- sections: List<FeedSection>          (kuten ennen, ei pinnejä)
- throwback: Note?                     (uusi, päivän muistio)
- isEmpty: Boolean                     (kuten ennen)
- searchQuery: String                  (uusi)
- searchResults: List<Note>?           (uusi, null = ei aktiivista hakua)
- activeTag: String?                   (uusi)
```

## Suorituskyky-vaikutukset

- Sticky headers ovat ilmaisia LazyColumnissa
- Pinned-section laskenta: O(n) per state-päivitys, n typically <100 → <1ms
- Search: O(n) `contains`-kysely per keystroke, debounced 200ms → riittää 1000 muistiolle
- Throwback-laskenta: kerran/päivä, cached → ~0ms steady state
- SharedTransitionLayout: pieni overhead per recomposition, lähinnä animation aikana

## Yhteensopivuus

- minSdk 26 säilyy
- Compose BOM 2024.12.01 sisältää SharedTransitionLayoutin (`@OptIn(ExperimentalSharedTransitionApi::class)`)
- Kaikki muu on Material 3 -stable APIa

## Implementaatiojärjestys

1. **Pohja**: NoteRepository extensions (togglePin, setColor) + max-5-pin-logiikka
2. **SwipeActions**: vasen+oikea swipet, korvaa SwipeToArchiven
3. **NoteCard updates**: värireuna, pin-ikoni
4. **NoteActionSheet** + **ColorPickerRow**: long-press menu
5. **CaptureBottomSheet**: refaktoroi Dialog → ModalBottomSheet
6. **SearchBar** + Search state HomeViewModelissa
7. **Tag filter** (jaa SearchBarin kanssa)
8. **EmptyStateHero** + drawable
9. **Sticky headers**
10. **Throwback** logiikka + UI
11. **SharedTransitionLayout** wiring (FAB → sheet)
12. **Haptiikat**-pass (lopussa, kun kaikki UI on paikallaan)

## Riskit

1. **SharedTransitionLayout on vielä experimentaalinen** Compose 1.7:ssä → fallback container-transform jos API muuttuu
2. **Kaksisuuntainen swipe vs scroll-suunta** — voi konfliktoida vertikaalisen scrollin kanssa, vaatii tarkkaa thresholdia
3. **Modal bottom sheet + IME pre-warm** — ModalBottomSheet voi viivyttää näppäimistön nostoa → benchmarkataan
4. **Pin-osion sticky-tila** — pinned cards ja sticky date headers voivat tehdä yläosasta sotkuisen → testataan käytännössä

## Mitä EI tehdä tässä iteraatiossa

- Sound design (C4 → v0.3)
- Drag-to-reorder pinit
- Markdown-rendering
- URL/date-detektorit
- Voice capture
- Widget / QS-tile / share-receiver (v0.3)
- Asetukset-ruutu (v0.3, kun on enemmän asetettavaa)

## Onnistumiskriteeri

Kaikki 12 ominaisuutta toimivat puhelimella, build menee läpi, capture-flown ei silmämääräinen latenssi ole kasvanut. Käyttäjä sanoo *"WOW"*.
