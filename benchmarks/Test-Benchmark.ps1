#requires -Version 5.1
$ErrorActionPreference = 'Stop'
# Parse all benchmark scripts without invoking ADB or executing their bodies.
foreach ($scriptFile in (Get-ChildItem -LiteralPath $PSScriptRoot -Filter '*.ps1' -File)) {
    $tokens = $null
    $parseErrors = $null
    [void][System.Management.Automation.Language.Parser]::ParseFile($scriptFile.FullName, [ref]$tokens, [ref]$parseErrors)
    if ($parseErrors.Count -gt 0) {
        throw ("PowerShell syntax error in {0}: {1}" -f $scriptFile.Name, ($parseErrors.Message -join '; '))
    }
}
. (Join-Path $PSScriptRoot 'Benchmark.Core.ps1')
function Assert($Condition, [string]$Message) { if (!$Condition) { throw $Message } }
# Synthetic parser fixtures only; never written as benchmark results.
$s = Get-Summary @(1, 4, 9, 2, $null)
Assert ($s.count -eq 4 -and $s.median -eq 3 -and $s.p90 -eq 9) 'Summary / null filtering failed.'
$s = Get-Summary @($null)
Assert ($s.count -eq 0 -and $null -eq $s.median) 'Missing data must stay null.'
$s = Get-Summary @(0)
Assert ($s.count -eq 1 -and $s.median -eq 0) 'Zero must remain a valid measurement.'
$launch = "Status: ok`nLaunchState: COLD`nTotalTime: 123"
Assert ((Get-LaunchTime $launch 'COLD') -eq 123) 'Cold launch parser failed.'
Assert ($null -eq (Get-LaunchTime $launch 'WARM')) 'Cold must not count as warm.'
Assert ($null -eq (Get-LaunchTime "Status: ok`nTotalTime: 123" 'WARM')) 'Unknown state must not count as warm.'
Assert ($null -eq (Get-LaunchTime "Status: ok`nLaunchState: HOT`nTotalTime: 0" 'HOT')) 'Zero launch time must be unavailable.'
$f = Get-FrameMetrics "Total frames rendered: 50`nJanky frames: 2 (4.00%)`n95th percentile: 20ms"
Assert ($f.percent -eq 4 -and $f.p95Ms -eq 20) 'Frame parser failed.'
Assert ($null -eq (Get-FrameMetrics "Total frames rendered: 0`nJanky frames: 0")) 'Empty frame sample must be unavailable.'
$exit = Get-ExitRecords "ACTIVITY MANAGER PROCESS EXIT INFO`nApplicationExitInfo #0:`n timestamp=2026-12-31 10:00:00.000 pid=11 process=no.mangareader.app reason=4 (APP CRASH)" 'no.mangareader.app'
Assert ($exit.records.Count -eq 1 -and $exit.records[0].reason -eq 4) 'Exit parser failed.'
Assert ($null -eq (Get-ExitRecords 'Permission Denial' 'no.mangareader.app')) 'Unavailable exit info must stay null.'
Assert (Test-ReleaseBaselineVersion '0.46' 49) 'Public baseline version rejected.'
Assert (!(Test-ReleaseBaselineVersion '0.33' 36)) 'Historical version must not overwrite release baseline.'
Assert (!(Test-ReleaseBaselineVersion '0.46' 48)) 'Wrong version code accepted.'
$fixture = [pscustomobject]@{ schema=1; id='fixture'; version='0.46'; versionCode=49; device=@{build='fixture'}
    settings=@{iterations=3; profile='unlocked'; debuggable=$false; protocol='1.0'; scroll=$false}
    metrics=@{coldMs=@{count=3}; resumeDispatchMs=@{count=3}; jankPercent=@{count=0}; frameCount=@{count=0}} }
Assert (Test-ReleaseBaselineRecord $fixture) 'Valid baseline fixture rejected.'
$fixture.settings.debuggable = $true
Assert (!(Test-ReleaseBaselineRecord $fixture)) 'Debug build accepted.'
$fixture.settings.debuggable = $false
$fixture.settings.scroll = $true
Assert (!(Test-ReleaseBaselineRecord $fixture)) 'Missing scroll metrics accepted.'
$fixture.metrics.jankPercent.count = 1
$fixture.metrics.frameCount.count = 1
Assert (Test-ReleaseBaselineRecord $fixture) 'Valid scroll fixture rejected.'
$fixture.metrics.coldMs.count = 2
Assert (!(Test-ReleaseBaselineRecord $fixture)) 'Incomplete samples accepted.'
$temp = Join-Path ([IO.Path]::GetTempPath()) ('nreader-test-' + [Guid]::NewGuid().ToString('N') + '.json')
try {
    Write-NewJson $temp @{ value=1 }
    $blocked = $false
    try { Write-NewJson $temp @{ value=2 } } catch { $blocked = $true }
    Assert $blocked 'Immutable output file was overwritten.'
    Assert (((Get-Content -LiteralPath $temp -Raw | ConvertFrom-Json).value) -eq 1) 'Original data lost.'
} finally { if (Test-Path -LiteralPath $temp) { Remove-Item -LiteralPath $temp } }
# Exercise the real report generator against isolated synthetic data, never the user's results.
$testDir = Join-Path ([IO.Path]::GetTempPath()) ('nreader-report-test-' + [Guid]::NewGuid().ToString('N'))
try {
    [void](New-Item -ItemType Directory -Path (Join-Path $testDir 'results') -Force)
    foreach ($file in @('Benchmark.Core.ps1','GenerateReport.ps1','Report.template.html')) {
        Copy-Item -LiteralPath (Join-Path $PSScriptRoot $file) -Destination $testDir
    }
    $oldFile = Join-Path $testDir 'results/baseline-v0.33.json'
    $newFile = Join-Path $testDir 'results/baseline-v0.46.json'
    $old = @{ schema=1; id='old-fixture'; version='0.33'; versionCode=36; device=@{build='fixture'}; settings=@{protocol='1.0'}; metrics=@{coldMs=@{count=3}} }
    Write-NewJson $oldFile $old
    $oldBefore = Get-Content -LiteralPath $oldFile -Raw -Encoding UTF8
    & (Join-Path $testDir 'GenerateReport.ps1') -NoOpen
    $html = Get-Content -LiteralPath (Join-Path $testDir 'reports/Performance.html') -Raw -Encoding UTF8
    $json = [regex]::Match($html, '(?s)<script type="application/json" id="data">(.*?)</script>').Groups[1].Value | ConvertFrom-Json
    Assert ($null -eq $json.baseline -and $json.historicalBaseline.id -eq 'old-fixture') 'Historical baseline used as release baseline.'
    $fixture.metrics.coldMs.count = 3
    Write-NewJson $newFile $fixture
    & (Join-Path $testDir 'GenerateReport.ps1') -NoOpen
    $html = Get-Content -LiteralPath (Join-Path $testDir 'reports/Performance.html') -Raw -Encoding UTF8
    $json = [regex]::Match($html, '(?s)<script type="application/json" id="data">(.*?)</script>').Groups[1].Value | ConvertFrom-Json
    Assert ($json.baseline.version -eq '0.46' -and $json.historicalBaseline.version -eq '0.33' -and $json.runs.Count -eq 2) 'Both references must be preserved and separate.'
    Assert ((Get-Content -LiteralPath $oldFile -Raw -Encoding UTF8) -ceq $oldBefore) 'Historical baseline changed.'
} finally { if (Test-Path -LiteralPath $testDir) { Remove-Item -LiteralPath $testDir -Recurse -Force } }
Write-Host 'Parser, immutable baseline and report generation tests passed.'
