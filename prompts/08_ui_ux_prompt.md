# UI/UX Prompt — Old-Phone Friendly Dashboard

Design a fast, low-memory Android UI for Mobile Optimization Daemon using Jetpack Compose and Material 3.

Priorities:
- Readable at small screen sizes and accessibility font scales.
- Dashboard prioritizes battery state, idle drain trend, memory pressure, thermal status, and the optimizer's own overhead.
- Display metric availability/quality and timestamps.
- Make “observed”, “estimated”, and “possible cause” visually distinct.
- No fake live values or unsupported CPU/GPU panels.
- Minimal animation, no continuously running decorative effects.
- Charts must be optional/lightweight and avoid recomposition-heavy collection.
- Provide an explicit diagnostic-session status and stop action when relevant.
- Explain that cached RAM is not automatically wasted RAM.
- Clearly describe what each optimization profile changes and its trade-offs.
- Provide permission rationale and privacy controls.
- Design empty, stale, permission-denied, unsupported, error, and low-resource states.
- Test startup time, navigation, memory usage, and accessibility.

Hard budgets (docs/06 §5): cold start ≤ 1500 ms median on Device A (B8), P95 frame ≤ 40 ms during scroll (B9), dashboard PSS ≤ 60 MB (B3). Render statuses exactly per the docs/03 "status → UI rendering" table — `UNSUPPORTED` is a labeled state, never a zero or a blank cell.

Inspect the current design system before changing UI. Avoid rebuilding unrelated screens.

Reference: docs/03 (rendering table, freshness), docs/01 FR-01/FR-02, docs/08 (ADR-011 charts, ADR-018 responsiveness), docs/06 §5 (budgets). Gate: A, with B8/B9 at Gate B.
