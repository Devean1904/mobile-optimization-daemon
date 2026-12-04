# 10 — Release Notes, Privacy Disclosure & Sideload Guide (Phase 9)

## Release Scope
- **Version:** `0.1.0` (`com.pbl.mobileopt`, provisional per ADR-007)
- **Distribution:** Sideload APK only (ADR-008); Google Play distribution is deferred.
- **Privileged mode:** **Design only, not implemented** (ADR-009). Zero privileged/root classes or IPC surfaces exist in this build.
- **Third-party SDKs:** None (ADR-020). Only AndroidX, Compose, and Kotlin standard libraries.

## Sideload Install & Uninstall (ADR-008)
```bash
# Install debug APK via adb
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Verify package ID (ADR-007)
adb shell pm list packages | grep mobileopt

# Uninstall
adb uninstall com.pbl.mobileopt
```

## Privacy & Data-Safety Statement (docs/05 §7)
- All telemetry (`metric_sample`, `drain_interval`, `diagnostic_finding`, `action_record`) is stored locally in `mobile_opt.db`.
- `android:allowBackup="false"` is set so the local database is excluded from cloud/auto-backup.
- **Network usage:** 0 bytes for all core features (budget B7).
- **Usage Access (`PACKAGE_USAGE_STATS`):** Optional, never requested automatically, and revocable at any time. Dashboard and drain history continue working if denied or revoked.
- **Retention & deletion (ADR-010):** Raw samples default to 30 days (user-selectable 7 / 30 / 90 days); intervals, findings, and action records 365 days. Settings includes **Delete All Data** and a local **Export Preview** excluding other-app package lists by default.

## Known Limitations & Recovery (Safe Mode)
- Physical device validation on Device A (2–4 GB, Android 8–11) and Device B (Android 12+) is required before publishing any battery-savings percentage (ADR-015, ADR-017).
- **Safe Mode (ADR-023):** Can be toggled manually in Settings at any time to suspend profile/intervention actions.
