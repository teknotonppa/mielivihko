# MIELIVIHKO — Tuotestrategia ja MVP-suunnitelma

> Tämä on lopullinen tuote- ja toteutussuunnitelma 3-kierroksen agenttiajon jälkeen.
> Päivitetty: 2026-05-02

---

## 1. Yhden lauseen pitch
**Mielivihko on Android-muistio, jolla saa ajatuksen talteen alle kahdessa sekunnissa — ei tilejä, ei kansioita, ei kitkaa.**

## 2. Kohdekäyttäjä
- Ensisijainen: 25–45-vuotias kiireinen ajattelija, jolla on koko ajan ideoita "ennen kuin unohtuvat" — yrittäjä, asiantuntija, freelancer, ADHD-tyyppinen, opiskelija.
- Sekundaarinen: arjen listoja tekevä (kauppa, tehtävät) joka pettyi Keepin sotkuun.
- Anti-persoona: Notion-power-user, joka haluaa nested-databaseja. Ei tämä appi.

## 3. Core loop
1. Idea iskee → puhelin taskusta → kotinäyttö
2. Avaa Mielivihko (tai widget/QS-tile)
3. Paina iso `+`-CTA alhaalla
4. Capture-sheet aukeaa, näppäimistö jo auki
5. Kirjoita 1–3 lausetta
6. System-back tai pull-down → auto-save → takaisin feediin
7. Myöhemmin: feedissä näkee, swipe vasemmalle = arkistoi
8. Tarvittaessa: top-haku → löytyy 200ms:ssa

## 4. Pääominaisuudet MVP:ssä (max 7)
1. Feed-näkymä (uusin ylimpänä, ryhmitelty päivän/viikon mukaan)
2. Iso bottom Extended FAB → fullscreen capture-sheet
3. Auto-save (back/dismiss tallentaa, ei "Save"-nappia)
4. Swipe-left arkisto + 5s undo-snackbar
5. Pin (max 5 kiinnitettyä yläosaan)
6. Inline `#tagit` (parsitaan tekstistä, kosketettavissa filteröimään)
7. Instant-haku ylhäältä (fuzzy, body+tags)

## 5. Ei tehdä vielä -lista (kovat NO:t MVP:ssä)
- Tilit / kirjautuminen
- Cloud sync
- Kuvat tai liitteet
- Ääni-capture (v0.3)
- Rich text -editori (vain plain + tag highlight)
- Kansiot, notebookit, alimuistiot
- Jaetut muistiot
- Checklistit (v0.3, jos nousee tarpeesta)
- Push-notifikaatiot
- AI-summarit / GPT-integraatio (v1.0, ehkä)
- Kalenteri
- Rajaton värivalikoima — vain 4 mutedia väriä myöhemmin
- Markdown-rendering
- Web-versio
- iOS

## 6. Käyttöliittymäflow ruutu ruudulta

**Home (Feed)**
- Top: hakukenttä (collapsoituu scrollatessa) + asetus-ikoni oikealla.
- Pinned-osio (jos on): kompakti rivi.
- Feed: päivämääräryhmä-headerit ("Tänään", "Eilen", "Tämä viikko", "Toukokuu 2026"). Korttirivit = 1–3 riviä bodya, päivämäärä, tagit pillereinä.
- Bottom: Extended FAB ("**+ Kirjoita**"), 64dp, accent-väri.

**Uusi muistio (Capture-sheet)**
- Slide-up fullscreen, 200ms.
- Näppäimistö nousee samaan aikaan (pre-warmed).
- Yksi BasicTextField, multiline, body. Cursor heti.
- Yläosassa pieni "X" sulkemiseen + päivämääräleima.
- Ei alapainikkeita. System-back tai pull-down = save & close.

**Pikapoisto / arkistointi**
- Feedissä swipe-left → kortti liukuu pois, snackbar "Arkistoitu — Kumoa" 5s.
- Long-press → multi-select-mode (top-bar muuttuu: "3 valittu" + arkistoi/poista).

**Haku**
- Tap hakukenttä → näppäimistö, instant-tulokset jo ekan kirjaimen jälkeen.
- Tagit ehdotuksina kun käyttäjä kirjoittaa `#`.

**Arkisto / roskakori**
- Asetuksista → "Arkisto". Sama feed-tyyli, mutta swipe-left = poista pysyvästi (vahvistus), swipe-right = palauta.
- Roskakori: 30 päivän auto-purge.

**Asetukset**
- Teema (auto/light/dark), fonttikoko, värivaihtoehto (myöh.), arkisto, "Tietoja", "Vie kaikki .txt:nä".

## 7. Bottom CTA -ratkaisu
**Päätös: Extended FAB ("+ Kirjoita"), 64dp korkea, alaosan keskellä, accent-värinen.**

