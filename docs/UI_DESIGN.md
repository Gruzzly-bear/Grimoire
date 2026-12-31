# UI direction

Grimoire uses a dark-first archival library visual system: matte charcoal surfaces, hairline borders, compact layouts, crisp geometry, and a single muted brass accent. The interface should feel like a practical reading instrument and a well-used RPG codex, not a social feed or dashboard template. Keep book covers and readable text as the primary color and visual texture.

## Color and shape

- Dark background `#0D0D0F`, surface `#17171A`, raised surface `#1A1A1E`, border `#27272A`.
- Primary text `#E4E4E7`; secondary text `#8E8E93`.
- A user-selected muted accent marks selection, progress, and primary actions. Available accents are Bone, Steel blue, Moss, Oxide, Wine, Iron, Brass, Pine, Sea glass, Rust, Ink, Ochre, Clay, Cinder, Juniper, Cobalt, Carmine, Umber, Verdigris, Linen, and Petrol. Error feedback keeps its semantic contrast.
- Light mode uses warm paper and neutral ink. Dusk and Dark share matte charcoal surfaces; OLED uses true black.
- Use solid fills, no gradients, and 4–6 dp corners for controls and cards. Book covers use a 2:3 portrait ratio with 2–4 dp corners. Prefer hairline borders to elevation and shadows.
- Keep sans-serif for dense metadata and serif for Grimoire identity, book titles, and literary headings.

## Library and navigation

The shelf stays cover-first and adapts to available width. The toolbar and navigation drawer use solid edge-aligned surfaces and divider rules. The drawer header is flat and identifies GRIMOIRE with the book sigil and restrained serif lettering.

Home prioritizes a readable resume row with a portrait cover, prominent title, author, actual saved progress, and a Resume action. Counts share the same library data as their destination screens. Secondary facts remain expandable. Collections, universe links, and Character Codex use compact list rows with comfortable text sizes and spacing. A Series favorites section shows starred series and opens them directly; stars are managed from Series rows. Universe names may wrap instead of being cut to one line.

Series uses dense portrait-cover rows. Every thumbnail remains 2:3; multiple books appear as separate miniature covers. Series grouping filters scroll horizontally and retain their full labels. Rows show title, author, book count, one muted metadata line, and an edit icon.

## Reader

EPUB content remains immersive with controls hidden until requested. Revealed controls use solid edge-to-edge bars with hairline separators, not floating pills. The compact action row is Contents, Appearance, TTS, Cast, Search, and More.

Reader Options use a vertical list and segmented page-turn selector. Display controls group text size, scroll mode, and Night/Sepia/Day swatches. Audio and reading tools appear as single-line rows. Preserve all Readium navigation, per-book typography, locators, annotations, and reader preferences.

## Settings and motion

Keep settings grouped by task with compact rows, readable touch targets, and no nested menu layers for common actions. App theme offers System, Light, Dusk, Dark, and OLED modes, with twenty-one restrained accent choices. Wallpaper-driven colors are not used in the interface. Reduced-motion preferences continue to control transitions. Use short fades for library destinations and a quick ease-out motion for reader controls; apply theme colors directly.

## Product boundaries

Stay offline-first, account-free, and ad-free. Network access remains limited to explicit metadata/cover lookup and user-requested character-pack downloads. Do not add analytics or cloud services without approval. Character spoiler controls and JSON backup/restore compatibility must remain intact.
