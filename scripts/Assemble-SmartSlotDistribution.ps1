#Requires -Version 5.1
<#
.SYNOPSIS
  Assembles a demonstration distribution folder with the shaded SmartSlot JAR.
.DESCRIPTION
  Expects `mvn -DskipTests package` to have produced target/smartslot-*-all.jar.
  Never copies DPAPI secrets, .env, _evidence, or database dumps into the distribution.
#>
[CmdletBinding()]
param(
    [string]$ProjectRoot = ''
)

$ErrorActionPreference = 'Stop'
if ([string]::IsNullOrWhiteSpace($ProjectRoot)) {
    if (-not [string]::IsNullOrWhiteSpace($PSScriptRoot)) {
        $ProjectRoot = Split-Path -Parent $PSScriptRoot
    } elseif ($MyInvocation.MyCommand.Path) {
        $ProjectRoot = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
    } else {
        throw 'Cannot resolve ProjectRoot. Pass -ProjectRoot explicitly.'
    }
}
Set-Location -LiteralPath $ProjectRoot

$version = '0.1.0-SNAPSHOT'
$shaded = Join-Path $ProjectRoot "target\smartslot-$version-all.jar"
if (-not (Test-Path -LiteralPath $shaded)) {
    throw "Shaded JAR not found: $shaded. Run: mvn -DskipTests package"
}

$distRoot = Join-Path $ProjectRoot "dist\SmartSlot-$version"
if (Test-Path -LiteralPath $distRoot) {
    Remove-Item -LiteralPath $distRoot -Recurse -Force
}
New-Item -ItemType Directory -Force -Path $distRoot | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $distRoot 'docs') | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $distRoot 'licenses') | Out-Null

Copy-Item -LiteralPath $shaded -Destination (Join-Path $distRoot 'SmartSlot.jar')

$launcher = @'
#Requires -Version 5.1
# Demonstration launcher for the packaged SmartSlot.jar (no Maven required).
# Uses the same DPAPI / SMARTSLOT_DB_* configuration as the development app.
# Never embeds database passwords.
$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$jar = Join-Path $here 'SmartSlot.jar'
if (-not (Test-Path -LiteralPath $jar)) { throw "SmartSlot.jar not found next to this script." }
if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw "Java was not found on PATH. Install Java 21 and retry."
}
Write-Host "Starting SmartSlot from packaged JAR..."
Write-Host "  Config: SMARTSLOT_DB_* if set, otherwise %LOCALAPPDATA%\SmartSlot (DPAPI)"
Write-Host "  Passwords are never printed by this launcher."
& java -jar $jar
exit $LASTEXITCODE
'@
Set-Content -LiteralPath (Join-Path $distRoot 'Start-SmartSlot.ps1') -Value $launcher -Encoding UTF8

$docCopies = @(
    'INSTALLATION_AND_STARTUP_GUIDE.md',
    'SMARTSLOT_STARTUP_AND_CONFIGURATION_GUIDE.md',
    'FIRST_DEMONSTRATION_SCRIPT.md',
    'FIRST_DEMONSTRATION_READINESS_CHECKLIST.md',
    'DEMONSTRATION_FAILURE_RECOVERY_GUIDE.md',
    'DATABASE_BACKUP_AND_RECOVERY_GUIDE.md',
    'RELEASE_PACKAGING_GUIDE.md'
)
foreach ($name in $docCopies) {
    $src = Join-Path $ProjectRoot "docs\$name"
    if (Test-Path -LiteralPath $src) {
        Copy-Item -LiteralPath $src -Destination (Join-Path $distRoot "docs\$name")
    }
}

$license = @"
SmartSlot demonstration distribution
====================================
Application code: SmartSlot project (MCA academic desktop application).

Third-party runtime components (see Maven coordinates / upstream licenses):
- FlatLaf (com.formdev:flatlaf)
- MySQL Connector/J (com.mysql:mysql-connector-j)
- JNA / JNA Platform (net.java.dev.jna)
- SLF4J (org.slf4j)
- Apache PDFBox (org.apache.pdfbox:pdfbox) — Apache License 2.0
- DejaVu Fonts (embedded for PDF export) — see licenses\DejaVu-LICENSE.txt

Consult each dependency's upstream LICENSE for redistribution terms.
This folder must NOT contain database dumps, .env files, or DPAPI credential blobs.
"@
Set-Content -LiteralPath (Join-Path $distRoot 'licenses\THIRD_PARTY_NOTICES.txt') -Value $license -Encoding UTF8

$dejavuLicense = Join-Path $ProjectRoot 'src\main\resources\fonts\DejaVu-LICENSE.txt'
if (Test-Path -LiteralPath $dejavuLicense) {
    Copy-Item -LiteralPath $dejavuLicense -Destination (Join-Path $distRoot 'licenses\DejaVu-LICENSE.txt')
}

$readme = @"
SmartSlot $version — Demonstration Distribution
===============================================

Prerequisites
- Windows 10/11
- Java 21 on PATH
- Local MySQL with smartslot_db / smartslot_app (already provisioned for this project)

Launch
  .\Start-SmartSlot.ps1

First launch on a new Windows user/machine
- Open Database settings, Test connection, Save (Windows DPAPI).
- Do not copy another user's %LOCALAPPDATA%\SmartSlot secrets.

Development alternative
- From the Git project: .\Start-SmartSlot.ps1 (Maven-based)

Security
- This package does not include database passwords or dumps.
"@
Set-Content -LiteralPath (Join-Path $distRoot 'README.txt') -Value $readme -Encoding UTF8

# Guard: refuse if accidental secrets slipped in
$forbidden = Get-ChildItem -LiteralPath $distRoot -Recurse -File |
    Where-Object { $_.Name -match '(?i)\.dpapi$|\.env$|password|\.sql$|_evidence' }
if ($forbidden) {
    throw ("Refusing to leave distribution with forbidden files: " + ($forbidden.FullName -join ', '))
}

$hash = (Get-FileHash -LiteralPath (Join-Path $distRoot 'SmartSlot.jar') -Algorithm SHA256).Hash
Write-Host "DISTRIBUTION_OK path=$distRoot"
Write-Host "SHADED_JAR_SHA256=$hash"
exit 0
