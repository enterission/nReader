# nReader v0.30 — Velvet Noir refinement

VersionName 0.30, versionCode 33. Same application ID `no.mangareader.app`, signing workflow, production signing key requirements, data formats and update origin. This ZIP contains source, not a compiled or verified signed APK.

## Changes
- Large cover, rounded Read/Continue, flat Download/Favorite, discreet counter, inline bookmarked pages. Flat reader top and bottom, direction label, old viewport, pinch, swipe/scroll, edge undo and slider behavior.
- Direct save/remove of the current page via bookmark icon. In Details or Favorites → Bookmarks, expand title to jump/remove an individual page. The existing local store and backup schema are preserved.
- Flat long-press dialog, common confirmation styling, settings submenus and uniform Favorites/Downloads/Bookmarks underline. Actual private storage totals with proportional colors and replaceable action rows. Gallery layout preserved.
- Clear only the transient tag register after adding Include/Exclude. Favorite star does not close it. Current request identity separates loading, genuine empty results and error; use existing bounded cache without speculative requests.
- Subtle pending-only pulses for gallery placeholders, cover loading, recommendations and tag rows. Reduced motion and foreground lifecycle supported. Stronger lock-only feather. No opening animation, no FapWrap, no additional source provider.

## Local verification
- Full offline HTML regression suite including v0.30 filter transaction, direct bookmark toggle, inline bookmark jump, confirmation cancellation and storage simulation.
- Mocked local PC UI, dependency-audit tests, 16 local Python routing tests.
- Resource/archive checks and source comparison against v0.29. New JVM test for tag request state is included but not executed here.
- No Android SDK/Gradle compiler, physical-device test, actual provider requests or signing verification in this environment. The preview contains fictional data, simulated storage and no artificial network delays; native loading animation must be tested on-device.

## GitHub and device gates
1. Run debug, unit tests, lint and signed release workflow. Verify that the same certificate signs the APK as v0.29 (do not uninstall to bypass an update rejection). Confirm versionCode 33.
2. On phone, compare 320–390 dp and larger font settings, cover/actions, reader top/bottom, direction labels, auto-hide, paging, both modes and zoom. Toggle a bookmark while reading, reopen via Favorites and Details. Remove it and confirm unrelated navigation/history remains unchanged.
3. Open Advanced search, add both Include and Exclude, ensure only transient results close; favorite star stays in the register; check Cancel restores draft, Show results applies selected filters, blocked tags stay excluded.
4. Test Browse tags first open, cached return, typing, empty results, invalid/slow network and Retry. Check rapid query/sort changes and pagination. Test Home, Search, For you and Recommendations slow network/cached images; pulse must stop on completion/error and not play in the reader. Test Android reduced motion.
5. Check Settings → Storage & cache against actual private files, clear image cache and interrupted data independently, verify completed downloads work offline. Confirm notification, backup/import, lock/PIN, API sync, hidden and blocked content behavior. Test same-certificate update without uninstalling, with backup retained.
