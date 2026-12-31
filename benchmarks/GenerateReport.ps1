#requires -Version 5.1
[CmdletBinding()]
param([switch]$NoOpen)
$ErrorActionPreference = 'Stop'
$results = Join-Path $PSScriptRoot 'results'
$reports = Join-Path $PSScriptRoot 'reports'
$baselinePath = Join-Path $results 'baseline-v0.33.json'
$baseline = $null
if (Test-Path -LiteralPath $baselinePath) {
    $baseline = Get-Content -LiteralPath $baselinePath -Raw -Encoding UTF8 | ConvertFrom-Json
    if ($baseline.schema -ne 1 -or $baseline.version -ne '0.33' -or $baseline.versionCode -ne 36) {
        throw 'Invalid permanent baseline. Restore the original backup; do not replace it with another version.'
    }
}
$runs = @()
if (Test-Path -LiteralPath $results) {
    foreach ($file in @(Get-ChildItem -LiteralPath $results -Filter 'v*.json' -File)) {
        try {
            $run = Get-Content -LiteralPath $file.FullName -Raw -Encoding UTF8 | ConvertFrom-Json
            if ($run.schema -eq 1 -and $run.id -and $run.metrics -and $run.settings -and $run.device) { $runs += $run }
            else { Write-Warning "Skipping unsupported result: $($file.Name)" }
        } catch { Write-Warning "Skipping unreadable result: $($file.Name)" }
    }
}
if ($baseline -and $baseline.id -notin @($runs | ForEach-Object { $_.id })) { $runs += $baseline }
$data = [ordered]@{ baseline=$baseline; runs=@($runs) } | ConvertTo-Json -Depth 20 -Compress
# Prevent JSON from closing its script element; no outside script or network resources.
$data = $data.Replace('<','\u003c').Replace('>','\u003e').Replace('&','\u0026')
$template = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'Report.template.html') -Raw -Encoding UTF8
if (!$template.Contains('__BENCHMARK_DATA__')) { throw 'Report template is invalid.' }
[void](New-Item -ItemType Directory -Path $reports -Force)
$reportPath = Join-Path $reports 'Performance.html'
[IO.File]::WriteAllText($reportPath, $template.Replace('__BENCHMARK_DATA__',$data), ([Text.UTF8Encoding]::new($false)))
Write-Host "Report: $reportPath"
if (!$NoOpen) { Invoke-Item -LiteralPath $reportPath }
