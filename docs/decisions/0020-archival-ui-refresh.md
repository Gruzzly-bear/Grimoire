# Decision 0020 — Archival dark-first interface

## Status
Accepted for the current UI refresh.

## Context
The prior UI used multicolor Material You roles, gradient drawer chrome, large rounded cards, floating reader bars, and spacious option tiles. Those treatments competed with book covers and prose and made dense library screens harder to scan.

## Decisions
- Use matte charcoal and neutral raised surfaces, crisp borders, off-white/ash text, and muted brass for active states and progress.
- Keep System, Light, Dusk, Dark, and OLED modes, but remove wallpaper-driven and multicolor accent controls from the visible settings UI. Keep legacy palette preference identifiers readable for backup compatibility.
- Tighten global shape tokens and use portrait 2:3 cover thumbnails throughout library and series views.
- Use compact Home counts and rows; Home's series count comes from the same built series-group list displayed by the Series screen.
- Use edge-aligned solid reader bars and compact list/segmented controls in Reader Options.
- Preserve Readium rendering, local data, annotations, Character Codex spoiler controls, and JSON backup formats.

## Consequences
- Existing saved palette and dynamic-color values are retained but no longer alter app chrome.
- Theme and layout changes require contrast, touch-target, phone, tablet, and OLED checks.
- Page-curl gesture behavior remains experimental and is not changed by this visual refresh.
