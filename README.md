# Mobile Optimization Daemon — Development Pack

**Version:** 2.0
**Purpose:** Planning and implementation pack for an Android resource-monitoring and evidence-based optimization product with two deployment targets:
1. Standard Android app (no root) — **the MVP, the only thing built this term** (ADR-009).
2. Optional privileged/rooted or system-integrated deployment — **design-only documentation** for a future term.

## Product principles

- Minimize the optimizer's own CPU, memory, wakeups, storage writes, and network use — measured against numeric budgets (`docs/06 §5`).
- Use adaptive/event-driven monitoring and sparse checkpoints; do not promise continuous execution where Android cannot guarantee it.
- Never kill processes blindly. A cached/sleeping process is not automatically a source of battery drain or lag.
- Distinguish observed facts, estimates, hypotheses, and unsupported metrics (exactly seven statuses, `docs/03`).
- Prefer reversible, user-approved actions with an explicit risk → confirmation mapping (ADR-016).
- Preserve Android security, thermal protection, calls, alarms, and important notifications (protected categories, ADR-022).
- Do not promise a fixed battery-saving percentage without repeatable device tests (≥ 5 + ≥ 5 runs, ADR-017).

## Recorded decisions at a glance

Full ADRs live in `docs/08_decisions_and_open_questions.md` (ADR-001 … ADR-023). Key ones:

| ADR | Decision |
|---|---|
| 005 | minSdk 26 / targetSdk 35 / compileSdk 35, Kotlin 2.x, JDK 17 |
| 006 | MVP = 5 modules: `:app`, `:core:model`, `:core:domain`, `:data:local`, `:data:android` |
| 007 | Package `com.pbl.mobileopt` (provisional) |
| 008 | Distribution: sideload; Play Store deferred |
| 009 | Privileged mode: design-only, no root code this term |
| 010 | Retention: raw 30 d / rollups 90 d / aggregates 365 d; ≤ 5 MB per 30 d |
| 011 | Charts: hand-rolled Compose Canvas, no chart library |
| 012 | Measurement: adb `dumpsys`/`am`, `/proc/self/stat`, `TrafficStats`, Perfetto, Battery Historian |
| 013 | Numeric budgets B1–B12 in `docs/06 §5` |
| 014 | Thresholds/hysteresis/cooldowns in `docs/02 §6.1` |
| 015 | Device A (2–4 GB, Android 8–11) + Device B (Android 12+) required |
| 016–023 | Risk confirmations, trial counts, responsiveness definition, rules-only diagnostics, no third-party SDKs, settings links, protected categories, safe mode |

## Pack contents

| Path | Purpose |
|---|---|
| `AGENTS.md` | Instructions for AI agents/new contributors; start here |
| `source/Mobile_Optimization_Daemon_Revised_Specification.txt` | **Canonical** product specification (single copy) |
| `docs/01_product_requirements.md` | Scope, personas, FR-01…FR-12, acceptance criteria, **traceability matrix** |
| `docs/02_system_architecture.md` | Layers, MVP module split, data flow, cleanup pipeline, **thresholds (§6.1)** |
| `docs/03_capability_matrix.md` | Standard vs privileged access, 7 statuses, freshness windows, UI rendering rules |
| `docs/04_data_model_and_interfaces.md` | Kotlin contracts, **drain algorithm (§6.1)**, **Room schema (§8)**, retention (§9) |
| `docs/05_security_privacy_threat_model.md` | Threats, trust boundaries, controls, privacy, **distribution/dependency policy (§7)** |
| `docs/06_testing_and_benchmarks.md` | Test layers, **adb toolchain (§4)**, **budgets (§5)**, **labeled test set (§6)**, device matrix, gates |
| `docs/07_implementation_roadmap.md` | MVP scope cut, phases with exit gates, backlog |
| `docs/08_decisions_and_open_questions.md` | ADR-001…ADR-023 (binding) + remaining open questions |
| `docs/09_developer_working_agreement.md` | Coding, git, CI and reporting rules |
| `prompts/00_master_project_prompt.md` | Main context prompt for a coding agent |
| `prompts/01_architecture_review_prompt.md` … `prompts/10_release_readiness_prompt.md` | Phase prompts, each bound to ADRs/gates |
| `templates/feature_spec_template.md` | Template for future feature specs |
| `templates/bug_report_template.md` | Bug report template |
| `templates/device_test_record_template.md` | Repeatable device-test record |
| `templates/decision_record_template.md` | Architecture decision record template |
| `.github/workflows/ci.yml` | CI: assemble + unit tests + lint (activates when Gradle project exists) |

## Recommended workflow

1. Read `AGENTS.md`, then `source/…Specification.txt` and `docs/01_product_requirements.md`.
2. Read the binding ADRs in `docs/08` — do not re-open answered questions.
3. Run `prompts/00_master_project_prompt.md` in your coding assistant; require it to inspect the repository before changing files.
4. Execute `docs/07` Phase 0 (repo scaffold, CI, name Device A and Device B), then one phase prompt at a time. Require small diffs, tests, and an explanation of platform limitations.
5. Build and validate the standard Android app only. Phase 8 (privileged) stays untouched this term.
6. Keep all battery-saving claims provisional until validated on physical devices per `docs/06 §2`.

## Status

This pack is a development plan, not proof that the app has been implemented or tested. Phases 0–7 produce the MVP; release notes must state "privileged mode: design only, not implemented" (ADR-009). Open questions that still block work are listed in `docs/08` Part 3 (currently: exact Device A/B hardware).
