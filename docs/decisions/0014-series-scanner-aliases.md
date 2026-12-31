# Decision 0014 — Series scan aliases and safe grouping repair

## Context
The series scan only filled blank series fields and relied on a short set of numbered-title patterns. EPUBs often omit collection metadata, use alternate series spellings, or place a volume number before the title. This left known books outside their series and allowed a book title to appear as a one-book series.

## Decision
- Keep series inference offline and share the resolver between import, metadata repair, and the explicit library scan.
- Recognize a curated catalog of high-confidence LitRPG/progression series title aliases and canonical names. Require author corroboration for ambiguous volume titles; direct series-name aliases can match without it.
- Accept common filename/title number forms including suffix numbering, book/volume numbering, and leading volume numbers when a known series title follows.
- During an explicit scan, fill missing series fields and normalize a value only when it is a known alias or when the book's own title was incorrectly copied into its series field and matches a known title plus author. Preserve unrelated existing series names and nonblank order values.
- Report books assigned and names merged so the reader can see what the scan changed.

## Consequences
Scanning can repair existing one-book groups and find known volumes without an EPUB `belongsToSeries` entry. Unknown, ambiguous titles remain untouched and can still be organized manually. The catalog is bundled, so it works offline and can grow incrementally.

## Verification
Debug assemble, unit-test task and lint run after implementation. Automated series resolver tests remain absent; behavior needs emulator verification against the user's exported title/author list, especially series with short or ambiguous volume titles.
