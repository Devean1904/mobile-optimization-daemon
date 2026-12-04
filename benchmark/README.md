# Gate B & ADR-018 Benchmark Scripts

Scripts implementing the measurement toolchain in `docs/06 §4` (ADR-012) and responsiveness protocol in `ADR-018`.

## Requirements
- `adb` on `PATH` with USB debugging enabled on Device A (2–4 GB RAM, Android 8–11) or Device B (Android 12+).
- Debug build installed: `gradlew.bat assembleDebug && adb install -r app/build/outputs/apk/debug/app-debug.apk`.
- Run **n >= 5 baseline** and **n >= 5 intervention** trials (ADR-017) and report median with min–max range.
- Emulator runs must be labeled `EMULATOR` and never used to satisfy Gate B (docs/06 §2).

## Usage (Windows PowerShell)
```powershell
.\benchmark\run_gate_b.ps1 -OutDir benchmark\results
```

## Usage (Linux / macOS)
```bash
./benchmark/run_gate_b.sh benchmark/results
```
