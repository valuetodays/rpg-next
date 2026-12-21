# Use one already-built Java application distribution for update and rollback; no jpackage or RC2.
[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
Set-StrictMode -Version Latest
$repo = Split-Path -Parent $PSScriptRoot
$lib = Join-Path $repo 'launcher-desktop/build/install/launcher-desktop/lib'
$java = Join-Path $env:JAVA_HOME 'bin/java.exe'
$main = 'com.valuetodays.rpgnext.desktop.Lwjgl3Launcher'
$root = Join-Path $repo 'launcher-desktop/build/content-update-evidence'
if (Test-Path $root) { Remove-Item $root -Recurse -Force }
New-Item $root -ItemType Directory | Out-Null
$homeDir = Join-Path $root 'installed content'
$source = Join-Path $root 'new source'
$receipt = Join-Path $root 'self-check.txt'
$oldReceipt = $env:RPG_NEXT_SMOKE_RECEIPT
function Invoke-Game([string[]]$GameArgs, [bool]$ExpectSuccess = $true) {
    & $java '--enable-native-access=ALL-UNNAMED' '-cp' (Join-Path $lib '*') $main @GameArgs
    $code = $LASTEXITCODE
    if ($ExpectSuccess -and $code -ne 0) { throw "Launcher failed: $code" }
    if (!$ExpectSuccess -and $code -ne 2) { throw "Expected command rejection exit=2, got $code" }
}
function Check-Revision([string]$Revision) {
    Remove-Item $receipt -Force -ErrorAction SilentlyContinue
    $output = @(Invoke-Game @("--content-home=$homeDir", '--self-check'))
    $output | Write-Output
    $expectedSeconds = if ($Revision -eq 'chapter-01-update-test') { '13.0' } else { '12.0' }
    if (($output -join "`n") -notmatch "openingSeconds=$expectedSeconds") {
        throw "Wrong opening duration: $Revision"
    }
    $lines = @(Get-Content $receipt)
    if ($lines[0] -ne 'SELF_CHECK_PASS' -or $lines -notcontains 'content.source=external' -or $lines -notcontains "content.revision=$Revision") {
        throw "Wrong active content: $Revision"
    }
    Copy-Item $receipt (Join-Path $root "$Revision-check.txt") -Force
}
function Jar-Hashes {
    Get-ChildItem $lib -Filter '*.jar' | Sort-Object Name | ForEach-Object {
        "$($_.Name) $((Get-FileHash $_.FullName -Algorithm SHA256).Hash)"
    }
}
try {
    $env:RPG_NEXT_SMOKE_RECEIPT = $receipt
    $before = @(Jar-Hashes)
    if ($before.Count -lt 3) { throw 'Missing built distribution' }
    $before | Set-Content (Join-Path $root 'jars-before.txt')
    Invoke-Game @("--content-home=$homeDir", '--init-content')
    $first = (Get-Content (Join-Path $homeDir 'active.txt') -Raw).Trim()
    Check-Revision $first
    Invoke-Game @("--export-content=$source")
    $manifest = Join-Path $source 'content-pack.properties'
    $raw = Get-Content $manifest -Raw
    $raw.Replace("revision=$first", 'revision=chapter-01-update-test') | Set-Content $manifest -Encoding utf8NoBOM -NoNewline
    $chapter = Join-Path $source 'content/chapter-01-map-content.properties'
    (Get-Content $chapter -Raw).Replace('map.M01.name=青溪村', 'map.M01.name=新版青溪村') | Set-Content $chapter -Encoding utf8NoBOM -NoNewline
    $opening = Join-Path $source 'content/opening.properties'
    $raw = Get-Content $opening -Raw
    $changed = $raw.Replace('shot.rainy_approach.seconds=4.2', 'shot.rainy_approach.seconds=5.2')
    if ($changed -eq $raw) { throw 'Missing opening duration' }
    $changed | Set-Content $opening -Encoding utf8NoBOM -NoNewline
    Invoke-Game @("--content-home=$homeDir", "--install-content=$source")
    Check-Revision $first
    Invoke-Game @("--content-home=$homeDir", '--activate-content=chapter-01-update-test')
    Check-Revision 'chapter-01-update-test'
    Invoke-Game @("--content-home=$homeDir", '--activate-content=missing') $false
    Check-Revision 'chapter-01-update-test'
    Invoke-Game @("--content-home=$homeDir", "--activate-content=$first")
    Check-Revision $first
    $after = @(Jar-Hashes)
    $after | Set-Content (Join-Path $root 'jars-after.txt')
    if (Compare-Object $before $after) { throw 'Engine JARs changed' }
    'CONTENT_UPDATE_ROLLBACK_PASS' | Set-Content (Join-Path $root 'result.txt')
} finally {
    $env:RPG_NEXT_SMOKE_RECEIPT = $oldReceipt
}
