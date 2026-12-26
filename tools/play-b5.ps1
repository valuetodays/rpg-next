#Requires -Version 7.0
[CmdletBinding()]
param(
    [string]$Zip = (Join-Path $HOME 'Downloads/rpg-next-D26.09C3-B5a.zip'),
    [switch]$CheckOnly
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$start = Get-Date
$repo = Split-Path -Parent $PSScriptRoot
$previous = $env:RPG_NEXT_B5_PACK
Write-Host "START $start"
Push-Location $repo
try {
    $archive = (Resolve-Path -LiteralPath $Zip).Path
    if ((Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash -ne '1fbdd4cd526e2ca3b256b28678faadb5b0c0d5f71ef8bc4ecee37fdf1d900979') {
        throw 'Unexpected B5 ZIP. Use the original archive without repacking.'
    }
    $run = Join-Path ([IO.Path]::GetTempPath()) ('rpg-next-b5-' + [Guid]::NewGuid().ToString('N'))
    Expand-Archive -LiteralPath $archive -DestinationPath $run
    $root = Join-Path $run 'chapter-01-art-d26-09c3-b5a'
    $env:RPG_NEXT_B5_PACK = Join-Path $root 'content-pack'
    Write-Host "Pack $env:RPG_NEXT_B5_PACK"
    & ./gradlew.bat :launcher-desktop:installDist :engine-gdx:test --tests 'com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.b5ConsolidatedRouteAndEnding' --rerun --no-build-cache
    if ($LASTEXITCODE -ne 0) {
        throw "B5 regression failed ($LASTEXITCODE)"
    }
    $report = Join-Path $repo 'engine-gdx/build/test-results/test/TEST-com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.xml'
    if (-not (Select-String -LiteralPath $report -SimpleMatch 'B5_ROUTE_PASS chapter-01-art-d26-09c3-b5a' -Quiet)) {
        throw 'Missing external B5 route receipt'
    }
    & pwsh -NoProfile -File (Join-Path $root 'Verify-ArtCandidate.ps1') -Repo $repo
    if ($LASTEXITCODE -ne 0) {
        throw "B5 desktop self-check failed ($LASTEXITCODE)"
    }
    Write-Host "B5_ROUTE_PASS elapsed=$([math]::Round(((Get-Date)-$start).TotalSeconds, 1))s"
    if (-not $CheckOnly) {
        $java = Join-Path $env:JAVA_HOME 'bin/java.exe'
        $cp = 'engine-gdx/build/classes/java/test;engine-gdx/build/resources/test;launcher-desktop/build/install/launcher-desktop/lib/*'
        & $java '--enable-native-access=ALL-UNNAMED' -cp $cp com.valuetodays.rpgnext.gdx.DebugWalkLauncher $env:RPG_NEXT_B5_PACK
        if ($LASTEXITCODE -ne 0) {
            throw "Debug Walk failed ($LASTEXITCODE)"
        }
    }
} finally {
    $env:RPG_NEXT_B5_PACK = $previous
    Pop-Location
    Write-Host "END $(Get-Date) elapsed=$([math]::Round(((Get-Date)-$start).TotalSeconds, 1))s"
}
