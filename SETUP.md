# Mielivihko — kehityksen aloitus

## Vaatimukset
- **Android Studio** Ladybug (2024.2) tai uudempi
- **JDK 17** (Android Studio sisältää tämän)
- **Android SDK 35** (compileSdk) — Android Studio asentaa pyydettäessä
- Fyysinen Android-laite (Android 8.0+) tai emulaattori

## Avaaminen
1. Käynnistä Android Studio
2. *File → Open* → valitse kansio `d:\PROJEKTIT\MIELIVIHKO`
3. Anna Android Studion ladata Gradle wrapper ja synkata projekti
   - Jos ensimmäinen sync valittaa puuttuvasta wrapperista: *File → Sync Project with Gradle Files* tai
     komentoriviltä projektin juuressa: `gradle wrapper --gradle-version 8.10`
4. Hyväksy mahdolliset SDK-asennukset (compileSdk 35, build-tools)

## Ajaminen
1. Liitä laite USB:llä (USB debugging päällä) tai käynnistä emulaattori
2. Paina ▶ (Run 'app') — tai `Shift+F10`
3. Sovellus käynnistyy: tyhjä feed + iso **+ Kirjoita** -nappi alhaalla

## Kehitys
- Lähdekoodi: `app/src/main/java/fi/mielivihko/app/`
- Resurssit: `app/src/main/res/`
- Tietokantakaaviot tallentuvat: `app/schemas/` (Room export)

## Build komentoriviltä
```powershell
.\gradlew assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

## Mitä on toteutettu (v0.1 ydin)
- Material 3 -teema (light + dark, custom amber-aksentti)
- Splash screen
- Room-tietokanta + NoteDao
- NoteRepository (Hilt-injektoitu)
- HomeScreen: tyhjä tila + feed-näkymä päivämääräryhmillä
- Capture-sheet: fullscreen Dialog + pre-warmed IME, auto-save back-eleellä
- Inline `#tag` -parserointi tallennusvaiheessa
- Date-grouping ("Tänään / Eilen / Tämä viikko / Aiemmat")

## Mitä **ei vielä** ole toteutettu (v0.1 jatko)
- Swipe-arkisto + undo-snackbar
- Pin-toiminto
- Haku
- Tag-filteri
- Asetukset-ruutu (teema, vienti)
- Widget, QS-tile, share-receiver
- Crash reporting (Sentry)
- Performance benchmark CI:ssä

## Suorituskyky-tavoite (v0.1 go/no-go)
**Kylmäkäynnistys → CTA-tap → näppäimistö ja kursori valmiina = alle 2000 ms Pixel 6a:lla.**

Mittaa: `adb shell am force-stop fi.mielivihko.app.debug && adb shell input keyevent KEYCODE_HOME`,
sitten Logcat-suodatus `tag=Choreographer skipped` cold-startissa.

## Hyödyllisiä Gradle-komentoja
```powershell
.\gradlew tasks                  # listaa kaikki taskit
.\gradlew assembleDebug          # debug-APK
.\gradlew installDebug           # asenna kytketylle laitteelle
.\gradlew lintDebug              # Android lint
.\gradlew :app:dependencies      # riippuvuuspuu
```

## Pakettirakenne
```
fi.mielivihko.app/
├── MielivihkoApp.kt          (Hilt Application)
├── MainActivity.kt           (single activity)
├── ui/
│   ├── MielivihkoApp.kt      (root composable)
│   ├── theme/                (Color, Type, Theme)
│   ├── home/                 (HomeScreen, HomeViewModel)
│   ├── capture/              (CaptureSheet, CaptureViewModel)
│   └── components/           (NoteCard, ExtendedCaptureFab)
├── domain/                   (Note, NoteRepository)
├── data/
│   ├── local/                (Room: NoteDao, NoteEntity, MielivihkoDb, Converters)
│   └── repository/           (NoteRepositoryImpl)
├── di/                       (Hilt modules)
└── util/                     (TagParser, DateGroup, Haptics)
```
