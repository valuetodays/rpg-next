# Windows x64 portable candidate. Run from any working directory with JDK 25.
[CmdletBinding()]
param([switch]$DesktopSmoke)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$repo = Split-Path -Parent $PSScriptRoot
$out = Join-Path $repo 'launcher-desktop/build/windows-candidate'
$image = Join-Path $out 'RpgNext'
$zip = Join-Path $out 'RpgNext-1.0.0-rc1-windows-x64.zip'

function Invoke-Checked([string]$Program, [string[]]$Arguments) {
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Program exited $LASTEXITCODE" }
}

function Invoke-Smoke([string]$Mode, [string]$Expected, [string]$AppImage = $image, [string]$ReceiptName = "$Mode.txt") {
    $receipt = Join-Path $out $ReceiptName
    $stdout = "$receipt.stdout.log"
    $stderr = "$receipt.stderr.log"
    Remove-Item $receipt,$stdout,$stderr -Force -ErrorAction SilentlyContinue
    Write-Host "Smoke: $Mode; image=$AppImage; pathLength=$($AppImage.Length)"
    $oldPath = $env:Path
    $oldJava = $env:JAVA_HOME
    $oldReceipt = $env:RPG_NEXT_SMOKE_RECEIPT
    try {
        # No external Java on PATH or JAVA_HOME; launch the actual native EXE.
        $env:Path = "$env:SystemRoot\System32;$env:SystemRoot"
        Remove-Item Env:JAVA_HOME -ErrorAction SilentlyContinue
        $env:RPG_NEXT_SMOKE_RECEIPT = $receipt
        $process = Start-Process -FilePath (Join-Path $AppImage 'RpgNext.exe') -ArgumentList "--$Mode" -WorkingDirectory $AppImage -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
        try {
            if (!$process.WaitForExit(90000)) {
                $process.Kill()
                throw "$Mode timed out"
            }
            if ($process.ExitCode -ne 0) { throw "$Mode exited $($process.ExitCode)" }
        } finally {
            $process.Dispose()
            foreach ($log in @($stdout,$stderr)) {
                if (Test-Path $log) { Get-Content $log -Tail 40 }
            }
        }
        if (!(Test-Path $receipt)) { throw "$Mode produced no success receipt" }
        $lines = @(Get-Content $receipt)
        if ($lines[0] -ne $Expected -or $lines -notcontains 'os.arch=amd64') {
            throw "Invalid $Mode receipt"
        }
        $runtimeLine = $lines | Where-Object { $_ -like 'java.home=*' }
        $actual = [IO.Path]::GetFullPath($runtimeLine.Substring('java.home='.Length))
        $expectedRuntime = [IO.Path]::GetFullPath((Join-Path $AppImage 'runtime'))
        if ($actual -ne $expectedRuntime) { throw "External runtime used: $actual" }
        Get-Content $receipt
    } finally {
        $env:Path = $oldPath
        $env:JAVA_HOME = $oldJava
        $env:RPG_NEXT_SMOKE_RECEIPT = $oldReceipt
    }
}

if ($DesktopSmoke) {
    Invoke-Smoke 'desktop-smoke' 'DESKTOP_SMOKE_PASS'
    exit 0
}
if ($env:OS -ne 'Windows_NT' -or ![Environment]::Is64BitProcess -or $env:PROCESSOR_ARCHITECTURE -ne 'AMD64') {
    throw 'Windows x64 PowerShell required'
}
if (!$env:JAVA_HOME) { throw 'JAVA_HOME must point to JDK 25' }
$jpackage = Join-Path $env:JAVA_HOME 'bin/jpackage.exe'
if (!(Test-Path $jpackage)) { throw 'jpackage not found' }
$version = & $jpackage --version
if ($LASTEXITCODE -ne 0 -or "$version" -notmatch '^25(\.|$)') { throw "JDK 25 required: $version" }

