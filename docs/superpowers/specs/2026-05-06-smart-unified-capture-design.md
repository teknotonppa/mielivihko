# Smart Unified Capture (B)

**Date:** 2026-05-06
**Branch:** master (from c0ee198)
**Goal:** Make capture flow logically consistent and faster by eliminating mode pre-selection and competing CTAs. One field, content decides type.

## Why

Today's `CaptureSheet` has two friction points the user flagged directly:

1. **In TEXT mode the bottom "Lisää uusi" button is useless.** It saves the current entry and clears the field — but the user could just hit "Valmis" and tap the big "Kirjoita" button again. One extra button, no real speed-up, costs visual weight in a sheet that should feel like a single thought going in.
2. **In LIST mode "Lisää uusi" and "Lisää rivi" sit adjacently and confuse:** one creates a new note, the other adds a row to the current list. Same verb ("Lisää"), different scope.

Plus: the TEXT/LIST segmented control at the top forces the user to commit to a format before typing a single character. This is a needless decision when most quick captures start the same way (just text) and only sometimes turn into a list mid-thought.

The promise of the app is <2s capture. Every redundant tap and decision violates that.

## Core idea

**One field. Type decides the format.**

- The capture sheet opens straight to a single text input with focus + IME up.
- Content detection: if the user types `- `, `* `, `• `, or `1. ` at the start of any line, the note becomes a CHECKLIST. Otherwise it's a TEXT note.
- Lines before the first bullet (joined) become the list title. Bullet lines become items.
- A small **IME-attached toolbar** replaces the segmented mode picker and the bottom "Lisää uusi" button. It hosts: `📋 list-toggle` · `＋ save-and-new` · `✓ valmis`.
- Save dispatches `saveText` or `saveList` on the repository based on detected shape — repository contract unchanged.

This keeps the existing Modern 2026 visual system, the `<2s` capture promise, and all existing notes/repository code untouched.

## Detected shape (the small util this spec turns on)

A pure function `CaptureDetector.detect(text: String): Detected`:

```kotlin
sealed interface Detected {
    object Empty : Detected
    data class Text(val body: String) : Detected
    data class List(val title: String, val items: List<String>) : Detected
}
```

**Rules** (simplest that handles the cases that matter):

1. Trim the input. If empty → `Empty`.
2. Split into lines.
3. A line is a "bullet line" if it matches `^\s*([-*•]|\d+\.)\s+(.*)`.
4. If **no lines** match → `Text(text.trim())`.
5. If **any line** matches → `List(title, items)`:
   - `items` = bullet lines, in order, with the bullet marker stripped, blanks dropped.
   - `title` = all non-bullet lines joined by space, trimmed. If empty after that, fall back to `"Lista"`.

**Examples:**

| Input | Detected |
|---|---|
| `""` | `Empty` |
| `"   "` | `Empty` |
| `"hello world"` | `Text("hello world")` |
| `"Kauppa\n- maitoa\n- leipä"` | `List("Kauppa", ["maitoa", "leipä"])` |
| `"- maitoa\n- leipä"` | `List("Lista", ["maitoa", "leipä"])` |
| `"Title\n- a\nNot a bullet"` | `List("Title Not a bullet", ["a"])` |
| `"1. ensimmäinen\n2. toinen"` | `List("Lista", ["ensimmäinen", "toinen"])` |

The "Title + interleaved non-bullet" case is rare and deliberately handled by joining non-bullet lines into the title; this is good enough and fully predictable.

## UI changes — `CaptureSheet.kt`

**Remove:**
- `enum class CaptureMode`
- `ModeSegmented` composable
- `CaptureFooter` composable (the "Lisää uusi" button row)
- `TextModeBody` and `ListModeBody` as separate composables
- The two-state `mode` toggle and the `listTitle` + `listItems` saveables

**Add:**
- One `BasicTextField` body (multi-line, fills weight 1f) with `BulletContinuation` already wired (existing util).
- A `CaptureImeToolbar` Surface fixed above the IME, with three icon buttons:
  - `Outlined.FormatListBulleted` → toggles list at the current line: inserts `- ` at start of the current line if none, strips it if present. Single-tap convenience for users who prefer not to type the marker.
  - `Outlined.AddCircle` → "Tallenna ja uusi": saves whatever the detector returns (if non-Empty) and resets the field, keeping the sheet open. Disabled when `Empty`.
  - `Outlined.Check` → "Valmis": saves (if non-Empty) and dismisses; if Empty just dismisses.
- A 250 ms amber checkmark burst over the field on successful save (only when `＋` keeps the sheet open — when `✓` dismisses, the burst would be invisible, so dismissal is enough feedback).

**Header:** keep the X (cancel) and the date label. Drop the right-side "Valmis" TextButton — it moves to the IME toolbar where the thumb already is.

