# Decision 0021 — User-selectable accent palettes

## Status
Accepted.

## Context
The single brass accent felt generic and did not give readers a way to tune the library interface to their preference.

## Decision
- Offer twenty-one subdued accent colors in Look & feel settings: Bone, Steel blue, Moss, Oxide, Wine, Iron, Brass, Pine, Sea glass, Rust, Ink, Ochre, Clay, Cinder, Juniper, Cobalt, Carmine, Umber, Verdigris, Linen, and Petrol.
- Keep backgrounds and surfaces neutral across accent choices. Apply the selected accent consistently to active states, progress, and primary actions.
- Preserve the existing six palette IDs so saved local preferences and backup data remain readable. The historical `iris` choice now resolves to Bone rather than a purple accent.

## Consequences
- Palette selection remains stored locally in the existing `theme_palette` preference.
- Accents must retain readable contrast in both light and dark modes.
- The UI shows swatches and names in a horizontally scrollable row under Look & feel settings.
