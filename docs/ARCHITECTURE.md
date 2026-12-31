# Proposed architecture
## Stack
Kotlin, Jetpack Compose, Material 3, coroutines/Flow, Room, DataStore, Coil, Android Storage Access Framework, native Android TTS. Evaluate Readium Kotlin Toolkit: https://github.com/readium/kotlin-toolkit . Use Gradle Kotlin DSL and a version catalog. Phase 0 selected Readium Kotlin Toolkit 3.4.0 with min SDK 24, API 37.2 compile SDK, AGP 9.4.0, Gradle 9.6.0, Kotlin 2.4.20 and Compose BOM 2026.12.00. See `docs/decisions/0001-phase0-readium-spike.md`.

## Structure
Start with a single app module and feature packages: library, reader, settings, statistics, codex, data, and core. Separate UI state/ViewModels from repositories and file/reader integration. Use a reader adapter around Readium; if it requires a Fragment/View, bridge it into Compose rather than rewriting EPUB rendering.

## Data model (proposed)
Book: UUID, title, authors, sourceUri, sourceTreeUri, sourceDisplayName, sourceAvailable, legacy privateFilePath, cached coverPath, contentHash, importedAt, lastOpenedAt, serialized Readium locator, serialized EPUB preferences.
Annotation: UUID, bookId, locator, selectedText, note, color, timestamps.
Collection and BookCollection: many-to-many membership.
ReadingSession: bookId, startedAt, activeDuration, start/end progression.
CodexEntry: representative bookId, optional normalized seriesKey, name, aliases, role, description, details, spoiler warning, optional pack identity and user-edited flag. Series entries are shared by books with matching series metadata.
Theme: name, schemaVersion, palette, typography and spacing.

## Storage and safety
Use the Android Storage Access Framework for user-selected EPUBs, folder trees and character-pack JSON files. Avoid broad storage permissions. Keep persistable read grants and source content URIs in Room so books stay at their existing locations. Validate publications and extract metadata with Readium. Cache only cover images in app-private storage. Use SHA-256 content hashes for duplicate detection. Detect unavailable source URIs when opening a book and offer a relink action. Preserve locators and reader preferences per book, not raw pixel offsets. Treat EPUB HTML as untrusted and restrict scripts and external requests according to reader capabilities. Online metadata, cover and character-pack requests are user-triggered and save selected data locally. Grimoire has no network-library browsing view. Future export must be portable and versioned. Never silently delete original user files.

## Testing
Unit tests for repositories, deduplication, statistics and serialization. Instrumented tests for import, reading position, process recreation and theme changes. Test EPUB2/3, images, unusual CSS, missing covers, long chapters and malformed archives. Use public-domain fixtures only in the repository.
