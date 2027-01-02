# Shared parsers. No device interaction on import.
function Get-NumberCapture {
    param([string]$Text, [string]$Pattern)
    if ($Text -match $Pattern) {
        return [double]::Parse($Matches[1], [Globalization.CultureInfo]::InvariantCulture)
    }
    return $null
}
function Get-Summary {
    param([object[]]$Values)
    $sorted = @($Values | Where-Object { $null -ne $_ } | Sort-Object)
    $n = $sorted.Count
    if (!$n) { return [ordered]@{ count=0; median=$null; p90=$null; min=$null; max=$null; samples=@() } }
    $mid = [int][Math]::Floor($n / 2)
    $median = if ($n % 2) { $sorted[$mid] } else { ($sorted[$mid-1] + $sorted[$mid]) / 2 }
    return [ordered]@{
        count=$n; median=[Math]::Round($median, 2)
        p90=[Math]::Round($sorted[[int][Math]::Ceiling($n * 0.9)-1], 2)
        min=$sorted[0]; max=$sorted[-1]; samples=@($Values | Where-Object { $null -ne $_ })
    }
}
function Get-LaunchTime {
    param([string]$Text, [string]$ExpectedState)
    if ($Text -notmatch '(?m)^Status:\s*ok\s*$') { return $null }
    # Do not count a hot launch as a warm start, or an unknown state as warm.
    if ($Text -match '(?m)^LaunchState:\s*(\w+)') {
        if ($Matches[1] -ne $ExpectedState) { return $null }
    } elseif ($ExpectedState -ne 'COLD') { return $null }
    $value = Get-NumberCapture $Text '(?m)^TotalTime:\s*(\d+)\s*$'
    if ($null -ne $value -and $value -gt 0) { return $value }
    return $null
}
function Get-FrameMetrics {
    param([string]$Text)
    $total = Get-NumberCapture $Text '(?m)^\s*Total frames rendered:\s*(\d+)'
    $jank = Get-NumberCapture $Text '(?m)^\s*Janky frames:\s*(\d+)'
    if ($null -eq $total -or $total -le 0 -or $null -eq $jank -or $jank -gt $total) { return $null }
    return [ordered]@{ frames=$total; janky=$jank; percent=[Math]::Round(100*$jank/$total,2)
        p95Ms=(Get-NumberCapture $Text '(?m)^\s*95th percentile:\s*(\d+(?:\.\d+)?)ms') }
}
function Get-ExitRecords {
    param([string]$Text, [string]$Package)
    # Only keep numeric reason/pid and time from the package-specific exit history.
    # No exception descriptions, stacks, logs, or unrelated process records.
    if (!$Text -or $Text -notmatch 'PROCESS EXIT INFO|Historical Process Exit|ApplicationExitInfo') { return $null }
    $records = @()
    foreach ($m in [regex]::Matches($Text, '(?ms)ApplicationExitInfo\s+#\d+:\s*(.*?)(?=ApplicationExitInfo\s+#\d+:|\z)')) {
        $block = $m.Groups[1].Value
        if ($block -match ('\bprocess=' + [regex]::Escape($Package) + '(?::[^\s]+)?\s')) {
            if ($block -match 'timestamp=([^\r\n]+?)\s+pid=(\d+)\b') {
                $key = $Matches[1] + ':' + $Matches[2]
                if ($block -match '\breason=(\d+)\b') {
                    $records += [pscustomobject]@{ key=$key; reason=[int]$Matches[1] }
                }
            }
        }
    }
    # If entries exist but none can be parsed, do not infer zero.
    if ($Text -match 'ApplicationExitInfo\s+#\d+:' -and !$records.Count) { return $null }
    return [pscustomobject]@{ records=@($records) }
}
function Write-NewJson {
    param([string]$Path, $Data)
    $json = $Data | ConvertTo-Json -Depth 20
    # CreateNew is atomic with respect to another writer; never replace an existing baseline.
    $stream = [IO.File]::Open($Path, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write)
    try {
        $writer = [IO.StreamWriter]::new($stream, [Text.UTF8Encoding]::new($false))
        try { $writer.Write($json) } finally { $writer.Dispose() }
    } finally { $stream.Dispose() }
}

# The public release becomes the primary reference; historical results remain untouched.
function Test-ReleaseBaselineVersion {
    param([string]$Version, [int]$VersionCode)
    return ($Version -eq '0.46' -and $VersionCode -eq 49)
}
function Test-ReleaseBaselineRecord {
    param($Run)
    if ($null -eq $Run -or $Run.schema -ne 1 -or !(Test-ReleaseBaselineVersion $Run.version $Run.versionCode) -or !$Run.id -or !$Run.device.build -or !$Run.settings -or !$Run.metrics) { return $false }
    $iterations = $Run.settings.iterations
    return ($iterations -ge 3 -and $iterations -le 30 -and $Run.settings.profile -eq 'unlocked' -and
        $Run.settings.debuggable -eq $false -and $Run.settings.protocol -eq '1.0' -and
        $Run.metrics.coldMs.count -eq $iterations -and $Run.metrics.resumeDispatchMs.count -eq $iterations -and
        (!$Run.settings.scroll -or ($Run.metrics.jankPercent.count -gt 0 -and $Run.metrics.frameCount.count -gt 0)))
}
