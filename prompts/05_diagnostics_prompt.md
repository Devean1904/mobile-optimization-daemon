# Evidence-Based Background Diagnostics Prompt

Implement diagnostics that help explain battery drain and lag without pretending that correlation proves causation.

Use only accessible telemetry and optional user-granted Usage Access. Explain permission purpose and handle revocation.

Requirements:
- Distinguish OBSERVED, CORRELATED, HYPOTHESIS, and UNKNOWN.
- Include evidence sample IDs, time window, confidence rationale, and alternative explanations.
- Do not label an app as a confirmed battery-drain cause without sufficient evidence.
- Do not treat cached RAM usage as proof of waste.
- Detect sustained pressure rather than reacting to a brief spike.
- Use deterministic rules first; do not add ML unless there is a validated dataset and clear benefit.
- Add tests for missing events, noisy spikes, conflicting evidence, and low-confidence findings.
- When evidence is insufficient, recommend further observation rather than an action.

Use the entry/exit thresholds, hysteresis, observation windows and cooldowns in docs/02 §6.1 as constants (ADR-014) — single observations must never enter a pressure state. Success is measured against the labeled test set in docs/06 §6: zero false positives on D2, D3, D4, D6, D9, D10.

Report exact data sources and platform limitations.

Reference: docs/02 §6.1, docs/04 §5 (findings model), docs/06 §6 (labeled test set), docs/08 (ADR-014, ADR-019). Gate: C.
