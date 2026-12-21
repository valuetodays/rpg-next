# Engineering-only native launcher test. No release ZIP, RC2 or game window.
[CmdletBinding()]
param([switch]$KeepImage)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
Set-StrictMode -Version Latest
$repo = Split-Path -Parent $PSScriptRoot
$lib = Join-Path $repo 'launcher-desktop/build/install/launcher-desktop/lib'
$root = Join-Path $repo 'launcher-desktop/build/native-content-evidence'
$dest = Join-Path $root 'native app image'
$image = Join-Path $dest 'RpgNext'
$source = Join-Path $root 'updated content source'
$work = Join-Path $root 'unrelated working directory'
$exe = Join-Path $image 'RpgNext.exe'
$homeDir = Join-Path $image 'game-content'
$receipt = Join-Path $root 'receipt.txt'
$oldReceipt = $env:RPG_NEXT_SMOKE_RECEIPT
$oldPath = $env:Path
$oldJava = $env:JAVA_HOME
$nativePassed = $false
if (Test-Path $root) { Remove-Item $root -Recurse -Force }
New-Item $root,$dest,$work -ItemType Directory | Out-Null
$jars = @(Get-ChildItem $lib -Filter 'launcher-desktop-*.jar')
if ($jars.Count -ne 1) { throw 'Expected exactly one launcher JAR' }
$jpackage = Join-Path $env:JAVA_HOME 'bin/jpackage.exe'

function Engine-Hashes {
    $files = @((Get-Item $exe)) + @(Get-ChildItem (Join-Path $image 'app') -File -Recurse | Sort-Object FullName)
    foreach ($relative in @('runtime/bin/java.exe', 'runtime/bin/javaw.exe')) {
        $runtimeLauncher = Join-Path $image $relative
        if (Test-Path -LiteralPath $runtimeLauncher -PathType Leaf) {
            $files += Get-Item -LiteralPath $runtimeLauncher
        }
    }
    foreach ($file in $files) {
        "$($file.FullName.Substring($image.Length + 1)) $((Get-FileHash $file.FullName -Algorithm SHA256).Hash)"
    }
}

function Invoke-Native([string]$Label, [string[]]$GameArgs, [bool]$ExpectSuccess = $true,
                       [string]$ExpectedError = 'CONTENT_COMMAND_FAILED: Missing or linked content revision: missing') {
    $stdout = Join-Path $root "$Label.stdout.log"
    $stderr = Join-Path $root "$Label.stderr.log"
    # Start-Process joins ArgumentList; quote each complete argument to preserve spaces.
    $quoted = @($GameArgs | ForEach-Object { '"' + $_ + '"' })
    $process = Start-Process -FilePath $exe -ArgumentList $quoted -WorkingDirectory $work -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
    try {
        if (!$process.WaitForExit(90000)) {
            $process.Kill()
            throw "Native launcher timed out: $Label"
        }
        $code = $process.ExitCode
        "$Label exit=$code" | Add-Content (Join-Path $root 'process-results.txt')
        if ($ExpectSuccess -and $code -ne 0) { throw "Native launcher failed: $Label exit=$code" }
        if (!$ExpectSuccess) {
            if ($code -ne 2) { throw "Wrong native rejection status: $Label exit=$code" }
            $diagnostic = Get-Content $stderr -Raw
            if ($diagnostic -notmatch $ExpectedError) {
                throw "Missing expected native rejection diagnostic: $Label"
            }
        }
    } finally {
        $process.Dispose()
        foreach ($log in @($stdout,$stderr)) {
            if (Test-Path $log) { Get-Content $log -Tail 20 }
        }
    }
}

function Check-Revision([string]$Label, [string]$Revision) {
    Remove-Item $receipt -Force -ErrorAction SilentlyContinue
    Invoke-Native $Label @('--self-check')
    if (!(Test-Path $receipt)) { throw "Missing receipt: $Label" }
    $lines = @(Get-Content $receipt)
    if ($lines[0] -ne 'SELF_CHECK_PASS' -or $lines -notcontains 'content.source=external' -or
        $lines -notcontains "content.revision=$Revision" -or $lines -notcontains 'os.arch=amd64') {
        throw "Wrong native content: $Label"
    }
    $expectedSeconds = if ($Revision -eq 'native-update-test') { '13.0' } else { '12.0' }
    if ((Get-Content (Join-Path $root "$Label.stdout.log") -Raw) -notmatch "openingSeconds=$expectedSeconds") {
        throw "Wrong native opening duration: $Label"
    }
    $runtimeLine = @($lines | Where-Object { $_ -like 'java.home=*' })
    if ($runtimeLine.Count -ne 1) { throw 'Missing native runtime evidence' }
    if ([IO.Path]::GetFullPath($runtimeLine[0].Substring('java.home='.Length)) -ne
        [IO.Path]::GetFullPath((Join-Path $image 'runtime'))) {
        throw 'Native launcher used external Java'
    }
    Copy-Item $receipt (Join-Path $root "$Label-check.txt")
}

