# Mielivihko — Beta Readiness TODO

> Päivitetty: 10.7.2026
> Perustuu todelliseen first-time UX-auditiin ja bugiverifikaatioon oikealla laitteella (SM-A346B)

---

## ✅ Vahvistetut bugit (Vaihe 1)

| # | Ongelma | Status | Lähde |
|---|---|---|---|
| B1 | Hakukenttä saa fokuksen capturesta palatessa | 🔴 **Bug** | `focused="true"` vahvistettu testissä |
| B2 | Listaksi-painike kadottaa dataa | 🔴 **Bug** | `toggleListPrefixOnLastLine` poistaa viimeisen bullet-rivin |
| B3 | Arkisto-navigaatio asetuksista | ✅ **Ei bugi** | Navigaatio toimii oikein |
| B4 | TEXT-tyypin tap-to-done | ✅ **Tarkoituksellinen** | `onNoteClick` → `setDone` on design-päätös |

---

## P0 — Ennen closed beta (3–4 kpl)

### P0.1 🔴 Fix search focus
**Ongelma:** `focused="true"` search fieldissa tallennuksen jälkeen.
**Korjaus:** Poista fokus `BasicTextField`-komponentilta navigoitaessa homeen. 
**Tapa.** `LaunchedEffect` joka ajaa `searchFocusRequester.freeFocus()` kun `showCapture=false`.
**Tiedosto:** `app/src/main/java/.../ui/home/HomeScreen.kt`

### P0.2 🔴 Fix list conversion data loss
**Ongelma:** `toggleListPrefixOnLastLine` togglee vain viimeistä riviä. Käyttäjä painaa "Listaksi" odottaen koko tekstin konvertoituvan listaksi, mutta viimeisen rivin bullet poistuu → CaptureDetector menettää sen listaitemina.
**Korjaus (pienin):** Muuta "Listaksi"-painike lisäämään `- `-prefiksi kaikille riveille joilla ei sitä ole (batch-to-list), tai vaihda napin label ja toiminto selkeämmäksi. Tai: poista Listaksi-painike ja luota automaattiseen smart detectioniin (joka toimii oikein).
**Tiedosto:** `app/src/main/java/.../ui/capture/CaptureSheet.kt`

### P0.3 🔴 Decide TEXT tap behavior
**Ongelma:** TEXT-tyypin muistion tap → `setDone`. Käyttäjä odottaa editorin avautuvan, mutta muistio siirtyy "Tehdyt"-osioon.
**Vaihtoehdot:**
- A) **Muuta**: TEXT-muistion tap → avaa editori (kuten CHECKLIST-tap → avaa listadetail). Siirrä `setDone` action sheetiin (long-press).
- B) **Säilytä**: Pidä nykyinen toiminta, mutta lisää selkeä visuaalinen palaute + helppo reopen-toiminto.
**Päätös:** odottaa PM:ää.

---

## P1 — Ennen julkaisua (3–4 kpl)

### P1.1 🟠 Simplify save flow
**Ongelu:** Capture-sheetissä on "Tallenna" + "Tallenna ja uusi" vierekkäin. Uusi käyttäjä ei tiedä kumpaa painaa.
**Korjaus:** Poista "Tallenna ja uusi" (AddCircle-ikoni). Pidä pelkkä "Tallenna" (Check-ikoni). Tai palaa alkuperäiseen visioon: ei nappeja, auto-save back-elellä.
**Tiedosto:** `CaptureSheet.kt`

### P1.2 🟠 Improve done note reopen
**Ongelma:** "Tehdyt"-osion muistiossa on vain "Poista"-toiminto trailingissa. Pitkä painallus → action sheet → "Avaa uudelleen" on piilotettu.
**Korjaus:** Lisää "Avaa uudelleen" -painike trailingiin (replacing Poista) tai muuta Poista → reopen-napiksi.
**Tiedosto:** `NoteRow.kt` (TrailingArea)

### P1.3 🟠 Multi-select empty state message
**Ongelma:** "Ei tuloksia" monivalintatilassa on harhaanjohtava.
**Korjaus:** Vaihda tekstiksi "Ei valittavia muistioita" tai "Ei aktiivisia muistioita".

---

## P2 — Viimeistely (3 kpl)

### P2.2 🟢 Capture-hint text polish
**Ongelma:** "Aloita rivi merkillä - tai 1. tehdäksesi listan." on tekninen ja pitkä.
**Korjaus:** Lyhennä muotoon "Aloita rivit - tai 1."
**Tiedosto:** `strings.xml` (`capture_hint_list_syntax`)

### P2.3 🟢 Coachmark auto-dismiss
**Ongelma:** Coachmark pysyy näkyvissä kunnes Kirjoita-nappia painetaan.
**Korjaus:** Dismissaa coachmark automaattisesti 5–8 sekunnin jälkeen.

---

## Beta Release Checklist

### Must pass
- [ ] Ei kaatumisia (Sentry tai Logcat 0 crash)
- [ ] Ei datan menetystä (kaikki save/list/delete operaatiot)
- [ ] Kaikki navigaatio toimii (home → capture → home, home → settings → archive → back)
- [ ] Ensimmäinen muistio onnistuu alle 10 sekunnissa
- [ ] Ensimmäinen muistio löytyy heti tallennuksen jälkeen
- [ ] Undo-toiminto (swipe archive → undo)
- [ ] Arkistointi toimii (swipe & multi-select)
- [ ] Editointi toimii (trailing-ikoni, Checklist-napen avaus)
- [ ] Haku toimii (fuzzy, body+tags)
- [ ] Asetukset tallentuvat (teema, tiivis tila, järjestys)

### Nice
- [ ] Premium-fiilis (confetti, "suomalaista käsityötä")
- [ ] Sulavat animaatiot (list item enter, sheet open, scale press)
- [ ] Hyvä copy ("Tyhjä mieli on hyvä mieli.")
- [ ] Pienet UX-viimeistelyt (coachmark, placeholderit)
