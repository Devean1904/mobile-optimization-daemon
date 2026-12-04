# Release Readiness Prompt

Prepare a release candidate only after reviewing the full repository and project docs.

Verify:
- Standard app builds and runs without root.
- Unsupported metrics and missing permissions are handled honestly.
- Idle overhead is measured on target devices.
- No arbitrary root-shell executor or blind process killing exists.
- Thermal protection and essential functions are preserved.
- Database migrations, retention, export/deletion, and privacy behavior are tested.
- Privileged features are disabled unless the exact target/deployment is verified.
- Compatibility matrix and known limitations are current.
- Installation, update, rollback, and uninstall instructions exist.
- Battery-saving claims are supported by repeatable measurements and disclose uncertainty.
- Crash/ANR and regression results are documented.

Gate checklist (docs/06 §9): Gates A–D passed with evidence, Gate F device records complete, Gate E recorded as "design only, not exercised" per ADR-009. Budget table (docs/06 §5) must be complete with actuals; the limitations section must state distribution channel (ADR-008: sideload), retention defaults (ADR-010), and every open question from docs/08 Part 3.

Produce a release checklist, known-issues list, test summary, changelog draft, and go/no-go recommendation. Do not call it release-ready if a critical gate is unverified.
