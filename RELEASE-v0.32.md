# nReader v0.32 — Maintenance and refinement

VersionName 0.32, versionCode 35. Application ID and production signing unchanged. Source archive, not a compiled APK.

## User-facing
- Favorites: separate Artists and Groups buttons, searchable local registers with star removal and tap-to-browse. Typed preferences still influence For you; tag favorites remain in Tags.
- Detail cover: short tap reads, long press opens shared gallery actions without View details. Reader viewport gestures unchanged.
- Collections: long press opens Rename and Delete; confirmation preserves favorite/download/history/other membership data.
- Reader: horizontal arrow and LTR/RTL text, existing directional behavior and 48 dp touch height.
- Existing shimmer appearance and timing retained; animation clock shared only while placeholders exist.

## Optimization and stability
- Home revalidation depends on actual time away from Home, not simply the age of the last HTTP response. Short return retains list and scroll.
- Initial local register parsing, page merge and large sync preparation off the UI thread. Indexed local download and bookmark lookup; collection counts avoid unnecessary media URL creation.
- Selected offline title verification is independent of full catalog scan; completed transfer usually refreshes one index row. Cancellation remains cooperative, with full scan fallback and private path checks.
- Cache identical prefix searches, bounded related cache TTL and conservative sliding search budget. Valid Retry-After dates/deltas are respected; no auto retries.
- Limit automatic pagination after duplicate-only pages, reduce unnecessary recommendation enrichment, preserve existing exclusions.
- When a detail thumbnail and first page are identical, do not decode/request both at once. Existing Coil cache, image limits, current-page priority and download speed kept.
- Keep unreadable local registers rather than silently overwriting. Reuse existing backup schema with best-effort rollback on failed preference commits. Increase complete saved tag metadata cap, retain fail-closed handling for unknown tag metadata.
- R8 comparison remains opt-in. Interactive writes retain synchronous snapshot preparation where asynchronous changes risk ordering/backup/sync behavior. No broad database or UI rewrite.

## Verification
Offline preview regression suite, mocked PC UI, dependency-audit tests and 16 local Python routing tests passed. New Kotlin request pacing tests are included for native CI. No local Android SDK/Gradle or physical device; compile, APK signing, benchmark and device validation are pending. No claimed measured speedup.

## Device regression checklist
1. Fetch origin, copy source into the existing clone without replacing .git or signing secrets; commit/push. Run debug unit tests/assemble and signed release. Verify versionCode 35 and matching signing cert; update without uninstalling.
2. With existing v0.31 preferences, star artists/groups; find them under Favorites, tap to browse, search, remove star, return. Ensure For you and blocked preferences still agree.
3. Long-press collection in overview, rename/delete and cancel; verify memberships in other collections, favorites/downloads/history/bookmarks unaffected. Long-press the detail cover; verify Add to collection and no redundant View details. Reader long press must not open the menu.
4. Home: paginate, lock/resume after short and long absences; verify grid anchor and images. Check cache hit shimmer, pending-only shimmer, reduced motion, and lock/background on device.
5. Download/transfer with screen off, open a local title while scan runs, remove download, use airplane mode. Test interrupted/corrupt local media, hidden and blocked content, and private notification.
6. Verify rate limit messages and wait; test rapid tags/sort changes and duplicate-only paging with manual Load more. Check For you refresh, language and exclusions.
7. Export existing backup; import a valid backup and old backup on a test install. Validate large UTF-8 data and invalid backup behavior. Verify secure key, biometric lock and signed update. Review resolved dependency report before public release.
