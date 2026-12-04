# Local History and Screen-Off Drain Prompt

Implement local telemetry history and screen-off battery-level analysis.

Requirements:
- Use Room and migration tests if Room is consistent with the project.
- Store timestamped validated samples and interval metadata.
- Handle charging periods, missing samples, reboot, wall-clock changes, stale data, and invalid readings.
- Use elapsed time for duration calculations when available.
- Report approximate battery percentage points per hour, not watts or exact energy.
- Explain uncertainty due to coarse battery percentage and fuel-gauge behavior.
- Add bounded retention, user deletion, and optional user-initiated export.
- No cloud dependency.
- No permanent wake lock or high-frequency polling for history.
- Add tests for unchanged battery level, negative delta, charging interval, zero duration, gaps, and time changes.

Implement exactly the algorithm in docs/04 §6.1 (`computeDrainInterval`) including `IntervalQuality` and the edge-case table; do not invent a different formula. Use the Room schema in docs/04 §8 (schema version 1) and retention rules from ADR-010 (30/90/365 days, ≤ 5 MB per 30 days = budget B6). Batch writes (≤ 60 s) rather than writing per sample.

Do not claim continuous overnight coverage if Android deferred execution leaves gaps. Show incomplete intervals honestly.

Reference: docs/04 §6.1 and §8–9, docs/06 §1 (Room/retention tests), docs/08 (ADR-010). Gates: A (math), B (budget B5/B6).
