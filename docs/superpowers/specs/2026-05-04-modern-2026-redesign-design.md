# Mielivihko — Modern 2026 Redesign (WOW Polish)

**Päivämäärä**: 2026-05-04
**Tila**: hyväksytty implementaatioon
**Pakettitaso**: C (WOW) — koko skaala
**Edeltävä spec**: `2026-05-02-pro-package-design.md` (Pro Package C valmis)

## Tavoite

Nostaa Mielivihko v0.2:sta "toimivasta minimaalisesta muistiosta" → "vuoden 2026 paras suomalainen muistio". Visuaalinen modernisointi + kolme kriittistä puuttuvaa ominaisuutta (tap-edit, sort, päiväykset näkyviin) + WOW-hetkiä jotka eivät häiritse capture-floweta.

## Periaatteet (säilytettävät lupaukset)

1. **<2s capture-lupaus pysyy.** Mikään lisäys ei lisää kylmäkäynnistys → kursori-aikaa.
2. **Logo + amber-värimaailma säilytetään.** Brändi-identiteetti pysyy. `#E8A33D` on ja pysyy primary accent.
3. **Ei lisää nappeja näkyville.** Modernisointi on typografiaa, tilaa ja mikro-vuorovaikutuksia — ei uusia kontrolleita feediin.
4. **Ei rikota tooling-statusta.** Ei Hiltiä, ei Roomia, ei annotation processoreita. DataStore JSON pärjää.
5. **Strategy-NO:t pysyvät.** Ei pilveä, ei tilejä, ei rich textiä, ei push-notifikaatioita.

---

## 1. Visual System v2

### 1.1 Typografia — Inter Variable

**Nyt**: `FontFamily.Default` (Roboto Samsungilla) — geneerinen.
**Uusi**: Inter Variable bundlattuna res/font, fallback Default.

| Style | Koko / Line | Weight | Letterspacing |
|-------|-------------|--------|---------------|
| displayMedium | 28sp / 36sp | 600 | -0.5 |
| headlineMedium | 24sp / 32sp | 600 | -0.4 |
| titleLarge | 20sp / 28sp | 600 | -0.2 |
| titleMedium | 16sp / 22sp | 500 | 0 |
| bodyLarge | 17sp / 26sp (1.53) | 400 | 0.1 |
| bodyMedium | 15sp / 22sp | 400 | 0.1 |
| labelLarge | 15sp / 20sp | 500 | 0.2 |
| labelSmall | 12sp / 16sp | 500 | 0.4 |

**Lisenssi**: Inter on SIL Open Font License — sallittu Play Storessa.

### 1.2 Värijärjestelmä laajennettuna

**Säilytetään täydellisesti** alkuperäiset MielivihkoColors. Lisätään:

```kotlin
// Surface-tasot (light)
val SurfaceLow = Color(0xFFF7F6F1)      // hover/pressed kortti
val SurfaceContainer = Color(0xFFFFFFFF) // kortti
val SurfaceContainerHigh = Color(0xFFFCFBF7) // top app bar (blur fallback)
val ScrimBlur = Color(0xCCFAFAF7)        // top bar -blur-kerros

// Surface-tasot (dark)
val SurfaceLowDark = Color(0xFF18181B)
val SurfaceContainerDark = Color(0xFF1A1A1D)
val SurfaceContainerHighDark = Color(0xFF22222A)
val ScrimBlurDark = Color(0xCC0F0F11)

// Korostimet
val AccentSoft = Color(0x1FE8A33D)        // 12% amber, badgeille
val AccentRipple = Color(0x33E8A33D)      // 20% amber, ripple
```

Dark-mode taustaa muutetaan vähän kontrastoituvammaksi: `#0F0F11` → `#0B0B0E` (raikkaampi).

### 1.3 Kortit — pehmeämmät

**Nyt**: 16dp radius, 1dp border, 0dp elevation.
**Uusi**:
- `18dp` radius (oli 16dp)
- Light-modessa border POIS, korvataan 1dp shadow (`elevation = 1.dp`, ambient `0x05000000`, key `0x08000000`).
- Dark-modessa border pysyy mutta `outline alpha 0.08` (vähemmän silmiinpistävä).
- Kortin sisäpadding 18dp (oli 16dp).
- Tap-feedback: scale 0.98 + ripple. Animaatio `tween(80ms, EaseOutCubic)`.

### 1.4 Spacing-rytmi

