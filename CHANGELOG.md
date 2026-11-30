# Changelog

## Unreleased — Cosmic Premium 0.0.3

- Adaptive dashboards for calendar, lunar observatory, clock and calculator; preserve compact layouts and use two columns at sufficiently wide content widths.
- Refined dark surfaces and navigation, localized module headings, and grouped full-screen settings with actual installed version and support links.
- Preserve all original calculator key colors, existing behavior and data formats.
- Persisted dark, light and system appearance, navigation/form animations and control haptic preferences; calculator colors remain fixed.
- Deterministic illustrative regolith texture on the large Moon and compact/full widgets selected by host dimensions, without increasing refresh frequency.
- Added adaptive-layout, appearance, backup, widget and expanded-calculator regression tests. Android execution and device visual validation are pending. Candidate code 20003 is proposed; confirmation of the external high-water mark is required before dispatch. No new APK yet.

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
