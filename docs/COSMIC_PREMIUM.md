# Cosmic Premium — implementation slice

Baseline: 31371b8c8810165b56a5428746aad28beb088723. The reference images are conceptual design mockups, not app screenshots or verified astronomy data. User requirement: preserve the calculator's original color palette. Implemented native Compose dashboards and grouped settings without introducing runtime dependencies, permissions, data migrations, signing changes, or a new CI trigger. Existing screen actions and ViewModel callbacks remain in place.

## Acceptance and scope

- Compact layout: one scrollable column, bottom navigation on phones. Expanded content width >= 900 dp and font scale <= 1.15: two columns where supported. Large font scale uses a single column.
- Calendar places notes next to the month when expanded; lunar metrics and upcoming phases, world clocks and analog dial, calculator keypad and history share wide rows.
- Existing calculator gradient/key constants and original Material colors are preserved. Other screens use separate Cosmic surface tokens. Settings uses a full-screen dialog with grouped existing controls, permission flow, About and working source, changelog, support and privacy links.
- Existing features are not replaced with static mockup data. No unsupported alarm, location, converter or visibility claims.
- Tests added for layout boundaries and expanded calculator; existing settings regression adapted to scroll the grid. Android tests/lint/build not run (release-only Actions, no dispatch). Physical-device visual, font scale, orientation, screen reader and upgrade checks pending.

## Deferred

New tools, georeferenced lunar textures, additional widget types and offline third-party notices need independent implementation and validation; see subsequent appearance and widget implementation below. No claims of measured speed or battery gains. No fake controls. The owner explicitly selected 0.0.3 instead of 0.1.0, preserving the early-development 0.0.x series. The source candidate uses 20003; final reservation is blocked until the external high-water mark is confirmed. The original v6.1.2 skill archive remains byte-for-byte unchanged; a project-owned wrapper verifier supports the existing toolchain. Skill archive SHA-256: 5a618451998e1235ece42e5e4dceab8dfd6701b7c8db752a07f8277142a5afd4. The previous signed 0.0.2 candidate remains unchanged.

## Second review

Added static native orbital header artwork, a width-aware lunar hero, wrapped calendar and lunar controls, tabular clock digits and horizontally scrollable calculator results. The calculator key palette and original Material color roles remain unchanged. The frozen v6.1.2 skill archive was verified and its 146 Python tests passed locally (not Android tests). No UI screenshots from the mockups were added to production. No additional CI run was requested.

## Appearance, texture and widgets

Implemented dark/light/system palette selection and OS bar styling, with original dark default; the calculator stays on its exact original color scheme. DataStore stores three optional preferences (appearanceMode, animationsEnabled, hapticsEnabled), and JSON v1 validates/round-trips them without changing Room. Older backups leave absent preferences unchanged. Navigation crossfade and note-form visibility respect the motion switch; explicit app haptics respect the feedback switch. Alarm vibration, clocks, OS animator scale and system accessibility are independent. Deterministic illustrative regolith dots enhance the large illuminated lunar disk without claiming a geographic texture map; no large bitmaps or new dependencies. Widget resize selects compact/full content and batches by variant, retains one cached bitmap and the existing update interval. The widget itself stays dark for contrast. Added Android host regressions for appearance resolution, UI controls, backup round-trip and malformed fields, and widget sizing. These are source changes only; Android tests and real-device light-theme contrast, texture rendering, widget-host resize, accessibility and persistence/upgrade tests are pending. No Actions dispatch. Remaining deferred work: georeferenced texture asset with provenance, further widget types, comprehensive motion/accessibility audit and offline third-party notices.

## Release CI remediation — 2026-11-30

Run [46437727681](https://github.com/latanvillegas/TodUno/actions/runs/46437727681) on commit `110c9cff239cd7b724909b6218f3d34b9139d6b0` compiled Kotlin and Java, assembled Release, and completed lintRelease. Of 58 Android host tests, 57 passed; the navigation test failed on its post-removal world-clock empty-state visibility assertion at ExampleRobolectricTest.kt:264. Transfer and signing were skipped. The existing ViewModel removes the city synchronously; the likely cause is a stale scroll offset in the lazy grid after the card changes height. The revised test checks actual city IDs before and after mutation, explicitly scrolls to the replaced empty-state child, asserts the removed city is absent, and locates calculator controls by scrolling as needed on smaller viewports. No test is removed or skipped. No production code, release identity, workflow, signer or skill change. This correction requires a fresh authorized Release run; the prior unsigned output is not a deliverable.
