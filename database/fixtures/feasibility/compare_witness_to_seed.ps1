# Development-only consistency check: seed SQL teaching requirements / quals /
# blocked availability vs hardcoded validator model + witness CSV period totals.
# Does not modify MySQL and does not alter the approved witness permanently.

$ErrorActionPreference = 'Stop'
# Resolve repository root from this script location: database/fixtures/feasibility -> repo root
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path
$demoPath = Join-Path $root 'database\seeds\02_demo_scheduling_data.sql'
$validatorPath = Join-Path $root 'database\fixtures\feasibility\validate_primary_dataset_witness.ps1'
$witnessPath = Join-Path $root 'database\fixtures\feasibility\primary_dataset_witness.csv'

$demo = Get-Content -LiteralPath $demoPath -Raw
$validator = Get-Content -LiteralPath $validatorPath -Raw
$witness = @(Import-Csv -LiteralPath $witnessPath)

$errors = New-Object System.Collections.Generic.List[string]

# Parse teaching requirements from seed SQL block.
$reqBlock = [regex]::Match($demo, "(?s)INSERT INTO teaching_requirements.*?LEFT JOIN faculty af").Value
if (-not $reqBlock) { throw 'Unable to locate teaching_requirements insert block in seed SQL.' }

$seedReqs = @()
foreach ($m in [regex]::Matches($reqBlock, "SELECT '([^']+)' AS batch_code, '([^']+)' AS subject_code, (NULL|'[^']*') AS assigned_faculty_code, (\d+) AS sessions_per_week, (\d+) AS periods_per_session, '([^']+)' AS required_room_type, (\d+) AS priority|UNION ALL SELECT '([^']+)', '([^']+)', (NULL|'[^']*'), (\d+), (\d+), '([^']+)', (\d+)")) {
    if ($m.Groups[1].Success -and $m.Groups[1].Value) {
        $assigned = $m.Groups[3].Value
        if ($assigned -eq 'NULL') { $assigned = $null } else { $assigned = $assigned.Trim("'") }
        $seedReqs += [pscustomobject]@{
            batch = $m.Groups[1].Value
            subject = $m.Groups[2].Value
            assigned = $assigned
            sessions = [int]$m.Groups[4].Value
            periods = [int]$m.Groups[5].Value
            roomType = $m.Groups[6].Value
        }
    } else {
        $assigned = $m.Groups[10].Value
        if ($assigned -eq 'NULL') { $assigned = $null } else { $assigned = $assigned.Trim("'") }
        $seedReqs += [pscustomobject]@{
            batch = $m.Groups[8].Value
            subject = $m.Groups[9].Value
            assigned = $assigned
            sessions = [int]$m.Groups[11].Value
            periods = [int]$m.Groups[12].Value
            roomType = $m.Groups[13].Value
        }
    }
}

if ($seedReqs.Count -ne 25) { $errors.Add("Seed requirement parse count=$($seedReqs.Count) expected=25") }

# Parse validator requirement keys in declaration order R01..R25.
$valReqs = @()
foreach ($m in [regex]::Matches($validator, "'(R\d{2})'=@\{batch='([^']+)';subject='([^']+)';assigned=(\`$null|'[^']+');sessions=(\d+);periods=(\d+);roomType='([^']+)'\}")) {
    $assigned = $m.Groups[4].Value
    if ($assigned -eq '$null') { $assigned = $null } else { $assigned = $assigned.Trim("'") }
    $valReqs += [pscustomobject]@{
        key = $m.Groups[1].Value
        batch = $m.Groups[2].Value
        subject = $m.Groups[3].Value
        assigned = $assigned
        sessions = [int]$m.Groups[5].Value
        periods = [int]$m.Groups[6].Value
        roomType = $m.Groups[7].Value
    }
}

if ($valReqs.Count -ne 25) { $errors.Add("Validator requirement parse count=$($valReqs.Count) expected=25") }

for ($i = 0; $i -lt [Math]::Min($seedReqs.Count, $valReqs.Count); $i++) {
    $s = $seedReqs[$i]
    $v = $valReqs[$i]
    if ($s.batch -ne $v.batch -or $s.subject -ne $v.subject -or "$($s.assigned)" -ne "$($v.assigned)" -or $s.sessions -ne $v.sessions -or $s.periods -ne $v.periods -or $s.roomType -ne $v.roomType) {
        $errors.Add("Requirement drift at index $i seed=$($s.batch)/$($s.subject) validator=$($v.key)/$($v.batch)/$($v.subject)")
    }
}

