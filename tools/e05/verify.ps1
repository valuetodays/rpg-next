# Invoked by verify-native-content.ps1 inside its disposable app-image and evidence scope.
param([string]$Image, [string]$Root, [string]$JavaHome, [string]$Original)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$timer = [Diagnostics.Stopwatch]::StartNew()
$evidence = Join-Path $Root 'e05.txt'
$tools = Join-Path $repo 'engine-gdx/build/e05'
$app = Join-Path $Image 'app'
$pack = Join-Path $Root 'trial pack'
$saves = Join-Path $Root 'trial saves'
$trial = 'e05-trial'
$java = Join-Path $JavaHome 'bin/java.exe'
$cp = "$app\*;$tools\e05-driver.jar;$tools\deps\*"
function Record-E05([string]$Line) {
    $Line | Add-Content $evidence -Encoding utf8
    Write-Host $Line
}
function Tool-Hashes {
    Get-ChildItem $tools -Recurse -File | Sort-Object FullName | ForEach-Object {
        "$($_.Name) $((Get-FileHash $_.FullName -Algorithm SHA256).Hash)"
    }
}
function Java-Hashes {
    foreach ($module in @('engine-core','engine-gdx','launcher-desktop')) {
        $dir = Join-Path $repo "$module/src/main/java"
        Get-ChildItem $dir -Filter '*.java' -File -Recurse | Sort-Object FullName | ForEach-Object {
            "$($_.FullName.Substring($repo.Length + 1)) $((Get-FileHash $_.FullName).Hash)"
        }
    }
}
function Content-Hashes([string]$Directory) {
    Get-ChildItem $Directory -File -Recurse | Sort-Object FullName | ForEach-Object {
        if ($_.Extension -notin @('.properties','.json','.tmj','.tsj','.png')) {
            throw "Unexpected external file: $_"
        }
        "$($_.FullName.Substring($Directory.Length + 1)) $((Get-FileHash $_.FullName).Hash)"
    }
}
function Test-Frozen {
    if (Compare-Object $before @(Engine-Hashes)) { throw 'E05 app changed' }
    if (Compare-Object $toolBaseline @(Tool-Hashes)) { throw 'E05 driver changed' }
}
function Test-Active([string]$Revision) {
    if ((Get-Content (Join-Path $homeDir 'active.txt') -Raw).Trim() -cne $Revision) {
        throw "Unexpected E05 pointer, expected $Revision"
    }
}
function Invoke-Phase([string]$Phase, [string]$Revision) {
    Test-Frozen
    Test-Active $Revision
    Record-E05 "BEGIN $Phase"
    & $java -cp $cp com.valuetodays.rpgnext.gdx.E05Acceptance $Phase $saves $Revision $app |
        ForEach-Object { Record-E05 $_ }
    if ($LASTEXITCODE -ne 0) { throw "E05 failed in $Phase" }
    Test-Frozen
}
function Replace-Value([string]$File, [string]$From, [string]$To) {
    $raw = [IO.File]::ReadAllText($File)
    if (!$raw.Contains($From)) { throw "Missing $From in $File" }
    [IO.File]::WriteAllText($File, $raw.Replace($From, $To))
}
function Add-Lines([string]$File, [string]$Lines) {
    [IO.File]::AppendAllText($File, [Environment]::NewLine + $Lines + [Environment]::NewLine)
}
function New-Trial {
    Invoke-Native 'e05-export' @("--export-content=$pack")
    $manifest = Join-Path $pack 'content-pack.properties'
    $chapter = Join-Path $pack 'content/chapter-01-map-content.properties'
    $art = Join-Path $pack 'content/chapter-01-story-art.properties'
    Replace-Value $manifest "revision=$Original" "revision=$trial"
    foreach ($file in @($manifest,$chapter)) {
        Replace-Value $file 'maps=M01,M02,M03,M04,M05,M07,M08' 'maps=M01,M02,M03,M04,M05,M07,M08,M90,M91,M92'
    }
    $room = [IO.File]::ReadAllText((Join-Path $repo 'engine-gdx/src/test/resources/fixtures/e05/inn-template.tmj'))
    foreach ($row in @('M90,M91,tutor,clerk','M91,M92,scout,judge','M92,M01,master,xuyan')) {
        $id,$target,$actor,$second = $row.Split(',')
        $relative = "maps/chapter-01/$id.tmj"
        $map = $room.Replace('"M02"',('"' + $id + '"')).Replace('"M01"',('"' + $target + '"'))
        $map = $map.Replace('"innkeeper"',('"' + $actor + '"')).Replace('"xuyan"',('"' + $second + '"'))
        $map = $map.Replace('"临溪客栈"',('"演练场' + $id.Substring(2) + '"'))
        [IO.File]::WriteAllText((Join-Path $pack $relative), $map)
        Add-Lines $manifest "map.$id=$relative"
    }
    Replace-Value $chapter 'story.tasks=main,kite,kite_repair' 'story.tasks=main,kite,kite_repair,trial,parcel'
    Replace-Value $chapter 'map.M01.events=enter_home,enter_inn,' 'map.M01.events=trial_finish,enter_home,enter_inn,'
    Add-Lines $chapter ([IO.File]::ReadAllText((Join-Path $PSScriptRoot 'story.properties')))
    Add-Lines $art ([IO.File]::ReadAllText((Join-Path $PSScriptRoot 'art.properties')))
    $baseFile = Join-Path $pack 'content/chapter-01-base.properties'
    $baseText = [IO.File]::ReadAllText($baseFile) -replace '(?m)^ending.title=[^\r\n]+','ending.title=演练完成' -replace '(?m)^ending.text=[^\r\n]+','ending.text=已返回青溪村。'
    [IO.File]::WriteAllText($baseFile, $baseText)
    $extra = Get-Content (Join-Path $PSScriptRoot 'rules.json') -Raw | ConvertFrom-Json
    foreach ($key in @('skills','companions','items','encounters')) {
        $fileName = if ($key -eq 'companions') { 'growth' } else { $key }
        $file = Join-Path $pack "content/$fileName.json"
        $data = Get-Content $file -Raw | ConvertFrom-Json
        $data.$key = @($data.$key) + @($extra.$key)
        [IO.File]::WriteAllText($file, ($data | ConvertTo-Json -Depth 32))
    }

}
try {
    Record-E05 "START $([DateTimeOffset]::Now.ToString('o')) commit=$env:GITHUB_SHA"
    foreach ($entry in $before) {
        if ($entry -match '\.(exe|jar) ') { Record-E05 "BINARY $entry" }
    }
    $javaBaseline = @(Java-Hashes)
    $javaBaseline | Set-Content (Join-Path $Root 'e05-java-before.txt')
    $toolBaseline = @(Tool-Hashes)
    $toolBaseline | Set-Content (Join-Path $Root 'e05-tools.txt')
    New-Item $saves -ItemType Directory | Out-Null
    Invoke-Phase 'baseline' $Original
    New-Trial
    $expectedFiles = @(Content-Hashes $pack)
    $expectedFiles | Set-Content (Join-Path $Root 'e05-content.txt')
    Invoke-Native 'e05-install' @("--install-content=$pack")
    Test-Active $Original
    $installed = Join-Path $homeDir "versions/$trial"
    if (Compare-Object $expectedFiles @(Content-Hashes $installed)) { throw 'Installed files differ' }
    Invoke-Native 'e05-activate' @("--activate-content=$trial")
    Check-Revision 'e05-updated' $trial
    Invoke-Phase 'live' $trial
    Invoke-Phase 'live-restart' $trial
    Invoke-Phase 'upgrade' $trial
    Invoke-Phase 'upgrade-restart' $trial
    Replace-Value (Join-Path $pack 'content-pack.properties') "revision=$trial" 'revision=e05-invalid'
    Replace-Value (Join-Path $pack 'content/chapter-01-map-content.properties') 'trial.entry.event=trial_intro' 'trial.entry.event=missing_opener'
    Invoke-Native 'e05-invalid' @("--install-content=$pack") $false 'CONTENT_COMMAND_FAILED: .*Unknown opener'
    if (Test-Path (Join-Path $homeDir 'versions/e05-invalid')) { throw 'Invalid version published' }
    Test-Active $trial
    Check-Revision 'e05-rejected' $trial
    Record-E05 'REJECT_PASS invalid opener, pointer unchanged'
    Invoke-Native 'e05-rollback' @("--activate-content=$Original")
    Check-Revision 'e05-original' $Original
    Invoke-Phase 'rollback' $Original
    Get-ChildItem $saves -File | Sort-Object Name | ForEach-Object {
        Record-E05 "SAVE $($_.Name) $((Get-FileHash $_.FullName).Hash)"
    }
    $javaAfter = @(Java-Hashes)
    $javaAfter | Set-Content (Join-Path $Root 'e05-java-after.txt')
    if (Compare-Object $javaBaseline $javaAfter) { throw 'Production Java changed' }
    if (Compare-Object $expectedFiles @(Content-Hashes $installed)) { throw 'Installed trial changed' }
    Record-E05 "UNCHANGED java=$($javaAfter.Count) content=$($expectedFiles.Count) app=$($before.Count)"
    Record-E05 'E05_FROZEN_ENGINE_PASS'
} catch {
    Record-E05 "FAIL $($_.Exception.Message)"
    throw
} finally {
    Record-E05 "END $([DateTimeOffset]::Now.ToString('o')) elapsed=$($timer.Elapsed)"
    if (Test-Path $pack) { Remove-Item $pack -Recurse -Force }
}
