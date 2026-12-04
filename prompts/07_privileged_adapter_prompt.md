# Privileged Deployment Prompt — Separate Proof of Concept

**STATUS: OUT OF SCOPE THIS TERM (ADR-009).** Do not write privileged/root code. This prompt is for a future term only, and only after a new ADR supersedes ADR-009 and a named security reviewer is assigned (docs/08 Q20). Permitted now: design review of docs/02 §8, docs/03 and docs/05 §4. The MVP build must contain zero privileged classes.

Do not implement a generic root daemon for all Android devices. First ask for or confirm:
- Exact device/model and Android build.
- Root/custom-ROM/system-image deployment method.
- Required metrics/actions.
- Available interfaces and SELinux constraints.
- Installation, update, rollback, and recovery method.

Then:
1. Inspect existing standard interfaces and preserve shared domain contracts.
2. Define the privileged IPC protocol and threat model before implementation.
3. Implement read-only capability detection first.
4. Add one read-only metric at a time and validate against an independent source where possible.
5. Add a narrow action only after read-only stability and security review.
6. Use typed, allowlisted operations; never accept arbitrary shell strings.
7. Authenticate/authorize each call, validate parameters, use timeouts/rate limits, and fail closed.
8. Do not disable SELinux, thermal protection, or security-critical services to make a feature work.
9. Include crash recovery, backoff, audit logging, rollback, and OTA compatibility tests.
10. Document device-specific assumptions and clearly disable unsupported operations.

Do not claim root guarantees all metrics or controls. Run security tests and report actual evidence.

Reference: docs/02 §8, docs/05 §4, docs/06 §9 (Gate E — NOT EXERCISED while ADR-009 stands), docs/08 (ADR-004, ADR-009, ADR-022, ADR-023).
