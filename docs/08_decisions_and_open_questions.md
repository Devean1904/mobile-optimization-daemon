# 08 — Architecture Decisions and Open Questions

Decisions are recorded as ADRs using `templates/decision_record_template.md`. **Recorded decisions are binding for all prompts and implementation work.** A later decision supersedes an earlier one only by adding a new ADR that sets the old one to *Superseded*.

## Part 1 — Decisions already made

### ADR-001 — Shared core, separate adapters

**Status:** Accepted
**Decision:** Use shared domain models and policy logic with independent standard and privileged collectors/action executors.
**Reason:** Prevent root/system-only dependencies from leaking into the standard app.
**Consequences:** More interface design, but better testability and safer fallbacks.

### ADR-002 — No blind process killing

**Status:** Accepted
**Decision:** A process is not a cleanup target solely because it exists, is cached, or uses memory.
**Reason:** Killing cached apps can cause reloads and additional CPU/I/O; process state alone does not prove battery waste.
**Consequences:** The app may recommend instead of automatically acting when evidence or capability is insufficient.

### ADR-003 — Adaptive/event-driven monitoring

**Status:** Accepted
**Decision:** No continuous polling by default when idle; use supported events, visible-session sampling, and sparse deferred checkpoints.
**Reason:** Monitoring must not undermine battery life.
**Consequences:** Some intervals will have missing data; the UI must communicate this honestly.

### ADR-004 — Privileged actions are allowlisted

**Status:** Accepted
**Decision:** Privileged service exposes narrow typed operations, not an arbitrary shell executor.
**Reason:** Minimize damage from bugs or compromised callers.
**Consequences:** Every new privileged operation requires a documented use case, capability check, security review and test.

## Part 2 — Resolved Phase 0 decisions (formerly open questions)

### ADR-005 — Platform baseline

**Status:** Accepted
**Decision:**
- `minSdk = 26` (Android 8.0), `targetSdk = 35`, `compileSdk = 35`.
- Kotlin 2.x, Jetpack Compose BOM, Material 3, JDK 17, Gradle Kotlin DSL with a version catalog (`gradle/libs.versions.toml`).
**Reason:** Android 8.0 still covers the older phones this product targets while supporting modern coroutines/Room/WorkManager; targetSdk 35 satisfies current app-store requirements and modern background-execution and permission behavior. Thermal status APIs (API 29) and newer signals degrade through the capability registry instead of raising minSdk.
**Consequences:** Devices below Android 8.0 are explicitly unsupported and must appear as such in the compatibility table. OS-level API checks (`SDK_INT`, `PowerManager.isThermalStatusAvailable`) are mandatory for API 29+ features.
**Validation:** `assembleDebug` on minSdk emulator (API 26) and targetSdk emulator (API 35).

### ADR-006 — MVP module scope (scope cut)

**Status:** Accepted
**Decision:** Ship the MVP with five modules only:
`:app` (UI + features merged), `:core:model`, `:core:domain`, `:data:local`, `:data:android`. Add `:benchmark` in Phase 5. Defer all `:feature:*` splits and every `:privileged:*` module until after MVP acceptance (Phase 7+).
**Reason:** The full 13-module split in docs/02 §3 costs build time and boilerplate before any feature exists. Boundaries are preserved by package structure inside the five modules, so a later split is mechanical.
**Consequences:** docs/02 §3 module list is aspirational, not MVP. Feature-module extraction requires its own ADR.
**Validation:** `settings.gradle.kts` contains exactly the approved modules.

### ADR-007 — Package ID

**Status:** Accepted (provisional)
**Decision:** Application ID `com.pbl.mobileopt` for development; must be replaced with the team's real reverse-domain before any public distribution, recorded in `local.properties`/`BuildConfig` and confirmed here.
**Reason:** A stable placeholder unblocks manifest, adb and CI commands now.
**Consequences:** Renaming later touches manifest, WorkManager authority, backup rules and adb scripts; do it before external testing.
**Validation:** `adb shell pm list packages | findstr mobileopt` matches the configured ID.

### ADR-008 — Distribution path

