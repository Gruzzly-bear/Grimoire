# Decision 0024 — Persisted series index and manual Orion releases

## Status
Accepted.

## Context
Large libraries repeated title/author series inference after an app restart, which delayed series favorites and browse. Orion distribution needs a stable APK update path, while the project owner wants to build on a PC and avoid GitHub Actions.

## Decision
- Cache inferred per-book series metadata in local app preferences, keyed by a SHA-256 fingerprint of the inputs and a cache format version. Recompute when the library metadata changes; keep favorites in the existing local preference and backup flow.
- Publish source through GitHub Desktop and attach locally built, signed APKs to GitHub Releases. Do not add GitHub Actions. Grimoire checks for a newer public release at startup when enabled and opens its release page; Orion independently tracks the submitted repository.
- Keep the Android application ID and release signing identity stable across updates. Increase `versionCode` for each published release.

## Consequences
- A warm launch can use the cached inferred matches rather than repeating the entire inference pass. Series grouping itself still derives from current book state on a background dispatcher.
- The cache is disposable and validated against the current input fingerprint; malformed or stale entries are ignored and rebuilt.
- Release signing stays under the owner's control on the PC. Losing the signing key prevents updates to installations signed with it.
- A public repository, a backed-up signing key and encrypted password file, a tested signed release APK, and a review of bundled reference-pack redistribution rights remain prerequisites for a complete Orion submission.
