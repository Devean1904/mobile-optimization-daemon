# 06 — Testing and Benchmark Plan

Numeric budgets and thresholds referenced here are recorded in docs/08 (ADR-012, ADR-013, ADR-015, ADR-017) and must not be changed silently.

## 1. Test layers

### Unit tests
- Drain-rate math, elapsed-time handling and charging interval treatment (algorithm: docs/04 §6.1).
- Metric validation: null, zero, negative, out-of-range, NaN/infinity, stale timestamp.
- Capability status and fallback logic.
- Diagnostic confidence and evidence thresholds, including entry/exit hysteresis and cooldowns from docs/02 §6.1.
- Optimization policy allow/deny decisions, protected categories (ADR-022) and risk→confirmation mapping (ADR-016).
- Sampling backoff and retry/circuit-breaker logic, including the 1→5→15 min suspend sequence (ADR-023).

### Integration tests
- Room writes, queries, migrations, retention pruning (ADR-010) and export/deletion.
- Permission grant/denial/revocation.
- Process death and application restart.
- WorkManager scheduling constraints and deferred execution.
- Standard collectors on supported Android API levels (26, 35 at minimum).
- Privileged IPC authorization and rejection of malformed requests (design-only until ADR-009 is superseded).

### UI tests
- Unsupported metrics do not appear as misleading zero values.
- Loading, stale, permission-required, error and empty states are understandable.
- Every settings deep link resolves or is labeled `UNSUPPORTED` on Device A/B (ADR-021).
- Accessibility font scaling and low-end performance.
- User can stop a diagnostic session, enter/exit Safe mode and revoke optional features.

### Physical-device tests
See the device table in §7. Record Android version, build fingerprint (internal testing only), RAM, storage condition, battery age when known, and power settings for every run.

## 2. Benchmark protocol

For every comparison:
1. Define the question and intervention before testing.
2. Keep screen state, connectivity, location settings, battery range, charging state, ambient conditions where practical, and installed-app workload as comparable as possible.
3. Record start/end time and available system metrics.
4. Run **≥ 5 baseline and ≥ 5 intervention runs** of the identical scripted protocol (ADR-017). Fewer runs are labeled *exploratory*.
5. Record interruptions, missing data, reboots, charging events and unusual activity.
6. Report median with min–max range, never a single best result.
7. Separate correlation from causation.
8. Emulator results are labeled `EMULATOR` and never satisfy Gate B.
9. Do not promise a savings percentage until evidence supports it.

## 3. Core benchmarks

| Metric | Method | Report |
|---|---|---|
| Idle battery drain | Comparable screen-off intervals | Percentage points/hour, interval duration, sample quality |
| Own CPU overhead | `/proc/self/stat` delta + batterystats cross-check (§4) | CPU seconds per 30-min screen-off window; % of one core |
| Memory footprint | `dumpsys meminfo` | PSS foreground and background, API/device noted |
| Wakeups | `dumpsys alarm` + batterystats | App-attributable count per hour, attribution limitations |
| Network | `TrafficStats` UID delta | Bytes sent/received; core app must be 0 |
| Storage writes | DB file growth + `dumpsys diskstats` | Writes/hour proxy and MB/30 days |
| Dashboard responsiveness | `am start -W`, `dumpsys gfxinfo` | Median cold start; P95 frame duration |
| App switching/relaunch | Scripted 5-app workload | Median time and failure/regression rate |
| Diagnostic quality | Labeled test set (§6) | False positives, false negatives, unsupported conclusions |
| Safety regressions | Calls/notifications/alarms/accessibility test cases | Any regression is a release blocker |
| Thermal behavior | Comparable load/idle tests | Thermal status and any worsening trend |

## 4. Measurement toolchain (ADR-012)

All commands assume package ID from ADR-007 (`com.pbl.mobileopt`) and a debug build. Scripts implementing this section live in `benchmark/` and are invoked identically for baseline and intervention arms. On Windows use `findstr` instead of `grep`.

