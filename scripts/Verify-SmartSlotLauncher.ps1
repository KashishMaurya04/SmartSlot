#Requires -Version 5.1
<#
.SYNOPSIS
  Focused regression checks for Start-SmartSlot.ps1 (syntax + DetectOnly).
#>
[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$launcher = Join-Path $root 'Start-SmartSlot.ps1'

Write-Host "Verifying launcher: $launcher"

$tokens = $null
$errors = $null
[void][System.Management.Automation.Language.Parser]::ParseFile($launcher, [ref]$tokens, [ref]$errors)
if ($errors -and $errors.Count -gt 0) {
    $errors | ForEach-Object { Write-Host ("PARSE ERROR: " + $_.ToString()) }
    Write-Error "Start-SmartSlot.ps1 failed syntax validation."
    exit 1
}
Write-Host "Syntax validation: OK"

# Fresh process, no SMARTSLOT_DB_* variables, Windows PowerShell 5.1-compatible host when available.
$psExe = Join-Path $env:SystemRoot 'System32\WindowsPowerShell\v1.0\powershell.exe'
if (-not (Test-Path -LiteralPath $psExe)) {
    $psExe = (Get-Command powershell -ErrorAction Stop).Source
}

$envClear = @(
    '$env:SMARTSLOT_DB_URL = $null',
    '$env:SMARTSLOT_DB_USER = $null',
    '$env:SMARTSLOT_DB_PASSWORD = $null',
    "& `"$launcher`" -DetectOnly"
) -join '; '

$proc = Start-Process -FilePath $psExe -ArgumentList @(
    '-NoProfile',
    '-NonInteractive',
    '-ExecutionPolicy', 'Bypass',
    '-Command', $envClear
) -WorkingDirectory $root -Wait -PassThru -NoNewWindow

if ($proc.ExitCode -ne 0) {
    Write-Error "DetectOnly launcher check failed with exit code $($proc.ExitCode)"
    exit $proc.ExitCode
}

Write-Host "DetectOnly in fresh Windows PowerShell process: OK (exit 0)"
exit 0
