# Decision 0017 — Local reading statistics

## Context
Readers need a useful view of their activity without sending book use or reading habits to a service.

## Decision
- Record one local Room session whenever the reader Activity moves from resumed to paused. Measure elapsed time with Android's monotonic clock so wall-clock changes do not distort duration.
- Show total active reading time, session count, distinct reading days, books opened, and the most recent sessions in a shelf Reading Stats destination.
- Add a new Room table through migration 9 to 10. Deleting a book removes its sessions through a foreign key cascade.

## Consequences
The recorded duration covers time with the reader Activity in the foreground, including any time a reader leaves the page open without interacting. Very short sessions are recorded as one second. Statistics remain local and are not included in the current portable backup format.

## Verification
Debug build, unit-test task and lint are run after the implementation. Unit tests are currently `NO-SOURCE`. The Room migration and lifecycle totals still need verification against an existing version-9 database and a physical device.
