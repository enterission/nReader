# nReader Performance Benchmark · 1.0

A standalone, local PowerShell benchmark for Android. It does not modify the APK, Gradle or application source. No telemetry, online reporting service or collection of personal reading activity.

## First run: establish the v0.46 release baseline

The primary release reference is nReader **0.46**, versionCode **49**, commit `c0fa3086418232e59572c01b2bbafeec71d8c3d7`, package `no.mangareader.app` and launcher `no.mangareader.app/.MainActivity`. The original v0.33 (versionCode 36) baseline remains a historical reference; keep its file and all previous results.

Requirements: Windows PowerShell 5.1 or PowerShell 7, Android SDK Platform Tools (ADB), and an Android phone with nReader installed. [Download official Platform Tools](https://developer.android.com/tools/releases/platform-tools). Use the same signed release variant, phone, Android version and test conditions for every run.

1. Install or update Platform Tools and add the directory to PATH, or specify `-AdbPath 'C:\Android\platform-tools\adb.exe'`.
2. Enable Developer options and USB debugging, connect the phone via USB and authorize the computer on the phone.
3. Run `adb devices`. The device must be listed as `device`, not `unauthorized`. Use `-Serial <serial>` if several devices are connected (the serial is not saved in the results). Only the primary Android user is supported.
4. Install the official signed [v0.46 APK](https://github.com/enterission/nReader/releases/tag/v0.46) before upgrading. Prefer a dedicated test phone or profile without private data; keep the same network and settings. Stop active downloads, avoid charging and temperature variations, and close other demanding apps. Unlock the phone, keep its screen on in portrait mode, and open nReader's Home screen. The standard test profile requires the app lock to be disabled manually on the test setup; the tool never changes security settings. Do not weaken security on a phone with sensitive data just to run this test.
5. Open PowerShell in the root of the repository:

```powershell
.\benchmarks\Benchmark.ps1 -SetBaseline -Scroll
```

Confirm with `START`. When prompted, open the same scrollable Home list at the top (no dialog or reader) and type `SCROLL`. Ten iterations are the default. To measure only launch and resume, omit `-Scroll` for both the baseline and future runs. The script force-stops nReader and uses Home, Back and optional swipes. This can interrupt app activity; it does not clear app data or cache. Press Ctrl+C to cancel if necessary.

The first successful `-SetBaseline` run creates a separate immutable `results/baseline-v0.46.json` (only 0.46 / 49, non-debuggable build, full cold/resume series, unlocked test profile and valid scroll measurement if requested). The script checks the installed version and debug flag, not the signing certificate; use the official APK. No numbers are generated until a real measurement is made. The baseline cannot be overwritten by the script. Keep a **private backup** of it and your other results. Later v0.46 runs are stored separately. If present, `results/baseline-v0.33.json` is preserved and included in report history, not silently substituted for the release baseline.

If script execution is blocked, inspect the files first. For this PowerShell process only, use:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\benchmarks\Benchmark.ps1 -SetBaseline -Scroll
```

This does not permanently change Windows execution policy.

## Future versions

Install a newer release normally, reproduce the test conditions, and run:

```powershell
.\benchmarks\Benchmark.ps1 -Scroll
```

If the baseline was measured without scrolling, omit `-Scroll` here too. The report opens locally using the default file association. Specify `-NoOpen` to write files without opening it, or regenerate the report without a phone:

```powershell
.\benchmarks\GenerateReport.ps1
```

Each run is stored as a separate `results/vX.Y-UTC-ID.json`. The offline interactive report is `reports/Performance.html`. It contains local measurements, no external libraries, and works without internet. Select a run and historical metric to inspect numeric samples, N, P90 (nearest rank), median, baseline and the previous comparable version. A deterioration of at least 10% is flagged for lower-is-better metrics; this is a screening signal, not a statistically significant conclusion. A zero reference value uses an absolute difference. Mismatched protocol, model, OS/build, display setup, debug/release variant, network or test parameters suppress percentage comparisons. Matching model and build do not prove the same physical device; use the same actual phone.

## Parameters

| Parameter | Default / meaning |
| --- | --- |
| `-Iterations` | 10 (3–30); use the same count for each run |
| `-SettleSeconds` | 5 seconds after launching or resuming |
| `-BackgroundSeconds` | 5 seconds before resuming |
| `-Network online\|offline` | online; records the manually selected state, does not change networking |
| `-LockProfile unlocked\|biometric` | unlocked; records the manually selected setup. Biometric measures dispatch/first frame, not successful authentication, and cannot create a baseline |
| `-Scroll` | Opt-in: five repeatable swipes down and five up |
| `-SetBaseline` | Explicitly saves the first valid v0.46 release reference |
| `-Serial` / `-AdbPath` | Select device / adb.exe |
| `-NoOpen` | Do not open the report |

## Measurements and limitations

| Metric | Method and limitations |
| --- | --- |
| Cold launch | Force-stop, confirm the process is absent, then measure `am start -W` TotalTime. Cold process, **not** empty cache or cold OS disk cache. |
| Warm launch | Back from the landing activity, retain PID, launch again; Android-confirmed WARM only. Android 12+ often moves the launcher activity to the background (HOT), so warm launch may be unavailable. |
| Resume | Home, fixed delay, same PID, ADB launcher dispatch and verified foreground. Measures an ADB round-trip proxy including host and USB, not content readiness or biometric authentication. |
| RAM | PSS from `dumpsys meminfo` in MiB after a fixed settling time. |
| CPU | App-process percentage reported by `dumpsys cpuinfo`; not a precise CPU-time interval. May be unavailable or exceed 100% on multicore devices. |
| Rendering | Optional swipes; `dumpsys gfxinfo ... reset` before measurement. Total frames, janky-frame fraction and frame P95 use Android definitions, not necessarily the same as Perfetto or Macrobenchmark. Standardize list position and content manually. |
| APK | Sum of installed base and split APKs on the device (MiB), not the size of a GitHub ZIP or the original download. |
| Cache | `run-as ... du -sk cache` measures aggregate cache-directory size (debug builds where permitted), not user data, files or all storage. Normally unavailable on release builds. |
| Network | Difference in legacy kernel `xt_qtaguid` traffic accounting for the app UID, untagged rows. Usually restricted on newer Android, where the result is unavailable. Includes total app traffic during the test, not API URLs. |
| Stability | New historical package-specific process-exit records for crash, native crash or ANR. May be unavailable on older Android; ANRs without process termination are not captured and exit history can roll over. Null means unavailable; zero means no new such exit records. |

Biometrics, actual Home content readiness, HTTP response times, cache hits and image re-fetches cannot be verified reliably with this black-box tool. Verify biometric behavior separately on the phone; no automatic authentication is performed. No automatic cache clearing, root access, installation, system-setting changes or lock bypass. The tool collects only numeric measurements, versions and general device configuration; no screenshots, UI dumps, reading history, API keys, URLs, logcat, accounts or device serial numbers. ADB diagnostics are processed in memory and only the documented fields are saved. Results and generated reports are ignored by Git. Do not share them if you do not want to disclose your device model and build.

## Verification

```powershell
.\benchmarks\Test-Benchmark.ps1
```

Optional report test (requires Node.js): `node benchmarks/Test-Report.js`. This uses synthetic fixtures in memory, not real measurements.

The self-tests cover script syntax, synthetic parsers, missing values, median/P90, baseline eligibility and immutable file writes. They do not write real measurement files. A physical phone is required to validate the Android commands and actual results. Retain protocol 1.0 for comparable measurements; increase the protocol version after substantive changes to measurement methodology. Keep the historical v0.33 reference and never overwrite either baseline. Incompatible measurement setups must not be presented as directly comparable.
