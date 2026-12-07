#Requires -Version 5.1
<#
.SYNOPSIS
  Stage 2C local preflight + operator instructions (no credentials, no DDL).

.DESCRIPTION
  Verifies workspace, V001 SHA-256, and CREATE TABLE count, then prints the
  exact manual provisioning commands. Does not authenticate, does not write
  password files, and does not execute administrative SQL.

.NOTES
  Canonical V001 SHA-256 (ADR-016 corrected):
  D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8
#>
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

# Resolve repository root from this script location: database/provisioning -> repo root
$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$MigrationPath = Join-Path $ProjectRoot 'database\migrations\V001__initial_schema.sql'
$ExpectedHash = 'D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8'
$RunbookPath = Join-Path $ProjectRoot 'database\provisioning\stage2c_runbook.md'

function Write-Step([string]$Message) {
    Write-Host ""
    Write-Host "=== $Message ===" -ForegroundColor Cyan
}

function Write-Cmd([string]$Message) {
    Write-Host $Message -ForegroundColor Yellow
}

Write-Step 'Workspace preflight'
Set-Location -LiteralPath $ProjectRoot
Write-Host "Location: $(Get-Location)"

if (-not (Test-Path -LiteralPath $MigrationPath)) {
    throw "Migration not found: $MigrationPath"
}

$hash = (Get-FileHash -LiteralPath $MigrationPath -Algorithm SHA256).Hash
Write-Host "V001 SHA-256: $hash"
if ($hash -ne $ExpectedHash) {
    throw "Migration hash mismatch. Expected $ExpectedHash. Refusing to continue."
}

$createCount = @(Select-String -LiteralPath $MigrationPath -Pattern 'CREATE TABLE' -AllMatches |
    ForEach-Object { $_.Matches }).Count
Write-Host "CREATE TABLE count: $createCount"
if ($createCount -ne 16) {
    throw "Expected exactly 16 CREATE TABLE statements; found $createCount."
}

$destructive = @(Select-String -LiteralPath $MigrationPath -Pattern 'DROP\s+(DATABASE|TABLE)|TRUNCATE\s+TABLE|IDENTIFIED\s+BY' -AllMatches)
if ($destructive.Count -gt 0) {
    throw "Unexpected destructive or credential patterns found in V001. Refusing to continue."
}

Write-Host "Preflight OK." -ForegroundColor Green
Write-Host "Full runbook: $RunbookPath"
Write-Host ""
Write-Host "This script does NOT prompt for passwords and does NOT run MySQL DDL." -ForegroundColor Green

Write-Step '1) Authenticate privately (PowerShell)'
Write-Cmd 'mysql -u local_mysql_admin -p --host=127.0.0.1 --port=3306'
Write-Host 'Enter the local_mysql_admin password at the native MySQL prompt. Do not paste it into Cursor.'

Write-Step '2) Recheck existence (MySQL interactive — stop if rows return)'
Write-Host @"
SELECT VERSION(), USER(), CURRENT_USER(), @@port;

SELECT SCHEMA_NAME
FROM INFORMATION_SCHEMA.SCHEMATA
WHERE SCHEMA_NAME = 'smartslot_db';

SELECT User, Host
FROM mysql.user
WHERE User = 'smartslot_app';
"@

Write-Step '3) Create database (MySQL interactive)'
Write-Host @"
CREATE DATABASE smartslot_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

SELECT SCHEMA_NAME, DEFAULT_CHARACTER_SET_NAME, DEFAULT_COLLATION_NAME
FROM INFORMATION_SCHEMA.SCHEMATA
WHERE SCHEMA_NAME = 'smartslot_db';

SELECT COUNT(*) AS base_table_count
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_TYPE = 'BASE TABLE';
"@

Write-Step '4) Create runtime account (MySQL interactive — store generated password privately)'
Write-Host @"
CREATE USER 'smartslot_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;

GRANT SELECT, INSERT, UPDATE, DELETE
ON smartslot_db.*
TO 'smartslot_app'@'localhost';

SHOW GRANTS FOR 'smartslot_app'@'localhost';
"@
Write-Host 'Copy the generated password to a private store. Never paste it into Cursor, Git, or SQL files.' -ForegroundColor Yellow

Write-Step '5) Apply V001 in batch without --force (Windows CMD — login-path)'
Write-Host @'
Native "mysql -u local_mysql_admin -p ... < V001.sql" is NOT safe: with stdin redirected,
-p reads the password from the SQL file instead of the console.

Use mysql_config_editor (encrypted login path; not a project plaintext password file).

In a NEW PowerShell window:
'@
Write-Cmd 'mysql_config_editor set --login-path=smartslot_stage2c_admin --host=127.0.0.1 --port=3306 --user=local_mysql_admin --password'
Write-Host 'Enter the local_mysql_admin password when mysql_config_editor prompts (private).'
Write-Cmd @'
cmd.exe /c 'mysql --login-path=smartslot_stage2c_admin --database=smartslot_db --batch --raw --default-character-set=utf8mb4 < "database\migrations\V001__initial_schema.sql"'
$migrationExitCode = $LASTEXITCODE
Write-Host "MYSQL_EXIT_CODE=$migrationExitCode"
'@
Write-Host 'Expect MYSQL_EXIT_CODE=0. On non-zero: STOP. Do not re-run blindly.'
Write-Host 'Do not use & echo %ERRORLEVEL% on the same cmd /c line (stale expansion).'
Write-Cmd 'mysql_config_editor remove --login-path=smartslot_stage2c_admin'

Write-Step '6) Verify schema + empty baseline (MySQL interactive as local_mysql_admin)'
Write-Host 'SOURCE database/provisioning/stage2c_post_schema_verify.sql'
Write-Host 'SOURCE database/provisioning/stage2c_empty_baseline.sql'
Write-Host 'Expect 16 InnoDB tables and zero rows in every table.'

Write-Step '7) Runtime client connectivity (NEW PowerShell window)'
Write-Cmd 'mysql -u smartslot_app -p --host=127.0.0.1 --port=3306 --database=smartslot_db'
Write-Host @"
SELECT DATABASE(), USER(), CURRENT_USER(), VERSION();
SELECT 1 AS connectivity_test;
SHOW GRANTS;
"@

Write-Step 'Stop'
Write-Host 'Do not run seed scripts. Do not start Stage 2D until explicit approval.'
Write-Host 'Paste only non-secret results into Cursor after provisioning.'
exit 0
