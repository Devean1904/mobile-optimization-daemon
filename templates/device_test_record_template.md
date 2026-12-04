# Device Test Record

Device slot: Device A / Device B / Device C / EMULATOR (docs/06 §7) — EMULATOR results never satisfy Gate B.

## Device and environment
- Manufacturer/model:
- Android version/build:
- RAM/storage:
- Battery condition/age (if known):
- App version/commit:
- Deployment mode: standard (privileged is design-only, ADR-009)
- Date/time and approximate ambient conditions:
- Relevant settings/connectivity:
- Baseline/intervention arm: baseline / intervention
- Trial number in arm: _n_ of ≥ 5 (ADR-017; fewer = exploratory only)

## Test question
What are we trying to prove? Name the gate (A–F, docs/06 §9) and/or budget (B1–B12, docs/06 §5) this record feeds.

## Protocol
- Baseline duration:
- Intervention:
- Repeat count (must be ≥ 5 per arm for published comparisons):
- Screen state:
- Charging state:
- Connectivity:
- Workload (script name from `benchmark/`):
- Sampling approach:

## Tool commands used
Paste the exact commands from docs/06 §4 that produced each number (script output files are attached/linked):

```
```

## Measurements
- Start/end battery level:
- Drain percentage points/hour (median + min–max across intervals ≥ 2 h, quality OK):
- Missing intervals / quality flags:
- App CPU overhead (command: ):
- App memory PSS foreground / background (command: ):
- Wakeups per hour (command: ):
- Storage writes per hour and DB size growth (command: ):
- Network bytes, own UID (command: ):
- Cold start median of 10 (command: `am start -W`):
- P95 frame duration during scroll (command: ):
- App switch/relaunch latency:
- Thermal status:
- Notifications/alarms regression:

## Budget comparison (docs/06 §5)

| Budget | Limit | Measured | PASS/FAIL |
|---|---|---|---|
| B1 idle CPU | ≤ 1% of one core / 30 min | | |
| B2 wakeups | ≤ 6/hour | | |
| B3 PSS foreground | ≤ 60 MB | | |
| B4 PSS background | ≤ 30 MB | | |
| B5 writes idle | ≤ 30/hour | | |
| B6 DB growth | ≤ 5 MB/30 d | | |
| B7 network | 0 bytes | | |
| B8 cold start | ≤ 1500 ms | | |
| B9 P95 frame | ≤ 40 ms | | |
| B10 crashes | 0 | | |

(Fill only the rows relevant to this record; Gate B needs the full table.)

## Results and uncertainty

Median + range, n, and what cannot be concluded.

## Deviations / confounders

## Conclusion
Observed / inconclusive / regression. Do not claim causation beyond the evidence.
