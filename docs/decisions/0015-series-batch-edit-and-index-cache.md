# Decision 0015 — Series batch edits and cached grouping

## Context
Readers need to repair metadata for a chosen subset of volumes without changing the rest of a series or unrelated book data. Search input should not cause the complete series index to be rebuilt.

## Decision
- Add selection mode to a series detail book grid. A batch edit applies genre, series name, and universe to selected books only.
- Keep the batch update scoped to those three Room columns. Preserve reading locators, preferences, tags, custom groups, and all other book fields.
- Build series groups from book metadata and the detected series index. Apply search as a filter over the completed groups.

## Consequences
Readers can repair inconsistent metadata across selected volumes in one action. The normal organizer remains available for all-book series organization, including tags and custom groups. Search stays responsive without repeating the grouping work.

## Verification
With the configured Gradle 9.6 wrapper and local JDK 21, `testDebugUnitTest assembleDebug lintDebug --offline` completed successfully. The unit-test task is `NO-SOURCE`. Manual verification should cover selecting a subset, applying all three fields, and confirming unrelated book metadata remains intact.
