# 07 — Implementation Roadmap and Task Breakdown

## Scope commitment (MVP)

The MVP is the **standard, no-root app** through Phase 7. Privileged work (Phase 8) is **design-only this term** (ADR-009) and is not a graded deliverable. MVP module split is fixed by ADR-006 (`:app`, `:core:model`, `:core:domain`, `:data:local`, `:data:android`, plus `:benchmark` from Phase 5).

Definition of MVP: a sideloadable APK that shows capability-aware telemetry, stores local history, computes honest screen-off drain, diagnoses with the labeled test set, offers guided settings/profiles, and ships with a filled-in Gate B budget table measured on Device A and Device B.

## Phase 0 — Decisions, repository and hardware baseline

**Decisions already recorded** (docs/08; do not relitigate):
- ADR-005 platform: minSdk 26 / targetSdk 35 / compileSdk 35, Kotlin 2.x, JDK 17, version catalog.
- ADR-006 MVP modules; ADR-007 package ID `com.pbl.mobileopt`.
- ADR-008 sideload distribution; ADR-009 privileged design-only.
- ADR-010 retention; ADR-011 charts; ADR-012 toolchain; ADR-013 budgets; ADR-014 thresholds.

**Tasks**
- `git init`; add `.gitignore` (Android/Gradle); first commit `phase-0: baseline docs`.
- Record current state of any pre-existing code (if none: state "empty repository").
- Scaffold the Android project with the ADR-006 modules only; `./gradlew assembleDebug` green on API 26 and API 35 emulators.
- Wire CI (`.github/workflows/ci.yml` is provided): assemble + unit tests + lint on every push.
- **Name Device A and Device B** (fill docs/06 §7) — requires physical hardware.
- Record build files, package name, and known issues in this document's Phase 0 log.

**Exit gate:** clean baseline build in CI; ADR-007 package installed on Device A (`adb shell pm list packages`); docs/06 §7 device table has Device A and Device B filled; no undecided item from docs/08 Part 3 blocks Phase 1.

### Phase 0 log

**Recorded:** 2026-12-04 · Windows 11 · local JDK 21 (Oracle 21.0.12), build targets 17 per ADR-005; CI uses Temurin 17.

**Build files created**

| File | Purpose |
|---|---|
| `settings.gradle.kts` | Exactly the five ADR-006 modules (ADR-006 validation) |
| `build.gradle.kts` | Root plugin declarations (`apply false`) |
| `gradle.properties` | JVM args, parallel + build cache, AndroidX |
| `gradle/libs.versions.toml` | Version catalog (ADR-005): AGP 8.7.3, Kotlin 2.0.21, JUnit 4.13.2; Compose BOM 2024.09.03 declared for Phase 1 |
| `gradlew` / `gradlew.bat` / `gradle/wrapper/*` | Gradle 8.9 wrapper |
| `app/` build file, manifest, `MainActivity` | Application module with launcher activity (plain `Activity`; Compose arrives in Phase 1) |
| `core/model`, `core/domain` build files | Pure Kotlin JVM modules; `:core:domain` carries the first unit test |
| `data/local`, `data/android` build files + manifests | Android library modules |

**Package name:** `com.pbl.mobileopt` (ADR-007), versionName `0.1.0` / versionCode 1. Verified with `aapt dump badging` → `package: name='com.pbl.mobileopt' … sdkVersion:'26' targetSdkVersion:'35'`.

**Commands run and actual results (local, Windows):**

| Command | Result |
|---|---|
| `gradlew.bat assembleDebug` | BUILD SUCCESSFUL → `app/build/outputs/apk/debug/app-debug.apk` (794.6 KB) |
| `gradlew.bat test` | BUILD SUCCESSFUL → `:core:domain:test` executed: 1 test, 0 failures, 0 errors |
| `gradlew.bat lintDebug` | BUILD SUCCESSFUL → 0 errors, 17 warnings |