# Qualifications
$seedQual = New-Object 'System.Collections.Generic.HashSet[string]'
$qualBlock = [regex]::Match($demo, "(?s)INSERT INTO faculty_subjects.*?JOIN subjects s").Value
foreach ($m in [regex]::Matches($qualBlock, "SELECT '([^']+)' AS faculty_code, '([^']+)' AS subject_code|UNION ALL SELECT '([^']+)', '([^']+)'")) {
    if ($m.Groups[1].Value) { [void]$seedQual.Add("$($m.Groups[1].Value)|$($m.Groups[2].Value)") }
    else { [void]$seedQual.Add("$($m.Groups[3].Value)|$($m.Groups[4].Value)") }
}
$valQual = New-Object 'System.Collections.Generic.HashSet[string]'
$qualLine = [regex]::Match($validator, "@\(([^)]*FAC001\|MCA-JAVA[^)]*)\)").Groups[1].Value
foreach ($tok in ($qualLine -split "',|'|,'" | ForEach-Object { $_.Trim().Trim("'").Trim() } | Where-Object { $_ -match 'FAC\d{3}\|' })) {
    [void]$valQual.Add($tok)
}
if ($seedQual.Count -ne 47) { $errors.Add("Seed qualification count=$($seedQual.Count) expected=47") }
if ($valQual.Count -ne 47) { $errors.Add("Validator qualification count=$($valQual.Count) expected=47") }
foreach ($q in $seedQual) { if (-not $valQual.Contains($q)) { $errors.Add("Qualification missing in validator: $q") } }
foreach ($q in $valQual) { if (-not $seedQual.Contains($q)) { $errors.Add("Qualification missing in seed: $q") } }

# Blocked availability
$seedBlocked = New-Object 'System.Collections.Generic.HashSet[string]'
$blockedBlock = [regex]::Match($demo, "(?s)LEFT JOIN \(\s*SELECT 'FAC001' AS faculty_code.*?\) AS ex").Value
foreach ($m in [regex]::Matches($blockedBlock, "SELECT '([^']+)' AS faculty_code, (\d+) AS weekday, (\d+) AS period_number|UNION ALL SELECT '([^']+)', (\d+), (\d+)")) {
    if ($m.Groups[1].Value) { [void]$seedBlocked.Add("$($m.Groups[1].Value)|$($m.Groups[2].Value)|$($m.Groups[3].Value)") }
    else { [void]$seedBlocked.Add("$($m.Groups[4].Value)|$($m.Groups[5].Value)|$($m.Groups[6].Value)") }
}
$valBlocked = New-Object 'System.Collections.Generic.HashSet[string]'
$blockedLine = [regex]::Match($validator, "@\('FAC001\|2\|6'[^)]*\)").Value
foreach ($tok in ([regex]::Matches($blockedLine, "FAC\d{3}\|\d+\|\d+") | ForEach-Object { $_.Value })) {
    [void]$valBlocked.Add($tok)
}
if ($seedBlocked.Count -ne 45) { $errors.Add("Seed blocked count=$($seedBlocked.Count) expected=45") }
if ($valBlocked.Count -ne 45) { $errors.Add("Validator blocked count=$($valBlocked.Count) expected=45") }
foreach ($b in $seedBlocked) { if (-not $valBlocked.Contains($b)) { $errors.Add("Blocked missing in validator: $b") } }
foreach ($b in $valBlocked) { if (-not $seedBlocked.Contains($b)) { $errors.Add("Blocked missing in seed: $b") } }

# Witness totals vs seed demand
$seedDemand = ($seedReqs | ForEach-Object { $_.sessions * $_.periods } | Measure-Object -Sum).Sum
if ($seedDemand -ne 63) { $errors.Add("Seed demand=$seedDemand expected=63") }
if ($witness.Count -ne 63) { $errors.Add("Witness rows=$($witness.Count) expected=63") }
$distinctReq = @($witness | Select-Object -ExpandProperty requirement_key -Unique)
if ($distinctReq.Count -ne 25) { $errors.Add("Witness distinct requirements=$($distinctReq.Count) expected=25") }

Write-Host "SEED_REQUIREMENTS=$($seedReqs.Count)"
Write-Host "VALIDATOR_REQUIREMENTS=$($valReqs.Count)"
Write-Host "SEED_QUALIFICATIONS=$($seedQual.Count)"
Write-Host "VALIDATOR_QUALIFICATIONS=$($valQual.Count)"
Write-Host "SEED_BLOCKED=$($seedBlocked.Count)"
Write-Host "VALIDATOR_BLOCKED=$($valBlocked.Count)"
Write-Host "SEED_DEMAND=$seedDemand"
Write-Host "WITNESS_ROWS=$($witness.Count)"
Write-Host "ERROR_COUNT=$($errors.Count)"
if ($errors.Count -eq 0) {
    Write-Host 'WITNESS_SEED_CONSISTENT=TRUE'
} else {
    Write-Host 'WITNESS_SEED_CONSISTENT=FALSE'
    $errors | ForEach-Object { Write-Host $_ }
}
