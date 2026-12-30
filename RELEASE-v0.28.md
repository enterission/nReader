# v0.28 release verification

This is the source version, not a prebuilt or independently verified APK.
VersionCode 31. Keep the same application ID and verified signing certificate from v0.27.
The GitHub workflow and signing-secret names are unchanged.

## Regression checks before publishing

- Run existing CI debug/unit-test build and signed release; compare certificate fingerprint with verified v0.27 APK.
- Install the signed v0.28 over v0.27 without uninstalling. Check local favorites, settings, counter, history, downloaded galleries, API key and biometric/PIN.
- In Swipe and Scroll, bookmark two nonconsecutive pages; jump from reader, details and Favorites → Bookmarks. With history disabled, bookmarks still open at selected page without creating reading history.
- Download a title, disable connectivity and open one of its bookmarks. Remove a bookmark, restart and confirm it stays removed.
- Hide a favorite/downloaded/bookmarked title. Verify covers disappear from Home, Search, For you, related lists, Favorites, History, Downloads, Bookmarks and counter ranking; direct ID access should display a neutral notice. Download and favorite remain saved. Unhide from Settings → Privacy; blocked tags must still apply.
- Favorite and block a tag; saved registers have no alphabet headings, blocked rows only show Unblock. Browse all still supports A–Z and alphabetical jump. Check long tag names on narrow phones.
- Check compact Home/For you, independent language filter, Refresh, scroll append and repeated Home tap. Verify real provider response and rate limits; cached and network performance will vary.
- Check first-four-tag expansion, inline counter plus/minus, existing counter totals/reset, edge-jump Undo, bottom navigation and lock glow (including locked/background state and reduced motion).
- Export/reimport a v0.28 backup with hidden titles and bookmarks. Import a v0.27 backup and confirm existing extras are retained. Keep a trusted copy before import.
- Verify release hides Offline demo entry, browsing without an API key still works, and account favorite sync remains opt-in.
- Check 320–390 dp and large font scale on Android. The 390 px preview is fictional, has no real credentials, provider, download or backup implementation, and does not guarantee native spacing or performance.

## Local checks

HTML regression tests, mocked local UI, dependency audit tests and offline server mock tests can run without Android SDK. Native compilation and physical-device testing are required in addition to those tests.
