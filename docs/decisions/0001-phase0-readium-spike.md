# Phase 0 spike decision record

**Status**: Complete for the EPUB open, locator round-trip, animated navigation and scroll/paginated preference check. Broader device and lifecycle checks remain for later validation.

## Result

Readium Kotlin Toolkit 3.4.0 successfully opened the project's bundled EPUB in an Android emulator. The reader obtained `currentLocator`, stored its JSON representation locally, and supplied it to the navigator when reopening the book. After moving into chapter two, force-stopping the app, and opening the sample again, the reader returned to chapter two.

The current prototype is deliberately small. It does not yet include document picking or a library database. It uses a Compose library screen and embeds Readium's Fragment navigator in a separate Android activity, with Compose controls over the navigator. The reader uses paginated mode by default, animated previous/next controls, and Readium's `DirectionalNavigationAdapter` with animated transitions. Chapter navigation was exercised in both directions on the emulator and updated the saved locator. Switching between scroll and paginated modes submits Readium preferences and persists them with `EpubPreferencesSerializer`. After switching modes, the chapter-two locator remained intact. The saved scroll mode and locator were present after returning to the library and reopening the sample. Readium labels this navigator API experimental. The Compose-based Readium Web navigators are also experimental, so the spike uses the fragment navigator and keeps the view integration isolated.

## Toolchain selected

- JDK 17.0.10, already installed
- Android SDK API 37.2 and Build Tools 37.0.0, already installed
- Android Gradle Plugin 9.4.0
- Gradle Wrapper 9.6.0
- Kotlin and Compose compiler plugin 2.4.20
- Jetpack Compose BOM 2026.12.00
- Readium Kotlin Toolkit 3.4.0
- Minimum Android API 24, matching Readium 3.4.0

The wrapper is checked into the project. `local.properties` is machine-specific and ignored. The wrapper jar was downloaded from the official Gradle 9.6.0 source tag. Android SDK licenses were already accepted in the local SDK.

## Direct dependencies and licenses

| Dependency | Version | License |
| --- | --- | --- |
| Android Gradle Plugin | 9.4.0 | Apache-2.0 |
| Kotlin Gradle plugin and Compose compiler plugin | 2.4.20 | Apache-2.0 |
| Jetpack Compose | BOM 2026.12.00 | Apache-2.0 |
| AndroidX Activity Compose | 1.13.0 | Apache-2.0 |
| AndroidX Fragment KTX | 1.8.9 | Apache-2.0 |
| Kotlinx Coroutines Android | 1.10.2 | Apache-2.0 |
| Readium Kotlin Toolkit modules | 3.4.0 | BSD-3-Clause |
| Core library desugaring | 2.1.5 | Apache-2.0 |
| Gradle | 9.6.0 | Apache-2.0 |
| JDK | 17.0.10 | GPL-2.0 with Classpath Exception |
| Sample EPUB | project-authored | CC0 1.0 |

This is a record of declared direct dependencies. Transitive dependency license review remains a release task.

## Checks run

- `java -version` reported OpenJDK 17.0.10.
- `gradle --version` was unavailable because Gradle was not installed system-wide. The Gradle wrapper was added and used thereafter.
- SDK Manager reported API 37.0, 37.2, Build Tools 37.0.0, emulator 37.3.10, platform-tools 37.0.3, and a Google Play x86_64 system image.
- `./gradlew :app:assembleDebug --stacktrace` equivalent on Windows, `.\gradlew.bat :app:assembleDebug --stacktrace`, succeeded. `.\gradlew.bat :app:testDebugUnitTest` also succeeded. Gradle reported `NO-SOURCE`, so this module currently has no unit tests.
- Installed and launched `com.grimoire.app` on `emulator-5554` running Android 37.0. Swiping from chapter one to chapter two updated the stored locator to `OEBPS/chapter2.xhtml`. Force-stopping and reopening the app, then opening the sample, restored chapter two. Switching to scroll mode persisted `{"scroll":true}` and retained the chapter-two locator. Returning to the library and reopening the sample restored the chapter and scroll-mode control state.

Not yet tested in this spike: physical hardware, rotation during reading, typography preference persistence, accessibility, malformed EPUB handling, and process recreation while the ReaderActivity itself is on screen. Readium exposes an animated-transition boolean in its public navigation API. The public adapter API reviewed here does not expose transition duration or animation style controls, so a page-curl effect remains an open design investigation.

## Architecture decision

Keep Readium as the EPUB engine. Store and restore its Locator JSON rather than pixel offsets. Keep navigator integration behind the reader feature so the experimental fragment boundary can be replaced if Readium stabilizes or changes its Compose navigator APIs. Do not build EPUB parsing or rendering in Grimoire.
