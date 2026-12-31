# Android app

Android app module for Grimoire. The Compose shelf supports registering EPUB files or recursively scanning a user-selected folder through Android's Storage Access Framework. Source books stay in place, with persistent URI grants and references stored in Room. Readium supplies EPUB metadata and covers, with cover images cached privately. Per-book reader appearance is serialized through Readium. Swipe pages, tap the center for the reader menu, and long-press a shelf item for an explicit Open Library metadata and cover lookup. There is no online library browser.

Run `.\gradlew.bat :app:assembleDebug` on Windows. The sample story is original project content and dedicated to CC0 1.0. See the Phase 0 and Phase 1 decision records for dependency versions, licenses and verification results.
