# 02 — System Architecture

## 1. Architectural rule

One shared domain core; separate standard and privileged adapters. Never make the standard application depend on root-only commands or vendor-specific sysfs nodes.

## 2. Logical layers

1. **UI layer:** Jetpack Compose + Material 3, dashboard, charts, alerts, profile controls, explanations.
2. **Presentation layer:** ViewModels, UI state, permission state, capability presentation.
3. **Domain layer:** metric models, calculations, rules, confidence scoring, policy evaluation, profile definitions.
4. **Repository layer:** local history, preferences, retention, migrations, report generation.
5. **Telemetry adapters:** standard Android collectors and optional privileged collectors.
6. **Action adapters:** guided settings / supported Android actions in standard mode; explicitly authorized device-specific operations in privileged mode.
7. **Validation and audit:** input validation, action preconditions, result logging, rollback tracking, test hooks.

## 3. Suggested modules

**MVP scope (ADR-006, binding):**

| Module | Contents |
|---|---|
| `:app` | UI, navigation, ViewModels, all feature packages (`feature.dashboard`, `feature.battery`, `feature.diagnostics`, `feature.optimization`, `feature.settings`) as internal packages |
| `:core:model` | `MetricSample`, `Capability`, `DrainInterval`, action/findings models, `AvailabilityStatus` |
| `:core:domain` | Calculations, thresholds, policy evaluation, confidence rules — no Android framework dependency |
| `:data:local` | Room entities/DAO/migrations/retention, schema from docs/04 §8 |
| `:data:android` | Standard framework collectors + settings-intent adapters |
| `:benchmark` | Added in Phase 5 only: scripts and measurement helpers from docs/06 §4 |

**Post-MVP (aspirational, requires an ADR to activate):** `:core:telemetry-api`, per-feature `:feature:*` splits, `:privileged:api`, `:privileged:adapter-deviceX`.

Package boundaries inside `:app` and `:data:android` must follow the layer order in §2 so a later module split is mechanical. Package name root: `com.pbl.mobileopt` (ADR-007).

## 4. Data flow

Collector → validate units/ranges/timestamp → attach provenance and availability → repository → analysis engine → diagnostic evidence → policy evaluation → user approval/authorization → action adapter → verify result → audit record.

The analysis engine must not execute shell commands or make privileged changes directly.

## 5. Monitoring lifecycle

- **UI visible:** collect the metrics needed for the visible screen at a bounded rate.
- **UI hidden, no active task:** stop UI-only collection; persist any pending sample; release resources.
- **Screen-off/idle:** use supported events and sparse checkpoints; do not promise exact or continuous sampling.
- **User explicitly starts a diagnostic session:** show a clear ongoing status if a foreground service is genuinely required; bound duration and sampling; provide a stop control.
- **Battery low / thermal stress / system pressure:** reduce optional collection and disable nonessential analytics.
- **Process death/reboot:** recover from persisted data; represent missing intervals honestly.

## 6. Evidence-based cleanup decision pipeline

1. Detect sustained resource pressure using supported metrics.
2. Confirm the signal over multiple observations or a trustworthy event; ignore brief spikes.
3. Identify candidate causes using only accessible evidence.
4. Estimate confidence and record alternative explanations.
5. Determine which interventions are actually available in the current deployment.
6. Apply a safety policy and protected-app exclusions.
7. Explain expected effects and trade-offs.
8. Require user approval unless the action is explicitly pre-authorized and low risk.
9. Execute through a narrow action interface.
10. Verify outcome, log result, and back off if ineffective or harmful.

**Prohibited default behavior:** kill every cached process, kill apps solely because they use RAM, continuously force-stop/restart apps, or repeatedly restart the daemon to evade Android restrictions.

### 6.1 Default thresholds, hysteresis and cooldowns (ADR-014, provisional)

All values are constants in `:core:domain`, unit-tested, and re-tuned only via a new ADR after Phase 7 measurement. "Standard mode" means the signal must be observable with public APIs; if it is not, the state machine stays in `UNSUPPORTED` rather than guessing.

