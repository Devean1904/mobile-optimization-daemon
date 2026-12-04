# Architecture Review Prompt

Review the existing Android repository against the project requirements and architecture documents.

Do not edit files yet. Inspect modules, dependencies, API levels, lifecycle, background work, permissions, persistence, UI state, tests, and any privileged code.

Return:
1. Current architecture map.
2. Build status and existing test coverage.
3. Requirement-to-code matrix: implemented / partial / missing / incompatible.
4. Battery overhead risks in background.
5. Security and privacy risks.
6. Android API and OEM compatibility assumptions.
7. Unsafe process-killing or root-shell patterns, if any.
8. A prioritized plan with small changes and acceptance criteria.

Do not assume root access or universal GPU/per-app CPU access. Distinguish platform facts from repository evidence. Do not invent files or claim tests passed unless actually run.

Reference: docs/01 (FR set + traceability), docs/02 (layers, MVP modules, thresholds), docs/05 (threats), docs/07 (phase gates), docs/08 (binding ADRs). Expected gates for review findings: A–D per docs/06 §9.
