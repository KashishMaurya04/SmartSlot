param(
    [string]$WitnessPath = ''
)
if ([string]::IsNullOrWhiteSpace($WitnessPath)) {
    $WitnessPath = Join-Path $PSScriptRoot 'primary_dataset_witness.csv'
}

$ErrorActionPreference = 'Stop'
$rows = @(Import-Csv -LiteralPath $WitnessPath)

$requirements = @{
'R01'=@{batch='MCA-S1-A';subject='MCA-JAVA';assigned='FAC001';sessions=3;periods=1;roomType='CLASSROOM'}
'R02'=@{batch='MCA-S1-A';subject='MCA-JAVA-LAB';assigned='FAC001';sessions=1;periods=2;roomType='LABORATORY'}
'R03'=@{batch='MCA-S1-A';subject='MCA-STAT';assigned='FAC012';sessions=3;periods=1;roomType='CLASSROOM'}
'R04'=@{batch='MCA-S1-A';subject='MCA-PYTHON';assigned='FAC005';sessions=3;periods=1;roomType='CLASSROOM'}
'R05'=@{batch='MCA-S1-A';subject='CS-WEB';assigned=$null;sessions=2;periods=1;roomType='CLASSROOM'}
'R06'=@{batch='MCA-S3-A';subject='MCA-DBMS';assigned='FAC002';sessions=3;periods=1;roomType='CLASSROOM'}
'R07'=@{batch='MCA-S3-A';subject='MCA-DBMS-LAB';assigned='FAC002';sessions=1;periods=2;roomType='LABORATORY'}
'R08'=@{batch='MCA-S3-A';subject='MCA-SE';assigned='FAC006';sessions=3;periods=1;roomType='CLASSROOM'}
'R09'=@{batch='MCA-S3-A';subject='IT-DA';assigned=$null;sessions=2;periods=1;roomType='CLASSROOM'}
'R10'=@{batch='MCA-S3-A';subject='IT-AI';assigned='FAC014';sessions=2;periods=1;roomType='CLASSROOM'}
'R11'=@{batch='CS-S1-A';subject='CS-DSA';assigned='FAC007';sessions=3;periods=1;roomType='CLASSROOM'}
'R12'=@{batch='CS-S1-A';subject='CS-DSA-LAB';assigned='FAC007';sessions=1;periods=2;roomType='LABORATORY'}
'R13'=@{batch='CS-S1-A';subject='MCA-JAVA';assigned='FAC013';sessions=3;periods=1;roomType='CLASSROOM'}
'R14'=@{batch='CS-S1-A';subject='MCA-STAT';assigned='FAC012';sessions=2;periods=1;roomType='CLASSROOM'}
'R15'=@{batch='CS-S1-A';subject='MCA-PYTHON';assigned='FAC008';sessions=2;periods=1;roomType='CLASSROOM'}
'R16'=@{batch='CS-S3-A';subject='CS-OS';assigned='FAC009';sessions=3;periods=1;roomType='CLASSROOM'}
'R17'=@{batch='CS-S3-A';subject='CS-NET';assigned='FAC010';sessions=3;periods=1;roomType='CLASSROOM'}
'R18'=@{batch='CS-S3-A';subject='CS-WEB';assigned='FAC011';sessions=3;periods=1;roomType='CLASSROOM'}
'R19'=@{batch='CS-S3-A';subject='CS-WEB-LAB';assigned='FAC011';sessions=1;periods=2;roomType='LABORATORY'}
'R20'=@{batch='CS-S3-A';subject='MCA-DBMS';assigned=$null;sessions=2;periods=1;roomType='CLASSROOM'}
'R21'=@{batch='IT-S3-A';subject='IT-CLOUD';assigned='FAC015';sessions=3;periods=1;roomType='CLASSROOM'}
'R22'=@{batch='IT-S3-A';subject='IT-AI';assigned='FAC014';sessions=3;periods=1;roomType='CLASSROOM'}
'R23'=@{batch='IT-S3-A';subject='IT-DA';assigned=$null;sessions=3;periods=1;roomType='CLASSROOM'}
'R24'=@{batch='IT-S3-A';subject='MCA-PYTHON-LAB';assigned='FAC008';sessions=1;periods=2;roomType='LABORATORY'}
'R25'=@{batch='IT-S3-A';subject='CS-NET';assigned='FAC010';sessions=2;periods=1;roomType='CLASSROOM'}
}
$batchSize = @{ 'MCA-S1-A'=60; 'MCA-S3-A'=55; 'CS-S1-A'=50; 'CS-S3-A'=45; 'IT-S3-A'=50 }
$rooms = @{ 'CR101'=@{type='CLASSROOM';cap=70}; 'CR102'=@{type='CLASSROOM';cap=60}; 'CR103'=@{type='CLASSROOM';cap=60}; 'CR104'=@{type='CLASSROOM';cap=50}; 'CR105'=@{type='CLASSROOM';cap=50}; 'LAB201'=@{type='LABORATORY';cap=65}; 'LAB202'=@{type='LABORATORY';cap=60}; 'LAB203'=@{type='LABORATORY';cap=50} }
$maxLoad = @{ FAC001=18; FAC002=20; FAC003=18; FAC004=16; FAC005=18; FAC006=20; FAC007=18; FAC008=16; FAC009=20; FAC010=18; FAC011=16; FAC012=18; FAC013=20; FAC014=16; FAC015=18 }
$qual = New-Object 'System.Collections.Generic.HashSet[string]'
@(
'FAC001|MCA-JAVA','FAC001|MCA-JAVA-LAB','FAC001|MCA-SE','FAC002|MCA-DBMS','FAC002|MCA-DBMS-LAB','FAC002|IT-DA','FAC003|CS-WEB','FAC003|CS-WEB-LAB','FAC003|MCA-JAVA','FAC004|MCA-DBMS','FAC004|CS-NET','FAC004|CS-OS','FAC005|MCA-PYTHON','FAC005|MCA-PYTHON-LAB','FAC005|MCA-STAT','FAC006|MCA-SE','FAC006|CS-WEB','FAC006|MCA-DBMS','FAC007|CS-DSA','FAC007|CS-DSA-LAB','FAC007|MCA-JAVA','FAC008|MCA-PYTHON','FAC008|MCA-PYTHON-LAB','FAC008|MCA-DBMS','FAC008|MCA-DBMS-LAB','FAC009|CS-OS','FAC009|CS-DSA','FAC009|CS-NET','FAC010|CS-NET','FAC010|IT-CLOUD','FAC010|IT-DA','FAC011|CS-WEB','FAC011|CS-WEB-LAB','FAC011|IT-AI','FAC012|MCA-STAT','FAC012|IT-DA','FAC013|MCA-JAVA','FAC013|MCA-JAVA-LAB','FAC013|CS-DSA','FAC013|CS-DSA-LAB','FAC014|IT-AI','FAC014|IT-CLOUD','FAC014|CS-OS','FAC015|IT-CLOUD','FAC015|IT-DA','FAC015|IT-AI','FAC015|CS-NET'
) | ForEach-Object { [void]$qual.Add($_) }
$blocked = New-Object 'System.Collections.Generic.HashSet[string]'
@('FAC001|2|6','FAC001|4|6','FAC001|5|7','FAC002|1|7','FAC002|3|7','FAC002|5|5','FAC003|2|1','FAC003|4|1','FAC003|5|7','FAC004|2|2','FAC004|3|2','FAC004|5|2','FAC005|1|1','FAC005|3|1','FAC005|4|7','FAC006|2|1','FAC006|3|7','FAC006|5|1','FAC007|1|7','FAC007|4|6','FAC007|5|5','FAC008|3|1','FAC008|4|1','FAC008|5|1','FAC009|2|5','FAC009|4|5','FAC009|5|7','FAC010|1|1','FAC010|3|1','FAC010|5|1','FAC011|2|7','FAC011|4|7','FAC011|5|7','FAC012|1|7','FAC012|2|7','FAC012|3|7','FAC013|2|1','FAC013|4|1','FAC013|5|7','FAC014|1|1','FAC014|1|2','FAC014|3|1','FAC015|2|7','FAC015|4|7','FAC015|5|7') | ForEach-Object { [void]$blocked.Add($_) }
$slotTime = @{ 1=@{s='09:00';e='10:00'};2=@{s='10:00';e='11:00'};3=@{s='11:00';e='12:00'};4=@{s='12:00';e='13:00'};5=@{s='14:00';e='15:00'};6=@{s='15:00';e='16:00'};7=@{s='16:00';e='17:00'} }

