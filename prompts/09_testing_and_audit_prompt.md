# Testing, Security, and Performance Audit Prompt

Audit the current implementation against docs 05 and 06.

Run or propose:
- Unit tests for drain calculations, metric validation, capability fallback, confidence and optimization policy.
- Integration tests for Room, migrations, permissions, revocation, process death, and privileged IPC.
- UI tests for missing/stale/unsupported metrics and accessibility.
- Physical-device idle-overhead tests.
- Security checks for arbitrary shell execution, unsafe IPC, excess privileges, sensitive logs, and unbounded retries.
- Process cleanup review: ensure no blind killing or kill/restart loops.
- Thermal-safety review.
- Battery/lag benchmark review with repeatable protocol.

Specific, pre-defined evidence to check (do not substitute your own numbers):
- Budgets B1–B12 table filled with measured values and the exact commands from docs/06 §4.
- Labeled test set D1–D10 with FP target from docs/06 §6.
- Threshold/cooldown/backoff unit tests against docs/02 §6.1 values (ADR-014).
- Policy tests for ADR-016/022/023 (risk mapping, protected categories, safe mode).
- Retention/delete-all tests against ADR-010; dependency audit against ADR-020.
- Traceability matrix docs/01 §10 matches what actually passes.

Return findings ranked critical/high/medium/low, evidence with file paths/line references, reproducible steps, and remediation. Do not claim tests were run if they were not. Fix issues in small batches and rerun relevant tests.
