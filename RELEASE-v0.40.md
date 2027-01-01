# nReader v0.40 — public release candidate

VersionName **0.40**, VersionCode **43**. Based on the approved v0.39 public repository head, including the revised README. No application ID, dependency, API, data, permissions, signing, cache, startup animation or reader changes.

## Implemented

- Match the main Search field and Filters to the existing Home header controls: #211A26 background, #382E41 border and #BAAABE inactive icons. Preserve the existing 8dp corners, 44dp field/button dimensions, active-filter pink border, icon and count, and the existing Search actions.
- Scope the updated treatment to main catalogue Search in live and demo clients. Tag/creator search, header actions, language controls, navigation, floating Refresh and reader remain unchanged.
- Update version metadata, README, changelog and offline preview. Continue the standard unshrunk signed workflow; retain the same application ID and registered signing certificate. The official public update repository is configured through the existing repository variable, not a token or embedded new endpoint.

## Verification and release gate

1. Run the existing offline preview, mocked live UI, dependency scanner and local router tests. Android build, JUnit, release lint, dependency review and signature verification remain CI gates.
2. After CI, run **nReader signed release** on main. Approve signing as usual. Check the artifact `nreader-signed-release`; install its `nReader.apk` in place over v0.39. Do not uninstall or clear data.
3. Confirm the Search field and Filters match the Home controls; active filter count, filter sheet, Reset, query submit/clear/close, language choice and tag/creator search are unchanged. Test ordinary app use, unlock, favorites/history, reading, downloads, backup and update settings.
4. Keep the v0.33 performance baseline unchanged. Run the existing device benchmark with unchanged settings if desired; no new performance changes or gains are claimed.
5. On explicit acceptance, create a stable GitHub Release tagged `v0.40` pointing to the tested source commit. Attach the exact signed `nReader.apk` and its `SHA256SUMS.txt`. Verify the release page and update check; no APK is published automatically.

See [v0.39 release notes](RELEASE-v0.39.md) for the measured R8 comparison and rationale for using the normal build.
