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
$temp = Join-Path ([IO.Path]::GetTempPath()) ('nreader-test-' + [Guid]::NewGuid().ToString('N') + '.json')
try {
    Write-NewJson $temp @{ value=1 }
    $blocked = $false
    try { Write-NewJson $temp @{ value=2 } } catch { $blocked = $true }
    Assert $blocked 'Immutable output file was overwritten.'
    Assert (((Get-Content -LiteralPath $temp -Raw | ConvertFrom-Json).value) -eq 1) 'Original data lost.'
} finally { if (Test-Path -LiteralPath $temp) { Remove-Item -LiteralPath $temp } }
Write-Host 'Parser and baseline write tests passed.'