**Lint warnings accepted at Phase 0:** `OldTargetApi` (targetSdk pinned to 35 by ADR-005), `AndroidGradlePluginVersion`/`GradleDependency` (AGP 8.7.3, Kotlin 2.0.21, Compose BOM pinned by ADR-005), `MissingApplicationIcon` (icon belongs to the Phase 1 design system).

**CI change:** the provided workflow ran `./gradlew testDebugUnitTest`, which does not exist in the pure-Kotlin JVM modules (`:core:model`, `:core:domain`) — their tests would silently never run. Changed to `./gradlew test` (umbrella: JVM `test` + Android `testDebugUnitTest`/`testReleaseUnitTest`); docs/09 command table and the continuous-tasks line above were updated to match.

**Known issues / environment notes:**
- SDK warning "SDK XML versions up to 3 … version 4" — installed cmdline-tools older than the installed package metadata; harmless, update when convenient.
- `local.properties` exists locally and is gitignored (docs/09). The audit PDF at the repository root is an untracked submission artifact, not a build input.
- **First CI run observed 2026-12-07:** every earlier run failed before a job started — annotation `Invalid workflow file: .github/workflows/ci.yml#L1 (Line: 11, Col: 9): Unrecognized function: 'hashFiles'` (a job-level `hashFiles()` guard is not valid at job scope). Removed that obsolete guard (the Android project exists since Phase 0), switched the static-analysis step to `./gradlew ktlintCheck detekt`, and tracked `gradlew` as mode `100755` so it is executable on the Linux runner. Run `47732651689` on `52d1a95`: **`build-and-test` passed in 3m58s** — Build debug APK ✓, Unit tests ✓, Lint ✓, Static analysis ✓, Upload reports ✓ (only Node.js 20 / `actions/setup-java@v4` deprecation annotations).

**Emulator validation (ADR-005): ✅ passed 2026-12-04** (WHPX-accelerated, x86_64 `google_apis` images):

| AVD | Boot | `adb install -r` | `pm list packages` | Launch | Crash check (logcat) |
|---|---|---|---|---|---|
| `pbl_api35` (API 35) | snapshot restore | Success | `package:com.pbl.mobileopt` ✓ | `MainActivity` PID 3406 ✓ | no FATAL EXCEPTION in last 400 lines ✓ |
| `pbl_api26` (API 26) | cold boot 105 s | Success | `package:com.pbl.mobileopt` ✓ | `MainActivity` PID 3060 ✓ | no FATAL EXCEPTION in last 400 lines ✓ |

Screenshots captured for both runs (local evidence, labeled `EMULATOR` per docs/06 §2 — never satisfies Gate B).

**Exit-gate status:**
- ✅ Clean baseline build locally; GitHub Actions `build-and-test` green as of 2026-12-07 (run `47732651689`).
- ✅ ADR-007 package validated on API 35 + API 26 emulators (see table above); physical Device A install still required by the gate.
- ❌ docs/06 §7 Device A / Device B rows — requires physical hardware (open task).
- ✅ No undecided docs/08 Part 3 item blocks Phase 1 (Q21 package rename is deferred to before external testing per ADR-007; Q4/Q22 are post-MVP per ADR-009/008).

## Phase 1 — App skeleton and design system

**Tasks**
- Kotlin + Jetpack Compose + Material 3; navigation; theme; dashboard placeholders; accessible states.
- MVVM/repository boundaries; no DI framework unless justified in writing.
- Unit-test infrastructure + static analysis (ktlint/detekt) in CI.
- Local-only dependency audit baseline (ADR-020: no third-party SDKs).

**Exit gate:** app launches, navigates, builds reproducibly in CI, lint clean, tests run.

### Phase 1 log

**Recorded:** 2026-12-04

