#Requires -Version 5.1
<#
.SYNOPSIS
  Launches SmartSlot without requiring SMARTSLOT_DB_* environment variables each session.

.DESCRIPTION
  Resolves the SmartSlot project directory from this script location, builds if needed,
  and starts the desktop application via Maven exec:java.

  Database credentials are loaded by the Java application from:
    1. Explicit SMARTSLOT_DB_* environment variables (if any are set), otherwise
    2. %LOCALAPPDATA%\SmartSlot (non-secret settings + Windows DPAPI-protected password)

  This script never contains or prints a database password.

  Native tools such as "java -version" write to stderr by design. This launcher captures
  stdout/stderr through System.Diagnostics.Process so Windows PowerShell 5.1 does not
  treat stderr redirection as a terminating NativeCommandError under ErrorAction Stop.

.PARAMETER SkipBuild
  Skip "mvn -q -DskipTests package" and start the application immediately.

.PARAMETER DetectOnly
  Validate Java/Maven detection and exit without building or launching the UI.
  Intended for launcher regression checks.

.EXAMPLE
  .\Start-SmartSlot.ps1

.EXAMPLE
  .\Start-SmartSlot.ps1 -SkipBuild

.EXAMPLE
  .\Start-SmartSlot.ps1 -DetectOnly
#>
[CmdletBinding()]
param(
    [switch]$SkipBuild,
    [switch]$DetectOnly
)

$ErrorActionPreference = 'Stop'

function Get-CommandPath {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Name
    )
    $cmd = Get-Command -Name $Name -ErrorAction SilentlyContinue
    if ($null -eq $cmd) {
        return $null
    }
    if ($cmd.Path) {
        return $cmd.Path
    }
    if ($cmd.Source) {
        return $cmd.Source
    }
    return $null
}

function Invoke-NativeCaptured {
    <#
    .SYNOPSIS
      Runs a native executable and captures stdout, stderr, and exit code without
      treating stderr output as a PowerShell terminating error.
    #>
    param(
        [Parameter(Mandatory = $true)]
        [string]$FilePath,
        [string[]]$ArgumentList = @()
    )

    if (-not (Test-Path -LiteralPath $FilePath)) {
        throw "Executable not found: $FilePath"
    }

    $quotedArgs = @()
    if ($ArgumentList -and $ArgumentList.Count -gt 0) {
        $quotedArgs = @(foreach ($arg in $ArgumentList) {
            if ($null -eq $arg) { '""'; continue }
            $text = [string]$arg
            if ($text -match '[\s"]') {
                '"' + ($text -replace '"', '\"') + '"'
            }
            else {
                $text
            }
        })
    }
    $argString = [string]::Join(' ', $quotedArgs)

    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true
    $psi.WorkingDirectory = (Get-Location).Path

    # .cmd/.bat cannot be started with UseShellExecute=false; wrap via cmd.exe.
    if ($FilePath -match '\.(cmd|bat)$') {
        $psi.FileName = $env:ComSpec
        if ([string]::IsNullOrWhiteSpace($argString)) {
            $psi.Arguments = '/d /c "' + $FilePath + '"'
        }
        else {
            $psi.Arguments = '/d /c "' + $FilePath + '" ' + $argString
        }
    }
    else {
        $psi.FileName = $FilePath
        $psi.Arguments = $argString
    }

    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $psi
    try {
        # Output is small for version probes; synchronous read is safe here.
        [void]$process.Start()
        $stdout = $process.StandardOutput.ReadToEnd()
        $stderr = $process.StandardError.ReadToEnd()
        $process.WaitForExit()
        return [pscustomobject]@{
            ExitCode = $process.ExitCode
            StdOut   = $stdout
            StdErr   = $stderr
            Combined = (($stdout + $stderr).Trim())
        }
    }
    finally {
        if ($null -ne $process) {
            $process.Dispose()
        }
    }
}

