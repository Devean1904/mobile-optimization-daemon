# 04 — Data Model and Interfaces

These are suggested Kotlin contracts for implementation planning. Adjust names and types to the selected SDK and repository conventions.

## 1. Metric quality

```kotlin
enum class AvailabilityStatus {
    AVAILABLE,
    ESTIMATED,
    PERMISSION_REQUIRED,
    PRIVILEGED,
    STALE,
    INVALID,
    UNSUPPORTED
}

data class MetricSample(
    val metricId: String,
    val value: Double?,
    val unit: String,
    val observedAtEpochMillis: Long,
    val elapsedRealtimeMillis: Long?,
    val source: String,
    val status: AvailabilityStatus,
    val qualityNote: String? = null,
    val confidence: Float? = null
)
```

`value = null` is appropriate when a reading is unavailable; do not use zero as a substitute.

## 2. Device capability

```kotlin
data class Capability(
    val id: String,
    val status: AvailabilityStatus,
    val reason: String? = null,
    val requiredPermission: String? = null,
    val minimumApiLevel: Int? = null
)
```

## 3. Collector interface

```kotlin
interface TelemetryCollector {
    val collectorId: String
    suspend fun collect(request: CollectionRequest): List<MetricSample>
    suspend fun getCapabilities(): List<Capability>
}

data class CollectionRequest(
    val metricIds: Set<String>,
    val reason: CollectionReason,
    val requestedAtEpochMillis: Long,
    val maxCollectionMillis: Long
)

enum class CollectionReason {
    VISIBLE_DASHBOARD,
    USER_DIAGNOSTIC,
    SUPPORTED_SYSTEM_EVENT,
    SCHEDULED_CHECKPOINT,
    TEST
}
```

The collector must respect its maximum duration, return explicit status for unavailable values, and avoid starting its own permanent loop.

## 4. Action interface

```kotlin
data class OptimizationAction(
    val id: String,
    val title: String,
    val explanation: String,
    val riskLevel: RiskLevel,
    val reversible: Boolean,
    val requiredCapability: String,
    val requiresUserApproval: Boolean
)

enum class RiskLevel { LOW, MEDIUM, HIGH }

interface OptimizationActionExecutor {
    suspend fun isAvailable(actionId: String): Boolean
    suspend fun validate(actionId: String, context: ActionContext): ActionValidation
    suspend fun execute(actionId: String, context: ActionContext): ActionResult
    suspend fun rollback(actionId: String, context: ActionContext): ActionResult
}
```

No interface should accept arbitrary shell commands. Privileged actions should use strongly typed arguments and allowlisted operation IDs.

## 5. Diagnostic evidence

```kotlin
enum class EvidenceKind { OBSERVED, CORRELATED, HYPOTHESIS, UNKNOWN }

data class DiagnosticFinding(
    val id: String,
    val title: String,
    val summary: String,
    val evidenceKind: EvidenceKind,
    val confidence: Float?,
    val evidenceSampleIds: List<String>,
    val alternativeExplanations: List<String>,
    val suggestedActionIds: List<String>
)
```

Confidence must be based on a documented rule or model, not an arbitrary number shown to make the output look precise.

## 6. Screen-off interval

```kotlin
data class DrainInterval(
    val startAtEpochMillis: Long,
    val endAtEpochMillis: Long,
    val startBatteryPercent: Int?,
    val endBatteryPercent: Int?,
    val elapsedMillis: Long,
    val chargingObserved: Boolean?,
    val missingSamples: Int,
    val qualityNotes: List<String>
)
```

Drain calculations must use actual elapsed time, identify charging or missing data, and report percentage points per hour. Do not equate battery percentage directly with watts or exact energy.

### 6.1 Drain-interval algorithm (normative)

Inputs are two validated `MetricSample`s for `battery_level` (start `a`, end `b`). The function is pure and fully unit-testable.

