# Parse tool scripts without executing their Windows-specific operations.
[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$tools = Split-Path -Parent $PSScriptRoot
$tokens = $null
$errors = $null
$null = [System.Management.Automation.Language.Parser]::ParseInput('param(', [ref]$tokens, [ref]$errors)
if (@($errors).Count -eq 0) {
    throw 'PowerShell parser self-check did not reject malformed input'
}
$files = @(Get-ChildItem -LiteralPath $tools -Filter '*.ps1' -Recurse -File)
if ($files.Count -eq 0) {
    throw 'No PowerShell verification scripts found'
}
$localEntry = Join-Path $tools 'verify-local-ci.ps1'
$entryChecked = $false
foreach ($file in $files) {
    $tokens = $null
    $errors = $null
    $ast = [System.Management.Automation.Language.Parser]::ParseFile($file.FullName, [ref]$tokens, [ref]$errors)
    if (@($errors).Count -ne 0) {
        $errors | ForEach-Object { Write-Host "$($file.Name): $($_.Extent.StartLineNumber): $($_.Message)" }
        throw "PowerShell syntax check failed: $($file.FullName)"
    }
    if ($file.FullName -eq $localEntry) {
        $names = @($ast.ParamBlock.Parameters | ForEach-Object { $_.Name.VariablePath.UserPath })
        if (($names -join ',') -ne 'ExpectedCommit,ScopeBase') {
            throw 'Unexpected local CI parameter list'
        }
        $steps = @($ast.FindAll({
            param($node)
            $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -eq 'Invoke-Step'
        }, $true))
        if ($steps.Count -ne 1) {
            throw 'Expected one Invoke-Step definition'
        }
        $entryChecked = $true
    }
    Write-Host "PARSE_PASS $($file.Name)"
}
if (!$entryChecked) {
    throw 'Local CI entry was not checked'
}
Write-Host "POWERSHELL_SYNTAX_PASS scripts=$($files.Count)"
