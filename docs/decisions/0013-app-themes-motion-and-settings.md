# Decision 0013 — Linked app themes, motion and options structure

## Context
App chrome had four palette choices, a separate dark-mode toggle and a custom accent field. Those independent controls could produce combinations the theme selector did not preview, and theme choices were not as easy to compare. Shelf navigation and expandable cards also changed without a consistent motion treatment.

## Decision
- Provide System, Light, Dusk, Dark and OLED display modes, plus Iris, Ocean, Forest, Sunset, Rose and Slate accent palettes.
- Offer optional Android 12+ Material You colors, interface text scaling and a local reduced-motion setting. Keep reader page colors and typography independent because those settings control EPUB content rather than app chrome.
- Use a soft lavender light surface, deep ink-indigo Dusk, neutral Dark and true-black OLED. Palette selection changes coordinated primary, secondary and tertiary accents.
- Use the same saved appearance settings in the shelf, reader and Character Codex.
- Use a short crossfade on app-theme changes, a restrained fade/slide for shelf destinations, and size animation for expandable series and dashboard cards. Read Android's animator-duration scale and set these transitions to zero when animations are disabled.
- Honor reduced or disabled system animation settings, and cap durations at the normal app duration so unusually high system scales cannot create multi-second navigation delays.
- Organize options by task: app appearance and shelf layout under Appearance; offline speech and screen-awake behavior under Reading; import and metadata tools under Library; backup and export under Your data. Keep reader typography and page appearance in reader controls.

## Consequences
Theme changes are easier to understand and preview, and color accents remain coherent across app screens. Appearance preferences remain in the existing local `library-ui` preference file and are included in library backups. The old `dark_theme` preference remains a migration fallback for installs without `theme_mode`; System mode preserves the last legacy brightness value for older backup compatibility. Settings use rounded grouped surfaces and horizontal theme and palette previews, following the supplied visual reference while retaining Grimoire's own navigation and copy.

Home library facts and universe links are cached in the shelf composition and calculated on a background dispatcher. Returning to Home does not repeat series inference on the UI thread.

## Verification
Debug build, unit-test task and lint are run after the UI changes. Emulator review checks the new settings section and transitions in Slate, Daylight and OLED; physical-device and accessibility checks remain part of the release gate.