```
enum IntervalQuality { OK, CHARGING, INSUFFICIENT_DATA, LOW_DURATION, GAP, CLOCK_CHANGE, INVALID }

computeDrainInterval(a, b) -> (ratePpPerHour: Double?, quality, notes[]):

  if b.elapsedRealtime exists and a.elapsedRealtime exists:
      elapsed = b.elapsedRealtime - a.elapsedRealtime      # monotonic, clock-proof
  else:
      elapsed = b.observedAtEpochMillis - a.observedAtEpochMillis
      if wall clock moved (compare against a persisted NTP/time-change marker):
          quality = CLOCK_CHANGE; return (null, CLOCK_CHANGE, ...)

  if elapsed <= 0:                       return (null, INVALID, ["zero or negative duration"])

  if a.value == null or b.value == null: return (null, INSUFFICIENT_DATA, ["missing battery level"])
  if a.status != AVAILABLE or b.status != AVAILABLE:
      notes += "endpoint status = <status>"                 # still computable, quality downgraded

  if a.charging or b.charging or chargingObserved in (a, b]:
      return (null, CHARGING, ["charging interval excluded"])

  delta = b.value - a.value                                # percentage points, may be 0
  if delta > 0:
      return (null, INSUFFICIENT_DATA, ["level rose without observed charging (gauge/coarse)"])

  rate = delta * 3_600_000.0 / elapsed                     # negative = drop, report as pp/h magnitude

  if elapsed < 30 min:           quality = LOW_DURATION    # recorded, excluded from aggregates
  else if missingSamples > 0 or app-not-running gap: quality = GAP
  else:                          quality = OK

  return (rate, quality, notes)
```

Aggregation rules for reports:
- Aggregate only `OK` intervals of **≥ 2 hours**; report median pp/h with min–max and `n`.
- Never aggregate across charging intervals; show them separately.
- `rate == null` is always displayed as "insufficient data", never as `0.0`.
- Label every figure "approximate percentage points per hour, not watt-hours".

Edge cases that must have unit tests (mirror docs/06 §1):

| Case | Expected result |
|---|---|
| Unchanged level over 4 h (`delta = 0`) | rate `0.0`, quality `OK`, valid sample (0 is a *measurement* here, unlike missing data) |
| Level rose while discharging flag absent | `INSUFFICIENT_DATA`, excluded |
| `elapsed <= 0` (duplicate/out-of-order samples) | `INVALID` |
| Wall clock moved mid-interval | `CLOCK_CHANGE`, excluded |
| Reboot mid-interval (elapsed resets) | `GAP` or `CLOCK_CHANGE` via persisted reboot marker, excluded |
| Either endpoint null | `INSUFFICIENT_DATA` |
| Interval < 30 min | `LOW_DURATION`, stored but excluded from aggregates |
| App not running for part of the interval | `GAP` with `missingSamples > 0` |
| Endpoint status `STALE`/`ESTIMATED` | computable, quality note added, flagged for report disclosure |
| 2% coarse step in 10 min while discharging | computable but flagged `LOW_DURATION`/gauge note; never used for a savings claim |

## 7. Repository responsibilities

- `MetricRepository`: persist validated samples and query by time/metric.
- `CapabilityRepository`: cache and refresh device capabilities.
- `DiagnosticRepository`: persist findings and their evidence links.
- `OptimizationRepository`: profiles, user preferences, action history and rollback metadata.
- `RetentionManager`: prune old samples safely and retain aggregated summaries if configured.

## 8. Persistence schema (Room, version 1)

Starter DDL. Kotlin `@Entity` definitions must match this exactly; migrations start at schema version 1 with migration tests from day one.