**Visual hint:** a one-line subtitle/placeholder under the input on first open: *"Aloita rivi merkillä `-` tai `1.` tehdäksesi listan"*. Fade out on first keystroke. (Strings in `strings.xml`.)

## Save dispatch

Single function in `CaptureSheet`:

```kotlin
fun saveCurrent(): Boolean = when (val d = CaptureDetector.detect(field.text)) {
    Detected.Empty -> false
    is Detected.Text -> { vm.saveText(d.body); true }
    is Detected.List -> { vm.saveList(d.title, d.items); true }
}
```

`CaptureViewModel` keeps its current `saveText` / `saveList` signatures — unchanged.

## File-level scope

**Edited:**
- `app/src/main/java/fi/mielivihko/app/ui/capture/CaptureSheet.kt` — full rewrite of the body composable per above.
- `app/src/main/res/values/strings.xml` — add a couple of strings (`capture_toolbar_list`, `capture_toolbar_add`, `capture_toolbar_done`, `capture_hint_list_syntax`); leave existing strings alone for now (some will become unused — harmless).

**Added:**
- `app/src/main/java/fi/mielivihko/app/util/CaptureDetector.kt` — the `Detected` sealed interface and `detect()` function described above.
- `app/src/test/java/fi/mielivihko/app/util/CaptureDetectorTest.kt` — covers the table above plus edge cases (whitespace-only lines, mixed `-`/`*`/`1.`, leading whitespace, trailing newline).

**Untouched:**
- `CaptureViewModel.kt`, `NoteRepository`, all editor sheets, Home, Settings, archive flow, existing note JSON format.

## Tests

`CaptureDetectorTest` (must all pass):

| Case | Expected |
|---|---|
| `""` | `Empty` |
| `"   \n  "` | `Empty` |
| `"yksi rivi"` | `Text("yksi rivi")` |
| `"\n\nyksi rivi\n"` | `Text("yksi rivi")` |
| `"Kauppa\n- maitoa\n- leipä"` | `List("Kauppa", ["maitoa","leipä"])` |
| `"- maitoa\n- leipä"` | `List("Lista", ["maitoa","leipä"])` |
| `"* maitoa"` | `List("Lista", ["maitoa"])` |
| `"• maitoa"` | `List("Lista", ["maitoa"])` |
| `"1. eka\n2. toka"` | `List("Lista", ["eka","toka"])` |
| `"Otsikko\n- a\nVälirivi\n- b"` | `List("Otsikko Välirivi", ["a","b"])` |
| `"  - leading whitespace"` | `List("Lista", ["leading whitespace"])` |
| `"Title\n\n- a\n- b"` | `List("Title", ["a","b"])` (blank lines dropped) |

No instrumentation tests; UI behavior verified manually on A34 per the project's usual loop.

## Migration / data

None. Existing notes have no `mode` field at the data layer (NoteType is set by the repo path used). New flow uses the same two repo methods. No JSON schema change.

## Out of scope

- Voice capture / speech-to-text (later)
- Auto-list detection in the editor (only capture for now)
- Bringing the IME toolbar to the editor or list-detail sheets (consistent later, not now)
- Swapping any micro-animations elsewhere in the app
- Any inline-on-Home capture bar (that was package C; we're doing B)

## Risks

- **IME toolbar layout on small devices:** the Surface must respect `imePadding()` cleanly; a wrong order of `imePadding` vs. `navigationBarsPadding` shows a phantom gap on Samsung A34 in landscape. Verified by manual rotation test before declaring done.
- **`📋` toggle on cursor in the middle of a line:** correct behavior is to add `- ` at *line start*, not at cursor. Test: cursor in middle of "maitoa" → tap toggle → line becomes "- maitoa", cursor stays at original char offset (or at end of inserted prefix — either is acceptable, pick one and stay consistent).
- **BulletContinuation already inserts `- ` after Enter when previous line had `- `;** ensure it doesn't double up when the user manually toggles. Existing util just looks at the previous line's content, so no conflict, but worth a manual check.

## Definition of done

1. `CaptureDetector` + tests committed; `./gradlew test` green (existing 41 + new ~12 = ~53).
2. `CaptureSheet.kt` rewritten: no segmented control, no bottom "Lisää uusi" Button, IME toolbar in place.
3. Manual A34 walkthrough:
   - Tap Kirjoita → field focused, IME up, hint visible.
   - Type "muista soittaa" → `✓` → note saved as TEXT, sheet closes.
   - Tap Kirjoita → type "Kauppa\n- maitoa\n- leipä" → `✓` → list saved with title "Kauppa", two items.
   - Tap Kirjoita → type "- a\n- b" → `＋` (save-and-new) → field clears, sheet stays open, amber check burst plays.
   - Type new content → `✓` → second note also saved correctly.
   - Tap Kirjoita → type "vain teksti" → tap `📋` → field becomes "- vain teksti" → `✓` → saved as list with one item, title "Lista".
4. No regressions in editor open, list-detail open, archive flow, sort, settings.