**Status:** Accepted
**Decision:** Academic term = sideload/APK artifact (GitHub Releases or course submission). Google Play is explicitly deferred until after MVP validation and a dedicated policy review.
**Reason:** Play scrutinizes optimizer, background-execution and Usage Access apps; a policy rejection mid-term would consume time without teaching anything. Sideload keeps privacy claims trivially true.
**Consequences:** No Play-specific signing/enrollment this term; sideload install instructions become a Phase 9 deliverable.
**Validation:** Phase 9 includes a working sideload install/uninstall document.

### ADR-009 — Privileged mode is design-only this term

**Status:** Accepted
**Decision:** No privileged/root code is written this term. Privileged requirements stay documented (docs/02 §8, docs/03, docs/05 §4, docs/07 Phase 8) as a design deliverable. The standard build must compile with zero privileged classes. Packaging (former Q5): **one standard APK**, no product flavors, no companion service this term; if privileged work ever happens it ships as a separate APK plus an authenticated companion, never a flavor of the MVP.
**Reason:** No confirmed rooted test device, deployment mechanism, or SELinux work exists; an untestable privileged prototype would be unverifiable and risky.
**Consequences:** Phase 8 is out of scope for grading this term. Gate E is documented but not exercised; the release notes must say "privileged mode: design only, not implemented".
**Validation:** A dependency check proves no `:privileged:*` module or root-only library exists in the MVP build.

### ADR-010 — Retention defaults

**Status:** Accepted
**Decision:**
- Raw `metric_sample` rows: **30 days** (user-selectable: 7 / 30 / 90).
- Hourly rollups: 90 days.
- Daily aggregates: 365 days.
- `drain_interval`, `diagnostic_finding`, `action_record`: 365 days.
- A "Delete all data" control in Settings empties every table immediately.
- Database size budget: **≤ 5 MB per 30 days** at default settings.
**Reason:** Old phones have little free storage; unbounded telemetry would harm the exact devices we target.
**Consequences:** Long-term trends are limited to daily aggregates; retention tests must verify pruning actually deletes rows.
**Validation:** Unit/Room test that inserts 30 days of synthetic samples, runs `RetentionManager`, and asserts row counts and file size.

### ADR-011 — Charting: custom Canvas sparklines

**Status:** Accepted
**Decision:** MVP charts are hand-rolled Compose `Canvas` sparklines/line charts. No third-party charting dependency unless a future ADR justifies one.
**Reason:** Three chart shapes are needed (level over time, pp/hour bars, memory/thermal line). A library adds method count, recomposition risk and startup cost on low-end devices for no MVP benefit.
**Consequences:** Axes, legends and gestures are limited; reevaluate only if requirements demand zoom/pan/tooltips.
**Validation:** Dashboard P95 frame time ≤ 40 ms on Device A (docs/06 §5).

### ADR-012 — Measurement toolchain

**Status:** Accepted
**Decision:** Every Gate B number comes from the toolchain in docs/06 §4: adb `dumpsys`/`am`, `/proc/self/stat`, `TrafficStats` (own UID), Perfetto where available, Battery Historian for full runs. Scripts live in `benchmark/` and are run identically for baseline and intervention.
**Reason:** "Measured" claims need a repeatable, scripted method, not manual observation.
**Consequences:** A host machine with adb is a hard test requirement; scripts become part of the release evidence.
**Validation:** `benchmark/` scripts reproduce the docs/06 §5 table on Device A.

### ADR-013 — Provisional numeric budgets

**Status:** Accepted (provisional until Gate B)
**Decision:** The budgets in docs/06 §5 are the engineering targets for Phase 4–7 work. They may be revised only by a new ADR after device measurement, never silently.
**Reason:** Docs previously had no numbers, making Gate B unfalsifiable.
**Consequences:** Exceeding a budget is a defect, not a judgment call; phase exit requires recorded actuals.
**Validation:** Gate B table filled with measured values from Device A and Device B.

### ADR-014 — Default analysis thresholds, hysteresis and cooldowns

**Status:** Accepted (provisional until Phase 7)
**Decision:** The thresholds in docs/02 §6.1 (pressure entry/exit, minimum observation windows, drain-abnormality cut-offs, intervention cooldowns, retry backoff) are the defaults for the evidence engine.
**Reason:** "Sustained pressure" and "back off" were prose-only and untestable.
**Consequences:** Threshold tests are unit-testable constants; tuning requires an ADR update.
**Validation:** Unit tests in docs/06 §1 assert entry, exit and cooldown behavior against these exact numbers.