**Delivered**
- Compose toolchain: Compose BOM 2024.09.03 + Material 3, activity-compose 1.9.3, lifecycle-viewmodel-compose 2.8.7, core-ktx 1.15.0, material-icons-core (ADR-005; all AndroidX).
- `MobileOptTheme`: light/dark color schemes, dynamic color on API 31+, typography scale.
- State-based navigation (`AppNav` + `AppScreen`) over the five docs/02 §3 feature surfaces — no third-party navigation SDK (ADR-020).
- `DashboardScreen` + `DashboardViewModel` (StateFlow MVVM boundary) with placeholder metric cards that render an explicit `NO DATA YET` status, never `0` (budget B12 discipline from day one).
- Accessibility: content descriptions on navigation items and metric cards (value + status announced together).
- Launcher icon: adaptive vector (teal background + energy bolt + monochrome), valid for all minSdk 26+ devices — no PNG fallbacks needed.
- Static analysis in every module: ktlint 12.1.2 (`ktlint_official` style; `.editorconfig` exempts `@Composable` function names) + detekt 1.23.7 (`config/detekt.yml` over defaults: Compose `FunctionNaming`, MagicNumber policy, `LongMethod` 80). CI's conditional ktlint/detekt steps now activate.

**Commands run and actual results:**

| Command | Result |
|---|---|
| `gradlew.bat assembleDebug` | BUILD SUCCESSFUL |
| `gradlew.bat test` | BUILD SUCCESSFUL |
| `gradlew.bat lintDebug` | BUILD SUCCESSFUL — 0 errors |
| `gradlew.bat ktlintCheck` | BUILD SUCCESSFUL |
| `gradlew.bat detekt` | BUILD SUCCESSFUL |

**Dependency audit baseline (ADR-020):** runtime dependencies = `androidx.activity:activity-compose`, `androidx.lifecycle:lifecycle-viewmodel-compose`, `androidx.core:core-ktx`, `androidx.compose.*` via BOM (`ui`, `material3`, `material-icons-core`), plus the four in-repo modules. Test-only: `junit:junit`. Zero third-party SDKs.

**Accepted lint warnings:** "newer version available" notices and `OldTargetApi` — all versions are pinned by ADR-005. Icon-related warnings resolved (monochrome tag, `mipmap-anydpi` folder).

**Known limitations:** dashboard cards are placeholders until Phase 2 collectors; icons restricted to `material-icons-core` to keep the APK lean (extended icons would need an ADR); dark theme uses a fixed dark palette rather than a separate dynamic-dark scheme on API 31+.

## Phase 2 — Capability registry and telemetry

**Tasks**
- `MetricSample`, `Capability`, `AvailabilityStatus` (7 values, docs/03), collector interfaces.
- Battery/charging collector, memory collector, thermal collector (API 29+ gated).
- Capability-aware UI with quality labels; `UNSUPPORTED` never rendered as 0 (budget B12).
- Own-process self-metrics hooks for test builds (`TrafficStats`, PSS, `/proc/self/stat` reader).

**Exit gate:** no fake zero readings; missing data explicit; unit tests for validation pass.

### Phase 2 log

**Delivered:** `:core:model` (`AvailabilityStatus`, `MetricIds`, `MetricSample`, `Capability`, `TelemetryCollector`), `:core:domain` (`MetricValidator`, `FreshnessPolicy`, `CapabilityRegistry` + unit tests), `:data:android` (`BatteryTelemetryCollector`, `MemoryTelemetryCollector`, `ThermalTelemetryCollector`, `CpuGpuCapabilityCollector`, `SelfMetricsReader` + parser unit tests), `:app` (`DashboardViewModel` + `DashboardScreen` + B12 unit test).

## Phase 3 — Local history and drain analysis

**Tasks**
- Room schema from docs/04 §8 at version 1 + migration test scaffolding.
- Batched writes, retention pruning and "Delete all data" (ADR-010).
- Drain-interval algorithm per docs/04 §6.1 with the full edge-case unit-test table.
- Charts: custom Canvas sparklines (ADR-011); overnight summary.

**Exit gate:** drain unit tests pass; charging, gaps, reboots and clock changes handled; retention test proves row deletion; DB growth measured against B6.

### Phase 3 log

