# TodUno Preview-17 — Cosmic Render Engine 2.5D

Original Kotlin/Compose procedural result rendering, inspired by the general techniques identified in the owner-provided PopCalc analysis, not by copying its source or assets. Uses the existing Space Grotesk typeface and the exact string from liveResultPreview. Four gradient stops create a metallic front, directional shadow, six solid side slices and a narrow highlighted rim. Gold on true black; cobalt on ivory. Plain semantic error rendering; existing copy callback and calc_result_display tag retained.

One TextMeasurer with bounded cache and a single fitted layout reused for all draw passes, drawWithCache retains brushes/side colors. Font fits between 28 and 48sp with system font scaling; longer values remain horizontally scrollable. No continuous animation, sensors, audio, external dependencies or permissions. Preview-16 keypad, six destinations, calculator evaluator, memory, history, calendar, astronomy and clock are unchanged. Add face-contrast and fit tests and extend the existing arithmetic UI regression to verify readable text semantics and result click.

Only the isolated preview artifact is renamed to 17. Production package, version and signing unchanged; isolated preview signer is ephemeral. Physical device appearance/performance still needs verification after Release CI.
