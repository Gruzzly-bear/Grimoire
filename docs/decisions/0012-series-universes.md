# Decision 0012 — Series universe organization

## Context
Readers may collect multiple series set in a shared fictional setting, such as Forgotten Realms, Dragonlance or Warcraft. Genre, tags and reader-created groups describe different relationships and do not provide a clear home for a shared setting.

## Decision
Add an optional `universe` field to book metadata and edit it through the existing series organizer. The organizer applies the value to all books in that series. Series browse can group series by Universe, with unset values under “No universe”. Universe sections start collapsed. The field is backed up and restored with the library. An offline classifier scores direct universe and known subseries phrases in title and series, plus corroborating author and publisher pairs. Direct names can classify independently. Author or publisher alone cannot. A threshold and margin check leave weak or conflicting evidence unassigned. Existing user-set values are never overwritten.

## Consequences
Universe is distinct from genre, tags and custom groups. No external service is required. Known series can be assigned offline. A later import can inherit a series' previously saved Universe. Unmatched entries remain unset for the reader to review. A series can have one Universe label at a time. Changing its label updates all books in that series. Character packs can use a universe scope and be shared across the assigned series.

## Verification
Room schema version 9 adds the nullable field through migration 8 to 9. Debug assemble, unit-test task and lint passed with the offline classifier, character-pack scope, and reader-control changes. Unit tests remain `NO-SOURCE`. The migration has not been verified against a real version-8 user database.
