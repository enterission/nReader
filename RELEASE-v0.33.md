# nReader v0.33 — Maintenance and performance

VersionName 0.33, versionCode 36. Source package; not a compiled/signed APK. Existing application ID `no.mangareader.app` and release signing job are unchanged. Includes the two v0.32 GitHub build fixes (collection dialog LocalMediaActive and corrected local state loading).

## Implemented

- Collections: compact centered New collection action in the established Velvet Noir accent style. No changes to membership or deletion semantics.
- Cold start: optional private counter loads off the UI thread independently of the catalog. Unreadable data is kept rather than silently resetting the register. Local extras still decode off the UI thread.
- CDN: validate known bases once; an app-private five-minute configuration-only cache can avoid the initial discovery call on a quick cold start. Reject malformed/expired entries and clock rollback. No cached credentials or gallery metadata. Fresh configurations use the existing session lifetime; disk-derived ones expire after their remaining TTL. Underlying media address and byte policies unchanged.
- Favorites/history: parse immutable saved metadata and serialize individual records once; preserve existing JSON array, including unknown record fields. Reuse unchanged private-extras JSON sections with original count/byte guards. Sync import preparation stays off-main; writes preserve immediate ordering and backup compatibility. No database migration or deferred preference writer.
- Images: size-aware decoded thumbnail cache; keep a smaller valid thumbnail visible during an upgrade; request a bigger image only if needed. Existing byte budgets, Coil directory, media checks, reader gestures and pending-only shared shimmer unchanged.
- Compose: pass individual favorite/progress values into tiles, memoize language flags, and separate page-by-page transfer state from the larger library UI. No extra navigation or visual density changes.
- Offline: briefly defer initial catalog-wide scan when opening Home; direct library/detail navigation requests it immediately, and opening an individual local title still validates independently. Reuse the fully validated completed result from the foreground service instead of re-reading every file a third time. Initial/missed completions still use a full scan. Notification remains generic with numeric progress; download transfer speed/checkpoints untouched.
- Pagination: per-feed key indexes incrementally deduplicate appends and rebuild if a replaced/restored snapshot is observed. Infinite scrolling has no new cap. For you uses already prepared candidates rather than re-merging them; no change to ranking weights, blocked/favorite exclusions or diversification schedule. Manual Refresh evicts only the first chosen catalog page; existing request pace/backoff still apply.
- CI: upload debug APK before release lint, and attach release lint report on build failure when available. Optional unsigned R8 flag reports before/after bytes; shrinker disabled by default. Existing verified Gradle download remains pinned; dependency caching is deferred until verified artifact locks are available.

## Verification

Local offline preview and mocked PC UI suites, dependency scanner suite and 16 local Python tests passed. Kotlin delimiter scan and workflow YAML parsing passed; the sign job is byte-for-byte identical to v0.32. Additional native regression tests cover pagination snapshot replacement, cache TTL/clock rollback, scoped eviction, cover dimensions, record assembly and transfer progress summaries. **No local Android SDK/Gradle, native compilation, R8 output, signed APK or physical-device speed/memory measurements.** Do not claim a measured improvement yet. Complete both GitHub workflows before installing the signed APK.

## Recommended device regression tests

1. Update the installed signed v0.32 without uninstalling; versionCode 36 and same certificate. Confirm favorites, collections, bookmarks, blocked/hidden, API key, reader mode, counter, and history are kept.
2. Cold start, quick force-close/reopen, and reopen after more than five minutes. Confirm normal loading and correct covers/flags. Switch 4 → 2 → 4 columns, view a small bookmark cover then the gallery, open detail cover; verify no persistent low-resolution thumbnails or black cover. Test denied, expired and rotating CDN configuration when practical.
3. Repeat quick background/lock/unlock and a longer absence; inspect scroll position and unnecessary requests. Verify loading shimmer only while pending, and check performance with slow Wi-Fi/airplane mode.
4. Stress rapid star/heart toggles, multi-collection membership, rename/delete, bookmarks, hidden/blocking and backup export/import. Verify account sync with authorized connection and existing explicit deletions only. No lost updates.
5. Infinite-scroll Home, Search and Tags, change sort/language, return to prior results, retry errors and duplicate-only pages. Refresh For you and compare variety, language, excluded/blocked/favorite entries and rate limiting. No hard paging cap added.
6. Download, cancel, resume after interruption, switch apps, lock phone, finish while locked, delete; check numeric notification and no gallery names; airplane-mode local reading. A new download should appear once in Downloads. Verify Storage & Cache cleanup retains private downloads.
7. Verify counter remains optional and independently usable after Home renders. Do not attempt to overwrite a corrupt counter store. Validate real reader page position with Swipe/Scroll, zoom and bookmarks.
8. Run the optional `test_shrunk_release` GitHub workflow and inspect `release-size-comparison.txt`. It builds an unsigned comparison only. Do not switch the production shrinker on before signing/functional testing. Measure cold/warm start, scrolling and memory on real hardware before making performance claims.
