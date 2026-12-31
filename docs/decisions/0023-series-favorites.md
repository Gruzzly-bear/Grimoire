# Decision 0023 — Series favorites

## Status
Accepted.

## Context
Readers need a quick way to keep preferred series visible from Home without changing series grouping or adding another library entity.

## Decision
- Star series from their Series rows and show starred groups in a horizontal Series favorites section on Home.
- Selecting a Home favorite opens that series directly.
- Store the normalized series-group keys as a JSON string in local UI preferences. UI preferences already participate in JSON backup and restore.

## Consequences
- Favorites do not alter book metadata, grouping, or reading progress.
- Renaming or reclassifying a series can change its normalized key; stale favorite keys are ignored by Home.
