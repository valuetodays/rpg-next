# D24 desktop-only evidence. Consumes engineering app-image; never releases it.
[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$repo = Split-Path -Parent $PSScriptRoot
$native = Join-Path $repo 'launcher-desktop/build/native-content-evidence/native app image'
$root = Join-Path $repo 'launcher-desktop/build/desktop-evidence'
if (Test-Path $root) { Remove-Item $root -Recurse -Force }
New-Item $root -ItemType Directory | Out-Null
$work = Join-Path $root 'work'
New-Item $work -ItemType Directory | Out-Null
$oldPath = $env:Path
$oldJava = $env:JAVA_HOME
$oldReceipt = $env:RPG_NEXT_SMOKE_RECEIPT
$oldEvidence = $env:RPG_NEXT_DESKTOP_EVIDENCE
$unicode = Join-Path $root ('install ' + [char]0x6E38 + [char]0x620F)
$results = [ordered]@{}
function Run-Check([string]$Label, [string]$Image, [string]$Mode, [string]$Expected) {
    $receipt = Join-Path $root "$Label.txt"
    $evidence = Join-Path $root $Label
    New-Item $evidence -ItemType Directory | Out-Null
    $env:RPG_NEXT_SMOKE_RECEIPT = $receipt
    $env:RPG_NEXT_DESKTOP_EVIDENCE = $evidence
    $stdout = Join-Path $root "$Label.stdout.log"
    $stderr = Join-Path $root "$Label.stderr.log"
    $process = Start-Process -FilePath (Join-Path $Image 'RpgNext.exe') -ArgumentList $Mode -WorkingDirectory $work -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
    try {
        if (!$process.WaitForExit(90000)) {
            $process.Kill()
            $process.WaitForExit()
            throw "$Label timed out"
        }
        if ($process.ExitCode -ne 0) { throw "$Label exit=$($process.ExitCode)" }
        if (!(Test-Path $receipt)) { throw "$Label missing receipt" }
        $lines = @(Get-Content $receipt)
        $revision = (Get-Content (Join-Path $Image 'game-content/active.txt') -Raw).Trim()
        if ($lines[0] -ne $Expected -or $lines -notcontains 'content.source=external' -or
            $lines -notcontains "content.revision=$revision") { throw "$Label invalid content receipt" }
        $runtimeLine = @($lines | Where-Object { $_ -like 'java.home=*' })
        if ($runtimeLine.Count -ne 1 -or [IO.Path]::GetFullPath($runtimeLine[0].Substring('java.home='.Length)) -ne
            [IO.Path]::GetFullPath((Join-Path $Image 'runtime'))) { throw "$Label invalid runtime receipt" }
        if ($Mode -eq '--desktop-smoke') {
            foreach ($required in @('desktop.save=isolated-roundtrip-cleaned','desktop.input=synthetic-key-actions','desktop.framebuffer=nonuniform')) {
                if ($lines -notcontains $required) { throw "$Label missing $required" }
            }
            foreach ($name in @('title','exploration','menu','restored')) {
                $png = Join-Path $evidence "$name.png"
                if (!(Test-Path $png) -or (Get-Item $png).Length -lt 100) { throw "$Label missing screenshot $name" }
            }
        }
    } finally {
        $process.Dispose()
        foreach ($log in @($stdout,$stderr)) {
            if (Test-Path $log) { Get-Content $log -Tail 30 }
        }
    }
}
function Record-Check([string]$Label, [scriptblock]$Action) {
    try {
        & $Action
        $results[$Label] = 'PASS'
    } catch {
        $results[$Label] = "FAIL: $($_.Exception.Message)"
    }
    "$Label=$($results[$Label])" | Write-Host
}
try {
    $env:Path = "$env:SystemRoot\System32;$env:SystemRoot"
    Remove-Item Env:JAVA_HOME -ErrorAction SilentlyContinue
    $image = Join-Path $native 'RpgNext'
    Record-Check 'desktop-spaces' { Run-Check 'desktop-spaces' $image '--desktop-smoke' 'DESKTOP_SMOKE_PASS' }
    # Independent path check: a desktop failure must not skip the Unicode headless check.
    Record-Check 'unicode-self-check' {
        New-Item $unicode -ItemType Directory | Out-Null
        Move-Item $image (Join-Path $unicode 'RpgNext')
        Run-Check 'unicode-self-check' (Join-Path $unicode 'RpgNext') '--self-check' 'SELF_CHECK_PASS'
    }
    if ($results['unicode-self-check'] -eq 'PASS') {
        Record-Check 'desktop-unicode' { Run-Check 'desktop-unicode' (Join-Path $unicode 'RpgNext') '--desktop-smoke' 'DESKTOP_SMOKE_PASS' }
    } else {
        $results['desktop-unicode'] = 'NOT_RUN: Unicode self-check failed'
    }
} finally {
    $env:Path = $oldPath
    $env:JAVA_HOME = $oldJava
    $env:RPG_NEXT_SMOKE_RECEIPT = $oldReceipt
    $env:RPG_NEXT_DESKTOP_EVIDENCE = $oldEvidence
    $results.GetEnumerator() | ForEach-Object { "$($_.Key)=$($_.Value)" } | Set-Content (Join-Path $root 'results.txt')
    if (Test-Path $native) { Remove-Item $native -Recurse -Force }
    if (Test-Path $unicode) { Remove-Item $unicode -Recurse -Force }
    if (Test-Path $work) { Remove-Item $work -Recurse -Force }
}
if ($results.Count -ne 3 -or @($results.Values | Where-Object { $_ -ne 'PASS' }).Count -gt 0) {
    throw 'Desktop evidence incomplete; see results.txt (separate from headless CI)'
}
