# Instructions for coding agents
Build Grimoire incrementally. Read all docs before changing code. Start with Phase 0; do not scaffold every future feature at once.

- Use Kotlin and Compose; verify current dependency APIs from authoritative documentation before coding. Prefer stable dependencies and record versions and licenses.
- Keep the app offline-first, account-free, ad-free and privacy-preserving. Do not introduce cloud services or analytics without approval.
- Reuse Readium if the spike succeeds. Do not invent APIs or write an EPUB engine from scratch.
- Use clear feature packages, immutable UI state, coroutines, repositories and lifecycle-aware state collection. Avoid unnecessary abstractions.
- Preserve user files, reading locations and annotations. Handle cancellation, errors and process death.
- Keep the UI responsive, accessible and book-focused. Support dark/light and tablet layouts.
- Run available build/tests after changes. Report exact commands, failures and untested behavior. Never claim a build passed if it did not run.
- Update the roadmap and record major architecture decisions. Ask before destructive operations or major scope changes.

First task: initialize the Android project, verify the local JDK/SDK/Gradle environment, integrate a minimal Readium reader with a legally redistributable sample EPUB, and demonstrate opening and restoring reading position. Stop and report any blockers before moving to Phase 1.