**Delivered:** `:core:model` (`IntervalQuality`, `DrainInterval`, `DrainSummary`), `:core:domain` (`DrainAnalyzer` implementing docs/04 §6.1 + `DrainAnalyzerTest` covering all 10 edge cases), `:data:local` (`MobileOptDatabaseHelper` with exact docs/04 §8 SQLite v1 DDL + WAL, `BatchedSampleBuffer`, `LocalTelemetryStore` with chunked retention pruning, `deleteAllData()`, and export preview), `:app` (`SparklineChart` Compose Canvas + `BatteryScreen`/`BatteryViewModel`, `android:allowBackup="false"`).

## Phase 4 — Adaptive monitoring and low-overhead behavior

**Tasks**
- Visible-dashboard collection lifecycle; event-driven updates; sparse WorkManager checkpoints.
- Threshold state machines from docs/02 §6.1 (hysteresis, cooldown, backoff, safe mode).
- Sampling backoff when idle/hot/low-battery/pressured; no permanent wake lock; no restart loop.
- Build `benchmark/` scripts from docs/06 §4.

**Exit gate:** **Gate B** — budgets B1–B7, B10–B12 measured and recorded (docs/06 §5) on Device A and Device B, n ≥ 5 where applicable.

### Phase 4 log

**Delivered:** `:core:domain` (`AnalysisThresholds`, `MemoryPressureStateMachine`, `ThermalStressStateMachine`, `RetryBackoffController`, `AdaptiveSamplingPolicy` + unit tests), `:data:android` (`CheckpointJobService` via `JobScheduler`), `benchmark/run_gate_b.ps1`, `benchmark/run_gate_b.sh`, `benchmark/README.md`.
**Pending:** Physical-device Gate B runs on Device A and Device B (requires hardware per ADR-015/017).

**2026-12-07 — real-time dashboard refresh and real CPU/GPU readings (FR-01, FR-03):**
- `DashboardScreen` now auto-refreshes every 2 s while the lifecycle is `STARTED` (`repeatOnLifecycle` loop) and stops when the UI is hidden; the manual Refresh button was removed. Cadence is recorded in docs/03 "Foreground refresh cadence" and stays inside the 5 s CPU/GPU freshness window.
- `CpuGpuCapabilityCollector` publishes real values instead of "unavailable": `/proc/stat` busy/idle delta with a bounded 250 ms first-sample warm-up, a `/proc/loadavg` proxy when `/proc/stat` is restricted by SELinux, and best-effort vendor GPU sysfs (Adreno `gpubusy` delta, devfreq clock ratio). With no exposed source the sample is `UNSUPPORTED` with `value = null` — never 0, and never an `ESTIMATED` sample with a null value that validation would coerce to `INVALID` (budget B12).
- `:data:android` declares `kotlinx-coroutines-core:1.7.3` explicitly (already on the app runtime classpath via AndroidX/Compose; matches the resolved version) for the bounded warm-up `delay()`.
- Estimation quality notes are now rendered for `ESTIMATED` cards as well as `UNSUPPORTED`, so every estimate discloses its method (docs/03 status → UI).
- Local command results (verbatim): `gradlew.bat assembleDebug` → `BUILD SUCCESSFUL in 3s` (97 actionable tasks); `gradlew.bat test` → `BUILD SUCCESSFUL in 3s` (127 actionable tasks; `ProcStatParserTest` 11/11, `DashboardViewModelTest` 2/2, 0 failures across all modules); `gradlew.bat lintDebug` → `BUILD SUCCESSFUL in 8s` (110 actionable tasks); `gradlew.bat ktlintCheck detekt --rerun-tasks` → `BUILD SUCCESSFUL in 5s`.
- **Pending:** live readings on Device A (Samsung S20 FE 5G) — no adb device was attached when this change was made, so on-device CPU/GPU values are not yet evidenced; Gate B and Phase 7 physical rows still require hardware (ADR-017).

## Phase 5 — Diagnostics

**Tasks**
- Optional Usage Access flow with plain-language rationale and revocation handling.
- Deterministic rules only (ADR-019); findings with evidence kind, sample IDs, confidence rationale, alternatives.
- Settings deep links from ADR-021, each verified on Device A/B or labeled `UNSUPPORTED`.

