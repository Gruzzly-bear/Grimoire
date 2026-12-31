# Decision 0009 — Series organization and safe repair

## Context
Series names arrive in inconsistent forms across EPUB metadata and titles. Readers need to merge aliases deliberately, organize series by genre, tags and universe, and create their own named groups. Bulk repair also needs to avoid replacing useful user metadata with placeholder authors or guessed series.

## Decision
Keep series metadata on books in Room and derive browse groups with a canonical series key. Canonicalization handles case, punctuation, language markers, author prefixes, and clear trailing volume numbers. It does not alter book titles. Users can edit a series name across all books in the current group, which can merge it into an existing series. The organizer can assign a genre, comma-separated tags, a custom group, and a universe label to all books in that series. These fields are included in portable backups. Universe is an optional series-level setting for shared fictional settings and is browsed separately from genre and tags.

Bulk metadata repair previews changes from embedded EPUB metadata before applying them. It fills missing values, replaces only filename-based titles or obvious invalid author placeholders when a plausible embedded value exists, and leaves uncertain series data untouched. Online metadata lookup remains an explicit per-book action.

## Consequences
Series grouping remains available offline and does not require a separate service or account. Renaming a series updates its books and remaps existing series-scoped character entries. Genre, tags, custom group and universe values are repeated across member books so the existing library backup and import model remains straightforward. A series without an explicit marker or a clear numbered title needs reader confirmation or per-book online lookup.

## Verification
Build and lint pass with the schema migration from Room version 7 to 8. The project currently has no unit tests, and the organizer and migration have not yet been verified on an emulator or a physical device.