Push-Location $repo
try {
    Invoke-Checked '.\gradlew.bat' @(':launcher-desktop:installDist', '--no-build-cache')
    $lib = Join-Path $repo 'launcher-desktop/build/install/launcher-desktop/lib'
    $jars = @(Get-ChildItem $lib -Filter 'launcher-desktop-*.jar')
    if ($jars.Count -ne 1) { throw 'Expected one launcher jar' }
    if (Test-Path $out) { Remove-Item $out -Recurse -Force }
    New-Item $out -ItemType Directory | Out-Null
    Invoke-Checked $jpackage @('--type','app-image','--name','RpgNext','--app-version','1.0.0',
        '--input',$lib,'--main-jar',$jars[0].Name,
        '--main-class','com.valuetodays.rpgnext.desktop.Lwjgl3Launcher',
        '--dest',$out,'--java-options','--enable-native-access=ALL-UNNAMED',
        '--add-modules','java.se,jdk.unsupported,jdk.crypto.ec,jdk.zipfs,jdk.charsets')
    & (Join-Path $repo 'tools/enable-windows-utf8-paths.ps1') -ImageDirectory $image
    if ($LASTEXITCODE -ne 0) { throw 'Could not enable UTF-8 Windows launcher paths' }
    foreach ($required in @('RpgNext.exe','app','runtime','runtime/legal')) {
        if (!(Test-Path (Join-Path $image $required))) { throw "Missing package entry: $required" }
    }
    Copy-Item 'docs/release/PLAYER-README.md' (Join-Path $image 'PLAYER-README.md')
    Copy-Item 'ASSET-LICENSES.md' (Join-Path $image 'ASSET-LICENSES.md')
    # Preserve dependency notices already distributed in JARs, also expose them for inspection.
    $notices = Join-Path $image 'THIRD-PARTY-NOTICES'
    New-Item $notices -ItemType Directory | Out-Null
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $manifest = foreach ($jar in Get-ChildItem $lib -Filter '*.jar' | Sort-Object Name) {
        $archive = [IO.Compression.ZipFile]::OpenRead($jar.FullName)
        try {
            $n = 0
            foreach ($entry in $archive.Entries) {
                if ($entry.Name -match '^(LICENSE|NOTICE|COPYING|COPYRIGHT)([._-].*)?$' -and $entry.Length -gt 0) {
                    $n++
                    $target = Join-Path $notices "$($jar.BaseName)-$n-$($entry.Name)"
                    [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target, $true)
                }
            }
            "$($jar.Name) SHA256=$((Get-FileHash $jar.FullName -Algorithm SHA256).Hash) notices=$n"
        } finally {
            $archive.Dispose()
        }
    }
    $manifest | Set-Content (Join-Path $notices 'dependencies.txt') -Encoding UTF8
    $commit = & git rev-parse HEAD
    if ($LASTEXITCODE -ne 0) { throw 'Cannot determine source commit' }
    @("RPG Next 1.0.0-rc1", "commit=$commit", "jpackage=$version", "platform=windows-x64") |
        Set-Content (Join-Path $image 'BUILD-INFO.txt') -Encoding UTF8
    $java = Join-Path $env:JAVA_HOME 'bin/java.exe'
    Invoke-Checked $java @('-cp', (Join-Path $lib '*'),
        'com.valuetodays.rpgnext.desktop.Lwjgl3Launcher', "--content-home=$(Join-Path $image 'game-content')", '--init-content')
    Invoke-Smoke 'self-check' 'SELF_CHECK_PASS'
    $receiptLines = @(Get-Content (Join-Path $out 'self-check.txt'))
    if ($receiptLines -notcontains 'content.source=external' -or $receiptLines -notcontains "content.revision=$((Get-Content (Join-Path $image 'game-content/active.txt') -Raw).Trim())") {
        throw 'Packaged launcher did not select installed content'
    }
    [IO.Compression.ZipFile]::CreateFromDirectory($image, $zip, [IO.Compression.CompressionLevel]::Optimal, $true)
    "$((Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant())  $([IO.Path]::GetFileName($zip))" |
        Set-Content "$zip.sha256" -Encoding ascii
    # Validate the bytes the player downloads, from a new location with spaces and Unicode.
    $digest = (Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant()
    $declaredDigest = (Get-Content "$zip.sha256" -Raw).Trim().Split(' ')[0]
    if ($digest -ne $declaredDigest) { throw 'Archive checksum mismatch' }
    # Keep relocation, spaces and Unicode independent; collect all outcomes before failing.
    $cases = [ordered]@{
        ascii = 'player-install'
        spaces = 'player install'
        unicode = ('player install ' + [char]0x6E38 + [char]0x620F)
    }
    $failures = @()
    $results = foreach ($case in $cases.GetEnumerator()) {
        $extracted = Join-Path $out $case.Value
        New-Item $extracted -ItemType Directory | Out-Null
        try {
            [IO.Compression.ZipFile]::ExtractToDirectory($zip, $extracted)
            $extractedImage = Join-Path $extracted 'RpgNext'
            foreach ($required in @('RpgNext.exe','app','runtime','runtime/legal','PLAYER-README.md','BUILD-INFO.txt','THIRD-PARTY-NOTICES/dependencies.txt','ASSET-LICENSES.md','game-content/active.txt','game-content/versions')) {
                if (!(Test-Path (Join-Path $extractedImage $required))) { throw "Missing archive entry: $required" }
            }
            foreach ($mapping in @(@('docs/release/PLAYER-README.md','PLAYER-README.md'), @('ASSET-LICENSES.md','ASSET-LICENSES.md'))) {
                $sourceHash = (Get-FileHash -LiteralPath $mapping[0] -Algorithm SHA256).Hash
                $archiveHash = (Get-FileHash -LiteralPath (Join-Path $extractedImage $mapping[1]) -Algorithm SHA256).Hash
                if ($sourceHash -ne $archiveHash) {
                    throw "Delivery document differs from source: $($mapping[1])"
                }
            }
            Write-Host "DELIVERY_DOCUMENTS_MATCH $($case.Key)"
            Invoke-Smoke 'self-check' 'SELF_CHECK_PASS' $extractedImage "archive-$($case.Key)-self-check.txt" | Out-Host
            $active = (Get-Content (Join-Path $extractedImage 'game-content/active.txt') -Raw).Trim()
            $receiptLines = @(Get-Content (Join-Path $out "archive-$($case.Key)-self-check.txt"))
            if ($receiptLines -notcontains 'content.source=external' -or $receiptLines -notcontains "content.revision=$active") {
                throw 'Relocated launcher did not select installed content'
            }
            "$($case.Key)=PASS"
        } catch {
            $reason = $_.Exception.Message
            $failures += "$($case.Key): $reason"
            "$($case.Key)=FAIL: $reason"
        } finally {
            Remove-Item $extracted -Recurse -Force
        }
    }
    $results | Set-Content (Join-Path $out 'archive-path-results.txt') -Encoding UTF8
    $results | Out-Host
    if ($failures.Count -gt 0) { throw "Archive path validation failed: $($failures -join '; ')" }
    Write-Host "Candidate created: $zip"
} finally {
    Pop-Location
}
