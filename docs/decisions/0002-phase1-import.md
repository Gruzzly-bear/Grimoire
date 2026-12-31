# Phase 1 decision record, EPUB import

**Status**: Initial file and folder import slice implemented. More error, recovery and device checks remain.

## Import flow

Use Android's Storage Access Framework. `ACTION_OPEN_DOCUMENT` through `OpenMultipleDocuments` handles individual selections. `ACTION_OPEN_DOCUMENT_TREE` through `OpenDocumentTree` handles a user-selected folder and its nested directories. The app asks for no broad storage permission. It takes persistable read grants and stores each original source URI. EPUB bytes are streamed for hashing and validation, then read directly from the granted URI. Original book files stay at their existing locations.

Folder traversal queries child documents breadth-first using `DocumentsContract`, tracks visited document IDs, and accepts files with an `.epub` suffix. Each shelf entry stores its document URI and selected tree URI. Some system-controlled roots are unavailable through the folder picker on newer Android releases, so users may need to choose a subfolder. Folder walking and source hashing run off the UI thread and check coroutine cancellation.

Each candidate is hashed with SHA-256 directly from its source URI and parsed by Readium. Room stores the book title, authors, content hash and URI reference. Readium extracts an available cover, which is scaled and cached as a small private image. No EPUB copy is created. An existing matching content hash is counted as a duplicate. A failed parse does not create a shelf entry. Android can revoke access when a source is moved or deleted. Grimoire checks the URI when a reader opens, marks unavailable entries on the shelf, and offers a system-picker relink action. Relinking to changed content refreshes the metadata and clears the old locator. Relinking to identical content preserves reading state.

## Reading state

The `books` table currently stores the serialized Readium Locator JSON and serialized EPUB preferences alongside each book. Opening an imported book uses its stored locator and preferences. This gives each book independent progress and page/scroll mode. Future settings and annotations can be separated into related tables when they need independent queries or migration behavior.

## Versions and direct dependency licenses

| Dependency | Version | License |
| --- | --- | --- |
| AndroidX Room | 2.8.5 | Apache-2.0 |
| Kotlin Symbol Processing | 2.3.16 | Apache-2.0 |
| AndroidX Lifecycle Runtime Compose | 2.10.0 | Apache-2.0 |
| Coil Compose | 3.7.0 | Apache-2.0 |
| Compose Material Icons Extended | Compose BOM 2026.12.00 | Apache-2.0 |
| AndroidX Activity Compose | 1.13.0 | Apache-2.0 |
| AndroidX Fragment KTX | 1.8.9 | Apache-2.0 |
| Kotlinx Coroutines Android | 1.10.2 | Apache-2.0 |
| Readium Kotlin Toolkit | 3.4.0 | BSD-3-Clause |

Versions are pinned in `gradle/libs.versions.toml`. This is a direct-dependency record. Transitive license review remains a release task.

## Emulator check

On `emulator-5554` running Android API 37, a folder containing one root EPUB and an identical EPUB in a nested directory produced “Added 1 book, skipped 1 duplicate”. The individual-file picker added a separate EPUB without creating a new file under Grimoire's private `files/books` directory. The app upgrade from schema version 1 preserved the existing library entry. A registered URI still opened after force-stopping and relaunching Grimoire. A moved source URI displayed the missing-file warning, then relinking reopened the same shelf entry. An EPUB with a PNG cover created a cached JPG under `files/covers` and displayed it in the shelf grid. No fatal app exception appeared in the checked logcat window.

Run on Windows with `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest`. The build succeeded and the unit-test task reported `NO-SOURCE`, so there are currently no automated unit tests. Import cancellation, malformed EPUB behavior, different real-world EPUB layouts, and physical-device folder providers still need explicit tests.