Perustelut:
- Pelkkä `+` ilman labelia testaa huonosti onboardingissa: käyttäjät arvailevat. "Kirjoita" + ikoni = nollakitkaa.
- Pillerimuoto on suurempi tap-target kuin pyöreä, peukaloystävällisempi.
- Ei piiloudu scrollatessa (Hide-on-scroll on tyylikästä, mutta tappaa nopeuden).
- Bottom sheet capturena (eikä uusi screen) tuntuu kevyemmältä ja palaaminen on luontevaa pull-downilla.

## 8. Muistiinpanon luonti alle 2 sekunnissa

| Aika | Tapahtuma | Tekninen toteutus |
|------|-----------|-------------------|
| 0ms | Käyttäjä koskettaa appi-ikonia tai widgetiä | — |
| ~150–600ms | Activity käynnistyy, splash | Compose splash-screen, ei viiveitä |
| ~600–800ms | Home näkyvissä | Feed renderöidään cachella heti |
| 800ms | Käyttäjä painaa Extended FAB | — |
| 800–900ms | Capture-sheet alkaa avautua + IME requestoidaan | `LocalSoftwareKeyboardController.show()` heti, `requestFocus()` ennen ensimmäistä framea |
| ~1000ms | Sheet avoinna, kursori vilkkuu, näppäimistö ylhäällä | — |
| 1000ms+ | Käyttäjä kirjoittaa | Jokainen keystroke debouncattu 300ms autosaveen |
| Kun valmis | Pull-down tai back | `onDismissRequest` → repository.save() → close |

**Optimoinnit**:
- Widget tai Quick Settings -tile ohittaa Home-näkymän → suoraan capture-intentiin → ~700ms kokonaisuudessaan.
- `WindowCompat.setDecorFitsSystemWindows(false)` jotta IME ei aiheuta layout-jankia.
- `androidx.core:core-splashscreen` (ei oma splash, ei delaytä).

## 9. Poistaminen / arkistointi
- **Feed → swipe-left**: kortti animaation kanssa pois, snackbar "Arkistoitu — Kumoa" 5s.
- **Long-press → multi-select**: top-baari vaihtuu, "X valittu", actionit Arkistoi / Poista.
- **Arkistossa swipe-left**: dialogi "Poista pysyvästi?" → 30 päivän roskakori.
- **Roskakori**: auto-purge 30 päivän jälkeen.
- **Turvallisuus**: ei koskaan suoraa hard-deleteä yhdellä swipellä. Aina undoable-vaihe.

## 10. Organisointi ilman raskautta
**Periaate**: nolla pakollista organisointia. Käyttäjä voi heittää 1000 muistiota feediin eikä tarvitse ikinä koskea organisointityökaluihin.

**Mitä on**:
- **Inline `#tagit`** parsitaan tekstistä. Tap-tagi = filteri.
- **Pin** (max 5 yläosaan).
- **Värit**: 4 mutedia väriä (off-white, peach, sage, sky). Long-press kortti → väri-menu. Ei pakollinen.

**Mitä EI ole**:
- Folders, notebooks, sections, databases, tables, properties, links between notes, backlinks.

## 11. Retention-ideat
1. **Widget** kotinäytölle (1×1 ja 2×2): suora capture + viimeisin muistiinpano.
2. **Quick Settings -tile** (Android 7+): vedä alas → tile → suoraan capture-näkymään.
3. **Share-intent receiver**: missä tahansa appissa "Jaa → Mielivihko" → suoraan capture.
4. **Assistant intent** (Android 14+): "Hey Google, lisää muistio Mielivihkoon" → capture.
5. **Throwback-kortti** (v0.3): kerran viikossa pieni in-app kortti "vuosi sitten kirjoitit…". Ei push.
6. **Viikkokooste** (v0.3): "Tällä viikolla 17 ajatusta". In-app, asetuksista pois.
7. **Lukitusnäytön widget** (Android 12L+, v0.3).

**Mitä EI tehdä**:
- Ei push-notifikaatioita ikinä oletuksena.
- Ei "tarvitset kirjautumisen" -muistutuksia.
- Ei daily streak -gamifikaatiota.

## 12. Premium / Pro-ideat
**Free (forever)**: kaikki core, paikallisesti. Rajaton noottimäärä. Ei mainoksia.

**Pro (€2,99/kk tai €24/v)**:
- Cloud sync (Supabase, end-to-end-encrypted myöhemmin)
- Web-versio (mielivihko.app, vasta v1.5)
- Rajattomat värit / custom-teemat
- Hakuhistoria & saved searches
- Auto-backup .zip 7 päivää
- "Throwback"-tihennys (päivittäin viikon sijaan)
- Markdown-rendering (jos halutaan)

**Founder Lifetime (€39,99 kerralla, rajoitettu)**:
- Kaikki Pro pysyvästi
- Founder-badge

