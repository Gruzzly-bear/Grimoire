# Orion Store and manual release guide

This project is prepared for a manually published GitHub repository and GitHub Releases. No GitHub Actions workflow is required. Orion accepts a repository submission from its app and checks the source for updates after installation. See the [Orion Store FAQ](https://orionstore.io/faq/) and [developer contact page](https://orionstore.io/contact/).

## Listing draft

| Listing field | Value |
| --- | --- |
| App name | Grimoire |
| Package | `com.grimoire.app` |
| Minimum Android | Android 7.0 (API 24) |
| Source repository | `https://github.com/gruzzly-bear/Grimoire` |
| Category | Books & Reference / eBook Reader (choose the closest available category in Orion's form) |

**Short description**

An offline-first Android EPUB reader with a personal bookshelf, deep reading customization, local annotations, and an optional fantasy Character Codex.

**Full description**

Keep your EPUB library and reading progress on your device. Import books from Android's document picker or scan a folder you choose; Grimoire reads the original files in place and restores your location when you return.

Make the reader yours with per-book typography and page styles, pagination or scrolling, table of contents, full-text search, bookmarks, highlights, notes, and Android text-to-speech. Organize books by series, collection, genre, tags, and universe. The optional Character Codex adds editable character profiles and spoiler-controlled details for fantasy and LitRPG readers.

Reading works offline. Grimoire has no account, ads, analytics, cloud library, or automatic catalog browsing. Network requests are limited to lookups or pack downloads that the reader starts.

## How updates work

Grimoire checks the latest public GitHub Release on startup when **Check for updates at startup** is enabled. It shows an in-app notice for a new version and opens the release page when the user chooses **View release**. Android still asks the user to approve installation. Orion independently checks the submitted repository for releases. Both update paths use the same signed APK. This flow does not use GitHub Actions.

Each release must use the same Android application ID (`com.grimoire.app`) and the same signing key. Increase `versionCode` and update `versionName` in `app/build.gradle.kts` before every release. GitHub Desktop can push source changes; create the release and upload the APK on GitHub's website.

## First release setup

The current development version is `0.1.0` / version code `1`. Original Grimoire source code uses the MIT License. The license does not grant rights to third-party fictional characters, series names, trademarks, or sourced reference material bundled in the Codex packs; review pack source notes before distribution.

1. Create the release key once with `scripts/create-release-key.ps1`. It stores the keystore and a current-Windows-user encrypted password file under `%LOCALAPPDATA%\Grimoire\signing`, outside this repository.
2. Keep a secure backup of the `.p12` file. The encrypted password file works only for this Windows user profile; run `scripts/copy-release-password.ps1` to copy the password into your password manager for use on another machine. Losing the key or password prevents future APKs from updating an existing installation.
3. Check that the release APK is signed and install it on a test device. Verify import, reading position, backup/restore, and upgrade behavior before publishing.
4. On GitHub, open **Releases → Draft a new release**, choose a version tag (for example `v0.1.0`), add release notes, and attach `app/build/outputs/apk/release/app-release.apk`.
5. Submit `https://github.com/gruzzly-bear/Grimoire` through Orion's **Submit app** flow and review all listing details.

### Build commands

From PowerShell, run the helper below. It loads the locally encrypted signing password, runs Gradle without reusing a daemon, and clears the temporary environment variables afterward:

```powershell
.\scripts\build-release.ps1
```

The output is `app/build/outputs/apk/release/app-release.apk`. A release build without signing variables may be unsigned and is not suitable for publishing or updating an installed release.

### Updating later

For each update, increment `versionCode`, change `versionName`, build and test the signed release APK with the original key, then attach it to a new GitHub Release. Do not replace the signing key. Orion can then detect the new release from the submitted repository.

## Submission checklist

- [ ] Publish the public repository and verify it is readable without signing in.
- [x] Add a source-code license for original Grimoire code (MIT).
- [ ] Review dependency licenses and character-pack attribution/redistribution rights.
- [x] Create the release signing key on the build PC.
- [x] Build a release APK and verify its APK signature.
- [ ] Make a secure backup of the keystore and keep an independent password-manager copy of its password.
- [ ] Test a signed release install and upgrade on a device.
- [ ] Test supported Android versions and representative EPUBs. Page curl remains experimental and needs rapid-swipe and cancellation checks.
- [ ] Capture current screenshots from the release build; do not use concept art as a functional screenshot.
- [ ] Confirm the app description, category, icon, version, source link, privacy summary, and permissions in Orion's submission form.
- [ ] Submit the repository using Orion's **Submit app** flow.

## Privacy and permissions summary

- Android manifest permissions: `INTERNET` only. Android's TTS service is discovered through a package query.
- EPUB and folder access use Android's Storage Access Framework and user-selected persistent URI grants.
- Network requests are initiated for explicit Open Library lookups and direct HTTPS character-pack imports, plus the optional startup/manual check for a public GitHub release.
- No account, advertising SDK, analytics SDK, telemetry, background catalog browsing, or cloud synchronization is included.
- Library and reading information is stored locally. A user-selected backup is exported to the destination they choose; EPUB files themselves are not included.
