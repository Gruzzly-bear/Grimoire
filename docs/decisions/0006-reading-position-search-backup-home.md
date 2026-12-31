# Decision 0006 — Reading continuity and library dashboard

## Reading position
- Persist Readium's latest locator as it changes and capture it again on activity pause and stop.
- Keep locator writes in an I/O coroutine scope that can finish after the reader activity is destroyed.
- Per-book EPUB preferences remain stored with the book alongside its locator.

## Search and speech
- Use Readium's publication search service for in-book search and navigate directly to returned locators.
- Use Android TextToSpeech for the current EPUB resource. Speech is local and follows the selected Android voice. It stops when the reader activity is destroyed.
- Keep the first speech slice to one chapter so playback does not surprise the reader by continuing through the whole book.

## Home and backup
- Home summarizes only library data already stored on device and links to existing shelf, annotation and Codex views.
- Backups are versioned JSON files written through Android's document picker. They include library records, locators, per-book preferences, annotations, character data, collections, and app preferences.
- EPUB source files are not copied. Restoring on another device may require relinking source files because Android document access grants are device-local. Cached cover paths are omitted for new restored entries and can be regenerated.

## Verification status
The full debug build, unit-test task and lint task succeeded. The unit-test task has no source tests. Home rendered on the emulator with library counts, collection navigation and the Codex shortcut. In-book search returned passage results from the sample EPUB. A JSON backup was saved and restored on the emulator, reporting four restored books. Reading was exited and reopened at its saved location. The Android TTS service connected successfully, though audible playback and background interruption behavior still need a focused check. Restoring on a second device and force-stopping while a page transition is still in flight remain untested.