## 13. Design system

**Värit (light)**:
- Background: `#FAFAF7`
- Surface: `#FFFFFF`
- Text primary: `#1A1A1B`
- Text secondary: `#6B6B70`
- Accent: `#E8A33D` (lämmin amber)
- Success: `#3D8B6B`
- Danger: `#C5544A`

**Värit (dark)**:
- Background: `#0F0F11`
- Surface: `#1A1A1D`
- Text primary: `#EAEAEA`
- Text secondary: `#9A9AA0`
- Accent: `#E8A33D`

**Typografia**:
- UI ja body: Inter Variable
- Body: 17sp / 1.4 line-height
- Title: 24sp medium
- Caption: 13sp

**Kortit**: radius 16dp, ei varjoa, 1dp border light-modessa. Padding 16dp. Tap → scale 0.98 + ripple.

**CTA**: Extended FAB 64dp korkeus, 28dp radius, accent. Press scale 0.96 + haptic medium-tick.

**Ikonit**: Material Symbols Rounded, weight 400, opt-size 24, fill ON aktiiviselle.

**Animaatiot**: sheet 250ms EaseOutCubic, list item enter 200ms, swipe threshold 33%, spring StiffnessMediumLow.

## 14. Tekninen toteutussuositus

**Stack**:
- Kotlin 2.1+ / Jetpack Compose / Material 3
- Min SDK 26 (Android 8.0), Target SDK 35
- Hilt DI
- Room + Flow
- DataStore Preferences
- Coroutines + StateFlow
- AndroidX Splashscreen
- Sentry (crashes)

**Miksi ei React Native**: capture-flown latenssi on tuotteen koko erottava tekijä. RN bridge + JS init lisää 200–400ms vanhassa puhelimessa, mikä rikkoo <2s-lupauksen.

**Tiedostorakenne**:
```
app/src/main/java/fi/mielivihko/
├── MielivihkoApp.kt              (Application + Hilt)
├── MainActivity.kt
├── ui/
│   ├── theme/                    (Theme.kt, Color.kt, Type.kt)
│   ├── home/HomeScreen.kt + HomeViewModel.kt
│   ├── capture/CaptureSheet.kt + CaptureViewModel.kt
│   ├── search/SearchScreen.kt + SearchViewModel.kt
│   ├── archive/ArchiveScreen.kt + ArchiveViewModel.kt
│   ├── settings/SettingsScreen.kt
│   └── components/
│       ├── NoteCard.kt
│       ├── ExtendedCaptureFab.kt
│       ├── SwipeRow.kt
│       └── TagPill.kt
├── domain/
│   ├── Note.kt
│   ├── NoteRepository.kt
│   └── usecase/{SaveNote,SearchNotes,ArchiveNote,...}.kt
├── data/
│   ├── local/{NoteDao.kt, MielivihkoDb.kt, NoteEntity.kt, Converters.kt}
│   └── repository/NoteRepositoryImpl.kt
├── widget/MielivihkoWidget.kt
├── tile/CaptureTileService.kt
├── share/ShareReceiverActivity.kt
└── util/{TagParser.kt, DateGroup.kt, Haptics.kt}
```

## 15. Data model

```kotlin
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,             // UUID v7
    val body: String,
    val derivedTitle: String?,              // body:n eka rivi, max 60 ch
    val createdAt: Long,
    val updatedAt: Long,
    val archivedAt: Long?,                  // null = aktiivinen
    val deletedAt: Long?,                   // soft delete, purge >30d
    val pinned: Boolean = false,
    val pinnedOrder: Int? = null,           // 0..4 jos pinnattu
    val color: NoteColor = NoteColor.NONE,  // NONE, PEACH, SAGE, SKY, OFFWHITE
    val tags: List<String> = emptyList(),
    val type: NoteType = NoteType.TEXT,
    val checklistItemsJson: String? = null, // varattu v0.3:lle
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    val schemaVersion: Int = 1
)
```

**Indeksit**: `archivedAt`, `deletedAt`, `pinned`, `updatedAt`. FTS4-virtuaalitaulu bodylle ja tageille.

## 16. Roadmap

**v0.1 (4 viikkoa, sisäinen alpha)**
- Feed + capture-sheet + auto-save
- Room + viewmodel
- Material 3 -teema, light + dark
- Cold start <2s on Pixel 6a

**v0.2 (3 viikkoa, closed beta)**
- Swipe-arkisto + undo
- Pin (max 5)
- Inline `#tagit` + tag-filteri
- Haku (FTS)
- Asetukset + .txt-vienti

**v0.3 (3 viikkoa, open beta Play Storessa)**
- Widget (1×1, 2×2)
- Quick Settings -tile
- Share-intent receiver
- Throwback-kortit (in-app)
- Värit (4)
- Crash reporting

