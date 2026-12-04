# Telemetry Collector Prompt

Implement capability-aware telemetry collectors using only interfaces actually available for the selected Android API levels.

Start with battery/charging state, available battery temperature/voltage, memory statistics, and supported thermal status. CPU/GPU details must be optional and capability-gated.

Requirements:
- Each metric includes value, unit, source, timestamp, availability status, and quality note.
- Use null plus status for unavailable values; never substitute zero.
- Validate ranges and reject NaN/infinity.
- Do not poll continuously when the dashboard is hidden.
- Collector calls must be bounded and cancellable.
- Handle permission denial, API absence, OEM differences, and exceptions.
- Add unit tests for validation and fallback states.
- Document the Android API/source used and version restrictions.
- Do not infer exact per-app energy attribution from general activity data.
- Apply the freshness windows from docs/03 (stale after 60 s battery/memory, event-driven thermal); emit `STALE`, not a frozen value presented as live.
- Classify every metric with exactly the seven statuses from docs/03 — no new statuses, no collapsed subsets.

Inspect the repo and target SDK first. Implement one collector at a time and report build/test results.

Reference: docs/03 (matrix, statuses, freshness), docs/04 §1–3 (contracts), docs/06 §1 (validation tests). Gate: A (budget B12: no fake zeros).
