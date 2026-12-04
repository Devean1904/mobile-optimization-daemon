# Safe Optimization Policy Prompt

Implement the optimization decision engine as a testable policy layer, separate from execution.

Supported initial standard-mode behavior:
- Optimize the app's own monitoring overhead.
- Recommend supported Android settings and open documented settings screens where appropriate.
- Provide balanced, battery-guidance, overnight low-overhead, and old-phone responsiveness profiles.
- Do not claim arbitrary control over other apps.

Privileged mode:
- Do not implement until a specific device/build and deployment mechanism are selected.
- Use explicit allowlisted action IDs with typed arguments.
- Require capability checks, preconditions, risk classification, approval policy, result verification, audit record, and rollback where possible.
- Do not kill processes solely because they are cached, sleeping, or use RAM.
- Do not repeatedly force-stop apps that restart.
- Do not override thermal protection or disable security-critical services.
- If evidence is weak, recommend investigation rather than executing an action.
- Add unit tests for allow/deny policy, protected categories, pressure thresholds, cooldown, repeated failure and rollback.

No arbitrary shell command API. Explain what is actually available on the selected deployment.

Bind the policy to recorded decisions (docs/08):
- Risk → confirmation mapping: ADR-016 (LOW toggle / MEDIUM dialog / HIGH typed + 15-min cooldown / unknown = HIGH).
- Protected categories and unknown→DENY: ADR-022.
- Failure handling: backoff 1→5→15 min then suspend, Safe mode, rollback: ADR-023.
- Thresholds/cooldowns as constants from docs/02 §6.1: ADR-014.
- Standard-mode settings links are exactly the ADR-021 list; anything else is hidden or labeled UNSUPPORTED.

Reference: docs/02 §6.1, docs/04 §4 (action interfaces), docs/08 (ADR-014/016/021/022/023), docs/06 §1 (policy tests). Gates: C and D.
