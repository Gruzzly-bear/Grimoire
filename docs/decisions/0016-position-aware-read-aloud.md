# Decision 0016 — Position-aware read-aloud

## Context
The current native Android TTS action always began at the start of the current EPUB resource and gave no indication of the spoken word. Readers also need to choose a precise starting point without leaving the page.

## Decision
- If the reader has selected text, begin at the first matching occurrence in the current resource. Otherwise, estimate the text offset from Readium's resource progression.
- Use Android `UtteranceProgressListener.onRangeStart` callbacks to identify the active spoken range. When the TTS engine supplies timing data, apply a temporary Readium highlight and navigate to its text locator so the spoken word stays visible.
- Build temporary locators from the spoken text and nearby context. Remove them when speech ends or is stopped. Do not persist these transient highlights as annotations.
- Keep speech local through Android's installed TTS engine. Engines that do not report range timing can still read aloud, but cannot provide word highlighting.
- Continue speech through later resources in the publication's reading order. A selected passage can be replayed on request from Reader Options.
- Keep the sleep timer and other secondary reading actions in the center-tap Options panel so the primary control bar stays compact.
- Store personal glossary terms as local annotations so existing backup and restore already preserve them. Provide a separate shelf destination for review.
- When the reader reaches the final reading-order resource of a book, offer the next later numbered volume when one exists. Do not show a next-volume action during ordinary reading or silently open another book.

## Consequences
Selection text and resource progression are approximate anchors because TTS input is flattened from EPUB HTML. Complex markup, repeated phrases and nonstandard reading progress may affect the exact start or highlight match. Device testing across TTS engines and EPUB layouts remains necessary. Notification/lock-screen playback controls and reading-time statistics are still open work.

## Verification
The first position-aware slice and sleep timer compiled with `testDebugUnitTest assembleDebug lintDebug --offline` using the configured Gradle 9.6 wrapper and local JDK 21. The cross-chapter, selected-passage, glossary and next-volume additions compiled with `assembleDebug --offline`. The unit-test task is `NO-SOURCE`. Audible playback, timing callbacks, text anchoring, chapter transitions and series handoff have not yet been verified on a physical device.
