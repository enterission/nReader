# nReader v0.38 — private release candidate

VersionName **0.38**, VersionCode **41**. Based on the approved v0.37 head. Existing app ID, permissions, signing environment/fingerprint, credential security, API endpoints, preferences, backup format, gallery data and Velvet Noir/Midnight Glow unchanged. No public release, Obtainium, FapWrap, automatic backup or telemetry.

## Implemented
- Statistics groups reading summary and existing counter overview, including Most fapped and confirmed reset. Data & storage combines existing storage/cache and backup actions; Hidden manga remains separate. Counter data loads only when needed.
- For you sparkle after text, compact floating Refresh with the existing refresh callback and bottom clearance; no refresh on other destinations. No language, ranking, or gallery column changes. Soft Rose styles only the boxed gallery control and main search field/filter control; unchanged hit targets and filter indicators.
- Strong Coil memory cache: 12% of normal heap class, capped at 40 MiB, retaining 128 MiB disk cache. Explicit measured-size cover requests, two concurrent bitmap decoder tasks, one transformation task, read-only memory caching for transient high-resolution zoom upgrades. Visible thumbnails and fallback image quality retained; cached gradient for cover loading shimmer. Active image allocations are not included in the cache cap.
- No whole-library offline scan on Home cold launch. When a library, Settings or Details needs it, the index validates all existing completed files, keeps thumbnail and metadata but no page URL/ratio arrays; a selected download loads verified full pages. No manifest migration, cache/data deletion or validation relaxation. Transfer completion stores compact index metadata.
- Expired redundant API response caches pruned on resume without dropping loaded UI lists or scroll anchors. Optional language metadata starts later. No forced GC or telemetry.
- Optional workflow input `r8_candidate` prepares a distinct signed optimization candidate through the existing review/sign gate. Normal release remains unshrunk. Do not publish an R8 build until the full device suite passes.

## Verification status
Offline preview JS regression tests, mocked live UI JS tests, dependency scanner unit tests and local Python router tests are run locally. Native compile, JUnit, release lint, Android real-device rendering, signed APK and benchmark results require GitHub CI and physical testing. No measured performance gain claimed. No public distribution or update repository change.

## Device release gate
1. Upgrade over the normally signed v0.37, without uninstall or clear data. Confirm API connection, PIN/biometrics, bookmarks, favorites/history, hidden/blocked entries, statistics, counter reset dialog, backup export/import & cache actions. Do not reset actual data during testing.
2. Check Home and For you in all four columns including 320dp width, large font, and landscape. Refresh only on For you, does not hide bottom row permanently, retains independent language/pagination, does not double-request on press. Search X, keyboard search, filter count and dialogs unchanged; Tags and Latest unchanged.
3. Cold launch and fast lock/unlock: same animation, data readiness, position and cache behavior. Check thumbnails remain sharp at all column counts; rapid scroll, Details, continuous reader, vertical trim, repeated zoom, and return to gallery.
4. Verify existing offline files in Airplane mode: first opening an existing downloaded title, favorite/history/bookmark entry, reader pages/ratios, back, completed transfer, cancel/resume, explicit deletion and storage totals. No scan-driven file loss. Wait for index before initiating a new download.
5. Keep v0.33 baseline intact; run the existing PowerShell benchmark using the same phone, gallery columns, network and settings. No `-SetBaseline`. Targets: under 130 MiB median PSS if practical, cold dispatch under 170 ms, jank under 3%; no guaranteed result.
6. Additional diagnostic: run `scripts/Measure-Memory.ps1` on v0.37 and v0.38 if available using the same ADB path and serial as the benchmark. It prints/saves only numeric PSS/heap/graphics at approximately 5/15/30 s after launch. It does not replace the baseline or capture content. No active download; same unlocked dedicated test setup. Missing categories remain blank, not zero. Compare multiple runs; not a proof of a leak.
7. Run optional signed R8 candidate after ordinary build. Compare build sizes separately and test all features again; retain the normal candidate if any issues. Existing Release environment approval/signing continues unchanged. The code version remains 41 for both builds; install the alternate candidate as an in-place update, never uninstall to switch.

Public repository, update configuration and release publication remain separate explicit decisions after acceptance.
