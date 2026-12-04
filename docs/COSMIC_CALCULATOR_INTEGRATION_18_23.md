# TodUno — Integrated calculator roadmap (Preview-18 through Preview-23)

This branch is deliberately isolated from the open PR. No compilation, Gradle tasks, release workflow, or APK publication is requested while implementation is being integrated. Commit messages include [skip ci] as an additional safeguard. The previous validated Preview-17 is unchanged.

## Implemented source
- 18: Ten independent calculator finishes, persisted locally. Finish changes tint the numeric keys and extruded result; semantic operator/scientific/equal/clear/backspace colors remain unchanged. Cached procedural grain; pure black/ivory canvas retained.
- 19: Three original synthesized 85 ms mono PCM sounds (mechanical/glass/metal), plus silent default. One bounded SoundPool, rate per key category, lifecycle stop/release, normal ringer mode only. Existing VIBRATE permission, system and application haptic settings honored. Primitive composition on API 30+, VibratorManager on API 31+, existing Compose feedback fallback on older or unsupported devices. No third-party media.
- 20: Optional accelerometer at 50 ms (approximately 20 Hz), low-pass filter, bounded tilt/lighting, foreground only and disabled during battery saver or Lite. No gyroscope or network. Lite suppresses motion, grain and extrusion. No idle animation. Spring return bounded to the keycap's fixed touch area.
- 21: TextFieldValue cursor/selection, token-aware insertion/deletion in edit mode, full retained history search, copy and edit historical expressions. Normal keypad and reuse-result behaviors unchanged outside editing. Existing storage retention remains unchanged.
- 22: ScientificCalculatorEngine.evaluate remains unchanged. evaluateFormatted uses a bounded BigInteger rational extension for decimal arithmetic, integer power, percent and factorial, falls back to the existing scientific evaluator. Exact terminating decimals are retained within display/expression limits; repeating or oversized results use DECIMAL128. Memory remains Double and transcendentals keep previous precision. No schema migration.
- 23: Source-level integration and new regression coverage. All runtime performance, audio/haptics/sensors, physical tablet rendering, unit tests, lint, Release build and isolated signing remain UNVERIFIED until the owner-approved integrated validation.

Local visual preferences use a dedicated SharedPreferences file with a Reset control; not integrated into TodUno's custom backup export or global preference reset. Default values preserve the previous appearance and keep sound/tilt disabled. The existing Android OS backup policy is unchanged.

Target artifact name is Preview-23 only, with production package, minSdk 24, version, permissions, dependencies and signing unchanged. Do not open a PR from this staging branch or advance PR #39 until the integration is ready for a single CI pass. The final PR commit must not have [skip ci].
