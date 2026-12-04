# Standard Android App Foundation Prompt

Implement or improve the standard no-root app foundation after inspecting the existing repository.

Requirements:
- Kotlin, Jetpack Compose, Material 3, and existing project conventions.
- Accessible dashboard, battery, diagnostics, optimization, and settings navigation.
- Explicit UI states: loading, available, estimated, permission required, stale, invalid, unsupported, and error.
- Shared domain models and repository boundaries.
- No root-only dependency in the standard app.
- No permanent monitoring service solely to keep telemetry alive.
- Avoid continuous polling while the UI is hidden.
- Include unit-test setup and tests for domain models.
- Keep UI responsive on older/low-memory devices (frame budget: P95 ≤ 40 ms on Device A, budget B9).

Scope constraints (binding): exactly the ADR-006 MVP modules (`:app`, `:core:model`, `:core:domain`, `:data:local`, `:data:android`), package `com.pbl.mobileopt` (ADR-007), minSdk 26 / targetSdk 35 (ADR-005), no third-party SDKs (ADR-020), hand-rolled Canvas charts (ADR-011).

Before coding, provide the file-change plan. Then implement a small coherent slice, build it (`gradlew assembleDebug`), run `gradlew testDebugUnitTest lintDebug`, and report exact results. Do not replace existing code wholesale.

Reference: docs/02 §2–3, docs/03 (status → UI rendering table), docs/09 (git/CI rules), docs/08 (ADRs). Gate: A.
