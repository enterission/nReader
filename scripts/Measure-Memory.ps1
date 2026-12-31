# Optional local follow-up, not part of the permanent v0.33 benchmark.
param(
    [string]$AdbPath = "adb",
    [string]$Serial = "",
    [string]$OutputPath = (Join-Path $PWD "nReader-memory.csv"),
    [ValidateRange(1,10)][int]$Iterations = 3
)
$ErrorActionPreference = 'Stop'
$package = 'no.mangareader.app'
$prefix = @()
if ($Serial) { $prefix = @('-s', $Serial) }
function Invoke-ReaderAdb([string[]]$arguments) {
    $lines = & $AdbPath @prefix @arguments 2>&1
    if ($LASTEXITCODE -ne 0) { throw 'ADB command failed. Check the authorized USB device.' }
    return ($lines -join "`n")
}
function Read-KiB([string]$dump,[string]$label) {
    $match = [regex]::Match($dump, ('(?m)^\s*' + [regex]::Escape($label) + ':\s*(\d+)'))
    if ($match.Success) {return [long]$match.Groups[1].Value }
    return $null
}
if ((Invoke-ReaderAdb @('get-state')).Trim() -ne 'device') {throw 'No authorized device.'}
Write-Host 'Use the same release/device/layout/network as the baseline, portrait and unlocked test profile. Stop active downloads first.'
if ((Read-Host 'Type START to force-stop and start nReader (no files or data deleted)') -cne 'START') { throw 'Cancelled.' }
$rows = @()
for ($i=1; $i -le $Iterations; $i++) {
    Invoke-ReaderAdb @('shell','am','force-stop',$package) | Out-Null
    Start-Sleep -Seconds 1
    Invoke-ReaderAdb @('shell','am','start','-W','-n',"$package/.MainActivity") | Out-Null
    $clock = [Diagnostics.Stopwatch]::StartNew()
    foreach ($seconds in @(5,15,30)) {
        $remaining = $seconds - $clock.Elapsed.TotalSeconds
        if ($remaining -gt 0) { Start-Sleep -Milliseconds ([int]($remaining*1000)) }
        $dump = Invoke-ReaderAdb @('shell','dumpsys','meminfo',$package)
        $rows += [pscustomobject]@{
            Iteration=$i; Seconds=[Math]::Round($clock.Elapsed.TotalSeconds,2)
            TotalPssKiB=(Read-KiB $dump 'TOTAL PSS')
            JavaHeapKiB=(Read-KiB $dump 'Java Heap')
            NativeHeapKiB=(Read-KiB $dump 'Native Heap')
            GraphicsKiB=(Read-KiB $dump 'Graphics')
            PrivateOtherKiB=(Read-KiB $dump 'Private Other')
            SystemKiB=(Read-KiB $dump 'System')
        }
    }
}
$rows | Export-Csv -LiteralPath $OutputPath -NoTypeInformation -Encoding UTF8
$rows | Format-Table -AutoSize
Write-Host "Saved numeric-only diagnostic: $OutputPath"
