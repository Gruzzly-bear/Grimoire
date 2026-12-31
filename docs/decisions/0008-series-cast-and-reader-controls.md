# Decision 0008 — Series character scope and reader controls

## Status
Accepted for the current implementation. Revisit interactive page-curl work before changing the EPUB rendering layer.

## Context
Character entries from a LitRPG series should be visible while reading any volume in that series. Reader taps should open character sheets without adding visible marks to the prose. Reading controls also need a page-position jump and configurable local text-to-speech voices. Readers report accidental page turns when tapping near the middle.

## Decisions
- Character entries imported for a book with series metadata are stored with a normalized series key and are observed alongside book-scoped entries. Entries for books without series metadata remain book-scoped.
- Character-name hit targets use transparent Readium decorations so text remains visually unchanged.
- The reader center-tap menu zone is widened, and Readium's horizontal edge-tap zone is reduced. The center listener is registered first.
- Page navigation uses Readium's publication position list. The UI calls these approximate positions because reflowable EPUBs do not have universal printed page numbers.
- Read-aloud voice, rate and pitch use Android TextToSpeech voices installed for offline use. Settings are stored locally in reader preferences.
- Animated page turns stay on Readium's supported transition path. Readium 3.4 exposes an animated transition option but no gesture-progress rendering hook or configurable turn duration. A finger-following curl would require a renderer-level extension and is not simulated with a detached overlay.

## Consequences
- Series metadata quality affects how reliably cast entries are shared. Users can edit series metadata on books.
- Position totals can differ from a printed edition and are limited by EPUB position support.
- Voice availability depends on installed Android TTS engine data. The system default remains available.
- The center-tap and edge-tap balance needs hands-on testing on different screen sizes. Interactive page curl remains an open reader enhancement.


## Follow-up — Keep character lookup out of book opening

Reader startup previously searched each stored character name and alias across the publication and attached transparent decorations for inline taps. This added substantial work when opening books with a large Codex. That search and its inline character sheet were removed. Character records, series and universe scoping, and the reader Cast action remain; readers open the Codex from Cast. This keeps EPUB prose free of extra name indexing during load.
