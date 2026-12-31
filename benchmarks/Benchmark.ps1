#requires -Version 5.1
[CmdletBinding()]
param(
    [ValidateRange(3,30)][int]$Iterations = 10,
    [ValidateRange(2,30)][int]$SettleSeconds = 5,
    [ValidateRange(1,30)][int]$BackgroundSeconds = 5,
    [ValidateSet('online','offline')][string]$Network = 'online',
    [ValidateSet('unlocked','biometric')][string]$LockProfile = 'unlocked',
    [string]$AdbPath = 'adb',
    [ValidatePattern('^[A-Za-z0-9:._-]+$')][string]$Serial,
    [switch]$Scroll,
    [switch]$SetBaseline,
    [switch]$NoOpen
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Benchmark.Core.ps1')
$package = 'no.mangareader.app'
$component = "$package/.MainActivity"
$outDir = Join-Path $PSScriptRoot 'results'
$baselinePath = Join-Path $outDir 'baseline-v0.33.json'
$script:deviceArgs = @()
$script:adb = (Get-Command $AdbPath -CommandType Application -ErrorAction Stop).Source
function Invoke-Adb {
    param([string[]]$Arguments, [switch]$Optional)
    # All arguments are fixed tokens or validated device/package paths, no shell interpolation.
    $params = @($script:deviceArgs) + $Arguments
    if (@($params | Where-Object { $_ -match '[\s"\x00-\x1f]' }).Count) { throw 'Unexpected ADB argument.' }
    $psi = New-Object Diagnostics.ProcessStartInfo
    $psi.FileName = $script:adb
    $psi.Arguments = $params -join ' '
    $psi.UseShellExecute = $false
    $psi.CreateNoWindow = $true
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $p = New-Object Diagnostics.Process
    $p.StartInfo = $psi
    try {
        [void]$p.Start()
        $stdout = $p.StandardOutput.ReadToEndAsync()
        $stderr = $p.StandardError.ReadToEndAsync()
        if (!$p.WaitForExit(45000)) { $p.Kill(); throw 'ADB timed out.' }
        $result = $stdout.GetAwaiter().GetResult()
        [void]$stderr.GetAwaiter().GetResult()
        if ($p.ExitCode -ne 0) { throw 'ADB command failed.' }
        return $result.Trim()
    } catch {
        if ($Optional) { return $null }
        throw "ADB failed: $($Arguments[0]) $($Arguments[1]). Check device connection and authorization."
    } finally { $p.Dispose() }
}
function Get-Pid {
    $value = Invoke-Adb @('shell','pidof',$package) -Optional
    if ($value -match '^\d+$') { return $value }
    return $null
}
function Test-Foreground {
    $state = Invoke-Adb @('shell','dumpsys','activity','activities') -Optional
    return [bool]($state -match ('(?m)^\s*(?:topResumedActivity|mResumedActivity|ResumedActivity)\s*[:=].*\s' + [regex]::Escape($package) + '/'))
}
function Start-Reader {
    Invoke-Adb @('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-f','0x10200000','-n',$component) -Optional
}
function Wait-Settle { Start-Sleep -Seconds $SettleSeconds }
function Get-Prop([string]$Name) { Invoke-Adb @('shell','getprop',$Name) -Optional }
function Get-NetworkBytes {
    # Legacy kernel accounting only. Modern Android generally restricts this file.
    if ($null -eq $uid) { return $null }
    $table = Invoke-Adb @('shell','cat','/proc/net/xt_qtaguid/stats') -Optional
    if (!$table -or $table -notmatch '^idx\s+iface\s+acct_tag_hex\s+uid_tag_int') { return $null }
    $rx = [long]0; $tx = [long]0; $found = $false
    foreach ($line in ($table -split '\r?\n')) {
        $fields = $line.Trim() -split '\s+'
        if ($fields.Count -ge 8 -and $fields[2] -eq '0x0' -and $fields[3] -eq "$uid" -and $fields[5] -match '^\d+$' -and $fields[7] -match '^\d+$') {
            $rx += [long]$fields[5]; $tx += [long]$fields[7]; $found = $true
        }
    }
    if ($found) { return $rx + $tx }
    return $null
}
$devices = Invoke-Adb @('devices')
$available = @([regex]::Matches($devices,'(?m)^([^\s]+)\s+device\s*$') | ForEach-Object { $_.Groups[1].Value })
if (!$Serial) {
    if ($available.Count -ne 1) { throw 'Connect exactly one authorized device, or use -Serial (adb devices).' }
    $Serial = $available[0]
}
if ($Serial -notin $available -or $Serial -notmatch '^[A-Za-z0-9:._-]+$') { throw 'Selected device is not authorized or connected.' }
$script:deviceArgs = @('-s',$Serial)
$user = Invoke-Adb @('shell','am','get-current-user')
if ($user -ne '0') { throw 'Use Android primary user (0); work profiles and secondary users are not supported.' }
$pkgInfo = Invoke-Adb @('shell','dumpsys','package',$package)
if ($pkgInfo -notmatch '(?m)^\s*versionName=([0-9]+(?:\.[0-9]+){1,3})\s*$') { throw 'nReader is not installed, or versionName is unsupported.' }
$version = $Matches[1]
$code = Get-NumberCapture $pkgInfo '(?m)^\s*versionCode=(\d+)\b'
if ($null -eq $code) { throw 'Cannot identify installed versionCode.' }
$uid = Get-NumberCapture $pkgInfo '(?m)^\s*userId=(\d+)\s*$'
if ($SetBaseline -and ($version -ne '0.33' -or $code -ne 36)) { throw 'Baseline requires installed nReader 0.33 (versionCode 36).' }
if ($SetBaseline -and (Test-Path -LiteralPath $baselinePath)) { throw 'Permanent v0.33 baseline already exists. It will not be overwritten.' }
$size = Invoke-Adb @('shell','wm','size')
$density = Invoke-Adb @('shell','wm','density')
$device = [ordered]@{ model=(Get-Prop 'ro.product.model'); android=(Get-Prop 'ro.build.version.release')
    sdk=(Get-Prop 'ro.build.version.sdk'); build=(Get-Prop 'ro.build.fingerprint'); size=$size; density=$density }
$settings = [ordered]@{ iterations=$Iterations; settleSeconds=$SettleSeconds; backgroundSeconds=$BackgroundSeconds
    network=$Network; profile=$LockProfile; scroll=[bool]$Scroll; protocol='1.0'; debuggable=[bool]($pkgInfo -match '(?m)^\s*(?:pkgFlags|flags)=\[.*\bDEBUGGABLE\b') }
Write-Host "nReader v$version / $($device.model) / $Iterations iterations"
Write-Host 'Stop active transfers. Unlock the phone, keep it awake in portrait, and open the app landing page.'
Write-Host "Confirm network=$Network and app lock profile=$LockProfile. Use the same test setup for each version."
if ($LockProfile -eq 'unlocked') { Write-Host 'For this profile, use a dedicated test setup with the app lock manually disabled; the script never changes it.' }
else { Write-Host 'Biometric profile measures launch/dispatch only, not successful authentication or content readiness.' }
if ((Read-Host 'Type START to begin (force-stops nReader; no data or cache cleared)') -cne 'START') { throw 'Cancelled.' }
if (!(Test-Foreground)) { throw 'Open nReader in the foreground before starting.' }

$started = [DateTimeOffset]::UtcNow
$beforeExit = Get-ExitRecords (Invoke-Adb @('shell','dumpsys','activity','exit-info',$package) -Optional) $package
$beforeNet = Get-NetworkBytes
$cold = @(); $warm = @(); $resume = @(); $memory = @(); $cpu = @()
$notes = New-Object 'System.Collections.Generic.List[string]'
for ($i=1; $i -le $Iterations; $i++) {
    Write-Host "Iteration $i/$Iterations"
    Invoke-Adb @('shell','am','force-stop',$package) | Out-Null
    Start-Sleep -Seconds 1
    if (Get-Pid) { throw 'Process did not stop; aborting.' }
    $launch = Start-Reader
    $time = Get-LaunchTime $launch 'COLD'
    if ($null -ne $time) { $cold += $time }
    Wait-Settle
    if (!(Test-Foreground)) { $notes.Add("Iteration ${i}: app not foreground after launch."); continue }
    $pidBefore = Get-Pid
    $mem = Invoke-Adb @('shell','dumpsys','meminfo',$package) -Optional
    $pss = Get-NumberCapture $mem '(?m)^\s*TOTAL PSS:\s*(\d+)'
    if ($null -eq $pss) { $pss = Get-NumberCapture $mem '(?m)^\s*TOTAL\s+(\d+)\s+' }
    if ($null -ne $pss -and $pss -gt 0) { $memory += [Math]::Round($pss/1024,2) }
    $cpuText = Invoke-Adb @('shell','dumpsys','cpuinfo') -Optional
    $usage = Get-NumberCapture $cpuText ('(?m)^\s*(\d+(?:\.\d+)?)%\s+\d+/' + [regex]::Escape($package) + ':')
    if ($null -ne $usage) { $cpu += $usage }

    Invoke-Adb @('shell','input','keyevent','KEYCODE_HOME') | Out-Null
    Start-Sleep -Seconds $BackgroundSeconds
    if ($pidBefore -and (Get-Pid) -eq $pidBefore -and !(Test-Foreground)) {
        $watch = [Diagnostics.Stopwatch]::StartNew()
        $response = Start-Reader
        $watch.Stop()
        if ($response -match '(?m)^Status:\s*ok\s*$|Activity not started, its current task has been brought to the front' -and (Get-Pid) -eq $pidBefore -and (Test-Foreground)) {
            $resume += [Math]::Round($watch.Elapsed.TotalMilliseconds,2)
        }
    }
    Wait-Settle
    # Back from the landing activity may finish it while leaving the process alive.
    # Only Android-confirmed WARM launches count, never HOT/COLD.
    if ($LockProfile -eq 'unlocked' -and (Test-Foreground)) {
        $pidBefore = Get-Pid
        Invoke-Adb @('shell','input','keyevent','KEYCODE_BACK') | Out-Null
        Start-Sleep -Seconds 1
        if ($pidBefore -and (Get-Pid) -eq $pidBefore -and !(Test-Foreground)) {
            $warmLaunch = Start-Reader
            $warmTime = Get-LaunchTime $warmLaunch 'WARM'
            if ($null -ne $warmTime -and (Get-Pid) -eq $pidBefore) { $warm += $warmTime }
        }
    }
    Wait-Settle
}
$frame = $null
if ($Scroll) {
    Write-Host 'Open the same scrollable landing list, portrait, at the top. No dialog, reader, or keyboard.'
    if ((Read-Host 'Type SCROLL to perform 10 swipes, or anything else to skip') -ceq 'SCROLL' -and (Test-Foreground)) {
        $effective = @([regex]::Matches($size,'(\d+)x(\d+)'))[-1]
        if ($effective -and [int]$effective.Groups[2].Value -gt [int]$effective.Groups[1].Value) {
            $x = [int]([int]$effective.Groups[1].Value * .5)
            $lo = [int]([int]$effective.Groups[2].Value * .32)
            $hi = [int]([int]$effective.Groups[2].Value * .72)
            $reset = Invoke-Adb @('shell','dumpsys','gfxinfo',$package,'reset') -Optional
            if ($null -ne $reset -and $reset -notmatch 'Permission Denial|no process|error') {
                $valid = $true
                for ($s=0; $s -lt 10; $s++) {
                    if (!(Test-Foreground)) { $valid = $false; break }
                    $from = if ($s -lt 5) { $hi } else { $lo }
                    $to = if ($s -lt 5) { $lo } else { $hi }
                    Invoke-Adb @('shell','input','swipe',"$x","$from","$x","$to",'350') | Out-Null
                    Start-Sleep -Milliseconds 400
                }
                if ($valid -and (Test-Foreground)) { $frame = Get-FrameMetrics (Invoke-Adb @('shell','dumpsys','gfxinfo',$package) -Optional) }
            }
        }
    }
}
$afterNet = Get-NetworkBytes
$afterExit = Get-ExitRecords (Invoke-Adb @('shell','dumpsys','activity','exit-info',$package) -Optional) $package
$crash = $null; $anr = $null
if ($null -ne $beforeExit -and $null -ne $afterExit) {
    $oldKeys = @($beforeExit.records | ForEach-Object { $_.key })
    $new = @($afterExit.records | Where-Object { $_.key -notin $oldKeys })
    $crash = @($new | Where-Object { $_.reason -in @(4,5) }).Count
    $anr = @($new | Where-Object { $_.reason -eq 6 }).Count
}
$net = $null
if ($null -ne $beforeNet -and $null -ne $afterNet -and $afterNet -ge $beforeNet) { $net = [Math]::Round(($afterNet-$beforeNet)/1MB,3) }
$apk = $null
$paths = @( (Invoke-Adb @('shell','pm','path',$package) -Optional) -split '\r?\n' | Where-Object { $_ -match '^package:' } )
if ($paths.Count) {
    $total = [long]0; $valid = $true
    foreach ($path in $paths) {
        $file = $path.Substring(8)
        if ($file -notmatch '^/[A-Za-z0-9_./~=+\-]+$') { $valid = $false; break }
        $bytes = Invoke-Adb @('shell','stat','-c','%s',$file) -Optional
        if ($bytes -notmatch '^\d+$') { $valid = $false; break }
        $total += [long]$bytes
    }
    if ($valid) { $apk = [Math]::Round($total/1MB,3) }
}
# run-as is available only for debuggable builds. Read only the aggregate cache size.
$cache = $null
$cacheText = Invoke-Adb @('shell','run-as',$package,'du','-sk','cache') -Optional
$cacheKb = Get-NumberCapture $cacheText '(?m)^\s*(\d+)\s+cache\s*$'
if ($null -ne $cacheKb) { $cache = [Math]::Round($cacheKb/1024,3) }

$endPackage = Invoke-Adb @('shell','dumpsys','package',$package)
if ($endPackage -notmatch ('(?m)^\s*versionCode=' + [regex]::Escape([string]$code) + '\b') -or $endPackage -notmatch ('(?m)^\s*versionName=' + [regex]::Escape($version) + '\s*$')) { throw 'Installed app version changed during the benchmark. Results discarded.' }
$metrics = [ordered]@{
    coldMs=(Get-Summary $cold); warmMs=(Get-Summary $warm); resumeDispatchMs=(Get-Summary $resume)
    pssMiB=(Get-Summary $memory); cpuPercent=(Get-Summary $cpu)
    jankPercent=(Get-Summary @($(if ($frame) { $frame.percent })))
    frameP95Ms=(Get-Summary @($(if ($frame) { $frame.p95Ms })))
    frameCount=(Get-Summary @($(if ($frame) { $frame.frames })))
    apkMiB=(Get-Summary @($apk)); cacheMiB=(Get-Summary @($cache)); networkMiB=(Get-Summary @($net))
    crashExits=(Get-Summary @($crash)); anrExits=(Get-Summary @($anr))
}
$run = [ordered]@{ schema=1; id=[guid]::NewGuid().ToString('N'); version=$version; versionCode=$code
    startedUtc=$started.ToString('o'); finishedUtc=[DateTimeOffset]::UtcNow.ToString('o')
    device=$device; settings=$settings; metrics=$metrics; notes=@($notes.ToArray()) }
[void](New-Item -ItemType Directory -Path $outDir -Force)
$runPath = Join-Path $outDir ("v{0}-{1}-{2}.json" -f $version,$started.ToString('yyyyMMdd-HHmmss'),$run.id)
Write-NewJson $runPath $run
Write-Host "Saved $runPath"
if ($SetBaseline) {
    if ($metrics.coldMs.count -ne $Iterations -or $metrics.resumeDispatchMs.count -ne $Iterations -or $LockProfile -ne 'unlocked' -or !$device.build) {
        Write-Warning 'Baseline not locked: require all cold/resume samples, unlocked profile and known device build. Run again after checking setup.'
    } elseif ($Scroll -and !$frame) {
        Write-Warning 'Baseline not locked: requested scroll test did not yield a valid measurement.'
    } else {
        Write-NewJson $baselinePath $run
        Write-Host 'Permanent v0.33 baseline saved. Keep a private backup.'
    }
}
& (Join-Path $PSScriptRoot 'GenerateReport.ps1') -NoOpen:$NoOpen
