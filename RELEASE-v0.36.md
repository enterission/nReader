# nReader v0.36 — UI Refinement & Performance Update

Private test candidate; versionCode 39, based on v0.35. Keep application ID, signing, permission set, API endpoints, stored preferences, backups, user data, Velvet Noir and the Midnight Glow icon unchanged. No public release, Obtainium, FapWrap, automatic backup or telemetry.

## Implemented

- Move the shared gallery layout cycle into the Home header, left of For you; in For you, beside Refresh; in Favorites, left of the sort selector. Other gallery locations are unchanged. Keep All / JP / CN / EN language controls and the same column-cycle preference.
- Tag landing: primary Browse all tags card, with Favorite tags and Blocked tags side by side below. Retain adaptive vertical placement and scrolling.
- Combine Appearance and Reader settings as Display & reader. Preserve all options and existing stored settings.
- Use a smaller, dimmer counter background. Preserve the icon, counter-before-button layout, 64 × 44 dp touch target, three moving dots, animation, and reset-only semantics.
- Non-owning weak cover preview index; do not duplicate ownership with Coil. Visible covers retain references. No image quality or disk cache limit reduction. Release the Details thumbnail reference after the full first page is ready and cancel a pending thumbnail upgrade.
- Defer private counter JSON loading until a counter or Settings screen needs it. Serialize initialization using a mutex. Keep immediate increment and reset storage behavior unchanged.
- Schedule the full private offline index scan 800 ms after initial Home resolves, or immediately on direct library/detail navigation. Transfer completion and all manifest validation remain unchanged.
- Clear the extra Reader gallery reference when exiting Reader. Keep active sessions, navigation snapshots, scroll positions and existing data.
- Prune expired session-cache entries on ordinary get/put, without background cleanup loops.
- Avoid redundant hidden-item filtering on already filtered live feeds and combine language resolution/filtering into one pass. Retain hidden/blocked checks at the caller and in cover/navigation.
- Only paginated grids observe scrolling for auto-loading. Do not request more on column reflow until scrolling resumes. Retain keyed LazyGrid state.
- Reuse the CDN provider returned with the browse result; retain fallback when provider metadata is not present.

## Verification

- Offline preview Node regression suite passed; includes exact single header cycle control on Home/For you/Favorites, language controls below, tag card layout, merged settings, increment-only counter and all previous regression checks.
- Mocked local live UI Node regression suite passed.
- Python dependency audit unit test passed (scanner logic only; no resolved dependency vulnerability claim).
- Local API test server: 16 unit tests passed.
- Native pagination guard unit tests added. Android compile, native JUnit and lint must run in existing GitHub CI; Gradle and Android SDK unavailable in this environment. No APK was built or physically tested. No source was pushed.
- Preview is an offline UI simulation, not a native screenshot. Browser rendering could not be verified here.
- No measured RAM, startup or CPU improvement is claimed.

## Device verification / investigations

Before public release, install the normally signed APK via the existing workflow on Galaxy A55 and BlueStacks. Test:

1. Home and For you column cycle, Favorites sorting, tag landing in portrait/landscape and large font, Display & reader options and unchanged language design.
2. Rapid layout changes and scroll restoration; check for unnecessary API pagination. Initial Home success, empty, error and quick unlock remain unchanged.
3. Opening Downloads directly and after initial Home; completed download validation, counter data on first opening Settings/Details, increment and explicit reset.
4. Measure the same benchmark profile against permanent v0.33 and v0.35. Use the same gallery column count, device, network, and test settings. Record the column count in notes; do not replace the baseline.
5. Separately profile long Reader sessions with Trim white margins off/on, repeated zooming, fast vertical scrolling/position persistence, and large Favorites/Counter libraries. These four investigations are pending device profiling; no speculative changes to their algorithms or persistence were made.

Only modify those four areas if subsequent measurements demonstrate a need. Do not expose user content, API keys, or private statistics in diagnostic data.

Leave NREADER_UPDATE_REPOSITORY unset for private test builds. APK signing uses the existing reviewed workflow.
