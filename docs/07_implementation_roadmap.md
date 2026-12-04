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

## Phase 1 — App skeleton and design system

**Tasks**
- Kotlin + Jetpack Compose + Material 3; navigation; theme; dashboard placeholders; accessible states.
- MVVM/repository boundaries; no DI framework unless justified in writing.
- Unit-test infrastructure + static analysis (ktlint/detekt) in CI.
- Local-only dependency audit baseline (ADR-020: no third-party SDKs).

**Exit gate:** app launches, navigates, builds reproducibly in CI, lint clean, tests run.

## Phase 2 — Capability registry and telemetry

**Tasks**
- `MetricSample`, `Capability`, `AvailabilityStatus` (7 values, docs/03), collector interfaces.
- Battery/charging collector, memory collector, thermal collector (API 29+ gated).
- Capability-aware UI with quality labels; `UNSUPPORTED` never rendered as 0 (budget B12).
- Own-process self-metrics hooks for test builds (`TrafficStats`, PSS, `/proc/self/stat` reader).

**Exit gate:** no fake zero readings; missing data explicit; unit tests for validation pass.

## Phase 3 — Local history and drain analysis

**Tasks**
- Room schema from docs/04 §8 at version 1 + migration test scaffolding.
- Batched writes, retention pruning and "Delete all data" (ADR-010).
- Drain-interval algorithm per docs/04 §6.1 with the full edge-case unit-test table.
- Charts: custom Canvas sparklines (ADR-011); overnight summary.

**Exit gate:** drain unit tests pass; charging, gaps, reboots and clock changes handled; retention test proves row deletion; DB growth measured against B6.

## Phase 4 — Adaptive monitoring and low-overhead behavior

**Tasks**
- Visible-dashboard collection lifecycle; event-driven updates; sparse WorkManager checkpoints.
- Threshold state machines from docs/02 §6.1 (hysteresis, cooldown, backoff, safe mode).
- Sampling backoff when idle/hot/low-battery/pressured; no permanent wake lock; no restart loop.
- Build `benchmark/` scripts from docs/06 §4.

**Exit gate:** **Gate B** — budgets B1–B7, B10–B12 measured and recorded (docs/06 §5) on Device A and Device B, n ≥ 5 where applicable.

## Phase 5 — Diagnostics

**Tasks**
- Optional Usage Access flow with plain-language rationale and revocation handling.
- Deterministic rules only (ADR-019); findings with evidence kind, sample IDs, confidence rationale, alternatives.
- Settings deep links from ADR-021, each verified on Device A/B or labeled `UNSUPPORTED`.

**Exit gate:** **Gate C** — labeled test set (docs/06 §6, D1–D10) run with FP target met; false positives documented.

## Phase 6 — Standard optimization policies

**Tasks**
- Profiles (Balanced, Battery Saver Guidance, Overnight Low-Overhead, Old-Phone Responsiveness) with what-changes/trade-offs/rollback text.
- Risk → confirmation mapping (ADR-016), protected categories (ADR-022), safe mode and backoff (ADR-023).
- Action preconditions, consent, audit records, post-check measurement windows.

**Exit gate:** **Gate D** — policy unit tests (allow/deny per category, unknown→DENY, cooldown, backoff) pass; no unsupported cross-app claims.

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

- CI green: `assembleDebug`, `testDebugUnitTest`, `lintDebug`, `ktlintCheck`/`detekt`.
- Small commits with the message prefix `phase-N: ...` (docs/09).
- Update docs/01 §10 traceability matrix if an FR or gate changed.
- Record decisions in docs/08 rather than letting them stay implicit.
