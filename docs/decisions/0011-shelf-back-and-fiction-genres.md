# Decision 0011 — Shelf back navigation and fiction genres

## Status
Accepted.

## Context
Android system Back gestures closed the shelf activity from nested shelf views. The genre view also treated any subject-like category as a shelf genre, although the target is a fiction-oriented set of broad and specific genres.

## Decision
Keep an in-app destination history. Back closes the current overlay or drawer first, then exits a series detail to the series list, then returns through prior shelf destinations. Back from the Home root asks the reader whether to exit.

Map recognized EPUB subject names into fiction shelf genre labels such as LitRPG, Fantasy, Sci-fi, Horror, Mystery and Romance, including selected subgenres. Preserve source subject terms as tags. Non-fiction subjects stay available as tags, while the reader may set genre/tags manually at book or series level. When subjects are missing, use saved tags and a bundled offline catalog of recognizable LitRPG and progression series/book-title aliases. Those known titles receive a LitRPG genre and tag and may refine a broad Fantasy or Sci-fi label. Canonicalize common variants such as Science Fiction and GameLit.

The Series screen defaults to Genre browse, showing expandable genre-category cards with series nested beneath them. The category is the grouping label, not a tag displayed on each series card.

## Consequences
- Existing books can backfill genre and tags from EPUB subjects and existing stored tags through the review-first metadata fixer.
- New imports receive genre and tags from embedded subjects or a bundled known-title match.
- Genre assignment remains a best-effort mapping. Books without useful subject tags or a known-title match need manual classification or a later optional catalog lookup.
- Back no longer closes a nested shelf view in one gesture.

## Verification
Build and lint are run after the implementation. Device-level Back gesture testing remains pending.