- Item-välistys feedissä: 10dp (oli 8dp)
- Korttien horizontal padding: 16dp (sama)
- Ylemmän hakubaarin alle 12dp ennen feediä

### 1.5 Animaatiot

| Tilanne | Animaatio | Kesto |
|---------|-----------|-------|
| Kortin tap | scale 1 → 0.98 → 1 | 80ms / 120ms |
| ListItem enter | fade + translateY 6dp | 200ms EaseOutCubic |
| Sort/edit-sheet aukeaa | natiivi M3 | 250ms |
| Throwback-kortti enter | crossfade + scale 0.95→1 | 280ms spring |
| Pin/Unpin haptic | TextHandleMove | — |
| Confetti milestone | particle physics + fade | 1200ms |

---

## 2. Pääfeaturet (12 kohtaa)

### F1. Tap-edit text-muistiolle ⭐ KRIITTINEN

**Nyt**: `HomeScreen.kt:402` — tap text-muistiolle avaa NoteActionSheetin (ei editoria).
**Uusi**: Tap text-muistioon → **NoteEditorSheet** (uusi ModalBottomSheet, fullscreen).

**Komponentti**: `ui/editor/NoteEditorSheet.kt`
- ModalBottomSheet, fullscreen `skipPartiallyExpanded = true`
- BasicTextField, autofocus, kursori loppuun (jos uusi tap → cursor end)
- Yläpalkki: `[X]` close vasemmalle, "Luotu 12.5.  Muokattu 14:30" keskelle, [⋯] vapaa-toimintovalikko oikealle
- Footer: Materiaali-action chipit `[ Pin ]` `[ Väri ]` `[ Jaa ]` `[ Arkistoi ]` (sama logiikka kuin NoteActionSheet, mutta integroitu editori-näyttöön)
- Auto-save: pull-down / system-back → `repository.update()` jos body muuttunut
- Empty body sulkemisessa → soft-delete (eli mikäli käyttäjä avasi vahingossa eikä kirjoittanut mitään, eikä bodya ollut alunperinkään, ei tehdä mitään; mutta jos olemassaoleva sisältö tyhjennettiin → confirm-dialog "Poista muistio?")

**Long-press** edelleen → NoteActionSheet (ei muutu). Tap text-muistioon avaa editorin; CHECKLIST-muistion tap edelleen → `ListDetailScreen` (säilyy ennallaan).

**Repository-API**: käytetään olemassaolevaa `NoteRepository.update(note: Note)` (verifioitu `domain/NoteRepository.kt:14`).

### F2. Sort-valinta

**Nyt**: feed lajitellaan aina `updatedAt DESC` `DateGrouper.groupOf(it.updatedAt)`-pohjalta.
**Uusi**: `SortOrder` enum + DataStore-persistointi.

```kotlin
enum class SortOrder { UPDATED_NEWEST, CREATED_NEWEST, CREATED_OLDEST }
```

UI:
- Hakubaarin oikeassa reunassa pieni `[⇅]` -ikoni (`Icons.Rounded.SwapVert`)
- Tap → ModalBottomSheet "Järjestys" — kolme radio-vaihtoehtoa:
  - Viimeksi muokattu (oletus)
  - Uusin ensin (luotu)
  - Vanhin ensin (luotu)
- Valittu valinta tallennetaan `userPrefs`-DataStoreen
- Sticky-header-otsikot päivittyvät: "Uusin ensin" → "Tänään" / "Eilen" / "Tämä viikko" / "Vanhempaa". "Vanhin ensin" → vain ryhmänimet samat mutta käännettynä.

**HomeViewModel**: `combine`-kutsuun lisätään `sortOrderFlow`, ja sortataan ennen ryhmittelyä.

### F3. Päiväykset näkyviin korttiin

**Nyt**: NoteCard ei näytä päiväyksiä.
**Uusi**: Kortin alarivissä ohut metadata-rivi (vain jos kortin korkeus sallii — eli jos body ≤4 riviä, näytetään; jos 5-6 riviä, leima jää pois). Default näytetään.

Muoto: pohja on aina luontipäivän relative-formaatti (ks. F8). Jos `updatedAt - createdAt > 60s`, lisätään `· muokattu {relativeTime(updatedAt)}`.

Esimerkkejä:
- Juuri luotu tänään: `Tänään 14:23`
- Tänään luotu, äsken muokattu: `Tänään 14:23 · muokattu juuri nyt`
- Eilen luotu, tänään muokattu: `Eilen 14:23 · muokattu tänään 09:10`
- Vanhempi, ei muokattu: `12.5. 14:23`
- Vanhempi, muokattu uudemmin: `12.5. 14:23 · muokattu eilen 21:00`
- Eri vuosi: `12.5.2024 14:23`

