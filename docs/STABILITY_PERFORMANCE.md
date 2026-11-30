# Stability: performance and energy

Base: 6f1a2716c2074111934aad0ab462bc8701952b71. Unreleased. No Android build or runtime tests executed.

## Changes and expected mechanisms
- Bounded, synchronized process-local LRU caches for 512 lunar days, 1024 phase instants, and 128 entries for each eclipse type. Cache negative eclipse results. Keys preserve full dates and phase indices; original arithmetic is unchanged. Lock order: day -> phase/eclipse; no reverse acquisition.
- Reuse at most one widget bitmap (160 x 160 ARGB_8888, nominal pixel storage 102400 bytes). Evicted bitmaps are not recycled because a widget host may still reference them. Continue updating every requested widget; one RemoteViews instance and one batch manager call per update, with identical click destination.
- Read clock epochs in leaf composables and use stable provider lambdas. Preserve existing lifecycle gates and display cadence. Cache countdown arc geometry and Stroke until inputs/size change; dynamic remaining time is read during drawing.
- Existing lunar Canvas already uses drawWithCache and lifecycle-aware clock ticks; do not rewrite or change visuals without measurements.

## Verification
Four JVM regression methods and one Robolectric widget test added. Source review only; RED/GREEN Android evidence pending. Compare baseline and integrated signed Release on the same physical devices (API 24 where supported and current API), same refresh rate, ambient conditions, battery policy, and scenario. Record app version/commit, device/OS and sample count; use a minimum of 10 cold-start measurements after force-stop and compare median/p95, repeated calendar navigation and scrolling with frame timing, 10-minute clock/timer sessions with CPU/memory/energy measurements, and single/multiple widget updates including hemisphere changes. Use Perfetto/Android profiling and adb shell dumpsys meminfo/gfxinfo/batterystats where authorized; measure rather than claim a battery percentage. Verify real widget host behavior after reboot and package upgrade. Do not introduce automatic build jobs or dependencies solely for benchmarks.

Acceptance targets (not measured): no regression of ephemeris outputs or click destinations, bounded cache sizes, one computation for concurrent equal keys, no obsolete recycled bitmaps, no UI update after leaving clock lifecycle, and no material regression in cold start, frame timings, PSS or battery. Cache serialization could increase contention on misses; profile before adjusting. No new permissions, dependencies, schema, signing identity or version. Branch independent of other Stability slices; merge with source-conflict review, especially the science/UI branches. No main PR or dispatch until Release-only CI is resolved.
