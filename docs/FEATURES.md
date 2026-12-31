# Feature backlog
## P0 — Core reader
- Register one or multiple DRM-free EPUBs from Android's document picker or recursively from a user-selected folder tree; keep source files in place and deduplicate identical content.
- Extract title, author, cover and available metadata; handle missing metadata and malformed files gracefully.
- Library grid/list, search, sort, recent books and continue reading.
- Home dashboard with Continue Reading, book/collection/mark counts, library facts, collection shortcuts, a Character Codex shortcut, and starred Series favorites that open the selected series directly. Series favorites are stored locally and included in the UI-preferences portion of JSON backups.
- Multi-select editing from book-shelf overflow menus, including filtered Shelf search results. Apply author, genre, series, and universe to selected books; blank fields leave existing values unchanged.
- Long-press book actions show read-only metadata; the explicit Edit details action opens the editable metadata form.
- EPUB navigation, table of contents, paginated and scrolling modes where supported, animated page turns in paginated mode, persistent reading position.
- Light, dark and sepia themes; font size, line spacing and margins.
- Per-book reader font family, text size, page theme and publisher-style control.
- Named built-in and user-saved reading presets, default appearance for new books, quick A−/A+ and day/night controls, and reset to the default.
- Paragraph spacing and indentation, letter spacing, text weight, alignment, page margins, independent page/text colors and familiar page styles.
- Long-press book actions with on-demand online metadata and cover search, then local cover caching.
- Bookmarks and accessible controls; offline operation.
- Bookmarks, selected-text highlights and attached notes with local list, open, edit-note and delete actions.
- In-book full text search using Readium search results, with passage navigation.
- Native Android read-aloud for the current EPUB chapter, with a stop control.
- Read-aloud word highlighting and selection/current-position start points.
- Read-aloud playback controls in the notification shade and on the lock screen, plus a sleep timer and chapter-to-chapter continuation.
- Tap-to-replay the current sentence or paragraph while reading aloud.
- A personal glossary for saved words and definitions.
- A series reading mode that opens the next volume when the current book ends, following series order.
- Reading statistics for time, sessions, progress and completed books.
- Versioned JSON library backup and restore for book metadata, source references, reading locators, per-book appearance, collections, character data, bookmarks, highlights, notes and app appearance settings. EPUB files remain at their current paths.
- Optional keep-screen-awake behavior while reading.

## P1 — Daily driver
- Collections, series ordering, and editable bibliographic and series metadata.
- Custom fonts, theme editor, export/import theme JSON.
- Highlights, notes, in-book search, text-to-speech, reading progress and session statistics.
- Backup/restore library metadata and annotations; explicit option to include book files.
- Tablet layouts, orientation handling, configurable tap zones and optional volume-button page turns. Volume Down moves forward and Volume Up moves back while the reader is in paged mode.

## P2 — Differentiation
- Character Codex: add, edit and remove character entries. Import optional versioned packs from local JSON, the combined 16-series LitRPG library, the Dragonlance and Forgotten Realms universe library, or a direct HTTPS URL. Universe-scoped profiles are available across all books assigned to that universe. Reader edits survive later pack updates. Pack records include aliases, roles, descriptions, details and reader-controlled spoiler reveals. Character entries stay in the local Codex and are opened from the reader Cast action; EPUB text no longer receives name-search decorations or inline tap targets.
- Read-aloud voice selection, rate, pitch, voice testing, and editable voice labels live in the app-wide Options screen. The reader's center-tap bottom bar has a Speak/Stop action.
- Begin optional character-pack curation with LitRPG. A hosted browse catalog, series/volume matching and position-aware spoiler gating remain future work.
- No online library browsing. Keep web access limited to explicit metadata and cover lookup or user-requested character-pack download.
- Optional System Mode: reading XP, levels, titles, milestones and unlockable cosmetic themes.
- Optional cross-device synchronization after conflict resolution and privacy design.

## Acceptance checks
Each feature needs a reproducible test. Core reader must survive process death, rotation, offline mode and reopening a book after typography changes. Import failures must not corrupt existing library entries.

## Implemented in the Phase 1 import slice
- SAF file and folder-tree pickers, nested folder traversal, persistent source URI grants, Readium metadata, Room shelf records, cached covers and per-book reading-state fields.
- Duplicate content is detected with SHA-256. EPUB files stay at their existing locations. Missing files can be relinked from the shelf or reader.
- Automated tests for folder-provider errors, cancellation, malformed files and interrupted imports remain to be added.