Tyyli: `labelSmall`, `onSurfaceVariant`, marginal-top 6dp.

### F4. Material You opt-in (asetuksista)

**Nyt**: kiinteä amber accent.
**Uusi**: oletus pysyy amber. Asetuksista (uusi näkymä, ks. F12) toggle "Käytä järjestelmän väriä (Material You)". Android 12+ → `dynamicLightColorScheme(context)` / `dynamicDarkColorScheme(context)`.

Theme.kt-laajennus:
```kotlin
@Composable
fun MielivihkoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= 31 -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkScheme
        else -> LightScheme
    }
    ...
}
```

`MielivihkoApp.kt` (Compose-juuri) hakee `dynamicColor`-arvon `userPrefs`-DataStoresta.

**Brändin säilyminen**: vaikka käyttäjä valitsee Material You:n, sovelluksen logo (`ic_launcher_foreground.xml`) pysyy ennallaan, ja capture-FAB ja pin-ikonien tausta saa edelleen amber-aksentin (override Material You -primaryn päälle), jotta brändi ei katoa.

### F5. Compact mode -toggle

**Nyt**: kiinteä spacing.
**Uusi**: asetuksista toggle "Tiivis tila". Vaikuttaa:
- Kortin sisäpadding 18dp → 12dp
- Item-välistys 10dp → 6dp
- Body-tekstin maxLines 6 → 4
- Tagien näkyvyys: vain 3 ensimmäistä tiiviissä tilassa (ei 5)

DataStore-key: `prefs_compact_mode`.

### F6. Skeleton loading -tila

**Nyt**: feedi näytetään tyhjänä ennen ensimmäistä emissiota.
**Uusi**: jos `state.isInitialLoad == true` ja `>120ms` on kulunut → näytä 4-5 placeholder-korttia, joissa shimmer-animaatio ([compose Brush + animateFloatAsState], 1.2s loop).

Toteutus: `HomeUiState` saa kentän `isInitialLoad: Boolean = true`, joka muuttuu `false`:ksi heti kun ensimmäinen emit tulee `repo.observeActive()`-flowsta.

Skipataan jos data ehtii tulla nopeammin kuin 120ms (käytännössä lähes aina).

### F7. Top-app-bar blur

**Nyt**: hakubaari kiinteä, taustaväri = background.
**Uusi**: kun feedi scrollataan, hakubaarin alle ilmestyy hienovarainen `RenderEffect.createBlurEffect(8f, 8f, EDGE_TREATMENT_CLAMP)` (Android 12+) + `surfaceContainerHigh`-tausta `0.85f` alphalla. Pre-Android-12 fallback: pelkkä `surfaceContainerHigh`-tausta + 1dp alarajaviiva.

Aktivoidaan kun `LazyListState.firstVisibleItemScrollOffset > 4dp`.

### F8. Relative time + päivämäärät kaikkialla

Yhtenäinen formatointi koko appissa. Uusi util-funktio `RelativeTime.format(timestamp: Long, now: Long = System.currentTimeMillis()): String`.

```
< 60s        → "juuri nyt"
< 60min      → "{n} min sitten"
< 24h tänään → "tänään 14:23"
eilen        → "eilen 14:23"
viikko       → "Ma 14:23" (suomalainen vk-päivä)
sama vuosi   → "12.5."
muu vuosi    → "12.5.2024"
```

Testeihin: 12 yksikkötestiä jotka kattavat kaikki rajat (Petteri ei testaa rajatapauksia käsin).

### F9. Confetti virstanpylväillä

**Trigger**: kun käyttäjä tallentaa muistion, jonka jälkeen aktiivisia muistioita on 1, 10, 50, 100 tai 500.

**Visuaali**: 24 partikkelia (ei liikaa), amber + 2 sage + 2 sky -värit, particle physics 1.2s, fade out viimeisten 300ms aikana. Ei ääntä.

**Toteutus**: `ConfettiOverlay.kt` composable, `Box` Scaffoldin yli. `LaunchedEffect`-triggerillä `HomeViewModel.events` -kanavaan lisätään `HomeEvent.Milestone(count)`.

**Lokalisointi**: pieni snackbar tai banneri "🎉 Sata muistiota tallessa! Hieno juttu." (snackbar, ei dialogi).