function Invoke-NativeConsole {
    <#
    .SYNOPSIS
      Runs a native executable attached to the current console (no stderr→ErrorRecord).
      Exit code is returned; stderr alone is never treated as failure.
    #>
    param(
        [Parameter(Mandatory = $true)]
        [string]$FilePath,
        [Parameter(Mandatory = $true)]
        [string[]]$ArgumentList
    )

    $argString = ''
    if ($ArgumentList -and $ArgumentList.Count -gt 0) {
        $quoted = foreach ($arg in $ArgumentList) {
            if ($null -eq $arg) { '""'; continue }
            $text = [string]$arg
            if ($text -match '[\s"]') {
                '"' + ($text -replace '"', '\"') + '"'
            }
            else {
                $text
            }
        }
        $argString = [string]::Join(' ', $quoted)
    }

    $process = Start-Process -FilePath $FilePath -ArgumentList $argString -WorkingDirectory (Get-Location).Path -NoNewWindow -Wait -PassThru
    return [int]$process.ExitCode
}

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location -LiteralPath $ProjectRoot

Write-Host "SmartSlot launcher"
Write-Host "  Project : $ProjectRoot"

$mvnPath = Get-CommandPath -Name 'mvn'
if (-not $mvnPath) {
    Write-Error "Maven (mvn) was not found on PATH. Install Maven 3.9+ and retry."
    exit 1
}

$javaPath = Get-CommandPath -Name 'java'
if (-not $javaPath) {
    Write-Error "Java was not found on PATH. Install Java 21 and retry."
    exit 1
}

$javaProbe = Invoke-NativeCaptured -FilePath $javaPath -ArgumentList @('-version')
if ($javaProbe.ExitCode -ne 0) {
    Write-Error ("Java version check failed with exit code {0}. Details: {1}" -f $javaProbe.ExitCode, $javaProbe.Combined)
    exit $javaProbe.ExitCode
}
$javaVersionLine = ($javaProbe.Combined -split "(`r`n|`n)") | Where-Object { $_ -and $_.Trim() } | Select-Object -First 1
Write-Host "  Java    : $javaVersionLine"

$mvnProbe = Invoke-NativeCaptured -FilePath $mvnPath -ArgumentList @('-version')
if ($mvnProbe.ExitCode -ne 0) {
    Write-Error ("Maven version check failed with exit code {0}. Details: {1}" -f $mvnProbe.ExitCode, $mvnProbe.Combined)
    exit $mvnProbe.ExitCode
}
$mvnVersionLine = ($mvnProbe.Combined -split "(`r`n|`n)") |
    Where-Object { $_ -match '(?i)^Apache Maven\s+' } |
    Select-Object -First 1
if (-not $mvnVersionLine) {
    $mvnVersionLine = ($mvnProbe.Combined -split "(`r`n|`n)") | Where-Object { $_ -and $_.Trim() } | Select-Object -First 1
}
Write-Host "  Maven   : $mvnVersionLine"

$urlSet = [bool]$env:SMARTSLOT_DB_URL
$userSet = [bool]$env:SMARTSLOT_DB_USER
$pwdSet = -not [string]::IsNullOrEmpty($env:SMARTSLOT_DB_PASSWORD)
Write-Host "  Env URL set=$urlSet USER set=$userSet PASSWORD set=$pwdSet"
Write-Host "  Local config directory: $env:LOCALAPPDATA\SmartSlot"
Write-Host "  (Passwords are never printed by this launcher.)"

if ($DetectOnly) {
    Write-Host "DetectOnly: Java and Maven checks succeeded; not building or launching the UI."
    exit 0
}

if (-not $SkipBuild) {
    Write-Host "Building SmartSlot (mvn -q -DskipTests package)..."
    $packageExit = Invoke-NativeConsole -FilePath $mvnPath -ArgumentList @('-q', '-DskipTests', 'package')
    if ($packageExit -ne 0) {
        Write-Error "Maven package failed with exit code $packageExit"
        exit $packageExit
    }
}

Write-Host "Starting SmartSlot..."
$appExit = Invoke-NativeConsole -FilePath $mvnPath -ArgumentList @(
    '-q',
    'exec:java',
    '-Dexec.mainClass=com.smartslot.app.SmartSlotApplication'
)
if ($appExit -ne 0) {
    Write-Error "SmartSlot exited with code $appExit. If configuration is missing, complete Database settings in the UI."
}
exit $appExit
