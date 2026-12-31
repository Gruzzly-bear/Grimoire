# Code and UI audit — 2026-12-26

## Scope and verification

Reviewed the Android app module, its repository and persistence paths, reader gesture and speech code, Compose screens, manifest, Gradle configuration, architecture notes, and the current lint report. Installed the current debug APK on the API 37 emulator and inspected Home, Options, My Shelf, the sample EPUB reader, its controls, and Reader Options at the default phone size. This was a review: no production code was changed during this audit.

`./gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --offline` passed on Windows. The unit-test task was `NO-SOURCE`. The lint XML contains 57 warnings and no errors; most are KTX suggestions, Compose state boxing, and dependency update notices. The audit did not cover physical devices, API 24–32 rendering, tablets, TalkBack, large libraries, or timed animation measurements.

## Findings, in priority order

### High — Backup restore can replace a working EPUB reference

`LibraryBackupRepository.restore()` finds an existing book by ID or content hash, then copies the saved book while preserving only the local ID and cover path (`app/src/main/java/com/grimoire/app/data/LibraryBackupRepository.kt:38–41`). This overwrites the existing `sourceUri`, `sourceTreeUri`, `filePath`, and `sourceAvailable` with values from the backup. A backup from another device can therefore turn a readable local shelf entry into one pointing at an inaccessible document URI. Preserve valid local source references when merging, and require relinking for newly restored books whose URI grant is absent. Add a restore test with a matching hash and different source URI.

### High — Import can silently reject distinct EPUB files

After computing SHA-256, import also calls `isSameEdition()` (`app/src/main/java/com/grimoire/app/data/EpubImportRepository.kt:126–132,407–414`). That helper treats a matching identifier or title and author as a duplicate even when the files have different hashes. Revised editions, different layouts, or two books with weak metadata can be skipped. Use content hash for automatic duplicate rejection; show metadata matches for review without discarding the selected EPUB. Add tests for same title and author with different content.

### Medium — Backup input has no byte limit before parsing

The restore picker reads the entire selected document with `readText()` (`app/src/main/java/com/grimoire/app/MainActivity.kt:310–315`). The repository's 20-million-character limit runs only after that allocation and a second JSON parse (`app/src/main/java/com/grimoire/app/data/LibraryBackupRepository.kt:22–24`). A very large or malformed selected file can exhaust memory. Bound the input stream before constructing a `String` or `JSONObject`, and report a clear size error.

### Medium — Reader motion ignores reduced-motion settings

The reader chrome uses fixed 420 ms slide transitions and 240 ms fades (`app/src/main/java/com/grimoire/app/reader/ReaderActivity.kt:1311–1338`). Curl settle durations are fixed at 150/190 ms (`ReaderActivity.kt:711–716`). The shelf uses `motionDurationMillis()` to honor the app preference and Android animator scale, but these reader paths do not. Route the reader transitions through the same policy, with a direct or nearly immediate transition when motion is disabled.

### Medium — Some reader actions need accessibility work

The six bottom reader actions use a 19 dp icon, one short text line, and 5 dp vertical padding (`ReaderActivity.kt:1756–1771`); the clickable area can be under a 48 dp touch target. `ReaderGestureContainer.onTouchEvent()` also lacks `performClick()`, which lint flags (`app/src/main/java/com/grimoire/app/reader/ReaderGestureContainer.kt:74`). Increase the action target and verify TalkBack activation and announcements on a device.

### Medium — Network responses are not bounded

Open Library JSON uses unbounded `readText()` and selected covers decode directly from the response stream (`app/src/main/java/com/grimoire/app/data/OpenLibraryRepository.kt:67–101`). Even though these are explicit user actions, an unexpectedly large response or image can consume substantial memory. Cap response bytes, validate cover MIME and size, and downsample during decode rather than after loading the full bitmap.

### Medium — Reading-position writes lack ordering and failure visibility

Each locator update starts a separate IO coroutine; write failures are swallowed (`app/src/main/java/com/grimoire/app/reader/ReaderActivity.kt:515–519`). Rapid page turns followed by exit can leave writes in flight, and no test covers their ordering or a process death. Serialize or coalesce locator writes per book, flush the latest value at lifecycle boundaries, and exercise reopen and process-recreation tests.

### Lower — Reader page-turn setting is hidden below the first sheet viewport

On the emulator, Reader Options opens a tall bottom sheet whose initial viewport shows Display controls; Page turn choices are below the fold (`ReaderActivity.kt:1375–1430`). A user trying to change curl or slide must discover that the sheet scrolls. Consider showing the selected page-turn mode near the top or using clearer section navigation.

### Lower — Reading sessions are absent from the library backup

The backup exports books, annotations, characters, collections, and memberships, but not `reading_sessions` (`app/src/main/java/com/grimoire/app/data/LibraryBackupRepository.kt:13–19`). Reading stats therefore do not transfer with the library. Decide whether sessions are part of the promised portable reading data, then include them in a versioned backup if desired.

### Lower — Large screen functions increase change risk

`MainActivity.kt` is about 2,172 lines and `ReaderActivity.kt` about 1,993 lines. Navigation, settings, speech, gestures, and persistence are coupled inside these screens. Extract focused screen and reader components as features change; do not rewrite the app solely for file size.

## What looked sound

- The app keeps EPUBs in their source locations and relies on Readium for parsing, pagination, and locators.
- Room migrations are explicit; there is no destructive migration fallback.
- Import hashing and folder traversal run on IO and check coroutine cancellation.
- The sampled Home, shelf, Options, and reader layouts were readable, with visible hierarchy and consistent color contrast at the emulator's default size.
- Character pack input has a bounded reader and HTTPS requirement.

## Recommended next pass

Fix the two high-priority data bugs first, then add focused tests for import deduplication, backup merge, locator restoration, and Room migrations. After that, run TalkBack, reduced-motion, API 24–32 curl, tablet, and large-library checks on devices. Capture frame timing for the Options and reader transitions before making broader animation changes.