### ADR-015 — Test device matrix

**Status:** Accepted
**Decision:**
- **Device A (required):** a phone the team physically owns with **2–4 GB RAM, Android 8–11** (the old-phone target).
- **Device B (required):** any phone the team owns with **Android 12+**.
- **Device C (optional):** a different OEM/SoC for compatibility diversity.
Exact manufacturer/model fields are recorded in the device table in docs/06 §7 and in every `templates/device_test_record_template.md`.
**Reason:** "Old phone" and "new phone" must be real hardware, not emulators; emulator numbers are labeled EMULATOR and never used for Gate B claims.
**Consequences:** Phase 0 cannot exit until at least Device A and Device B are named.
**Validation:** docs/06 §7 device table fully populated.

### ADR-016 — Confirmation UX per risk level

**Status:** Accepted
**Decision:**
- `LOW`: enabled by a settings toggle with a plain-language explanation; logged.
- `MEDIUM`: one-tap confirmation dialog showing action, reason, evidence and reversibility.
- `HIGH`: typed confirmation (user types the action word) + 15-minute cooldown + explicit rollback path.
- Any action with unknown risk is treated as HIGH.
**Reason:** docs/08 previously asked "what confirmation per risk level" without an answer; fail-safe treatment of unknowns prevents lazy defaults.
**Consequences:** Policy unit tests cover the mapping risk level → required confirmation.
**Validation:** Unit tests for allow/deny at each risk level, including unknown-risk fallback.

### ADR-017 — Benchmark trial counts

**Status:** Accepted
**Decision:** Every before/after claim requires **≥ 5 baseline and ≥ 5 intervention runs** of the same protocol, reported as median with min–max range. Fewer runs may be recorded as *exploratory* only.
**Reason:** Single runs are noise; the old "several times" wording was ambiguous.
**Consequences:** More device-lab time; automated scripts from ADR-012 make this cheap.
**Validation:** Device test records show n ≥ 5 per arm for any published comparison.

### ADR-018 — "Old-phone responsiveness" benchmark definition

**Status:** Accepted
**Decision:** Responsiveness is measured by three numbers on Device A:
1. Cold-start time: median of 10 `am start -W` runs (`TotalTime`), budget ≤ 1500 ms.
2. Warm app-switch/relaunch of a fixed 5-app scripted workload, median of 5 runs.
3. Dashboard P95 frame duration during scripted scroll, budget ≤ 40 ms.
**Reason:** Q11 was undefined; a claim without a defined workload is not testable.
**Consequences:** The scripted workload is checked into `benchmark/` so runs are comparable.
**Validation:** `benchmark/` records all three numbers for baseline and intervention arms.

### ADR-019 — Deterministic rules only for diagnostics

**Status:** Accepted
**Decision:** MVP diagnostics use explicit, unit-tested rules (thresholds + hysteresis from docs/02 §6.1). No ML/anomaly-detection models.
**Reason:** No labeled dataset exists yet; an opaque model would violate the "confidence must be explainable" rule.
**Consequences:** False-positive tuning is done by editing documented rules.
**Validation:** Labeled test set in docs/06 §6 passes with the FP target.

### ADR-020 — No third-party SDKs in the MVP

**Status:** Accepted
**Decision:** MVP ships with no analytics, crash-reporting, advertising or tracking SDKs. Only first-party code plus AndroidX/Compose libraries. Any addition requires an ADR with a privacy review.
**Reason:** Keeps "telemetry stays local" and the data-safety statement trivially true, and removes a whole class of review risk (docs/05 §7).
**Consequences:** Crash data is collected only via local logs the user can export.
**Validation:** Dependency report shows only AndroidX/Compose/Kotlin/Room/WorkManager entries.

### ADR-021 — Standard-mode guided settings set (answers Q8)

