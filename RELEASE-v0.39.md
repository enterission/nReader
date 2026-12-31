# nReader v0.39 — private release candidate

VersionName **0.39**, VersionCode **42**. Based on v0.38. No application ID, theme, launcher artwork, API, permission, signing, data, backup format, dependency, startup animation or performance-cache changes.

## Implemented

- Approved Design B: Gallery layout, Search and Settings share the same subdued Velvet Noir surface (#211A26, #382E41 border, 8dp radius, 34 × 30dp within existing 44dp buttons) on Home, For you and Latest releases. Gallery layout keeps its pink icon; Search and Settings use muted ink. The actual Search field and Filters retain their existing Soft Rose styling. Other headers, language controls and gallery layouts are unchanged.
- Normal, unshrunk signed releases only. The signed workflow explicitly disables shrinking and uses the existing Release environment and artifact name. Optional unsigned R8 comparison remains available in ordinary CI for experiments; it is not a signed release option.
- Update version metadata, README, changelog and offline preview. Retain the v0.33 benchmark baseline.

## Benchmark decision

The v0.38 test on the Samsung Galaxy A55 compared the normal 12.50 MiB APK with two 2.45 MiB R8 runs. Normal median PSS was 153.65 MiB; R8 was 145.92/162.80 MiB. Cold launch was 162 vs 174.5/173.5 ms, and jank was 2.19% vs 3.73/3.85%. No crash or ANR recorded; no user-perceived difference reported. The small number of scroll runs does not prove causation. The reduction of approximately 10 MiB in APK size does not justify switching to R8; normal release selected.

## Verification and release gate

- Run offline preview, mocked live UI, dependency scanner and local router tests. Native Kotlin compilation, JUnit, lint, dependency review and signature verification remain CI gates; physical-device validation remains required.
- Run the standard nReader signed release workflow on main after CI passes. Approve the existing Release environment as usual, download `nreader-signed-release`, check the APK signature and upgrade in place from v0.38 (including the same-signed R8 test APK). Never uninstall or clear app data to upgrade.
- Verify all three header buttons on Home, For you and Latest releases, including narrow screens and every gallery column count. Search/filter, Favorites sorting, language, startup, biometrics, reader, saved items, history, backup, downloads and statistics must remain unchanged.
- Run the existing benchmark with the same settings and v0.33 baseline (never reset the baseline). If any regression appears, investigate before release.
- Keep the repository private and do not enable the public update repository or publish an APK until explicit approval after testing.
