# Decision 0019 — Audit follow-up: local data and series identity

## Context

The code and UI audit found that restoring a backup could overwrite a working document reference, import could discard distinct EPUBs with matching metadata, and series inference could replace an unrelated manual series. The reader curl could also appear to finish and then return to the prior page.

## Decision

- Treat content hash and source URI as automatic import duplicate evidence. Title, author and publication identifier alone do not discard a different file.
- Preserve a cataloged book's local source reference, availability and cover cache when merging portable backup metadata. A newly restored book has no borrowed cover cache. Version 2 adds local reading sessions and accepts version 1 backups.
- Group a series by canonical name and lead author. Keep a manually entered series unless it only repeats the book title; show inferred titles as suggestions in the editor. Commit multi-book series edits in one Room transaction.
- Bound backup, catalog JSON and cover downloads before parsing or decoding. Downsample cover bitmaps.
- Coalesce locator saves in order, and respect reduced motion in reader controls. Keep the page-turn setting visible near the top of Reader Options.
- Let a curl drag preview the page without navigating Readium. Navigate once on release if the gesture commits. On a slow destination update, hold the completed overlay briefly; its watchdog must not command a backward turn.

## Verification and limits

The local unit suite and debug APK build passed after these changes. The connected Android test could not run because no device was attached when Gradle reached it. The user will test the new APK on a physical device, especially committed, canceled and rapid curl swipes. API 24–32 rendering, TalkBack and large library performance are still unverified. Test dependencies: JUnit 4.13.2 (EPL 1.0), AndroidX Test Core 1.6.1, Runner 1.6.1, and JUnit extension 1.2.1 (Apache 2.0).