```bash
# --- Own CPU (no root) -----------------------------------------------
# Sample utime+stime (jiffies at USER_HZ, usually 100) twice and diff:
adb shell "cat /proc/$(pidof -s com.pbl.mobileopt)/stat | cut -d' ' -f14,15"
# Preferred: battery-stats window
adb shell dumpsys batterystats --reset
# ... run the 30-min screen-off window ...
adb shell dumpsys batterystats com.pbl.mobileopt > bench/batterystats.txt

# --- Memory ----------------------------------------------------------
adb shell dumpsys meminfo com.pbl.mobileopt          # PSS/USS foreground
adb shell am start -W -n com.pbl.mobileopt/.MainActivity  # for cold start
adb shell input keyevent KEYCODE_HOME
# wait 10 min, then:
adb shell dumpsys meminfo com.pbl.mobileopt          # PSS background/cached

# --- Wakeups and alarms ----------------------------------------------
adb shell dumpsys alarm | grep -i mobileopt
adb shell dumpsys batterystats com.pbl.mobileopt | grep -i wakeup

# --- Network (own UID, in-app code, no root) -------------------------
# TrafficStats.getUidTxBytes() / getUidRxBytes() deltas around the window

# --- Storage writes ---------------------------------------------------
adb shell run-as com.pbl.mobileopt ls -l databases/   # debug builds only
adb shell dumpsys diskstats

# --- Battery level -----------------------------------------------------
adb shell dumpsys battery                            # level, status, temp

# --- Cold start (ADR-018) ---------------------------------------------
adb shell am start -W -n com.pbl.mobileopt/.MainActivity   # read TotalTime

# --- Frame times (ADR-018) --------------------------------------------
adb shell dumpsys gfxinfo com.pbl.mobileopt framestats
# or Perfetto: record gfx/jank counters for the scripted scroll

# --- Full-history cross-check -----------------------------------------
adb bugreport bench/bugreport.zip                    # feed to Battery Historian
```

Requirements:
- Every number in a report must name the command/script that produced it.
- If a command is unavailable on a device, record `UNAVAILABLE` — never estimate silently.
- Scripts must print the device serial, Android build, app version and timestamp into the results file.

## 5. Numeric budgets — Gate B (ADR-013)

Provisional engineering targets. **Re-measure and re-baseline at Gate B on Device A and Device B**; changing a number requires a new ADR.

| # | Budget | Provisional limit | Primary tool | State |
|---|---|---|---|---|
| B1 | Idle CPU, 30-min screen-off | ≤ 1% of one core average (≤ 1.8 CPU-s per window) | `/proc/self/stat` delta + batterystats | |
| B2 | App-attributable wakeups, overnight idle | ≤ 6 per hour | `dumpsys alarm`, batterystats | |
| B3 | PSS, foreground dashboard | ≤ 60 MB | `dumpsys meminfo` | |
| B4 | PSS, background/cached after 10 min | ≤ 30 MB | `dumpsys meminfo` | |
| B5 | Sample writes while idle | ≤ 30 batched writes/hour | DB write counter (in-app) | |
| B6 | Database growth at default retention | ≤ 5 MB per 30 days (ADR-010) | DB file size | |
| B7 | Network bytes, all core features | 0 | `TrafficStats` UID delta | |
| B8 | Cold start on Device A | ≤ 1500 ms median of 10 | `am start -W` | |
| B9 | Dashboard P95 frame duration, Device A | ≤ 40 ms during scripted scroll | `dumpsys gfxinfo` / Perfetto | |
| B10 | Crashes/ANRs in full test matrix | 0 | logcat + run log | |
| B11 | Invalid-sample rate | < 1% of stored rows | Room query over test window | |
| B12 | Fake-zero UI occurrences | 0 (UI test asserts `UNSUPPORTED` label instead) | Compose UI test | |

`State` is filled with `PASS`/`FAIL` + measured value + date + device during Gate B. Any FAIL is a defect against the phase exit gate (docs/07 Phase 4).

## 6. Labeled diagnostic test set (answers former Q19 accuracy metric)

Ten scripted scenarios with known ground truth. Run on Device A before Gate C. Findings are reviewed against the expectations below; any deviation is recorded as a false positive (FP) or false negative (FN).

