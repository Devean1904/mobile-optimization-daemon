# AGENTS.md — Repository Instructions

Instructions for any AI coding agent (or new team member) working in this repository.

## What this repository is

A **development pack** for the Mobile Optimization Daemon (Android). It contains the product specification, derived design documents, phase prompts and templates. It contains **no application code yet** — Phase 0 of `docs/07_implementation_roadmap.md` scaffolds the Android project.

## Order of authority

1. `docs/08_decisions_and_open_questions.md` — binding ADRs. Never contradict them silently; propose a new ADR instead.
2. `source/Mobile_Optimization_Daemon_Revised_Specification.txt` — canonical product spec (single copy, never duplicate it).
3. `docs/01` … `docs/09` — normative implementation documents.
4. `prompts/` — workflow aids only, never a source of requirements.

## Start every session by

1. Reading `prompts/00_master_project_prompt.md`.
2. Checking the current phase in `docs/07_implementation_roadmap.md` and the open questions in `docs/08` Part 3.
3. Inspecting the repository tree and build state before proposing changes (if the Android project does not exist yet, the next step is Phase 0, not ad-hoc scaffolding).

## Hard rules (non-negotiable)

- No blind process killing; no arbitrary shell/root executor; no thermal-protection bypass; no hidden telemetry; no cloud dependency; no third-party SDKs without an ADR (ADR-020).
- Missing data is `null` + status — never `0` (budget B12 is an automated UI test).
- MVP modules only: `:app`, `:core:model`, `:core:domain`, `:data:local`, `:data:android` (ADR-006). Package `com.pbl.mobileopt` (ADR-007).
- minSdk 26 / targetSdk 35 (ADR-005). Privileged code: none this term (ADR-009).
- Thresholds/cooldowns: `docs/02 §6.1`. Budgets: `docs/06 §5`. Drain algorithm: `docs/04 §6.1`. Room schema: `docs/04 §8`.
- Every battery/responsiveness claim needs n ≥ 5 baseline + n ≥ 5 intervention runs on physical devices (ADR-017), reported as median + range.

## Commands

```
gradlew assembleDebug        # build
gradlew test                 # unit tests (all modules)
gradlew lintDebug            # lint
gradlew ktlintCheck detekt   # static analysis (from Phase 1)
```

Report actual results. Never claim a test passed unless it ran.

## Definition of done

See `docs/09_developer_working_agreement.md`. Also: update `docs/01 §10` traceability if an FR or gate changed, and keep `docs/08` free of questions you just answered.
