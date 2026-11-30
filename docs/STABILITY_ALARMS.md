# Stability: alarms and timers

Base: main at 6f1a2716c2074111934aad0ab462bc8701952b71. Scope: non-destructive alarm identity and timing corrections.

- Full note identifiers are encoded in explicit immutable PendingIntent data URIs, avoiding the former modulo-10000 collisions. Tagged notifications also retain independent identities.
- Cancel the old schedule before evaluating edited dates. Ignore ambiguous legacy note broadcasts and reconcile future notes on package replacement. Explicit same-day creation/edit retains the previous immediate fallback; background reconciliation never replays already expired notes.
- Timer scheduling uses inexact setAndAllowWhileIdle on elapsed realtime. No exact-alarm or new permissions are requested. Android may defer delivery in Doze.
- Timer duration adjustments use the clamped delta and long arithmetic; early UI completion callbacks are ignored.
- Reconciliation cancels disabled lunar schedules and logs failure class without user data.

Tests added: four Robolectric alarm cases and one JVM timer regression. No Android build or tests were run. A real-device upgrade with existing alarms, Doze behavior, time-zone/DST changes, notification denial, reboot and process-death tests are outstanding. Legacy modulo collisions cannot be reconstructed; future alarms are rebuilt from Room. Exactly-once timer completion, a durable monotonic boot-aware snapshot and recovery of expired timers after reboot remain separate work. No schema, signing, permissions or app version changed. Branch is based on main, not the unmerged persistence or release branch; integrate with conflict review. No main PR or workflow dispatch until Release-only CI is resolved.
