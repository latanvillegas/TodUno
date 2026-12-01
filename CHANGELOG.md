# Changelog

## Unreleased — Midnight Sapphire AMOLED RGB 3D 0.0.4 / 20004

### Added
- Owner-reference calendar, observatory, clock, settings and calculator layouts with adaptive compact/tablet panels.
- Offline astronomical converter, approximate observer lunar position and solar rise/set calculation.
- Recurring weekly clock reminders, persistent definitions, validated optional JSON backup fields and recovery after system time changes.
- AMOLED black background, sapphire surfaces, optical RGB 3D accents and Material You dynamic System mode; original calculator palette isolated.
- Eight distinct lunar-phase colors and an accessible horizontally scrollable month grid on narrow screens.
- LROC-derived lunar albedo and LOLA-derived visual terrain shading in the observatory and clock subdial, offline with procedural fallback and explicit source credits.
- Functional About credits, documentation links and release-variant texture regression cases.

### Fixed
- Current civil-date lunar dial independent of calendar selection.
- Notification availability feedback, narrow alarm forms, solar calculation outside the UI thread and focused panel spans.
- Preserve original calculator colors, package, signer, Room schema and JSON v1 compatibility.

Status: candidate identity 0.0.4 / 20004 prepared in draft PR #36 after owner attestation of historical maximum 20003. Not privately reserved, compiled, signed or published; see [release preparation](docs/RELEASE_0_0_4_PREPARATION.md). Physical-device comparisons, Android tests, lint, complete third-party notices and signed APK verification remain pending.

## 0.0.3 Cosmic Premium — CI candidate (2026-11-30, not published)

- Adaptive dashboards for calendar, lunar observatory, clock and calculator; preserve compact layouts and use two columns at sufficiently wide content widths.
- Refined dark surfaces and navigation, localized module headings, and grouped full-screen settings with actual installed version and support links.
- Preserve all original calculator key colors, existing behavior and data formats.
- Persisted dark, light and system appearance, navigation/form animations and control haptic preferences; calculator colors remain fixed.
- Deterministic illustrative regolith texture on the large Moon and compact/full widgets selected by host dimensions, without increasing refresh frequency.
- Added adaptive-layout, appearance, backup, widget and expanded-calculator regression tests.

CI evidence: [run 46441283939](https://github.com/latanvillegas/TodUno/actions/runs/46441283939), built commit `8e72492d6832285a83ca524012222e3bbdb20489`, source identity 0.0.3 / 20003. GitHub reports successful release tests, lint, assembly and isolated signing/verification. The app-release-apk artifact was available and not expired at the audit. No independent APK-byte or certificate verification was performed in this review. Physical-device validation and publication remain pending.

## 0.0.2 Foundation — signed candidate (2026-11-30, not published)

### Added
- Shared Settings and About with installed version metadata.
- Regression coverage for backups, alarms, scientific calculations, accessibility and caches.

### Fixed
- Transactional backup deduplication and partial restoration messages.
- Alarm identity collisions, timer bounds and stale reminders.
- Function precedence, tiny values and historical Delta T estimates.
- Adaptive screen widths, accessible dates and calculator keys.

### Changed
- Bounded astronomy caches, batched widgets and localized clock updates.
- Manual Release-only build and protected isolated signing pipeline.

CI evidence: [run 46367685081](https://github.com/latanvillegas/TodUno/actions/runs/46367685081), built commit `685d7df680fad89c890c6c6f28d558783e4aa3f1`. Android unit tests, lint, Release assembly, isolated signing and APK verification passed. Physical-device installation/upgrade, data retention checks, store materials and public release remain pending. The public v0.0.1 release is unchanged.
