# Feature Specification: [Name]

- FR reference: docs/01 §6 (FR-xx) or "new FR — update traceability matrix in docs/01 §10"
- Phase: docs/07 (which phase delivers it)
- Gate: docs/06 §9 (A/B/C/D/E/F)
- ADRs used/needed: docs/08 (list or "none")

## Problem
What user problem does this solve?

## User value
How does it help battery life, responsiveness, diagnosis, or safety?

## Deployment support
- [ ] Standard Android (MVP)
- [ ] Privileged integration (design-only this term — ADR-009)
- Target device/API constraints (minSdk 26, ADR-005):

## Inputs and data provenance
Metrics, permissions, sources, units, quality statuses (7 statuses only, docs/03), freshness windows.

## Behavior
Expected flow, sampling rules, UI states, background behavior. Thresholds/cooldowns must cite docs/02 §6.1 values.

## Budget impact (docs/06 §5)
Which budgets (B1–B12) does this feature affect, and how is the effect measured?

## Safety and privacy
Potential side effects, protected categories (ADR-022), approval risk level (ADR-016), local data, rollback (ADR-023).

## Unsupported/failure cases
Permission denial, unavailable API, stale reading, process death, interface failure. Each must map to a status from docs/03, never to 0 or a blank.

## Acceptance criteria
- [ ] ...
- [ ] ...

## Tests
Unit, integration, UI, device, performance, security — each linked to docs/06 §1 layer and, where applicable, to a labeled scenario (docs/06 §6).

## Observability
How will success and regressions be measured? Which device test record template instance?

## Open questions
... (must not duplicate an answered ADR; check docs/08)