### F10. Coachmark capture-painikkeen päällä

**Trigger**: 1. käynnistys, kun feed on tyhjä (`prefs_coachmark_seen == false`).

**Visuaali**: pieni "+nuoli" + balloon-tooltip BottomCaptureBarin yläpuolella: "Aloita tästä → Kirjoita ensimmäinen muistio". 1.5s viive ennen näyttämistä, fade-in 200ms. Tap captureen tai background → coachmark katoaa, `prefs_coachmark_seen = true`.

**Toteutus**: `CoachmarkOverlay.kt`, näytetään vain kun `state.isEmpty && !prefs.coachmarkSeen`.

### F11. Kortin tap-scale + mikroanimaatiot

Kuvattu §1.5. Toteutuspaikat:
- `NoteCard.kt` — `combinedClickable` + `Modifier.scale(animateFloatAsState(...))`
- `BottomCaptureBar.kt` — sama, scale 0.96
- Throwback-kortti — sama
- Sort-ikoni hakubaarissa — sama

### F12. Asetukset-näyttö (uusi)

**Nyt**: ei asetuksia.
**Uusi**: pieni hammasratas-ikoni ylhäällä oikealla (hakubaarin oikealla puolella sort-ikonin vieressä) → asetusnäyttö (uusi route).

Sisältö (M3 ListItem-rivit):
- **Teema** → submenu (Auto / Light / Dark)
- **Käytä järjestelmän väriä** (Material You) — Switch
- **Tiivis tila** — Switch
- **Järjestys** (oletus) — submenu (sama kuin sort-sheet)
- **Vie kaikki .txt:nä** — toiminto (jakaa zip-tiedoston)
- **Tietoja** → "Mielivihko v0.3 · {build} · suomalaista käsityötä 🇫🇮"

**Tärkeä**: ei piilota tärkeintä toimintoa (capture) asetusten taakse. Asetuskeskus on harvoin käytetty.

---

## 3. Datamuutokset

### Note (ei muutoksia)
Note-data class pysyy ennallaan. `update()`-metodi NoteRepositoryyn jos puuttuu (varmistetaan plan-vaiheessa).

### UserPreferences (uusi)

```kotlin
data class UserPreferences(
    val sortOrder: SortOrder = SortOrder.UPDATED_NEWEST,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val dynamicColor: Boolean = false,
    val compactMode: Boolean = false,
    val coachmarkSeen: Boolean = false,
    val milestonesSeen: Set<Int> = emptySet(), // [1, 10, 50, 100, 500]
)

enum class ThemeMode { AUTO, LIGHT, DARK }
```

DataStore Preferences -tasolla (uusi `userPrefs`-DataStore, eri kuin notes-DataStore):
- `pref_sort_order: String` (enum-name)
- `pref_theme_mode: String`
- `pref_dynamic_color: Boolean`
- `pref_compact_mode: Boolean`
- `pref_coachmark_seen: Boolean`
- `pref_milestones_seen: String` (CSV: "1,10")

Repository: `UserPrefsRepository` (uusi), AppContaineriin.

---

## 4. Suorituskyky

| Mittari | Nyt | Tavoite | Menetelmä |
|---------|-----|---------|-----------|
| Cold start → kursori capturessa | n/a | <1500ms | Macrobenchmark, A34 |
| Tap-edit-sheet aukeaa | n/a | <250ms | Käsin, A34 |
| Skeleton flicker | n/a | ≤120ms (jos näkyy) | Käsin |
| Sort-vaihto | n/a | <50ms | Käsin |
| Top-bar blur lag | n/a | 60fps scrollissa | Käsin |

**Inter Variable -fontin lataus** ei saa lisätä cold startia. Käytetään `androidx.compose.ui.text.font.FontFamily` + `Font(R.font.inter_variable)`. Jos cold startissa havaitaan regressio, fallback Default-fonttiin lazy-load Interillä.

---

## 5. Out-of-scope

Eivät kuulu tähän specään:
- Cloud sync
- Pilvi-backup
- Rich text -editori (markdown, bold/italic)
- Multi-select
- Kansiot / notebookit
- Kuvaliitteet
- Ääni-capture
- Web-versio
- Widget / QS-tile (siirretään v0.4:ään)
- Lokalisointi englanniksi (siirretään launchin lähestymisessä)

---

## 6. Toteutusjärjestys (priorisointi)

