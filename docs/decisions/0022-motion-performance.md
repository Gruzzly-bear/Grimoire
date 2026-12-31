# Decision 0022 — Motion performance

## Status
Accepted.

## Context
Screen transitions and reader chrome felt slow and visually busy. Theme changes also animated many color roles at once, causing extra full-interface recomposition during an infrequent settings action.

## Decision
- Use a brief fade between library destinations instead of combining whole-screen horizontal movement with opacity changes.
- Apply theme and accent color schemes directly; keep motion for navigation and reader controls rather than animating every color token.
- Shorten reader chrome movement to 220 ms with an ease-out curve and a 140 ms fade.
- Keep the drag-driven page curl under gesture control and preserve its short settle animation.

## Consequences
- Destination changes should feel quicker and reduce simultaneous rendering of large old and new shelf contents.
- Theme and accent changes apply immediately.
- Device-level frame pacing still needs hands-on checks across supported phones, particularly on pre-Android 13 curl rendering.