**Exit gate:** **Gate C** — labeled test set (docs/06 §6, D1–D10) run with FP target met; false positives documented.

### Phase 5 log

**Delivered:** `:core:model` (`EvidenceKind`, `DiagnosticFinding`, `UsageSummaryEntry`), `:core:domain` (`DiagnosticEngine` + `DiagnosticEngineTest` covering D1–D10), `:data:android` (`UsageAccessHelper`, `SettingsDeepLinkAdapter` for ADR-021), `:app` (`DiagnosticsViewModel` + `DiagnosticsScreen`).

## Phase 6 — Standard optimization policies

**Tasks**
- Profiles (Balanced, Battery Saver Guidance, Overnight Low-Overhead, Old-Phone Responsiveness) with what-changes/trade-offs/rollback text.
- Risk → confirmation mapping (ADR-016), protected categories (ADR-022), safe mode and backoff (ADR-023).
- Action preconditions, consent, audit records, post-check measurement windows.

**Exit gate:** **Gate D** — policy unit tests (allow/deny per category, unknown→DENY, cooldown, backoff) pass; no unsupported cross-app claims.

### Phase 6 log

**Delivered:** `:core:model` (`OptimizationModels.kt`), `:core:domain` (`OptimizationPolicy`, `OptimizationProfiles` + `OptimizationPolicyTest` covering ADR-016/022/023), `:app` (`OptimizationViewModel`/`OptimizationScreen`, `SettingsViewModel`/`SettingsScreen` with Safe Mode, retention selector, export preview, and Delete All Data).

## Phase 7 — Physical validation and MVP acceptance

**Tasks**
- Full benchmark protocol (docs/06 §2), ≥ 5 baseline + ≥ 5 intervention runs (ADR-017).
- Responsiveness numbers from ADR-018 on Device A.
- Safety regression suite (calls, alarms, notifications, accessibility).
- Fill every Gate A–D evidence column; write the limitations section honestly.

**Exit gate:** Gates A–D passed with evidence; **Gate F** device records complete; release notes state "privileged: design only, not implemented".

## Phase 8 — Privileged proof of concept (OUT OF SCOPE this term)

Recorded for a future term only (ADR-009). Requirements remain in docs/02 §8, docs/03, docs/05 §4. If ever executed: choose exact device/build/deployment first, threat model before code, read-only metrics before any action, Gate E review. Do not start this phase without a new ADR superseding ADR-009 and a named reviewer (docs/08 Q20).

## Phase 9 — Release and maintenance

- Versioning, changelog, sideload install/uninstall instructions (ADR-008).
- Privacy disclosure, permission rationale, data-safety statement (docs/05 §7).
- Compatibility table built from docs/06 §7 device records and per-device capability snapshots.
- Known limitations and recovery procedure (Safe mode).
- Regression suite for OS updates; remove untested claims.

## Suggested first backlog

1. `git init` + `.gitignore` + first commit of this pack.
2. Scaffold ADR-006 modules; `assembleDebug` green in CI.
3. Metric/capability models (`:core:model`) + status enum tests.
4. Battery collector → memory collector → thermal collector with fallback.
5. Capability-aware dashboard (quality labels, no fake zeros).
6. Room schema (docs/04 §8) + batched writes + retention.
7. Drain algorithm + full edge-case unit tests.
8. Adaptive collection lifecycle + threshold state machines.
9. `benchmark/` scripts (docs/06 §4) + Gate B dry run.
10. Self-overhead instrumentation (B1–B7 hooks).
11. Optional Usage Access + labeled test set run.
12. Standard-mode profiles + policy tests.
13. Physical validation (Gate B/C/D evidence).
14. Release packaging, sideload docs, limitations.

## Continuous tasks (every phase)

- CI green: `assembleDebug`, `test`, `lintDebug`, `ktlintCheck`/`detekt`.
- Small commits with the message prefix `phase-N: ...` (docs/09).
- Update docs/01 §10 traceability matrix if an FR or gate changed.
- Record decisions in docs/08 rather than letting them stay implicit.
