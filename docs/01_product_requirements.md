# 01 — Product Requirements Document (PRD)

## 1. Product summary

Mobile Optimization Daemon is an Android-focused hardware telemetry, battery analytics, resource diagnostics, and safe optimization product. It has a standard application and an optional privileged deployment. Both share domain models and analysis logic but use separate collectors and action adapters.

## 2. Problem

Users—especially users of older or memory-constrained phones—may experience lag, heat, high idle drain, or slow app switching without knowing the cause. Existing system settings provide useful controls but may not give a unified view of telemetry, idle-drain trends, diagnostic evidence, and measured intervention outcomes.

The product must not assume that every background process is wasteful. Cached processes may improve relaunch speed; indiscriminate killing may increase CPU, storage I/O, and reload time.

## 3. Goals

- Provide an easy-to-understand dashboard for metrics actually available on the device.
- Reduce the app's own idle overhead through adaptive, event-driven collection.
- Track screen-off battery-level changes and present uncertainty clearly.
- Identify potential resource pressure using available evidence.
- Offer safe recommendations and supported actions.
- Support a shared architecture with capability separation between standard and privileged deployments.
- Measure before/after outcomes without promising unverified savings.
- Work gracefully when metrics, permissions, or privileged interfaces are unavailable.

## 4. Non-goals

- Guarantee zero battery consumption while installed or backgrounded.
- Guarantee continuous execution under Android background restrictions.
- Kill every cached/background app.
- Claim exact per-app energy attribution without a trustworthy supported source.
- Override Android thermal protections, Doze, security controls, or vendor safety mechanisms.
- Promise a universal percentage of battery savings.
- Offer unrestricted root-shell execution from the UI.
- Support every Android device identically without a validated compatibility matrix.

## 5. Users and use cases

### Persona A — Everyday user
Wants to understand battery drain and receive clear, safe suggestions.

### Persona B — Older-phone user
Wants less lag and better app switching without losing calls, alarms, or important notifications.

### Persona C — Advanced user/tester
Wants detailed telemetry, logs, and reproducible comparisons.

### Persona D — Privileged device integrator
Wants additional metrics/actions on a known compatible device or custom ROM.

## 6. Functional requirements

### FR-01 Capability-aware dashboard
Show battery level, charging state, voltage/temperature where exposed, memory statistics, thermal status, and CPU/GPU metrics only when supported. Each metric must include availability/status metadata.

### FR-02 Metric quality
Represent data as available, estimated, permission-required, privileged, stale, invalid, or unsupported. Do not show unsupported readings as zero.

### FR-03 Adaptive monitoring
Use user-visible active monitoring only when necessary. Prefer event-driven updates and sparse checkpoints. Stop unnecessary polling when UI is not visible and no justified monitoring task is active.

### FR-04 Local history
Store timestamped samples locally. Handle missing intervals, reboots, time changes, and schema migration. Provide retention controls.

### FR-05 Screen-off analysis
Calculate approximate battery percentage-point change per elapsed hour over valid intervals. Exclude or separately label charging intervals. Clearly state that battery percentage is not exact watt-hour measurement.

### FR-06 Diagnostics
Correlate available usage/activity observations with battery and system trends. Separate facts from hypotheses. Include confidence and alternative explanations.

### FR-07 Evidence-based cleanup
Never kill processes blindly. First assess whether there is sustained resource pressure and evidence of a likely cause. In standard mode, provide recommendations and supported settings navigation. In privileged mode, allow only explicit, policy-approved actions supported by the chosen deployment and device.

### FR-08 Safety protections
Protect the foreground user experience and avoid interventions that knowingly disrupt essential communication, alarms, accessibility, device management, or security. Never override thermal protection.

### FR-09 Optimization profiles
Provide profiles such as Balanced, Battery Saver Guidance, Overnight Low-Overhead, and Old-Phone Responsiveness. A profile must document what it changes, permissions required, expected trade-offs, and rollback behavior.

### FR-10 Before/after reports
Compare equivalent intervals, show sample count and data quality, and avoid claiming causation when evidence is insufficient.

### FR-11 Privacy
Keep telemetry local by default. Any export or sharing must be user initiated and explain included data.