**v1.0 (Play Store launch)**
- Käyttäjätestaukset 20+ ihmisellä
- Suorituskyky-audit
- ASO-optimointi
- Suomi + englanti lokalisaatio
- Onboarding

## 17. Kymmenen killer-yksityiskohtaa
1. **Pre-warm IME**: capture-sheetin animaatio ja näppäimistö nousevat samanaikaisesti.
2. **Auto-save back-eleellä**: ei "Tallenna"-nappia ikinä.
3. **Undo-snackbar swipe-arkistoon**: 5s.
4. **Haptic feedback**: `GESTURE_END` swipen ylittäessä, `CONFIRM` undossa.
5. **Inline `#tag` highlight**: `BasicTextField` + `VisualTransformation`.
6. **Long-press multi-select**: vaihtuu top-baariksi 100ms:ssa.
7. **Dynamic Material You -värit** widgetissä (Android 12+).
8. **Pull-down sheet sulkemaan**: luonnollinen ele.
9. **Date-grouping headers**: pehmeästi sticky.
10. **Tyhjän tilan illustraatio**: humoristinen, suomenkielinen.

## 18. Riskit
1. **"Just another notes app"** → keskittymällä yhteen mitattavaan lupaukseen (<2s).
2. **Ei moattia** → toteutuksen laatu, brändi, suomalaisuus.
3. **Käyttäjä kokeilee kerran ja unohtaa** → widget + QS-tile + share-intent.
4. **Solo-developer-burnout** → vain Android, vain Kotlin, ei monialustaa MVP:ssä.
5. **Scope creep** → ei tehdä -lista on kirjallinen.
6. **Sync MVP:hen pakottava käyttäjä** → vientifunktio (.txt zip) on pakollinen.
7. **Performance regression** → CI:ssä Compose-benchmark, capture-flown ei saa nousta yli 1500ms.
8. **Play Store -hyväksyntä** → ei erikoisoikeuksia MVP:ssä.

## 19. Nimi- ja ASO-ehdotukset

| # | Appin nimi | Play Store -nimi (SEO) | Tagline |
|---|------------|------------------------|---------|
| 1 | **Vink** | Vink — Nopea muistio & ajatuskirja | "Ajatus talteen vinkin verran." |
| 2 | **Hetki** | Hetki — Muistio & nopea muistiinpano | "Kirjaa hetki ennen kuin se häviää." |
| 3 | **Mielivihko** | Mielivihko — Muistio, ideat, listat | "Ajatuslaatikko taskussa." |
| 4 | **Tippa** | Tippa — Pikamuistio ja muistikirja | "Tipauta ajatus talteen." |
| 5 | **Kuiske** | Kuiske — Hiljainen muistio | "Hiljainen paikka ajatuksille." |
| 6 | **Rapsi** | Rapsi — Nopeat muistiinpanot | "Rapsuta muistiin." |
| 7 | **Pidä** | Pidä — Muistio ja ideapankki | "Pidä mielessä, vaikket muistaisi." |
| 8 | **Salama** | Salama — Salamannopea muistio | "Salaman nopea muistikirja." |
| 9 | **Lippu** | Lippu — Muistilappu, muistio, lista | "Yksi lippu per ajatus." |
| 10 | **Heitä** | Heitä — Heitä ajatus muistioon | "Heitä se tähän, älä mieti." |

## 20. Lopullinen suositus

- **Nimi**: **Mielivihko** (ensisijainen) tai **Vink** (jos halutaan kansainvälisempi).
  - Play Store: *"Mielivihko — Muistio, ideat, listat"*
  - Tagline: *"Ajatus talteen alle kahdessa sekunnissa."*
- **Pääflow**: avaa → Extended FAB ("+ Kirjoita") → capture-sheet (näppäimistö pre-warmed) → kirjoita → system-back = auto-save & close.
- **Tekninen stack**: Kotlin 2.1 + Jetpack Compose + Material 3 Expressive + Room + Hilt + Coroutines/Flow.
- **MVP-scope**: kohdat 4 ja 6. Ei mitään muuta. v0.1 valmiiksi 4 viikossa, v1.0 Play Storeen 13 viikossa.
- **Erottava lupaus**: <2s capture, mitattu CI-benchmarkina.

**Käyttäjätestit ensimmäisenä**:
1. Pystyykö 5 satunnaista ihmistä tallentamaan ekan muistion ilman ohjeita? (tavoite: 5/5, alle 5s)
2. Käyttääkö joku swipe-arkistoa vai etsiikö poisto-painiketta? (tavoite: 4/5 löytää swipen)
3. Asentaako kukaan widgetin ekalla viikolla? (tavoite: 30%+)
4. Tuntuuko capture-flow nopealta vs. Google Keep blind-testissä? (tavoite: 8/10 sanoo Mielivihko nopeampi)
