# nReader v0.34 — private test candidate

- versionName 0.34, versionCode 37, application ID unchanged.
- Source based on verified v0.33 main commit 8a40d45a6366706b699baa6a081e41be35909f7d.
- Existing Velvet Noir and lock signature resources retained.
- One-column mode uses the size-aware cover request with full cover URL where available. Related recommendation mini-grids retain the existing curated 2–4 column layout.
- Reset is a draft: Apply commits filter and both tag resets; close without Apply discards draft. Opening the builder uses cleared draft but Back restores the previous selection; Random uses draft filters without changing the underlying search.
- Startup animation fills real startup loading only, no minimum splash timer. The offline preview can replay the illustration with ?startup=1; the preview animation is not a timing benchmark.
- The signed workflow still creates private artifacts with the same APK name/signature policy. Set NREADER_UPDATE_REPOSITORY only when public releases are approved; no release publication or visibility change in this candidate. Public preflight/history audit and end-to-end update remain deferred.
- Additional approved scope: volume buttons (up previous/down next, one page per press), optional margin trimming and configurable side tap zones, all off by default. Center always toggles controls; default side mapping follows reading direction.
- Remove from history clears the selected history entry and reading progress after confirmation; favorites, collections, bookmarks and downloads remain intact.
- White margin trimming is a local Coil transformation, conservative full-line near-white edge detection with a small retained buffer, bounded to images up to 12 MP and borders below 20% per side. No original file changes. Preview uses reduced placeholder padding; actual image crop requires native testing.
- Manual backup includes new reader preferences; old backups retain options they do not contain. No automatic backup or FapWrap.

## Verification
- Offline preview regression suite, mocked PC UI suite and dependency scanner unit tests: run locally.
- Native compiler/SDK, signed APK, actual device interaction and measured performance: require CI/device. Local Chromium executable is not available for visual rendering in this environment.
- Physical checklist: upgrade signed v0.33 in place; check favorites/collections/history/bookmarks/downloads/settings, one-column and small-screen 4-column layout, narrow and tall screens/large fonts, Tags and Appearance scroll fallback, Reset/Cancel/Advanced search/Random, navigation, biometric lock and cache on quick resume, startup reduced motion, benchmark vs fixed v0.33.
- Public release security review (including historical secrets, private fixtures, signing config) is a separate prerequisite. Do not make the repository public without it.
