# nReader v0.29 — verification before distributing

VersionName 0.29, versionCode 32. Existing `no.mangareader.app`, release certificate, APK name and signing workflows remain unchanged. This is source, not a verified signed APK.

## Included changes

- Compact Home: 13 sp ranking and Popular text, 34 dp visible For you control with 44 dp tap area, short underline, bottom navigation feedback on the icon rather than an entire rectangular row.
- Tag overview, paired Include/Exclude choices, flat builder menus, filter option B; compact custom range and Random on one line where width allows. Normal single-tag browsing has no Edit; applied Advanced search retains it. Dedicated Settings → Hidden manga.
- Transparent lock-only book/wordmark with soft animated radial feather, respects reduced motion; original launcher artwork untouched.
- Foreground transfer notification replaces the same notification with pages completed/total and progress, no gallery metadata. Transfer resume, cancel, pacing and private storage unchanged.
- Storage & cache: download bytes, cache bytes, incomplete staging bytes, Manage downloads link, cache-only clear and confirmed incomplete-stage cleanup with transfer mutex. Unknown/nested paths refused. Export defaults to nReader-backup.json; same import schema and validation.
- Explicit Home exits For you; reentry retains matching in-memory session and scroll. Explicit Refresh gets a fresh batch while existing rows stay visible. First useful remote batch can be published earlier, next pagination mixes another source. Favorite/blocked/hidden/language/finished filters still enforced on display. No extra speculative API requests. Profile parsing and initialization off main thread; bounded Home first-page snapshot, single auto-update scheduler, existing metadata and media caches kept. Adjacent page delay modestly tuned (device responsiveness not measured).

## Local verification completed

- Offline HTML regression suite, including v0.29 navigation, matching recommendations, simple/advanced Edit, simulated storage isolation and transparent lock logo.
- Mocked local PC UI suite; mocked dependency audit suite; all 16 local Python router tests.
- XML/resource and archive integrity checks. Added JVM test for staging folder name restrictions; not executed locally.

## Required GitHub / physical device gates

1. Run Android debug and unit-test CI. Run signed release CI, comparing signing certificate fingerprint to installed v0.28. Update without uninstalling (back up first). Application ID and versionCode continuity should allow updates only with the same certificate.
2. Verify on 320–390 dp and larger font scale: Home, four bottom targets, Filters collapsed/custom expanded, tag builder Include/Exclude, long tags, empty states, no stale Edit on direct tag browse. Check press indication and bottom contrast.
3. Open For you, return via Home from recommendation and from other tabs, re-enter; verify retained rows/position and refresh variation. Change favorites, blocks, hidden, language and history; reenter/refresh and verify exclusion. Scroll beyond initial batch, no duplicate gallery IDs; exercise rate limiting/no connection. Compare cold and warm load times with v0.28 on the same device/connection; do not assume a speedup.
4. Verify lock signature animation with animation scale disabled, background/resume and biometric/PIN. Confirm credentials still protected.
5. Download while screen off/app background. Notification must say only nReader and numeric pages (no title, cover, ID). Cancel and resume interrupted transfer, verify notification removal. Try incomplete cleanup while running (disabled) and after interruption; completed files remain. Confirm image-cache cleanup preserves downloaded pages (including offline reading), favorites, bookmarks, counter, settings and history. Import an older backup, export a new one, and compare stored data. Hidden downloads remain managed without cover exposure.
6. Check reader Swipe/Scroll, pinch, bookmarks, favorite and page position, recommendations, API sync, History, private data, offline reading and backups as in v0.28. No actual provider requests, Android compile, APK signing or real device benchmarks were performed in this workspace; signed CI is essential.
