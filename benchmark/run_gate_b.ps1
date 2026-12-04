param(
    [string]$OutDir = "benchmark\results"
)

$ErrorActionPreference = "Continue"
$Pkg = "com.pbl.mobileopt"
$Timestamp = Get-Date -Format "yyyy-MM-ddTHH-mm-ss"
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$OutFile = Join-Path $OutDir "gate_b_$Timestamp.txt"

$Serial = (adb get-serialno 2>$null)
$Build = (adb shell getprop ro.build.display.id 2>$null)
$Sdk = (adb shell getprop ro.build.version.sdk 2>$null)

@(
    "=== Mobile Optimization Daemon — Gate B Measurement ==="
    "Timestamp: $Timestamp"
    "Package: $Pkg"
    "Device Serial: $Serial"
    "Android Build: $Build (SDK $Sdk)"
    ""
) | Out-File -FilePath $OutFile -Encoding utf8

function Run-Cmd {
    param([string]$Label, [string]$Cmd)
    "--- $Label ---" | Add-Content $OutFile
    "CMD: $Cmd" | Add-Content $OutFile
    try {
        $res = Invoke-Expression $Cmd 2>&1
        if ($LASTEXITCODE -ne 0 -or -not $res) {
            "UNAVAILABLE" | Add-Content $OutFile
        } else {
            $res | Add-Content $OutFile
        }
    } catch {
        "UNAVAILABLE" | Add-Content $OutFile
    }
    "" | Add-Content $OutFile
}

Run-Cmd "Cold Start (B8, run 1 of 10)" "adb shell am start -W -n $Pkg/.MainActivity"
Run-Cmd "Foreground Meminfo (B3)" "adb shell dumpsys meminfo $Pkg | Select-String -Pattern 'TOTAL|PSS'"
Run-Cmd "Battery Status" "adb shell dumpsys battery"
Run-Cmd "Wakeups / Alarms (B2)" "adb shell dumpsys alarm | Select-String -Pattern 'mobileopt'"
Run-Cmd "GfxInfo Framestats (B9)" "adb shell dumpsys gfxinfo $Pkg framestats"
Run-Cmd "DB Size (B6, debug only)" "adb shell run-as $Pkg ls -l databases/"

Write-Host "Gate B snapshot written to $OutFile"