| State / rule | Enter when | Exit when | Observations | Notes |
|---|---|---|---|---|
| Memory pressure | `availableMem / totalMem < 0.20` | `> 0.25` sustained | ≥ 3 samples ≥ 90 s apart, sustained ≥ 5 min | Signal: `ActivityManager.MemoryInfo`; hysteresis band 20→25% |
| Thermal stress | `PowerManager` thermal status ≥ `MODERATE` | status `NONE` for ≥ 3 min | sustained ≥ 3 min | API 29+; never suggest overriding protection |
| Abnormal idle drain | ≥ **4.0 pp/hour** over an interval ≥ 2 h with ≥ 3 samples, screen-off, non-charging, quality `OK` | < **3.0 pp/hour** over a comparable interval | interval ≥ 2 h | Coarse gauge: report as estimate with `n` and range |
| Sustained system CPU load (optional) | system-wide load ≥ 0.85 for ≥ 5 min | < 0.70 for ≥ 5 min | ≥ 3 samples ≥ 60 s apart | Only if `/proc/stat` is readable; else `UNSUPPORTED`. Per-app CPU is not available in standard mode |
| Per-app sustained CPU | — | — | — | **Not available in standard mode** → capability `PRIVILEGED`/`UNSUPPORTED` |
| Spike filter | any signal | — | — | A single observation never enters any state |
| Intervention cooldown | — | — | — | ≥ 15 min between identical action IDs; ≤ 3 interventions per action per hour; ≤ 1 automatic action per pressure episode |
| Retry backoff on transient failure | — | — | — | 1 min → 5 min → 15 min → suspend (ADR-023) |
| Safe mode | action succeeded but no improvement in one evaluation window, or any regression | user re-enables manually | — | Persisted state; rolls back reversible actions (ADR-023) |

Evidence rules attached to these states:
- Entering a state produces a `DiagnosticFinding` with `evidenceKind`, sample IDs and alternatives — never an automatic action in standard mode.
- Protected categories (ADR-022) are always `DENY`, including unknown classification.
- If the optimizer's own workload is the source, reduce the optimizer first.

## 7. Standard deployment

Use public Android APIs and documented permissions. Examples include BatteryManager, PowerManager, ActivityManager memory information, thermal APIs where available, UsageStatsManager with user-granted Usage Access, WorkManager for deferrable work, and Room for local storage. API availability and behavior depend on Android version and OEM.

Standard mode should offer:
- Dashboard and local trends.
- Supported battery and thermal information.
- Memory pressure information available to the app.
- Optional usage history with explicit access.
- Guided links to system settings.
- Recommendations and measurement reports.
- Optimization of the app's own workload.

Standard mode must not claim it can arbitrarily kill other apps or modify kernel controls.

## 8. Privileged deployment

Before implementation, choose the target device/build and deployment model:
- manufacturer/system-image integration, or
- a rooted/custom-ROM environment with a defined service mechanism.

Use only interfaces verified on that target. Root alone does not guarantee access to every metric or control. SELinux, Android framework rules, kernel configuration, vendor HALs, and device updates can limit access.

Privileged service requirements:
- Narrow IPC API with explicit operation IDs.
- Caller authentication/authorization.
- Strict input validation.
- Allowlisted operations; no arbitrary shell string.
- Least privilege and documented SELinux requirements.
- Rate limits, timeout, cancellation and crash handling.
- Audit records without sensitive payloads.
- Safe default on failure and a documented rollback route.
- Independent security testing.

## 9. Dependency direction

UI → domain interfaces → repositories/adapters.  
Privileged adapter implements the same collector/action interfaces as standard adapters.  
Domain logic must not import privileged implementation classes.

## 10. Observability

Every sample/action should have a timestamp, source, quality status, and optional diagnostic correlation ID. Keep diagnostic logs local, bounded, and redact package/user details unless needed and explicitly permitted.
