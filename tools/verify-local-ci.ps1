# Local mirror of the ordinary Windows PR CI. Engineering validation only.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^[0-9a-fA-F]{40}
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$repo = Split-Path -Parent $PSScriptRoot
$started = [DateTimeOffset]::Now
$timer = [Diagnostics.Stopwatch]::StartNew()
$runId = 'rpg-next-' + $ExpectedCommit.Substring(0,12) + '-' + $started.UtcDateTime.ToString('yyyyMMddTHHmmssfffZ')
$evidenceRoot = Join-Path ([IO.Path]::GetTempPath()) 'rpg-next'
New-Item -ItemType Directory -Path $evidenceRoot -Force | Out-Null
$out = Join-Path $evidenceRoot $runId
$zip = "$out.zip"
New-Item -ItemType Directory -Path $out | Out-Null
$meta = Join-Path $out 'summary.txt'
$status = 'FAIL'
$failure = ''
$buildStarted = $false
$oldSha = $env:GITHUB_SHA
$oldSummary = $env:GITHUB_STEP_SUMMARY
$oldPath = $env:Path
function Record([string]$Line) {
    $Line | Add-Content -LiteralPath $meta -Encoding utf8
    Write-Host $Line
}
function Invoke-Step([string]$Name, [string]$Command, [string[]]$Arguments) {
    $step = [Diagnostics.Stopwatch]::StartNew()
    Record "STEP_START $Name $([DateTimeOffset]::Now.ToString('o'))"
    & $Command @Arguments 2>&1 | Tee-Object -FilePath (Join-Path $out "$Name.log") | Out-Host
    $code = $LASTEXITCODE
    Record "STEP_END $Name exit=$code elapsed_ms=$($step.ElapsedMilliseconds)"
    if ($code -ne 0) {
        throw "$Name failed with exit code $code"
    }
}
function Copy-Report([IO.FileInfo]$File) {
    $relative = [IO.Path]::GetRelativePath($repo, $File.FullName)
    $target = Join-Path $out $relative
    New-Item -ItemType Directory -Path (Split-Path -Parent $target) -Force | Out-Null
    Copy-Item -LiteralPath $File.FullName -Destination $target
}
Push-Location $repo
try {
    Record "START $($started.ToString('o'))"
    Record "expected_commit=$ExpectedCommit"
    Record "os=$([Environment]::OSVersion.VersionString)"
    Record "architecture=$([Runtime.InteropServices.RuntimeInformation]::OSArchitecture)"
    Record "pwsh=$($PSVersionTable.PSVersion)"
    if (!$IsWindows -or $PSVersionTable.PSVersion.Major -lt 7) {
        throw 'Requires Windows and PowerShell 7 (pwsh)'
    }
    $actual = (& git rev-parse HEAD).Trim()
    if ($LASTEXITCODE -ne 0 -or $actual -ne $ExpectedCommit) {
        throw "Unexpected HEAD: $actual"
    }
    Record "actual_commit=$actual"
    $dirty = @(& git status --porcelain)
    if ($LASTEXITCODE -ne 0 -or $dirty.Count -ne 0) {
        throw 'Requires a clean checkout; use a fresh detached worktree'
    }
    if (!$env:JAVA_HOME -or !(Test-Path (Join-Path $env:JAVA_HOME 'bin/jpackage.exe'))) {
        throw 'Set JAVA_HOME to a full JDK 25 installation (including jpackage)'
    }
    $javaBin = Join-Path $env:JAVA_HOME 'bin'
    $env:Path = "$javaBin;$env:Path"
    $javaVersion = (& (Join-Path $javaBin 'java.exe') -version 2>&1 | Out-String)
    Record $javaVersion.Trim()
    if ($LASTEXITCODE -ne 0 -or $javaVersion -notmatch 'version "25[.\s"+-]') {
        throw 'JAVA_HOME does not identify JDK 25'
    }
    $env:GITHUB_SHA = $actual
    $env:GITHUB_STEP_SUMMARY = Join-Path $out 'desktop-step-summary.md'
    # Use this PowerShell installation. Get-Command may return multiple
    # Windows Store execution aliases and expand Source to a path array.
    $pwsh = Join-Path $PSHOME 'pwsh.exe'
    if (!(Test-Path -LiteralPath $pwsh -PathType Leaf)) {
        throw "Cannot locate pwsh.exe in the current PowerShell installation: $PSHOME"
    }
    Record "pwsh_executable=$pwsh"
    $buildStarted = $true
    Invoke-Step '01-build-test' (Join-Path $repo 'gradlew.bat') @('clean','test','build','--no-build-cache')
    Invoke-Step '02-install-dist' (Join-Path $repo 'gradlew.bat') @(':launcher-desktop:installDist')
    Invoke-Step '03-content-update' $pwsh @('-NoProfile','-File',(Join-Path $PSScriptRoot 'verify-content-update.ps1'))
    Invoke-Step '04-native-e05' $pwsh @('-NoProfile','-File',(Join-Path $PSScriptRoot 'verify-native-content.ps1'),'-KeepImage')
    Invoke-Step '05-desktop' $pwsh @('-NoProfile','-File',(Join-Path $PSScriptRoot 'verify-desktop.ps1'))
    $results = Join-Path $repo 'launcher-desktop/build/desktop-evidence/results.txt'
    if (!(Test-Path -LiteralPath $results)) {
        throw 'Missing actual desktop results'
    }
    # Optional CI-04A observation. The five stages above always run first.
    if ($ScopeBase) {
        $python = (Get-Command python -CommandType Application | Select-Object -First 1).Source
        if (!$python) {
            throw 'Python 3.10+ is required for optional scope observation'
        }
        Record "scope_base=$ScopeBase"
        Invoke-Step '06-policy-tests' $python @('-B','-m','unittest','discover','-s','tools/ci','-v')
        Invoke-Step '07-scope-plan' $python @('-B','tools/ci/shadow.py','plan','--event','pull_request','--head',$actual,'--base',$ScopeBase,'--out',(Join-Path $out 'scope-plan.json'))
    }
    $after = (& git rev-parse HEAD).Trim()
    if ($LASTEXITCODE -ne 0 -or $after -ne $ExpectedCommit) {
        throw 'HEAD changed during validation'
    }
    $dirty = @(& git status --porcelain)
    if ($LASTEXITCODE -ne 0 -or $dirty.Count -ne 0) {
        throw 'Checkout changed during validation'
    }
    $status = if (Select-String -LiteralPath $results -Pattern 'BLOCKED_ENVIRONMENT' -Quiet) {
        'BLOCKED_ENVIRONMENT'
    } else {
        'PASS'
    }
} catch {
    $failure = $_.Exception.Message
    Record "ERROR $failure"
} finally {
    try {
        if ($buildStarted) {
            foreach ($module in @('engine-core','engine-gdx','launcher-desktop')) {
                $testDir = Join-Path $repo "$module/build/test-results/test"
                if (Test-Path -LiteralPath $testDir) {
                    Get-ChildItem -LiteralPath $testDir -Filter '*.xml' -File | ForEach-Object { Copy-Report $_ }
                }
            }
            foreach ($kind in @('content-update-evidence','native-content-evidence','desktop-evidence')) {
                $dir = Join-Path $repo "launcher-desktop/build/$kind"
                if (Test-Path -LiteralPath $dir) {
                    Get-ChildItem -LiteralPath $dir -File | Where-Object Extension -in @('.txt','.log') | ForEach-Object { Copy-Report $_ }
                    if ($kind -eq 'desktop-evidence') {
                        Get-ChildItem -LiteralPath $dir -Directory | ForEach-Object {
                            Get-ChildItem -LiteralPath $_.FullName -Filter '*.png' -File | ForEach-Object { Copy-Report $_ }
                        }
                    }
                }
            }
        }
    } catch {
        $status = 'FAIL'
        Record "EVIDENCE_ERROR $($_.Exception.Message)"
    }
    $env:GITHUB_SHA = $oldSha
    $env:GITHUB_STEP_SUMMARY = $oldSummary
    $env:Path = $oldPath
    Pop-Location
    Record "RESULT $status"
    Record "END $([DateTimeOffset]::Now.ToString('o')) elapsed_ms=$($timer.ElapsedMilliseconds)"
    Compress-Archive -Path (Join-Path $out '*') -DestinationPath $zip
    Write-Host "EVIDENCE_ROOT=$evidenceRoot"
    Write-Host "EVIDENCE_DIR=$out"
    Write-Host "EVIDENCE_ZIP=$zip"
    Write-Host "ZIP_SHA256=$((Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash)"
}
if ($status -ne 'PASS') {
    exit 1
}
)][string]$ExpectedCommit,
    [ValidatePattern('^[0-9a-fA-F]{40}
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$repo = Split-Path -Parent $PSScriptRoot
$started = [DateTimeOffset]::Now
$timer = [Diagnostics.Stopwatch]::StartNew()
$runId = 'rpg-next-' + $ExpectedCommit.Substring(0,12) + '-' + $started.UtcDateTime.ToString('yyyyMMddTHHmmssfffZ')
$evidenceRoot = Join-Path ([IO.Path]::GetTempPath()) 'rpg-next'
New-Item -ItemType Directory -Path $evidenceRoot -Force | Out-Null
$out = Join-Path $evidenceRoot $runId
$zip = "$out.zip"
New-Item -ItemType Directory -Path $out | Out-Null
$meta = Join-Path $out 'summary.txt'
$status = 'FAIL'
$failure = ''
$buildStarted = $false
$oldSha = $env:GITHUB_SHA
$oldSummary = $env:GITHUB_STEP_SUMMARY
$oldPath = $env:Path
function Record([string]$Line) {
    $Line | Add-Content -LiteralPath $meta -Encoding utf8
    Write-Host $Line
}
function Invoke-Step([string]$Name, [string]$Command, [string[]]$Arguments) {
    $step = [Diagnostics.Stopwatch]::StartNew()
    Record "STEP_START $Name $([DateTimeOffset]::Now.ToString('o'))"
    & $Command @Arguments 2>&1 | Tee-Object -FilePath (Join-Path $out "$Name.log") | Out-Host
    $code = $LASTEXITCODE
    Record "STEP_END $Name exit=$code elapsed_ms=$($step.ElapsedMilliseconds)"
    if ($code -ne 0) {
        throw "$Name failed with exit code $code"
    }
}
function Copy-Report([IO.FileInfo]$File) {
    $relative = [IO.Path]::GetRelativePath($repo, $File.FullName)
    $target = Join-Path $out $relative
    New-Item -ItemType Directory -Path (Split-Path -Parent $target) -Force | Out-Null
    Copy-Item -LiteralPath $File.FullName -Destination $target
}
Push-Location $repo
try {
    Record "START $($started.ToString('o'))"
    Record "expected_commit=$ExpectedCommit"
    Record "os=$([Environment]::OSVersion.VersionString)"
    Record "architecture=$([Runtime.InteropServices.RuntimeInformation]::OSArchitecture)"
    Record "pwsh=$($PSVersionTable.PSVersion)"
    if (!$IsWindows -or $PSVersionTable.PSVersion.Major -lt 7) {
        throw 'Requires Windows and PowerShell 7 (pwsh)'
    }
    $actual = (& git rev-parse HEAD).Trim()
    if ($LASTEXITCODE -ne 0 -or $actual -ne $ExpectedCommit) {
        throw "Unexpected HEAD: $actual"
    }
    Record "actual_commit=$actual"
    $dirty = @(& git status --porcelain)
    if ($LASTEXITCODE -ne 0 -or $dirty.Count -ne 0) {
        throw 'Requires a clean checkout; use a fresh detached worktree'
    }
    if (!$env:JAVA_HOME -or !(Test-Path (Join-Path $env:JAVA_HOME 'bin/jpackage.exe'))) {
        throw 'Set JAVA_HOME to a full JDK 25 installation (including jpackage)'
    }
    $javaBin = Join-Path $env:JAVA_HOME 'bin'
    $env:Path = "$javaBin;$env:Path"
    $javaVersion = (& (Join-Path $javaBin 'java.exe') -version 2>&1 | Out-String)
    Record $javaVersion.Trim()
    if ($LASTEXITCODE -ne 0 -or $javaVersion -notmatch 'version "25[.\s"+-]') {
        throw 'JAVA_HOME does not identify JDK 25'
    }
    $env:GITHUB_SHA = $actual
    $env:GITHUB_STEP_SUMMARY = Join-Path $out 'desktop-step-summary.md'
    # Use this PowerShell installation. Get-Command may return multiple
    # Windows Store execution aliases and expand Source to a path array.
    $pwsh = Join-Path $PSHOME 'pwsh.exe'
    if (!(Test-Path -LiteralPath $pwsh -PathType Leaf)) {
        throw "Cannot locate pwsh.exe in the current PowerShell installation: $PSHOME"
    }
    Record "pwsh_executable=$pwsh"
    $buildStarted = $true
    Invoke-Step '01-build-test' (Join-Path $repo 'gradlew.bat') @('clean','test','build','--no-build-cache')
    Invoke-Step '02-install-dist' (Join-Path $repo 'gradlew.bat') @(':launcher-desktop:installDist')
    Invoke-Step '03-content-update' $pwsh @('-NoProfile','-File',(Join-Path $PSScriptRoot 'verify-content-update.ps1'))
    Invoke-Step '04-native-e05' $pwsh @('-NoProfile','-File',(Join-Path $PSScriptRoot 'verify-native-content.ps1'),'-KeepImage')
    Invoke-Step '05-desktop' $pwsh @('-NoProfile','-File',(Join-Path $PSScriptRoot 'verify-desktop.ps1'))
    $results = Join-Path $repo 'launcher-desktop/build/desktop-evidence/results.txt'
    if (!(Test-Path -LiteralPath $results)) {
        throw 'Missing actual desktop results'
    }
    $after = (& git rev-parse HEAD).Trim()
    if ($LASTEXITCODE -ne 0 -or $after -ne $ExpectedCommit) {
        throw 'HEAD changed during validation'
    }
    $dirty = @(& git status --porcelain)
    if ($LASTEXITCODE -ne 0 -or $dirty.Count -ne 0) {
        throw 'Checkout changed during validation'
    }
    $status = if (Select-String -LiteralPath $results -Pattern 'BLOCKED_ENVIRONMENT' -Quiet) {
        'BLOCKED_ENVIRONMENT'
    } else {
        'PASS'
    }
} catch {
    $failure = $_.Exception.Message
    Record "ERROR $failure"
} finally {
    try {
        if ($buildStarted) {
            foreach ($module in @('engine-core','engine-gdx','launcher-desktop')) {
                $testDir = Join-Path $repo "$module/build/test-results/test"
                if (Test-Path -LiteralPath $testDir) {
                    Get-ChildItem -LiteralPath $testDir -Filter '*.xml' -File | ForEach-Object { Copy-Report $_ }
                }
            }
            foreach ($kind in @('content-update-evidence','native-content-evidence','desktop-evidence')) {
                $dir = Join-Path $repo "launcher-desktop/build/$kind"
                if (Test-Path -LiteralPath $dir) {
                    Get-ChildItem -LiteralPath $dir -File | Where-Object Extension -in @('.txt','.log') | ForEach-Object { Copy-Report $_ }
                    if ($kind -eq 'desktop-evidence') {
                        Get-ChildItem -LiteralPath $dir -Directory | ForEach-Object {
                            Get-ChildItem -LiteralPath $_.FullName -Filter '*.png' -File | ForEach-Object { Copy-Report $_ }
                        }
                    }
                }
            }
        }
    } catch {
        $status = 'FAIL'
        Record "EVIDENCE_ERROR $($_.Exception.Message)"
    }
    $env:GITHUB_SHA = $oldSha
    $env:GITHUB_STEP_SUMMARY = $oldSummary
    $env:Path = $oldPath
    Pop-Location
    Record "RESULT $status"
    Record "END $([DateTimeOffset]::Now.ToString('o')) elapsed_ms=$($timer.ElapsedMilliseconds)"
    Compress-Archive -Path (Join-Path $out '*') -DestinationPath $zip
    Write-Host "EVIDENCE_ROOT=$evidenceRoot"
    Write-Host "EVIDENCE_DIR=$out"
    Write-Host "EVIDENCE_ZIP=$zip"
    Write-Host "ZIP_SHA256=$((Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash)"
}
if ($status -ne 'PASS') {
    exit 1
}
)][string]$ScopeBase
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$repo = Split-Path -Parent $PSScriptRoot
$started = [DateTimeOffset]::Now
$timer = [Diagnostics.Stopwatch]::StartNew()
$runId = 'rpg-next-' + $ExpectedCommit.Substring(0,12) + '-' + $started.UtcDateTime.ToString('yyyyMMddTHHmmssfffZ')
$evidenceRoot = Join-Path ([IO.Path]::GetTempPath()) 'rpg-next'
New-Item -ItemType Directory -Path $evidenceRoot -Force | Out-Null
$out = Join-Path $evidenceRoot $runId
$zip = "$out.zip"
New-Item -ItemType Directory -Path $out | Out-Null
$meta = Join-Path $out 'summary.txt'
$status = 'FAIL'
$failure = ''
$buildStarted = $false
$oldSha = $env:GITHUB_SHA
$oldSummary = $env:GITHUB_STEP_SUMMARY
$oldPath = $env:Path
function Record([string]$Line) {
    $Line | Add-Content -LiteralPath $meta -Encoding utf8
    Write-Host $Line
}
function Invoke-Step([string]$Name, [string]$Command, [string[]]$Arguments) {
    $step = [Diagnostics.Stopwatch]::StartNew()
    Record "STEP_START $Name $([DateTimeOffset]::Now.ToString('o'))"
    & $Command @Arguments 2>&1 | Tee-Object -FilePath (Join-Path $out "$Name.log") | Out-Host
    $code = $LASTEXITCODE
    Record "STEP_END $Name exit=$code elapsed_ms=$($step.ElapsedMilliseconds)"
    if ($code -ne 0) {
        throw "$Name failed with exit code $code"
    }
}
function Copy-Report([IO.FileInfo]$File) {
    $relative = [IO.Path]::GetRelativePath($repo, $File.FullName)
    $target = Join-Path $out $relative
    New-Item -ItemType Directory -Path (Split-Path -Parent $target) -Force | Out-Null
    Copy-Item -LiteralPath $File.FullName -Destination $target
}
Push-Location $repo
try {
    Record "START $($started.ToString('o'))"
    Record "expected_commit=$ExpectedCommit"
    Record "os=$([Environment]::OSVersion.VersionString)"
    Record "architecture=$([Runtime.InteropServices.RuntimeInformation]::OSArchitecture)"
    Record "pwsh=$($PSVersionTable.PSVersion)"
    if (!$IsWindows -or $PSVersionTable.PSVersion.Major -lt 7) {
        throw 'Requires Windows and PowerShell 7 (pwsh)'
    }
    $actual = (& git rev-parse HEAD).Trim()
    if ($LASTEXITCODE -ne 0 -or $actual -ne $ExpectedCommit) {
        throw "Unexpected HEAD: $actual"
    }
    Record "actual_commit=$actual"
    $dirty = @(& git status --porcelain)
    if ($LASTEXITCODE -ne 0 -or $dirty.Count -ne 0) {
        throw 'Requires a clean checkout; use a fresh detached worktree'
    }
    if (!$env:JAVA_HOME -or !(Test-Path (Join-Path $env:JAVA_HOME 'bin/jpackage.exe'))) {
        throw 'Set JAVA_HOME to a full JDK 25 installation (including jpackage)'
    }
    $javaBin = Join-Path $env:JAVA_HOME 'bin'
    $env:Path = "$javaBin;$env:Path"
    $javaVersion = (& (Join-Path $javaBin 'java.exe') -version 2>&1 | Out-String)
    Record $javaVersion.Trim()
    if ($LASTEXITCODE -ne 0 -or $javaVersion -notmatch 'version "25[.\s"+-]') {
        throw 'JAVA_HOME does not identify JDK 25'
    }
    $env:GITHUB_SHA = $actual
    $env:GITHUB_STEP_SUMMARY = Join-Path $out 'desktop-step-summary.md'
    # Use this PowerShell installation. Get-Command may return multiple
    # Windows Store execution aliases and expand Source to a path array.
    $pwsh = Join-Path $PSHOME 'pwsh.exe'
    if (!(Test-Path -LiteralPath $pwsh -PathType Leaf)) {
        throw "Cannot locate pwsh.exe in the current PowerShell installation: $PSHOME"
    }
    Record "pwsh_executable=$pwsh"
    $buildStarted = $true
    Invoke-Step '01-build-test' (Join-Path $repo 'gradlew.bat') @('clean','test','build','--no-build-cache')
    Invoke-Step '02-install-dist' (Join-Path $repo 'gradlew.bat') @(':launcher-desktop:installDist')
    Invoke-Step '03-content-update' $pwsh @('-NoProfile','-File',(Join-Path $PSScriptRoot 'verify-content-update.ps1'))
    Invoke-Step '04-native-e05' $pwsh @('-NoProfile','-File',(Join-Path $PSScriptRoot 'verify-native-content.ps1'),'-KeepImage')
    Invoke-Step '05-desktop' $pwsh @('-NoProfile','-File',(Join-Path $PSScriptRoot 'verify-desktop.ps1'))
    $results = Join-Path $repo 'launcher-desktop/build/desktop-evidence/results.txt'
    if (!(Test-Path -LiteralPath $results)) {
        throw 'Missing actual desktop results'
    }
    $after = (& git rev-parse HEAD).Trim()
    if ($LASTEXITCODE -ne 0 -or $after -ne $ExpectedCommit) {
        throw 'HEAD changed during validation'
    }
    $dirty = @(& git status --porcelain)
    if ($LASTEXITCODE -ne 0 -or $dirty.Count -ne 0) {
        throw 'Checkout changed during validation'
    }
    $status = if (Select-String -LiteralPath $results -Pattern 'BLOCKED_ENVIRONMENT' -Quiet) {
        'BLOCKED_ENVIRONMENT'
    } else {
        'PASS'
    }
} catch {
    $failure = $_.Exception.Message
    Record "ERROR $failure"
} finally {
    try {
        if ($buildStarted) {
            foreach ($module in @('engine-core','engine-gdx','launcher-desktop')) {
                $testDir = Join-Path $repo "$module/build/test-results/test"
                if (Test-Path -LiteralPath $testDir) {
                    Get-ChildItem -LiteralPath $testDir -Filter '*.xml' -File | ForEach-Object { Copy-Report $_ }
                }
            }
            foreach ($kind in @('content-update-evidence','native-content-evidence','desktop-evidence')) {
                $dir = Join-Path $repo "launcher-desktop/build/$kind"
                if (Test-Path -LiteralPath $dir) {
                    Get-ChildItem -LiteralPath $dir -File | Where-Object Extension -in @('.txt','.log') | ForEach-Object { Copy-Report $_ }
                    if ($kind -eq 'desktop-evidence') {
                        Get-ChildItem -LiteralPath $dir -Directory | ForEach-Object {
                            Get-ChildItem -LiteralPath $_.FullName -Filter '*.png' -File | ForEach-Object { Copy-Report $_ }
                        }
                    }
                }
            }
        }
    } catch {
        $status = 'FAIL'
        Record "EVIDENCE_ERROR $($_.Exception.Message)"
    }
    $env:GITHUB_SHA = $oldSha
    $env:GITHUB_STEP_SUMMARY = $oldSummary
    $env:Path = $oldPath
    Pop-Location
    Record "RESULT $status"
    Record "END $([DateTimeOffset]::Now.ToString('o')) elapsed_ms=$($timer.ElapsedMilliseconds)"
    Compress-Archive -Path (Join-Path $out '*') -DestinationPath $zip
    Write-Host "EVIDENCE_ROOT=$evidenceRoot"
    Write-Host "EVIDENCE_DIR=$out"
    Write-Host "EVIDENCE_ZIP=$zip"
    Write-Host "ZIP_SHA256=$((Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash)"
}
if ($status -ne 'PASS') {
    exit 1
}
