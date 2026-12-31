# Decision 0004 — Optional local character packs

## Status
Accepted for the first Character Codex implementation slice.

## Decisions
- Character entries are book-specific Room records and are available offline after creation or import.
- Packs use UTF-8 JSON with an explicit format name and schema version. See `docs/character-pack-format.md`.
- Users initiate pack import from Android's document picker or provide a direct HTTPS URL. There is no hosted catalog, account or background download in this slice.
- Readers can create, edit and delete entries. Re-importing a stable pack updates unedited entries and preserves entries the reader has edited.
- Imported data and user-created records are stored locally. Bundled pack content will be original short descriptions with source/credit records. Do not bundle book excerpts or cover art.
- Spoiler warnings require explicit reveal. They are not yet tied to reading progress or series order.

## Database
Room schema version 4 adds `codex_characters` with a unique book/name index. Migration 3 → 4 creates the table and index without changing existing books, source URIs, reading locators or preferences.

## Verification
`.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` passed after the initial implementation. `testDebugUnitTest` is `NO-SOURCE`, so the Codex has no automated unit tests yet. The emulator successfully installed the version-4 database migration, opened the shelf, showed the Cast action, imported a local pack after a title-mismatch confirmation, and saved a manually added character. Editing/deleting, re-import preservation, direct HTTPS download, and malformed/oversized pack cases still need functional checks.
