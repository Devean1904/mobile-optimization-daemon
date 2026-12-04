# 09 — Developer Working Agreement

## Before changing code

- Inspect the repository tree, build files, package names, existing architecture and tests.
- Summarize what already exists and what is missing.
- Do not overwrite working code or replace the project with a generic template.
- Read the binding decisions in `docs/08_decisions_and_open_questions.md` (ADR-001…ADR-023) before choosing an SDK, module, library or threshold.
- Identify Android SDK/API constraints before choosing APIs (minSdk 26 / targetSdk 35, ADR-005).
- State assumptions explicitly.

## Version control

- The repository is a git repository from Phase 0 onward; the pack itself is the first commit.
- Commit style: `phase-N: short imperative summary` (e.g. `phase-3: drain interval edge cases`). One logical change per commit.
- Never commit: APKs/AABs, `keystore`/`keystore.properties`, `local.properties`, database dumps, benchmark outputs containing device serials, or any file with personal app-usage data.
- No force-push, no committing directly over a failing CI build.
- Small, reviewable diffs (< ~400 changed lines per commit where practical).

## Continuous integration

CI runs on every push (`.github/workflows/ci.yml`). Local equivalents must be run and reported **verbatim** before any "done" claim:

| Purpose | Command |
|---|---|
| Build debug | `gradlew.bat assembleDebug` (Windows) / `./gradlew assembleDebug` |
| Unit tests | `gradlew.bat test` (runs every module: JVM `test` + Android `testDebugUnitTest`) |
| Lint | `gradlew.bat lintDebug` |
| Static analysis | `gradlew.bat ktlintCheck detekt` (once configured in Phase 1) |
| Instrumented (device/emulator attached) | `gradlew.bat connectedDebugAndroidTest` |

A phase is not complete while CI is red. If a test cannot be run, say so and say why — never report an unrun test as passing.

## During implementation

- Work in small, reviewable steps.
- Follow existing naming and formatting conventions.
- Keep UI, domain, persistence, collectors, and action executors separated (docs/02 §2).
- Add tests with calculations and policy changes; thresholds from docs/02 §6.1 and budgets from docs/06 §5 are constants with unit tests, not magic numbers inline.
- Keep public API contracts documented.
- Handle permission denial, nulls, unsupported metrics, stale data and exceptions.
- Never use `0` to represent missing sensor data (budget B12 enforces this in UI tests).
- Avoid adding dependencies without explaining the benefit; **any third-party SDK needs an ADR** (ADR-020).
- Do not add arbitrary shell execution, blind process killing, thermal overrides, or hidden telemetry.
- Do not claim a feature works on a device/API level without evidence.
- Keep secrets and personal usage data out of logs (docs/05 §7).
- If a request contradicts a recorded ADR, stop and raise it — do not silently diverge.

## After each step

Report:
1. Files changed.
2. Design decisions and assumptions (and which ADR covers them).
3. Build/test commands run and actual results (paste command + output summary).
4. Any test not run and why.
5. Android compatibility caveats.
6. Remaining tasks and risks.
7. Traceability impact: any FR/gate change reflected in docs/01 §10.

## Definition of done

A feature is done only when:
- Acceptance criteria are met.
- Relevant unit/integration tests exist and pass locally and in CI.
- Failure and unsupported states are handled (`UNSUPPORTED`, `STALE`, `INVALID`, denial paths).
- Permission and privacy behavior is documented (docs/05).
- Monitoring overhead has been considered against the docs/06 §5 budgets.
- No unsupported capability claims are present.
- No ADR conflict is open.
- Documentation, screenshots and the traceability matrix (docs/01 §10) are updated when relevant.
