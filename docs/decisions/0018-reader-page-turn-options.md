# Decision 0018 — Reader page-turn options

## Context
Readers want page movement to be visible and adjustable from the reader's Options panel. Readium's EPUB navigator exposes an animated boolean for horizontal page movement but does not expose animation styles or a page-curl renderer.

## Decision
- Offer `Instant`, `Animated slide`, and `Page curl` from Reader Options; persist the selected style in the local reader settings. Instant remains the default.
- Keep Readium responsible for EPUB rendering, pagination, locators, and destination pages. For curl, snapshot the current navigator view, initiate Readium's unanimated next/previous navigation underneath it, then draw a finger-progress overlay above the live destination. This keeps Readium as the EPUB engine and avoids a second content renderer.
- Use Android `RuntimeShader` on API 33 and later for the curl shading. On earlier supported Android versions, draw the same interaction with Canvas paths and gradients. No extra dependency or network access is required.
- The gesture container waits for horizontal intent before intercepting, leaves vertical scrolling and ordinary taps with Readium, and only enables drag navigation in paginated mode. Curl turns are swipe-only: edge taps do not navigate. The lifted sheet is anchored to the top edge and its shaded, flipped face follows the pointer; the touch origin still drives travel and settle distances. Commit is based on final swipe distance or a deliberate fast flick, with a clear reverse velocity canceling the gesture. A canceled turn navigates back to the saved Readium locator before persisting.
- Snapshot at 65% of navigator resolution and scale it to the viewport, reducing the amount of work during gesture capture. Construct the API 33+ shader with the overlay, before a drag begins. Set up the curl transaction and display the old-page snapshot before asking Readium to navigate, because it can publish a locator synchronously.
- End committed turns with a 150 ms settle animation and clear the overlay immediately at its end. A late Readium locator update is persisted normally after the overlay is gone.
- Keep instant and slide behavior available. The Readium directional adapter is active only for slide; edge taps, controls, and programmatic jumps use unanimated navigation in the other modes.

## Consequences
The overlay is a visual transition around Readium rather than a new EPUB renderer. Readium remains the source of truth for the destination and saved position. API 24–32 use a simpler Canvas curl shading path; API 33+ uses a shader. Complex publication themes, unusually large pages, and physical-device gesture feel still need broader testing.

## Verification
`testDebugUnitTest assembleDebug lintDebug --offline` completed successfully; unit tests are `NO-SOURCE`. Installed the build on the API 37 emulator, selected Page curl in Reader Options, and swiped in both directions. The fold now uses the initial touch point and current pointer coordinates; Readium advanced to the destination and the old-page overlay cleared at the end of its 150 ms settle animation. A race that left the snapshot on top was fixed by initializing the curl transaction before calling Readium. Cancellation/rollback and API 24–32 Canvas rendering still need direct device verification.

## Follow-up — Swipe-only curl reactivated for validation
The custom curl is selectable again as a swipe-only experiment. Edge taps do not turn pages in curl mode; horizontal drags use the gesture container and keep Readium as the source of truth. If snapshot capture cannot start, that drag is consumed without navigating so it cannot fall through to another page-turn animation. Acceptance requires the destination locator to settle with the overlay, with no hang, noticeable delay, or second page movement after the curl finishes. The previous physical-device instability remains a known risk; this reactivation is not considered validated until those checks pass on-device.

When the curl animation finished before Readium published the destination locator, the overlay briefly reset to the full old page. It now holds at the completed curl frame until the destination locator arrives. After that, WebView is invalidated and input stays locked for four render frames so a quick reverse swipe is less likely to snapshot its in-flight destination. These timing fixes build; rapid physical-device swipes still need a fresh check.

## Follow-up: Curl review
Reverse finger travel now unwinds the active curl to its starting edge instead of flipping the sheet to the opposite direction. The settle animation keeps the last vertical finger position. The overlay drops its bitmap and shader references after a turn, allowing Android to reclaim the temporary snapshot after rendering finishes. A committed turn whose destination locator does not arrive by the watchdog deadline is treated as a failed turn and requests the saved locator; a canceled turn with a visible destination gets an additional bounded restore window. These paths still require device checks, particularly delayed Readium navigation and cancellation.

## Follow-up: Prevent a completed turn from jumping back

The prior early navigation and rollback path could advance Readium during a drag and later command it to the saved page. The current approach captures the old page first, starts unanimated Readium navigation under that snapshot, and lets the sheet follow the finger immediately. Transparent regions reveal the live navigator, which can briefly still show the outgoing page until Readium publishes the destination locator. A canceled swipe animates the snapshot back and restores the saved locator before releasing the overlay. Resource progression is compared before publication position when detecting a changed locator. Rapid-swipe and cancellation behavior still needs physical-device validation.

## Follow-up: Capture the rendered WebView page

Software `View.draw` can omit Chromium's hardware-composited EPUB content and produce an opaque black curl sheet. On Android 8.0 and later, curl now captures the navigator's visible window region with `PixelCopy`. The gesture tracks the latest finger position during capture and starts navigation once the snapshot is ready. Failed captures consume the swipe without advancing to another page. Android 7.x keeps the previous bitmap draw fallback. Debug build, unit-test task and lint must be rerun; rendered curl still needs device review.

## Follow-up: Reveal the destination page

The curl overlay no longer fills the entire viewport with the old page's paper color. It draws only the captured turning sheet and its fold shading, leaving transparent pixels over the live Readium navigator. Navigation starts underneath the snapshot after capture, while the sheet follows the finger without waiting for the locator. The live destination replaces the outgoing page beneath the curl when Readium is ready. OLED reader pages keep their black paper background.

Initialize the overlay with the first captured swipe position so its direction clamp agrees with the actual leftward or rightward drag. Passing the touch origin as both start and current position initialized it as rightward and suppressed forward LTR curls.

## Follow-up: Replace mirrored strip with cylinder-mapped face

API 33+ curl shader maps the outgoing page across a quarter-cylinder arc, compressing the page toward the fold without mirroring the text. The curved face ends at the fold and reveals Readium's live destination underneath, with a broader soft shadow. The older Canvas fallback remains unchanged. This is a visual prototype: the destination page is not yet captured as a separate texture for the reverse side, and physical-device review is required before judging the result.

The outgoing page PixelCopy request now starts at touch-down while curl mode is selected, so most ordinary swipes can reuse a ready snapshot instead of waiting for capture after horizontal intent is established. Very fast drags may still outrun PixelCopy and use the existing pending-capture path. The cylinder mapping stays slightly short of edge-on to soften text compression at the fold.
