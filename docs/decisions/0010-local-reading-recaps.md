# Decision 0010 — Local reading recaps

## Status
Accepted for the first recap slice.

## Context
Readers want a fast reminder of earlier plot events without leaving the reader or risking later-book spoilers. The reader already has the Readium publication and current locator, and the app's annotation storage is local and included in library backup.

## Decision
Add a Recap action to the center-tap reader controls. On request, read only the publication resources through the current reading-order resource. Use the current resource's reported progression as an approximate cutoff. Produce a short editable draft by selecting representative sentences from those resources, labeled with their section title where available. Let readers save and revisit recap checkpoints on-device. Store checkpoints as a distinct `RECAP` annotation kind so they travel with existing backups and stay out of bookmark counts and the Bookmarks screen.

This slice does not send book text to a service and does not use an AI model. Sentence selection is a lightweight extractive heuristic, so readers should review its draft. The current-resource cutoff can be approximate for complex EPUB layouts.

## Consequences
- Recap is reachable in one tap from the reading controls.
- Saved checkpoints are private and available after reopening the book.
- Existing annotation backup and restore includes recap checkpoints without a schema migration.
- Draft quality and position-boundary accuracy require testing on varied EPUBs.

## Verification
`.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` completed successfully. The unit-test task has no sources yet. A physical-phone recap test remains outstanding.
