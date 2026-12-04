# 05 — Security, Privacy, and Threat Model

## 1. Security objectives

- Prevent UI bugs or malformed inputs from becoming privileged commands.
- Limit collection of sensitive app-usage information.
- Prevent unauthorized callers from invoking privileged operations.
- Fail safely when permissions, interfaces, or services disappear.
- Keep thermal and system safety controls intact.
- Make actions understandable, auditable, and reversible where possible.

## 2. Trust boundaries

1. UI and user inputs.
2. Shared domain engine.
3. Standard Android framework APIs.
4. Local database and exported reports.
5. Privileged IPC boundary.
6. Root/system process and device-specific kernel/vendor interfaces.

Treat UI input, database content, package names, settings values, and IPC payloads as untrusted.

## 3. Threats and mitigations

| Threat | Example | Required control |
|---|---|---|
| Privilege escalation through UI | User text becomes a shell argument | Never pass arbitrary strings to shell; use typed allowlisted actions |
| Unauthorized IPC | Another app calls privileged service | Authenticate caller, validate UID/signature/permissions and authorize each operation |
| Excessive privilege | Service runs broad commands as root | Least privilege, narrow APIs, isolate operations, document required permissions |
| Unsafe process termination | Critical app is killed | Evidence threshold, protected categories, explicit policy, audit and test |
| Battery-drain regression | Monitor wakes frequently | Adaptive sampling, bounded jobs, self-overhead tests |
| Sensitive usage leakage | Package history appears in logs | Local-only default, redact logs, explicit export consent |
| Data corruption | Process dies during write | Transactional storage, schema migration tests, corruption handling |
| Malicious or malformed sensor data | Invalid values cause chart crash | Validate ranges, timestamps, NaN/infinity, nulls and units |
| Service crash loop | Watchdog constantly restarts service | Bounded retries, exponential backoff, circuit breaker, user-visible recovery |
| OTA incompatibility | Vendor node changes | Capability re-detection, fail closed, device-specific version tests |

## 4. Privileged service rules

- Do not expose arbitrary `exec`, shell, filesystem path, or kernel-node APIs.
- Prefer a fixed set of operation IDs with typed parameters.
- Authenticate and authorize every request, not only the initial connection.
- Enforce timeouts, rate limits, cancellation, and bounded output.
- Validate target package/process identity against the actual supported API.
- Deny unknown operations and unknown device profiles by default.
- Do not disable SELinux or thermal protection as a workaround.
- Keep an audit trail of action ID, caller, timestamp, validation result and outcome, while avoiding sensitive payloads.
- Document installation, updates, recovery, rollback, and removal.

## 5. Privacy requirements

- Core operation must not require cloud services.
- Do not upload telemetry automatically.
- Make Usage Access optional and explain it plainly.
- Exports must be user initiated and preview what is included.
- Provide clear history deletion and retention behavior.
- Do not log passwords, notification contents, personal identifiers, or raw usage data unless a narrowly justified feature requires it and the user has consented.

## 6. Safety policy

- Never override Android thermal protection.
- Never disable security-critical services.
- Do not kill processes solely because they are cached, sleeping, or use RAM.
- Do not repeatedly force-stop an app that restarts.
- Prefer reversible changes and report side effects.
- If evidence is weak, recommend investigation instead of acting.
- If a privileged action fails or produces a regression, stop retrying and enter safe mode.

## 7. Distribution, dependencies and data-handling policy

- **Distribution (ADR-008):** sideload/APK for the academic term; Google Play is deferred until a dedicated policy review. Release notes must state distribution channel and signing-key handling (key never committed; `keystore.properties` git-ignored).
- **Dependencies (ADR-020):** no analytics, crash-reporting, advertising or tracking SDKs in the MVP. Only AndroidX/Compose/Kotlin/Room/WorkManager. Any addition requires an ADR with a privacy review recorded here.
- **If Play distribution is ever pursued:** Usage Access must remain optional with an in-app rationale; do not request `REQUEST_INSTALL_PACKAGES`, accessibility, device-admin, or VPN privileges; no dynamic code loading; data-safety declaration must say all data stays on device; marketing must avoid guaranteed savings claims (docs/01 non-goals).
- **Retention and deletion (ADR-010):** raw 30 days / rollups 90 days / aggregates 365 days; Settings exposes retention choice and an immediate "Delete all data".
- **Export:** user-initiated only, shows a preview listing included tables/fields, writes to a user-chosen location, and never includes the package list of *other* apps unless Usage Access was granted and the user explicitly opts in.
- **Logs:** local, size-bounded (rotate at ~200 KB), redacted (no package names of other apps, no user identifiers, no notification content). Log export is a separate user action from telemetry export.
- **Backup:** exclude the Room DB from auto-backup (`android:allowBackup="false"` or backup rules excluding `databases/`), because backups leave the device's trust boundary.
- **IPC (if privileged is ever built):** see §4; the standard build contains no IPC surface (ADR-009).
