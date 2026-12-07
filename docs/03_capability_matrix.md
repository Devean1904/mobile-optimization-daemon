# 03 — Capability and Permission Matrix

This matrix is a planning guide, not a guarantee for every Android version or manufacturer. Validate each item on selected test devices. The seven availability statuses below are normative and identical to the spec §6 list and to `AvailabilityStatus` in docs/04 §1.

| Capability | Standard app | Privileged/system deployment | Product behavior |
|---|---|---|---|
| Battery percentage and charging status | Generally available | Available | Show source and timestamp |
| Battery voltage / temperature | Often available through framework intents/APIs, varies by device | May have additional sources | Validate ranges; mark unavailable if absent |
| Battery health / cycles / remaining capacity | Not consistently exposed | Device-specific | Never fabricate; label estimates |
| System memory totals/available memory | Available via supported framework APIs | More detailed views may be possible | Do not infer that cached RAM equals waste |
| Own-process CPU/memory | Possible with suitable APIs/profiling | Possible | Use for self-overhead monitoring |
| Other-app per-process CPU | Restricted / inconsistent | May be available through authorized interfaces | Do not promise universal per-app attribution |
| CPU frequency/per-core data | Not guaranteed | Device/kernel-specific | Optional capability |
| GPU utilization/frequency | No public API; best-effort vendor sysfs (`gpubusy` delta, devfreq clock ratio) | Vendor/kernel-specific | Label estimate + source; `UNSUPPORTED` when no counter is exposed |
| Thermal status | Supported APIs on compatible versions | Additional sensors may exist | Never override thermal protection |
| Usage history/events | Requires user-granted Usage Access for relevant data | May have more access | Explain permission and data scope |
| Exact app-level battery attribution | Not generally guaranteed | Still dependent on available instrumentation | Report correlation, not unsupported causation |
| Screen state / user-present events | Some events are available subject to lifecycle/background limits | Potentially broader | Handle gaps |
| Schedule deferred work | WorkManager/JobScheduler, not exact timing | Device-specific options | Do not promise exact wake time |
| Kill another app | Generally not available as arbitrary third-party control | Potentially possible in selected authorized integration | Only policy-approved, evidence-based actions |
| Change other apps' background restrictions | Limited; user-guided settings | More options, version/device dependent | Explain side effects and rollback |
| CPU governor / kernel tunables | No general access | Only with authorized supported interface | Off by default; test on exact device |
| Disable system services | No | High risk and not a general feature | Exclude security/critical services |
| Reclaim cached memory | Android manages this | Additional controls may exist | Avoid indiscriminate cache killing |

## Availability status enum

- `AVAILABLE`: direct reading from a known accessible interface.
- `ESTIMATED`: computed estimate with documented method.
- `PERMISSION_REQUIRED`: needs a user-granted permission or special access.
- `PRIVILEGED`: requires the selected privileged deployment.
- `STALE`: last reading exists but is outside its freshness window.
- `INVALID`: reading failed validation.
- `UNSUPPORTED`: not exposed or not verified on this device.

### Freshness windows (per metric family)

| Metric family | Freshness window (foreground) | Behavior when exceeded |
|---|---|---|
| Battery level / charging | 60 s | `STALE`, dashboard shows last value + timestamp |
| Voltage / temperature | 60 s | `STALE` |
| Memory (system) | 30 s | `STALE` |
| Thermal status | event-driven + 5 min re-check | `STALE` between events |
| CPU/GPU (optional) | 5 s while visible only | stop collecting when UI hidden |

### Foreground refresh cadence

- The dashboard refreshes itself every **2 s while it is visible** (`repeatOnLifecycle(STARTED)` loop in `DashboardScreen`), which stays inside the 5 s CPU/GPU freshness window and stops as soon as the UI is not `STARTED` (FR-03, docs/02 §5). There is no manual refresh control.
- The CPU/GPU collector's first pass captures `/proc/stat` and vendor GPU counter baselines inside a bounded **250 ms** warm-up window, so the first dashboard reading is a real delta instead of a null first sample that validation would coerce to `INVALID`.

### Status → UI rendering (must be covered by UI tests)

| Status | Render as | Never render as |
|---|---|---|
| `AVAILABLE` | value + unit | — |
| `ESTIMATED` | value + "estimate" badge + documented method note | plain value |
| `PERMISSION_REQUIRED` | locked state + grant button | 0 / hidden |
| `PRIVILEGED` | "requires privileged build" | value |
| `STALE` | last value + "updated Xm ago" | fresh value |
| `INVALID` | "invalid reading" | 0 |
| `UNSUPPORTED` | "not available on this device" | 0, blank cell, or fake chart |

## Metric record requirements

Each metric should include:
- Stable metric ID.
- Numeric value or typed value.
- Unit.
- Observation timestamp and monotonic elapsed time if relevant.
- Source/API identifier.
- Availability status.
- Optional confidence / quality reason.
- Collection duration or interval when relevant.
- Device capability profile ID.

## Permission UX

- Ask only when a feature is enabled by the user and the permission is needed.
- Explain what the permission enables and what data remains local.
- Gracefully handle denial and revocation.
- Do not disguise special access or privileged installation requirements.
- Do not request broad access merely because it might be useful later.
