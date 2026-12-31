# Grimoire

**Your books, your shelf, your reading setup.**

Grimoire is an Android EPUB reader and personal library built for people who already have books and want a comfortable place to read them. It runs on Kotlin and Jetpack Compose, with [Readium](https://readium.org/) handling EPUB reading and navigation.

![Grimoire cyber-fantasy concept art](assets/grimoire-cyber-art.png)

> **A quick heads-up:** Grimoire is still in active development. The reader and library are usable, but page curl and some device-specific behavior still need more real-world testing.

## The quick version

- Bring your own DRM-free EPUBs. Grimoire does not move the files or upload your library.
- Pick up where you left off, search and sort the shelf, and keep books grouped into series and collections.
- Tune the reader per book, including text, spacing, margins, page colors, and scrolling or pages.
- Keep bookmarks, highlights, notes, reading progress, and a personal Character Codex on your device.
- Back up the library data to a JSON file you choose.
- Use it offline for ordinary reading. The app only goes online for requested book lookups and pack downloads, or its optional check for a new Grimoire release.

## Getting books onto your shelf

Open **Options** or the shelf menu and choose **Add EPUBs** to pick one or more files. You can also choose **Scan folder** and select a folder; Grimoire checks its subfolders too. Android remembers the document access you grant, so books can stay where they are instead of being copied into a mystery folder inside the app.

Grimoire reads the book details and cover from the EPUB when they are available. If a book is missing or moved later, use its book actions and choose the relink option to point Grimoire at the replacement file. Identical EPUB content is deduplicated.

This is a reader for DRM-free EPUB 2 and EPUB 3. It does not remove or work around DRM.

## Finding your way around

### Home

Home is the short route back into your library. **Continue reading** opens your most recently read book at its saved position. The counts and library details come from books and activity actually stored on the device.

The **Your universes** row links to series you have organized under a shared setting. **Series favorites** keeps your starred series close at hand; tap one to go straight to it. The stars are managed from the Series shelf. Character Codex is available from Home too.

### My Shelf, search, and bulk editing

The shelf is the full book list. Search, sorting, and filters help narrow it down. The three-dot shelf menu has library actions, including import and metadata tools. Long-pressing a book opens its actions and metadata preview; the preview is read-only, and **Edit details** opens the actual editor.

For a batch change, use the shelf menu's **Select books** action, choose the books, and apply the fields you want to change. Batch edit can set author, genre, series, and universe together. Leave a field empty when you want to keep the books' existing value. You can also start a selection from supported filtered shelf results.

### Series

Series are grouped using EPUB series metadata, book titles, and author information. Grimoire recognizes common `First Last` and `Last, First` author formats, but publisher metadata can still be inconsistent, so check a group when a name looks split or wrong.

From Series you can star favorites, edit or organize a series, and browse by the available genre, tag, universe, or custom grouping. Series metadata tools can review suggestions from the EPUBs and let you apply corrections. Grimoire keeps user edits; it does not silently replace every manual series choice with a guess.

### Collections, bookmarks, glossary, and stats

Collections are your own book groupings. Bookmarks, highlights, and notes are kept with the book's Readium reading location and can be reopened from the Bookmarks shelf. The personal glossary stores words and definitions. Reading stats summarize local sessions and progress; they are not sent to a server.

## Reading a book

Tap the middle of a page to show the reader controls. Swipe to turn pages. Depending on the EPUB and your settings, you can use paginated or scrolling layout. The reader includes a table of contents, approximate publication-position navigation, and full-text search through Readium.

Reader appearance is saved per book. You can adjust font family, text size and weight, alignment, line and paragraph spacing, indentation, letter spacing, margins, text color, and page color. Publisher styling is available when you want the book to keep its own layout. Built-in and saved presets make it easier to switch setups, and you can choose a default for new books.

The page-turn choices are **Instant**, **Slide**, and an experimental swipe-only **Page curl**. Curl is still being tuned and may hitch on fast swipes or when the next page takes longer to render. If it gets in your way, switch back to Slide or Instant.

The reader's **More** settings include an optional volume-button page-turn mode. In paginated reading, Volume Down goes forward and Volume Up goes back. Leave it off if you want your hardware buttons to keep their normal behavior.

### Read aloud

Grimoire uses the Android text-to-speech engine and voices installed on your phone. Choose a voice, adjust its rate and pitch, test it, and edit its label from app Options. From the reader you can start or stop speech, replay the current sentence or paragraph, and set a sleep timer. Some engines report word timing more accurately than others, and voice downloads or offline playback depend on the engine you installed.

## Look & feel and other settings

App Options groups the controls in one place:

- **Theme:** System, Light, Dusk, Dark, or OLED.
- **Accent:** 21 muted choices, including Bone, Moss, Oxide, Wine, Iron, Pine, Cinder, Juniper, Cobalt, Umber, Verdigris, Linen, and Petrol. The wallpaper does not recolor the app.
- **Color & type:** Set interface text scale.
- **Motion:** Reduce app transitions if you prefer less animation.
- **Shelf:** Show progress on covers and adjust cover size.
- **Reading:** Pick and test text-to-speech voices and keep the display awake while reading.
- **Library:** Add books, scan folders, review metadata, and export book details to CSV.
- **Updates:** Check the latest public GitHub Release at startup, or tap **Check now**. Turn off the startup check whenever you like.
- **Your data:** Back up or restore library data.

When Grimoire finds a newer release, it shows a notice and opens the GitHub release page if you choose **View release**. Android handles installation and asks you to approve it. This is a check and release link, not a silent installer; Orion Store can also track releases independently.

## Character Codex

The Codex is a local, optional reference shelf for character profiles. You can add or edit entries, import supported JSON packs, and open the cast from a book's reader controls. Profiles can be organized by series and universe. Spoiler-sensitive details stay hidden until you choose to reveal them.

Codex entries are not injected into the book text and character names are not made into inline tap targets. This keeps reading pages focused and avoids adding character-matching work to every page render.

Pack structure and source notes live in [the pack format guide](docs/character-pack-format.md), [LitRPG sources](docs/litrpg-starter-pack-sources.md), and [fantasy sources](docs/fantasy-character-pack-sources.md). Review those notes before redistributing pack data; the project code license does not grant rights to third-party fictional characters or trademarks.

## Backups and privacy

Choose **Back up library** to save a JSON backup wherever you like. It includes book metadata, reading positions, app and reader preferences, collections, annotations, and Codex data. EPUB files themselves are not copied into the backup. When moving to another phone, Android document access may need to be granted again or books relinked.

Grimoire has no account, ads, analytics, telemetry, cloud library, or background book catalog. EPUBs, reading state, annotations, statistics, and preferences stay on the device unless you export a backup. Internet use is for an update check if enabled, Open Library lookups you request, and direct character-pack downloads you start.

The app asks Android for access to files or folders you select rather than broad storage access. Removing a book from the shelf does not delete its original EPUB.

## Windows: build and publish the folder

The folder includes a Gradle wrapper and GitHub Desktop-friendly project structure. There are no GitHub Actions workflows.

1. Open this folder in GitHub Desktop and choose **Publish repository** when you are ready to make it public. Check the file list before publishing; local SDK settings, APK outputs, signing files, and private curl screenshots are ignored.
2. For a signed release APK, the release key and its password are stored outside this folder under `%LOCALAPPDATA%\Grimoire\signing`. The password file is encrypted for this Windows account.
3. In PowerShell, run `.scriptsuild-release.ps1`. It creates `app\build\outputs\apk\release\app-release.apk` using the same key every time.
4. On GitHub, create a Release and attach that APK. Increase both `versionName` and `versionCode` in `app/build.gradle.kts` for each later release, and keep the signing key safe.
5. Orion Store can submit and track the public repository. The same GitHub Releases are used by Grimoire's optional in-app update check.

**Back up the signing key.** The `.p12` file and encrypted password are in your local AppData folder and are not part of the repo. Run `scripts\copy-release-password.ps1` to copy the password into your password manager for use on another machine. Never upload the keystore or password file to GitHub.

The first install signed with this new release key cannot update an existing debug-signed install in place. Back up Grimoire's library, remove the debug app, then install the first release APK. Later builds made with this same key can update normally.

## Build from source

Requirements include JDK 17 and the Android SDK platform/build tools configured by the Gradle files. `local.properties` is machine-specific and intentionally ignored.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. Debug APKs are for testing and are signed with a development key; use the release helper for a public GitHub Release.

## A few current limitations

- Page curl is experimental and needs more physical-device checks, especially fast consecutive swipes.
- Series matching depends on EPUB metadata and title/author clues. Review and edit groups that look wrong.
- The update check only sees **public GitHub Releases** for `gruzzly-bear/Grimoire`. It cannot check until the repository is public and a release with an APK has been published.
- Keep the release key and its password backed up before relying on it for future updates.
- Dependency license review and the redistribution rights for bundled character reference packs still need a final pass before store submission.

## Project notes

- [Full feature inventory and backlog](docs/FEATURES.md)
- [Project roadmap](docs/ROADMAP.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Orion Store submission and release steps](docs/ORION_STORE_SUBMISSION.md)
- [UI direction](docs/UI_DESIGN.md)
- [All architecture decisions](docs/decisions/)
- [Source license](LICENSE)

The app uses Compose for the library and controls, Room for local catalog and annotation data, Kotlin coroutines and Flow for background work, Android's Storage Access Framework for user-selected books, Android TextToSpeech for read-aloud, Coil for covers, and Readium for EPUB parsing, navigation, search, locators, and decorations.