**Vaihe 1 — Arkkitehtuurin valmistelu** (eka erä)
- F12 osa: UserPreferences + UserPrefsRepository + AppContainer-laajennus
- F2 osa: SortOrder-enum, NoteRepositoryyn `update()` jos puuttuu
- Util: `RelativeTime.format()` + 12 yksikkötestiä

**Vaihe 2 — Kriittiset puutteet** (käyttäjän pyyntö suoraan)
- F1: NoteEditorSheet + tap-edit
- F2: Sort UI + DataStore-integraatio
- F3: Päiväykset NoteCardiin

**Vaihe 3 — Visual System v2**
- §1.1: Inter Variable bundling + Type.kt
- §1.2: Värijärjestelmän laajennus
- §1.3: Korttien shadow + 18dp radius + tap-scale (F11)
- §1.4: Spacing-päivitykset

**Vaihe 4 — Modernit lisäykset**
- F7: Top-bar blur
- F6: Skeleton loading
- F5: Compact mode
- F8: RelativeTime kaikissa paikoissa

**Vaihe 5 — WOW-hetket**
- F9: Confetti virstanpylväille
- F10: Coachmark
- F4: Material You opt-in

**Vaihe 6 — Asetukset-näyttö**
- F12: SettingsScreen + navigaatio

**Vaihe 7 — QA Samsung A34:lla**
- Käsin-testaus jokaisesta 12 featureista
- Numeroitu raportti Petterille bugiraportointia varten

---

## 7. Testaus

**Yksikkötestit** (uudet):
- `RelativeTimeTest.kt` — 12 testiä
- `SortOrderTest.kt` — sort-logiikka
- `UserPrefsRepositoryTest.kt` — DataStore round-trip

**Komponenttitestit**: skipataan (Compose-testit ovat hitaita ja Petteri ei käytä CI:tä). Sen sijaan käsin Samsung A34:lla.

**Manuaalinen testilista** (numeroitu, Petterille):
1. Tap text-muistioon → editori aukeaa, kursori loppuun
2. Muokkaa, paina back → tallentuu, takaisin feediin
3. Avaa muistio, tyhjennä body, paina back → confirm-dialogi
4. Sort-ikoni → sheet → vaihda "Vanhin ensin" → feed päivittyy
5. Asetukset → Material You ON → väri vaihtuu (Android 12+)
6. Tiivis tila ON → kortit kompaktimmat
7. Skeleton-loading: cold start → näkyykö <300ms shimmer
8. Top-bar blur: scrollaa alas → blur-efekti taustalla
9. Päiväykset: muokkaa muistio → "muokattu 14:30" lisätyy
10. Confetti: poista kaikki muistiot, luo 1. → 🎉 partikkelit
11. Coachmark: tyhjennä DataStore, käynnistä → tooltip BottomCaptureBarissa
12. Pin/swipe/long-press kaikki edelleen toimivat (regressiotesti)

---

## 8. Riskit ja rajoitukset

| Riski | Vaikutus | Mitigaatio |
|-------|----------|-----------|
| Inter-fontti lisää cold startia | <2s lupaus rikkoo | Mittaa ennen merge. Jos >150ms regressio, pidä Default + Inter dark-modessa vain |
| Top-bar blur stuttaa | 60fps ei pysty | Disabloi pre-Android-12, käytä fallback-taustaa |
| Material You katkaisee amber-brändin | Visuaalinen identiteetti | Opt-in vain, oletus pois päältä |
| Confetti rasittaa | UX-walking | Vain 5 milestonea koko käyttäjäelämässä, ei toistuvaa |
| Tap-edit confirmation-dialogi (F1) väärässä paikassa | Datakato | Vahvistus vain kun bodyä oli alunperinkin (eli tyhjennyksen jälkeen) |
| Skeleton aiheuttaa flickerin nopeissa lataussa | Hervottava | 120ms viive ennen näyttöä |
| Coachmark blokkaa capturen | Feedback-loop rikki | Tap captureen sulkee coachmarkin välittömästi |

---

## 9. Onnistumisen mittarit

Specin onnistuminen mitataan:
1. **Cold start <2s** (mitattu Samsung A34:lla, 5 kertaa)
2. **Petteri sanoo "kyllä, tämä on 2026 äppi"** subjektiivisesti
3. **Kaikki 12 manuaalista testiä menee läpi** ilman regressiota
4. **Ei build-rikkoutumisia** lintterin pumppauksen jälkeen
5. **Spec ei kasvanut scope-creepillä** — vain ne 12 featurea
