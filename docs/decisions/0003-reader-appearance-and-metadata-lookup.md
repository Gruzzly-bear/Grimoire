# Decision 0003 — Reader appearance and selected-book metadata lookup

## Status
Accepted for the current implementation slice.

## Context
Grimoire should prioritize a polished local shelf and readable EPUB text. Users asked for configurable text size, font, page color and formatting, plus metadata and cover recovery. A network catalog browser is out of scope.

## Decisions
- Use Readium Kotlin Toolkit 3.4.0's EPUB `EpubPreferences` and serializer for per-book font size, line height, font family, publisher-style behavior and layout. Store the serialized preferences beside each book's locator in Room. Persist page theme and paper/text colors in shared local reader settings so the selected reading look carries across books.
- Use Readium's `DirectionalNavigationAdapter` for animated swipe/edge page navigation. Register the center-tap `InputListener` after the first locator is available, when the EPUB view is ready, to show or hide the reader menu.
- Extract title, authors, publisher, publication date, language, description and identifier from the EPUB publication metadata when available.
- Use Open Library Search API only after the user long-presses a selected book and requests a lookup. Return a small result list with available cover previews. Selecting a result updates local metadata and downloads the selected cover into app-private cache.
- Do not add Net Library, OPDS, automatic background lookup, account features, analytics or cloud sync.
- Open Library API guidance asks clients to cache results and avoid bulk traffic. The app performs one human-initiated search per request and loads cover previews only while results are shown. Only a selected cover is saved to the local library. Catalog fields can be incomplete, so missing results do not erase existing metadata.

## Dependencies and licenses
- Readium Kotlin Toolkit 3.4.0 remains the EPUB engine. See decision 0001 for project/license records.
- Coil Compose and `coil-network-okhttp` 3.7.0 provide local/remote cover rendering. Coil is Apache-2.0.
- Open Library is accessed through its public Search API and Covers API. Cover previews load only after the user requests a lookup. A selected cover is saved into the app-private cache. Open Library is a data service, not an embedded SDK dependency.

## References
- [Readium navigator preferences](https://readium.org/kotlin-toolkit/3.4.0/guides/navigator/preferences/)
- [Readium EPUB font families](https://readium.org/kotlin-toolkit/3.4.0/guides/navigator/epub-fonts/)
- [Open Library Search API](https://openlibrary.org/dev/docs/api/search)
- [Open Library API usage guidance](https://openlibrary.org/developers/api)
- [Coil network images](https://coil-kt.github.io/coil/network/)

## Verification
`.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest` passed. The unit-test task is `NO-SOURCE`. Emulator checks confirmed center tap reveals the menu, horizontal swipe advances content, page theme changes update the EPUB, long-press opens book actions, and the Open Library request returned an empty result set without error for the synthetic test title. The successful matching-result flow, cover download, and behavior across diverse custom EPUB CSS/fixed layouts remain unverified.