```sql
CREATE TABLE metric_sample (
  id              INTEGER PRIMARY KEY AUTOINCREMENT,
  metric_id       TEXT    NOT NULL,
  value           REAL,                       -- NULL = unavailable; NEVER substitute 0
  unit            TEXT    NOT NULL,
  observed_at     INTEGER NOT NULL,           -- epoch millis (wall clock, user-facing)
  elapsed_realtime INTEGER,                   -- monotonic millis (interval math)
  source          TEXT    NOT NULL,           -- API/collector id (provenance)
  status          TEXT    NOT NULL,           -- AvailabilityStatus name
  quality_note    TEXT,
  confidence      REAL,
  profile_id      TEXT    NOT NULL            -- device capability profile id
);
CREATE INDEX idx_metric_sample_time  ON metric_sample(metric_id, observed_at);
CREATE INDEX idx_metric_sample_clean ON metric_sample(observed_at);

CREATE TABLE drain_interval (
  id                 INTEGER PRIMARY KEY AUTOINCREMENT,
  start_at           INTEGER NOT NULL,
  end_at             INTEGER NOT NULL,
  elapsed_millis     INTEGER NOT NULL,
  start_battery_pct  INTEGER,
  end_battery_pct    INTEGER,
  rate_pp_per_hour   REAL,                    -- NULL when quality != OK
  charging_observed  INTEGER,                 -- 0/1/null (tri-state)
  missing_samples    INTEGER NOT NULL DEFAULT 0,
  quality            TEXT    NOT NULL,        -- IntervalQuality name
  quality_notes      TEXT    NOT NULL DEFAULT ''  -- newline-joined
);
CREATE INDEX idx_drain_interval_time ON drain_interval(start_at);

CREATE TABLE diagnostic_finding (
  id            TEXT PRIMARY KEY,
  title         TEXT NOT NULL,
  summary       TEXT NOT NULL,
  evidence_kind TEXT NOT NULL,                -- OBSERVED/CORRELATED/HYPOTHESIS/UNKNOWN
  confidence    REAL,
  evidence_ids  TEXT NOT NULL DEFAULT '',     -- newline-joined metric_sample ids
  alternatives  TEXT NOT NULL DEFAULT '',
  action_ids    TEXT NOT NULL DEFAULT '',
  created_at    INTEGER NOT NULL
);

CREATE TABLE action_record (
  id             TEXT PRIMARY KEY,
  action_id      TEXT NOT NULL,
  risk_level     TEXT NOT NULL,
  deployment     TEXT NOT NULL,               -- standard / privileged
  approved_by    TEXT NOT NULL,               -- user_tap / toggle / typed / automatic
  precondition   TEXT NOT NULL,
  result         TEXT NOT NULL,               -- OK/UNSUPPORTED/DENIED/FAILED
  pre_measure    TEXT,                        -- json snapshot before
  post_measure   TEXT,                        -- json snapshot after evaluation window
  rolled_back    INTEGER NOT NULL DEFAULT 0,
  executed_at    INTEGER NOT NULL
);
CREATE INDEX idx_action_record_time ON action_record(executed_at);
```

Storage rules:
- Writes are **batched**: buffer samples and flush at most once per 60 s, on lifecycle stop, and before any user-visible report (Layer 5 of the spec). Never write-per-sample.
- `PRAGMA journal_mode=WAL`, `foreign_keys=ON`; every multi-row insert is transactional.
- Handle `SQLITE_FULL`: drop lowest-priority buffered samples first, surface `STORAGE_EXHAUSTED` in the UI, never crash the dashboard.
- Schema changes require a version bump + migration test in `:data:local` (docs/06 §1).

## 9. Retention (ADR-010)

| Data | Default retention | User control |
|---|---|---|
| `metric_sample` (raw) | 30 days | 7 / 30 / 90 days |
| Hourly rollups | 90 days | fixed |
| Daily aggregates | 365 days | fixed |
| `drain_interval`, `diagnostic_finding`, `action_record` | 365 days | cleared by "Delete all data" |

- Pruning runs on a deferrable WorkManager job at most once per 24 h; it must be idempotent and bounded (delete in chunks, never a full-table scan on the UI thread).
- "Delete all data" in Settings truncates every table synchronously in a transaction and confirms with the user first.
- Export (optional, user-initiated) writes a human-readable JSON/CSV preview listing exactly which tables are included before anything leaves the device.
- Budget: **≤ 5 MB per 30 days** at default retention (budget B6 in docs/06 §5).
- No cloud sync, no third-party SDK storage (ADR-020).