$errors = New-Object System.Collections.Generic.List[string]
$facultyLoad = @{}
$batchOcc = New-Object 'System.Collections.Generic.HashSet[string]'
$roomOcc = New-Object 'System.Collections.Generic.HashSet[string]'
$facOcc = New-Object 'System.Collections.Generic.HashSet[string]'

foreach ($row in $rows) {
    $req = $requirements[$row.requirement_key]
    if (-not $req) { $errors.Add("Unknown requirement $($row.requirement_key)") ; continue }
    if ($row.batch_code -ne $req.batch) { $errors.Add("Batch mismatch $($row.requirement_key)") }
    if ($row.subject_code -ne $req.subject) { $errors.Add("Subject mismatch $($row.requirement_key)") }
    if ($req.assigned -and $row.faculty_code -ne $req.assigned) { $errors.Add("Assigned faculty mismatch $($row.requirement_key)") }
    if (-not $qual.Contains("$($row.faculty_code)|$($row.subject_code)")) { $errors.Add("Unqualified faculty $($row.faculty_code) for $($row.subject_code)") }
    if ($blocked.Contains("$($row.faculty_code)|$($row.weekday)|$($row.period_number)")) { $errors.Add("Unavailable faculty $($row.faculty_code) at $($row.weekday)-$($row.period_number)") }
    $room = $rooms[$row.room_code]
    if (-not $room) { $errors.Add("Unknown room $($row.room_code)") } else {
        if ($room.type -ne $req.roomType) { $errors.Add("Room type mismatch $($row.requirement_key)") }
        if ($room.cap -lt $batchSize[$row.batch_code]) { $errors.Add("Room capacity mismatch $($row.requirement_key)") }
    }
    if (-not $batchOcc.Add("$($row.batch_code)|$($row.weekday)|$($row.period_number)")) { $errors.Add("Batch double-book $($row.batch_code)") }
    if (-not $facOcc.Add("$($row.faculty_code)|$($row.weekday)|$($row.period_number)")) { $errors.Add("Faculty double-book $($row.faculty_code)") }
    if (-not $roomOcc.Add("$($row.room_code)|$($row.weekday)|$($row.period_number)")) { $errors.Add("Room double-book $($row.room_code)") }
    if (-not $facultyLoad.ContainsKey($row.faculty_code)) { $facultyLoad[$row.faculty_code] = 0 }
    $facultyLoad[$row.faculty_code]++
}