try {
    $packageArgs = @('--type','app-image','--name','RpgNext','--app-version','1.0.0',
        '--input',$lib,'--main-jar',$jars[0].Name,
        '--main-class','com.valuetodays.rpgnext.desktop.Lwjgl3Launcher',
        '--dest',$dest,'--java-options','--enable-native-access=ALL-UNNAMED',
        '--add-modules','java.se,jdk.unsupported,jdk.crypto.ec,jdk.zipfs,jdk.charsets')
    & $jpackage @packageArgs
    if ($LASTEXITCODE -ne 0 -or !(Test-Path $exe)) { throw 'Engineering jpackage failed' }
    & (Join-Path $repo 'tools/enable-windows-utf8-paths.ps1') -ImageDirectory $image
    if ($LASTEXITCODE -ne 0) { throw 'Could not enable UTF-8 Windows launcher paths' }
    $before = @(Engine-Hashes)
    $before | Set-Content (Join-Path $root 'engine-before.txt')
    # No installed JDK available to the child process.
    $env:Path = "$env:SystemRoot\System32;$env:SystemRoot"
    Remove-Item Env:JAVA_HOME -ErrorAction SilentlyContinue
    $env:RPG_NEXT_SMOKE_RECEIPT = $receipt
    Invoke-Native 'init' @('--init-content')
    $first = (Get-Content (Join-Path $homeDir 'active.txt') -Raw).Trim()
    Check-Revision 'initial' $first
    Invoke-Native 'export' @("--export-content=$source")
    $manifest = Join-Path $source 'content-pack.properties'
    $raw = Get-Content $manifest -Raw
    $changed = $raw.Replace("revision=$first", 'revision=native-update-test')
    if ($changed -eq $raw) { throw 'Missing source revision' }
    $changed | Set-Content $manifest -Encoding utf8NoBOM -NoNewline
    $chapter = Join-Path $source 'content/chapter-01-map-content.properties'
    $raw = Get-Content $chapter -Raw
    $changed = $raw.Replace('map.M01.name=青溪村', 'map.M01.name=Native Update Test')
    if ($changed -eq $raw) { throw 'Missing initial map name' }
    $changed | Set-Content $chapter -Encoding utf8NoBOM -NoNewline
    $opening = Join-Path $source 'content/opening.properties'
    $raw = Get-Content $opening -Raw
    $changed = $raw.Replace('shot.rainy_approach.seconds=4.2', 'shot.rainy_approach.seconds=5.2')
    if ($changed -eq $raw) { throw 'Missing opening duration' }
    $changed | Set-Content $opening -Encoding utf8NoBOM -NoNewline
    Invoke-Native 'install' @("--install-content=$source")
    Check-Revision 'before-activation' $first
    Invoke-Native 'activate' @('--activate-content=native-update-test')
    Check-Revision 'updated' 'native-update-test'
    Remove-Item $receipt -Force -ErrorAction SilentlyContinue
    Invoke-Native 'reject' @('--activate-content=missing') $false
    if (Test-Path $receipt) { throw 'Rejected command produced a success receipt' }
    if ((Get-Content (Join-Path $homeDir 'active.txt') -Raw).Trim() -ne 'native-update-test') {
        throw 'Rejected activation changed active pointer'
    }
    Check-Revision 'after-rejection' 'native-update-test'
    Invoke-Native 'rollback' @("--activate-content=$first")
    Check-Revision 'rolled-back' $first
    if ($KeepImage) {
        & (Join-Path $repo 'tools/e05/verify.ps1') -Image $image -Root $root -JavaHome $oldJava -Original $first
    }
    $after = @(Engine-Hashes)
    $after | Set-Content (Join-Path $root 'engine-after.txt')
    if (Compare-Object $before $after) { throw 'Native executable or app files changed' }
    'NATIVE_CONTENT_UPDATE_ROLLBACK_PASS' | Set-Content (Join-Path $root 'result.txt')
    $nativePassed = $true
} finally {
    $env:Path = $oldPath
    $env:JAVA_HOME = $oldJava
    $env:RPG_NEXT_SMOKE_RECEIPT = $oldReceipt
    # Keep only evidence, never upload or distribute the test app-image.
    if ((!$KeepImage -or !$nativePassed) -and (Test-Path $dest)) { Remove-Item $dest -Recurse -Force }
    if (Test-Path $source) { Remove-Item $source -Recurse -Force }
    if (Test-Path $work) { Remove-Item $work -Recurse -Force }
}
