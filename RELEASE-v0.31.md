# nReader v0.31 — More personal, same compact reader

VersionName 0.31, versionCode 34. Same application ID `no.mangareader.app`, GitHub release workflow and production signing requirements. This archive contains source, not a compiled or verified signed APK.

## Changes
- Home: shared compact language control, independent from Search and For you. Keep loaded rows, scroll and visible thumbnail bitmaps on short lock/resume. Revalidate after 90 seconds when returning to Home; show existing rows during refresh and keep the paginated tail. Existing bounded API/cache policies remain in use.
- Covers: plum diagonal shimmer, normal duration 1.4 seconds, pending-only, follows reduced-motion setting; no artificial minimum load time. Tag list pulse remains separate. Filter dialog uses a short opacity transition rather than moving the sheet.
- Settings: balanced spacing and status headings in submenus, centered reading numbers, connection and update states, storage and backup; gallery layout unchanged. Flame icon on the existing private counter.
- Collections: Favorites tab with named local lists, create/rename/delete, membership from long press or Details; select multiple lists. Collections are independent of favorites, downloads, history, bookmarks and counter. Hidden or blocked titles are not rendered. Manual backup includes collections, and old backups without collections preserve current ones.
- Artist and group stars in Details. Tags → Favorite tags & creators offers three categories. Reuse existing typed tag IDs, search and For you ranking. Why was this recommended? appears in the For you long-press menu and reports confirmed signals from the profile used for the displayed recommendation, not another network request.
- No FapWrap, opening animation, broad refactor or additional provider. Dedicated optimization and profiling deferred to v0.32.

## Local verification
- Offline HTML regression suite (v0.7–v0.31), including new Home-language isolation, typed creator stars, collection membership across lists, hide/unhide visibility and independent deletion.
- Mocked local PC UI, dependency-audit tests and 16 local Python routing tests.
- Source review of collection limits and backup migration, filter/cache request identities, recommendations and existing lock/UI protection. Added Kotlin unit tests for membership, ID validation, creator explanation and Home query.
- No Android SDK/Gradle compiler or physical device in this environment: JVM tests, actual provider interaction, Android animations and APK signing are not verified here. Preview uses fictional local data; it cannot measure actual loading or animation performance.

## GitHub/device checks
1. Fetch origin before copying the source into your clone; keep .git and all signing secrets untouched. Commit/push and run debug, unit tests, release lint and signed-release workflow. Check versionCode 34 and same signing certificate. Install as an update without uninstalling; verify existing data.
2. Home: filter each language, change ranking, paginate, background/lock briefly and unlock. Verify covers, scroll and language stay in place. Return after >90 s and confirm refresh does not blank the existing grid. Test network error and narrow/large-font screens.
3. With a slow connection, check diagonal shimmer appears only for pending covers, disappears immediately on success, and stops on lock/background or disabled animation scale. Check filter opening FPS on a phone.
4. Collections: create two named lists, add an unfavorited manga to both, remove one membership, rename/delete; verify favorites/downloads/bookmarks/history unchanged. Hide/unhide and block/unblock a corresponding tag; collection membership must survive. Export and reimport on a test install. Import an older backup and verify existing collections are preserved.
5. Star an artist and group, visit saved categories, open a new For you feed and inspect its explanation. Verify blocks and hidden galleries are respected and recommendation requests still use existing caps.
6. Check Settings submenu layout, update status, privacy/unlock and counter controls. Run existing download/update/reader gesture regressions.