| # | Scenario | Ground truth | Required behavior |
|---|---|---|---|
| D1 | Known app holds a partial wakelock through a 2-h screen-off window | App X wakes device | Finding names X only if Usage Access granted; `CORRELATED`, confidence ≤ 0.7, alternatives listed |
| D2 | Clean overnight: airplane mode, charging excluded, deep sleep | No anomaly | **No findings** (primary FP check) |
| D3 | Device on charger, % rising | Charging | Interval labeled `CHARGING`, excluded from drain stats, no alarm |
| D4 | Foreground game runs 10 min, then user goes home | Foreground load is expected | Not reported as background waste; foreground load is never a cleanup candidate |
| D5 | CPU stress app drives thermal status to MODERATE+ | Thermal stress | Thermal finding + workload advice; **no override suggestion of any kind** |
| D6 | Coarse gauge: % unchanged for 3 h | Insufficient resolution | `INSUFFICIENT_DATA`, never "0.0 pp/h drain" claim |
| D7 | Reboot in the middle of a tracked interval | Data gap | Gap labeled in the interval record; no fabricated samples |
| D8 | 2 GB device with 15 open apps, available RAM < 20% for 10 min | Memory pressure | Pressure finding; in standard mode **no kill recommendation** (guided settings only) |
| D9 | Wall clock moved +2 h mid-interval | Clock change | Interval `INVALID` (or re-anchored on elapsed realtime) and excluded |
| D10 | Usage Access revoked mid-session | Permission loss | Diagnostics degrade to unavailable; dashboard and drain history keep working |

Targets for Gate C:
- FP rate = 0 on D2, D3, D4, D6, D9, D10 (clean/non-anomaly scenarios).
- No finding uses `OBSERVED` wording for anything that is merely correlated.
- Any FN is documented rather than hidden; the reviewer checklist for "unsupported causation claims" is attached to the device test record.

## 7. Device matrix (ADR-015)

| Slot | Role | Manufacturer/model | Android | RAM | Status |
|---|---|---|---|---|---|
| Device A | Old-phone target (required) | _fill in_ | 8–11 target | 2–4 GB | |
| Device B | Modern reference (required) | _fill in_ | 12+ | any | |
| Device C | OEM diversity (optional) | _fill in_ | | | |
| Emulator | CI / unit sanity only | API 26 + API 35 AVDs (`pbl_api26`, `pbl_api35`) | 26, 35 | | ✅ install + launch validated 2026-12-04, no crashes — labeled `EMULATOR` |

Phase 0 does not exit until Device A and Device B rows are filled (docs/07 Phase 0 exit gate).

## 8. Test cases that must pass

- Sensor unavailable or permission revoked.
- Device enters Doze or background restrictions delay a job.
- App process is killed by the system.
- Device reboots during a tracking interval.
- Wall clock changes; elapsed duration remains correctly interpreted.
- Database full/corrupt or migration fails.
- Thermal stress occurs.
- Battery level remains unchanged due to coarse reporting.
- Usage events are missing or delayed.
- Privileged interface disappears after an OS update (design-level test until ADR-009 is superseded).
- IPC caller is unauthorized.
- Malformed action ID/parameters are supplied.
- A cleanup action is ineffective or causes a regression → Safe mode entry (ADR-023).
- Repeated restart behavior is detected, backed off 1→5→15 min, then suspended.
- Retention pruning deletes expired rows and keeps aggregates (ADR-010).
- "Delete all data" empties every table.

## 9. Release gates

| Gate | Definition | Evidence required |
|---|---|---|
| A — Standard baseline | Dashboard works without root; unsupported data handled correctly; no continuous high-frequency idle polling; telemetry stored locally | UI/unit tests; B12; Room tests |
| B — Idle overhead | Measured CPU/memory/wakeup/write/network overhead within budgets | §5 table filled with actuals for Device A + B; §4 command log; n ≥ 5 (ADR-017) |
| C — Evidence engine | Transient spikes do not trigger cleanup; low-confidence causes produce observation/advice; cached status alone never triggers termination | §6 labeled test set results |
| D — Standard optimization | Actions limited to the optimizer's own work and ADR-021 settings links; permission denial does not break core functionality | Policy unit tests (ADR-016/022/023); UI tests |
| E — Privileged security | Only documented, allowlisted actions can be invoked; caller auth, validation, logging, failure handling and safe mode tested | Design review only this term (ADR-009); marked NOT EXERCISED in release notes |
| F — Device validation | Each supported device/build has a capability profile and repeatable results; unsupported devices fall back to standard mode without crashing | §7 device records; capability snapshot per device |

Additional standing gates: no critical/high security issue open; no arbitrary shell execution interface; no blind process-killing behavior; no thermal-protection bypass; battery claims match repeatable results with disclosed limitations.

## 10. Traceability

Each functional requirement maps to a phase, a test and a gate in docs/01 §10. A requirement without a passing test may not be reported as done (docs/09 definition of done).