### FR-12 Privileged separation
The standard build must compile and operate without root/system-only APIs. Privileged capability code must be isolated and unavailable by default in standard mode.

## 7. Non-functional requirements

- Low CPU and memory overhead, especially when idle.
- No unnecessary permanent wake lock.
- No constant restart watchdog that fights Android process management.
- No network request required for core functionality.
- Safe handling of permission revocation and service failure.
- Clear errors and accessible UI.
- Unit tests for calculations and policy decisions.
- Device tests on Device A (older/low-resource) and Device B (newer) as defined in docs/06 §7 / ADR-015 before release; emulator results never substitute.
- Logging must avoid secrets and sensitive app-usage data.

## 8. Initial acceptance criteria

Numeric targets for criteria 4 and 7 live in docs/06 §5 (budgets B1–B12); gate definitions are docs/06 §9.

1. Missing/unsupported metrics are clearly labeled and do not crash the UI (budget B12 = 0 fake zeros).
2. The standard app works without root.
3. Idle behavior does not depend on a permanent foreground service solely for telemetry.
4. The app's own CPU, memory, wakeups (where measurable), storage writes, and network use are included in testing and within budgets B1–B7.
5. The process-cleanup policy never kills processes merely because they are cached or present in a process list.
6. Every action has a permission check, preconditions, user-facing explanation, and outcome record.
7. Drain reports disclose interval duration, missing samples, charging state, and uncertainty.
8. Privileged integration has a separate threat model and explicit allowlist of operations (documented only this term — ADR-009).
9. Thermal safety mechanisms are not bypassed.
10. No fixed savings claim is made before repeatable physical-device tests with n ≥ 5 baseline and n ≥ 5 intervention runs (ADR-017).

## 9. Success metrics

- App-attributable CPU time and memory footprint while idle.
- Wakeups/alarms and network traffic attributable to the app where observable.
- Storage writes per hour during idle monitoring.
- Telemetry completeness and invalid-sample rate.
- Time to open dashboard and time to switch/relaunch apps in controlled tests.
- Number of false-positive diagnostics in a labeled test set (docs/06 §6: 0 on clean scenarios D2/D3/D4/D6/D9/D10).
- Notification/alarm regression rate.
- Battery-level change across repeated comparable idle intervals.
- Crash/ANR rate and recovery after permission/service failure.

## 10. Requirements traceability matrix

Every FR must map to one roadmap phase, at least one test and one release gate. An FR without a passing test is not done (docs/09 definition of done). Update this table in the same change as any FR edit.

| FR | Requirement (short) | Phase (docs/07) | Primary test (docs/06) | Gate (docs/06 §9) |
|---|---|---|---|---|
| FR-01 | Capability-aware dashboard | Phase 2 | UI: unsupported/stale/permission states; B12 | A |
| FR-02 | Metric quality (no fake zeros) | Phase 2 | Unit: validation; UI: fake-zero assertion | A |
| FR-03 | Adaptive monitoring, idle-first | Phase 4 | Idle-overhead benchmark §4/§5 (B1, B2, B5) | B |
| FR-04 | Local history, retention, migration | Phase 3 | Room/migration/retention tests (ADR-010) | A |
| FR-05 | Screen-off drain analysis | Phase 3 | Drain algorithm unit tests (docs/04 §6.1) | A |
| FR-06 | Evidence-based diagnostics | Phase 5 | Labeled test set §6 (D1–D10) | C |
| FR-07 | Evidence-based cleanup, no blind kills | Phase 6 | Policy unit tests: thresholds, cooldown, spike filter | C, D |
| FR-08 | Safety protections (thermal, alarms, a11y) | Phase 6 | Safety regression suite; ADR-022 category tests | D |
| FR-09 | Optimization profiles with docs/rollback | Phase 6 | Policy tests + profile spec review | D |
| FR-10 | Before/after reports | Phase 7 | Benchmark protocol §2 (n ≥ 5, ADR-017) | B, F |
| FR-11 | Privacy: local-by-default, export consent | Phase 1–3 | Export/deletion tests; dependency audit (ADR-020) | A |
| FR-012 | Privileged separation | Design only (ADR-009) | Dependency isolation check; IPC tests deferred | E (not exercised) |
