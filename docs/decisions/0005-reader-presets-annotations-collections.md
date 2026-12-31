# Decision 0005 — Reading presets, annotations and shelf collections

## Status
Implemented in the current development slice. Broader lifecycle and device checks remain.

## Reader appearance
- Keep typography, spacing and layout per book in Readium's serialized `EpubPreferences`.
- Persist the selected page theme and text/background colors once in local reader settings, and apply them when opening any book so the reading look follows the reader across titles.
- Store an optional serialized default appearance and named user presets in local app preferences. New books use the default until a book-specific preference exists.
- Provide four built-in reading looks, five page/text color combinations, direct size and day/night controls, and editable typography, spacing and alignment settings.
- Reset a book's appearance to the saved new-book default, or to Readium's default paginated settings when no default was saved.

## Bookmarks and highlights
- Store bookmarks, highlights and attached notes in a Room `annotations` table with the book's Readium Locator JSON.
- Use Readium `SelectableNavigator.currentSelection()` for selected text and `DecorableNavigator.applyDecorations()` to draw saved highlights. A Mark action saves a bookmark when no text is selected.
- Keep reader notes and annotation navigation local. Book deletion cascades associated annotations.

## Collections and metadata
- Store series name and series position on the book record.
- Store named collections and many-to-many book memberships in Room. Collection deletion cascades only membership rows.
- Long-press book actions allow manual metadata and series editing, collection membership, and explicit Open Library search/cover selection.

## Database
Room schema version 5 adds nullable series fields, annotations, collections and book-collection memberships. Migration 4 → 5 preserves existing book records and reading state.

## Verification
The app assembled successfully and the emulator opened the migrated library. A reader bookmark was saved and appeared in the Bookmarks screen with note, open and delete actions. OLED page style rendering was also verified in the reader. Creating a collection and seeing it in the shelf filter were verified. User preset persistence, selected-text highlight persistence after app restart, collection membership assignment, and manual metadata editing still need focused emulator checks. The unit-test task has no source files.