foreach ($key in $requirements.Keys) {
    $req = $requirements[$key]
    $rowsForReq = @($rows | Where-Object requirement_key -eq $key)
    $actualPeriods = $rowsForReq.Count
    $expectedPeriods = $req.sessions * $req.periods
    if ($actualPeriods -ne $expectedPeriods) { $errors.Add("Period count mismatch $key expected=$expectedPeriods actual=$actualPeriods") }
    $groups = @($rowsForReq | Group-Object session_group_id)
    if ($groups.Count -ne $req.sessions) { $errors.Add("Session count mismatch $key expected=$($req.sessions) actual=$($groups.Count)") }
    foreach ($g in $groups) {
        $gRows = @($g.Group)
        if ($gRows.Count -ne $req.periods) { $errors.Add("Session length mismatch $key group=$($g.Name)") ; continue }
        $sorted = @($gRows | Sort-Object {[int]$_.period_offset})
        for ($i=0; $i -lt $sorted.Count; $i++) {
            if ([int]$sorted[$i].period_offset -ne $i) { $errors.Add("Offset mismatch $key group=$($g.Name)") }
        }
        if ($req.periods -gt 1) {
            if ((@($sorted | Select-Object -ExpandProperty weekday | Select-Object -Unique)).Count -ne 1) { $errors.Add("Cross-day session $key group=$($g.Name)") }
            for ($i=1; $i -lt $sorted.Count; $i++) {
                $prev = [int]$sorted[$i-1].period_number
                $curr = [int]$sorted[$i].period_number
                if ($curr -ne ($prev + 1)) { $errors.Add("Non-consecutive periods $key group=$($g.Name)") }
                if ($slotTime[$prev].e -ne $slotTime[$curr].s) { $errors.Add("Non-contiguous clock times $key group=$($g.Name)") }
            }
        }
    }
}

foreach ($f in $facultyLoad.Keys) {
    if ($facultyLoad[$f] -gt $maxLoad[$f]) { $errors.Add("Load exceeded $f actual=$($facultyLoad[$f]) max=$($maxLoad[$f])") }
}

$totalRequired = ($requirements.Values | ForEach-Object { $_.sessions * $_.periods } | Measure-Object -Sum).Sum
Write-Host "TOTAL_REQUIRED_PERIODS=$totalRequired"
Write-Host "TOTAL_SCHEDULED_ROWS=$($rows.Count)"
Write-Host "REQUIREMENT_COUNT=$($requirements.Count)"
Write-Host "ERROR_COUNT=$($errors.Count)"
if ($errors.Count -eq 0) { Write-Host 'WITNESS_VALID=TRUE' } else { Write-Host 'WITNESS_VALID=FALSE'; $errors }