**Status:** Accepted
**Decision:** The standard app deep-links exactly these settings, each with an explanation and a "what changes / how to undo" note:
1. Battery Saver / percentage-on toggle (`Settings.ACTION_BATTERY_SAVER_SETTINGS`).
2. Per-app battery settings (`Settings.ACTION_APPLICATION_DETAILS_SETTINGS` for the chosen package).
3. Adaptive Battery / app standby buckets where the OEM exposes them.
4. Background restriction dialog for the selected app (`Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` only with an explicit user-initiated need).
5. Data saver (`Settings.ACTION_DATA_USAGE_SETTINGS`).
Anything else (developer options, OEM-specific screens) requires an ADR and a verified intent on Device A/B.
**Reason:** Q8 was open; an unverified intent list produces broken links on some OEMs.
**Consequences:** Each link has an instrumentation test or a manual verification entry per device.
**Validation:** UI test that each button resolves to an intent on Device A and Device B, or is hidden with an `UNSUPPORTED` label.

### ADR-022 — Protected categories (answers Q13)

**Status:** Accepted
**Decision:** The following are never candidates for termination, restriction or "optimization", in any deployment:
- The foreground app and anything the user is actively interacting with.
- Phone/dialer, SMS/MMS, emergency/medical, alarm/clock, calendar reminders.
- Accessibility services, input method engines, launcher, live wallpaper.
- Device admin/MDM, VPN, corporate/profile apps, security/anti-theft apps.
- Navigation/riding apps, active media playback, screen recording, tethering/hotspot.
- Any app holding an active call, foreground service with user-visible notification, or scheduled alarm within 15 minutes.
- **Unknown classification → treated as protected (fail safe, do not act).**
**Reason:** Q13 was open; docs/02 §6 requires protected categories but never listed them. Uncertainty must fail safe.
**Consequences:** Standard mode never acts on other apps at all (ADR-009); this list gates privileged mode and also gates which recommendations we make.
**Validation:** Policy unit tests enumerate every category above and assert DENY, plus one unknown-category test asserting DENY.

### ADR-023 — Failure fallback and safe mode (answers Q15)

**Status:** Accepted
**Decision:**
- If an action fails validation or the capability disappears → abort, record `UNSUPPORTED`/`DENIED`, no retry storm.
- If an action succeeds but post-check shows no improvement (or a regression) after one evaluation window → automatic interventions are **suspended** ("Safe mode"), the last action is rolled back when `reversible`, and a notification explains how to re-enable.
- Safe mode can also be triggered manually from Settings at any time.
- Retry backoff for transient service errors: 1 min → 5 min → 15 min → suspend (3 failures).
**Reason:** Q15 was open; "what happens when it goes wrong" must be designed before, not during, an incident.
**Consequences:** `ActionRecord` must store pre/post measurements for the evaluation window; the Safe-mode state is persisted, not in-memory.
**Validation:** Unit tests for backoff sequence, rollback invocation, and safe-mode entry after a failed improvement check.

## Part 3 — Questions that remain open

Only genuinely unresolved items remain. Everything else moved to Part 2.

| # | Question | Owner | Blocking? | Needed by |
|---|---|---|---|---|
| Q3 | Exact manufacturer/model of Device A and Device B | Team (needs physical hardware) | Yes — blocks Phase 0 exit and all Gate B work | Phase 0 |
| Q4 | Privileged target device/build/deployment method | Team | No — privileged work is design-only (ADR-009) | Post-MVP |
| Q20 | Named reviewer for privileged/security design | Team + faculty | No this term | Before any privileged work |
| Q21 | Final reverse-domain package ID for distribution | Team | No — `com.pbl.mobileopt` is a provisional placeholder (ADR-007) | Before external testing |
| Q22 | Play Store policy review, if store distribution is ever desired | Team | No — deferred (ADR-008) | Post-MVP |

## Part 4 — Questions answered by this document (for history)

The following originally open questions are now answered by ADRs:
Q1→005, Q2→008, Q5→006+009, Q6→006 (battery/memory/thermal first), Q7→006 (GPU out of MVP), Q8→021, Q9→010, Q10→010, Q11→018, Q12→009 (deferred), Q13→022, Q14→016, Q15→023, Q16→013, Q17→017, Q18→ADR-015 + docs/06 §7 (Device A/B/C + API 26/35 emulators), Q19→docs/06 §5 (budgets) + docs/06 §6 (labeled test set).
