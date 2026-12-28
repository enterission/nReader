# Manga Reader — v0.11

An independent open-source Android reader prototype, built with Kotlin and Jetpack Compose. MIT license; no analytics or advertising. Live mode uses the documented nhentai.net API v2 and requires the user's own authorized API key.

## Current version
- Compact two-column home catalog and Today / Weekly / Monthly / All time / Latest ranking.
- Search by title, tags, group or artist; include and exclude tags. For example: `tag:fantasy -tag:"full color"`.
- Title details, favorites, and locally saved reading history and position.
- Favorite tags (star toggle), quick filters and the search tag builder.
- Right-to-left swipe reader and vertical-scrolling mode.
- Original placeholder covers and sample pages. The offline catalog is fictional, not a mirror of any website.

## v0.11 — Updates & security

- Settings > Updates displays the installed version, a toggle for automatic checks, a manual check button and release status. Once the public repository is configured, the app checks on startup (at most once every 24 hours, with a manual-check option) and shows an in-app dialog with release notes if a newer stable version is found.
- **Download update** opens the official GitHub release in the device browser; select the APK and confirm installation in Android. The app does not download or install packages in the background and does not ask for package-install permissions. The update endpoint is independent of live browsing and is never sent the API key, reading history or search activity. GitHub naturally receives network metadata.
- The offline 390 px preview demonstrates the update dialog using an explicitly fictional v0.12 example; it makes no network requests and downloads no APK. The local PC client has a note explaining that real updates are Android-only. The offline Home screen shows an API-key warning; Connect API explains how to get a key. The actual native app accepts the key, but the browser preview intentionally does not.
- Security fixes and limitations are documented in [SECURITY.md](SECURITY.md). See [CHANGELOG.md](CHANGELOG.md). The second review adds a compact offline API warning and key instructions, secure credential-screen handling, stricter native media requests and local PC origin checks. Existing search, tag, gallery card and reader design is unchanged.

### Enable updates for an official public release

There is no published GitHub repository yet. The checker stays disabled and clearly reports an unconfigured update source until the official repository is set at build time:

```powershell
gradle -PmangaReaderUpdateRepository=OWNER/REPOSITORY :app:assembleRelease
```

Replace OWNER/REPOSITORY with the actual public GitHub owner and repository name, without a URL. Alternatively, set `mangaReaderUpdateRepository=OWNER/REPOSITORY` in local Gradle properties. This is not a secret; it is compiled into the app. Publish a GitHub **Release**, not only a Git tag, with a numeric tag matching the APK's versionName (e.g. `v0.11`, `v0.11.1`, `v1.0`). Attach the correctly signed release APK named **MangaReader.apk** and describe changes in the release body. The app uses GitHub's latest stable release endpoint without authentication. It does not use release-supplied links; it constructs the release URL from the configured owner/repo and the validated tag.

### Release signing (not the debug APK)

- Create a production keystore privately using Android Studio's Generate Signed Bundle / APK flow. Keep the keystore and its password outside the repository and back them up securely. Do not send them to anyone. This project does not generate or contain a production signing key.
- Android Studio can sign an APK itself. If using Gradle directly, provide the four private environment variables `MANGAREADER_KEYSTORE` (absolute path), `MANGAREADER_STORE_PASSWORD`, `MANGAREADER_KEY_ALIAS`, `MANGAREADER_KEY_PASSWORD` via a secure local workflow. Do not type secrets into public scripts or commit them. A partial configuration fails; with no signing configuration Gradle's normal release output is unsigned, not debug-signed. Verify the file rather than assuming it is signed.
- Keep applicationId `no.mangareader.app`, use the same production signing certificate and increase versionCode on each public update (v0.11 = 14). An APK signed with a debug key cannot normally upgrade in place to a release APK signed with a different key. Avoid uninstalling if it would lose data; test this before public distribution.
- Verify the signed release with the Android SDK build-tools `apksigner verify --verbose --print-certs` and review the security release gate in SECURITY.md. Rename only the verified release APK to MangaReader.apk before attaching it to a GitHub Release.
- GitHub's CI builds a debug test APK only, never a public signed release. Do not distribute its debug artifact as the production app.

## v0.10 — Refined search and favorites
- Search now has a compact clear-text control, active-filter count, four search modes, Add tags with a collapsed green Include / bordeaux Exclude count, and direct Today / Week / Month / All time / Latest ranking tabs. Clearing the text does not clear selected tags or filters. The keyboard is dismissed on submit.
- Build your search places Find tags first, keeps required and excluded tags clearly separated, collapses Favorite tags by default, and keeps the existing searchable and paginated Browse all tags catalog. Frequently used and Recently used have been removed throughout the UI; past stored data is left untouched and new tag usage is no longer recorded.
- Favorites can be sorted by Recently added, Alphabetical, Page count (ascending) or Last read (reading-history order, unread titles last). The chosen sort is persistent. Older favorites stored without an insertion order may have approximate ordering until new favorites are added; no historical timestamps are invented.
- Random manga uses the complete filtered fictional catalog in offline mode. In live mode it requests the current filtered search with its existing API sort and samples up to four random result pages (falling back to the initial page). It respects client-side page counts, blocked tags and hide-completed checks. It is a bounded random sample, not a guarantee of a uniform random pick across the entire provider catalog. It can ask the user to retry if sampled pages contain no eligible result. Actual upstream requests were not made during development.
- The existing in-image title strip centers short titles naturally, while longer titles start at the left and are truncated with an ellipsis. The full-width translucent black strip remains in the fixed cover frame.
- Validation: preview and mocked local live UI regression tests exercise the controls, separate tag states, filtered random selection, favorite sorting and cover overlay markup. The Python local router tests use mocked upstream data. No physical Android build or visual browser render was performed here.

## v0.9.1 — Cover title placement
- The fixed-aspect-ratio gallery card is the clipping frame for the cover itself; the cover image fills that frame, and the title is absolutely overlaid along its entire bottom edge. The one-line title has a translucent black background and ellipsizes when too long. No caption is rendered outside the artwork. Reading progress stays within the artwork, immediately above the title when it is visible.
- Existing tag, favorites, settings and search behaviour is unchanged. The preview and PC UI mock regression tests verify the new markup and overlay layout declarations, but a real browser or Android build was not available here.

## v0.9 — Build your search and clean covers
- Tags starts with **Build your search**, separating required and excluded tags. Selected tags can be removed individually; Clear resets the selection. Show results submits all selected tags together. The complete register is closed by default; use **Browse all tags** or type a prefix in **Find tags…**. Existing alphabetical, letter and popularity browsing remain available.
- Search has a prominent **+ Add tags** button and four compact modes: Title, Tags, Group, Artist. The builder preserves the search text, mode, sorting and filters; Cancel restores the previous selection. Saved favorites and blocks are persistent and are not undone by Cancel. The live clients format typed group/artist/tag search as typed exact tag predicates; the user's API schema establishes these tag types, but actual live Group/Artist matching is unverified. Title is a keyword search on the live source.
- Gallery cards display a small open-book page count at the top left and favorite heart at the top right. The single-line ellipsized title sits on a narrow full-width translucent strip at the bottom, above any existing reading-progress indicator. Title and page-count visibility settings remain respected. Full titles remain accessible in details. Both comfortable and compact layouts retain the Velvet Noir theme and the 390px web preview width.
- Validation: browser demo and mocked PC UI tests cover the builder, cancel/apply, search modes, lazy tag browsing, progress and previous features. Ten mocked local router tests pass. Native Kotlin changes have not been compiled or tested on an Android device. Real browser rendering and live API queries have not been verified in this environment.

## v0.8 — Tags and search usability
- Added a compact **Customize search** legend with four individually tappable explanations: Favorite, Include, Exclude, Block. Their established functions are unchanged.
- Favorite tags wrap into complete rows rather than an isolated horizontal carousel. Collapsed view shows at most two complete rows; **Show all / Show less** toggles the full selection. Overflow-hidden buttons in HTML are not keyboard-focusable. The Android expanded list has a bounded vertically scrollable area so favorites cannot completely fill the Search display. Favorites are consistent on Tags and Search. Other quick-tag groups retain their previous behavior.
- The main search placeholder is now **Search titles or tags…**; Title and Tags still select the search mode.
- Tags includes a dynamic **Find tags…** field, Popular default, A–Z order, collapsible Letter picker, and incremental loading. The offline catalog filters locally; the native offline list composes rows lazily, while the web preview shows eight tags per incremental batch. Search/filter controls operate independently of the selected include/exclude tags; Clear and Show results remain accessible.
- The user-provided OpenAPI v2 snapshot (2.0.0+31a48cf) documents `GET /api/v2/tags/{tag_type}` with `sort=name|popular`, page, per_page and num_pages. Native and PC live clients paginate the existing tag-type listing in batches of 40 without preloading the entire register; a Load more fallback is available. The same schema documents `POST /api/v2/tags/search` as a name-prefix autocomplete, with a maximum limit of 50. Typing a tag or choosing a letter uses that prefix endpoint. If 50 matches are returned, the interface explains the limit and prompts the user to refine the prefix; it does not pretend to paginate the autocomplete or scrape the whole register. The requested ordering is applied to those returned results. The full A–Z browsing mode without a letter uses server-side name sorting and pagination.
- Live tag search debounces typed input by 350 ms and ignores outdated results. Existing rate-limit handling stays in force. No API keys are stored, no real requests or media were fetched during development.
- Validation: browser demo and simulated PC UI tests pass, including wrapped-favorite controls, help, sorted tag/letter filters, paging and debounce. The local router's ten mocked tests pass (including sort/pagination and prefix limit). Android code is not compiled or device-tested; actual browser rendering is unverified because the available browser executable is missing.

## v0.7.1 — phone-sized preview
- Desktop HTML and local PC live preview maximum width is now 390 CSS px, including the bottom navigation, reader controls and sheets. On narrower phones the view uses the available width.
- The home ranking row displays Today, Week, Month, All time and Latest. All five ranking modes retain their original behavior. The row can scroll horizontally on narrow screens and in Android with larger system text. Search sort labels and other functionality are unchanged.
- The v0.7 preview and mocked live UI/transport tests remain applicable; no rendered browser or Android device test has been performed in this environment.

## v0.7 — Velvet Noir, navigation and compact filters

- The approved **Velvet Noir** palette is the fixed theme in the browser demo, native Android screens and local PC live front end: background #110F15, panel #1E1925, active #3B2339, accent #D88BB5, muted #94889E and outline #382E41. Paper/actual media and semantic green completion indicators are preserved. There is no new theme selector.
- Four bottom destinations: Home, Tags, Favorites, History. Search is opened via the top magnifier or tag actions, and the X (or Android Back / browser Escape) returns to the previous destination, with that catalog/list's scroll position and loaded items preserved. Home and Search rankings and their loaded catalogs are separate in the native app.
- Language filter uses compact directly selectable All, English, Japanese and Chinese buttons. In the fictional offline catalog, multiple languages have OR semantics; All clears the filter. The provided API v2 documentation establishes only single-language predicates, not OR semantics. Android and PC live mode therefore allow one language at a time and display that restriction. No additional upstream searches or undocumented operators were introduced.
- Page Count presets: Any (0–1000), 0–50 (inclusive), 0–100 (inclusive), and 100+ (101–1000). Custom minimum/maximum fields are below the presets, compact, and validated within 0–1000. Selecting presets updates their highlighted state, and manually entering a matching range also highlights the corresponding preset.
- Compact responsive controls, one row of four options at typical 320 px widths and wrapping to two rows on especially narrow views; larger Android font scales also use two rows. Reset/Apply remain; Reset changes the pending selection, and Apply commits it. Hide completed retained.
- The PC live front end now uses these v0.7 navigation, palette and filter changes (single-language, numeric range and Hide completed). It remains a separate local test client; it does not claim every native reader or demo-only feature.
- Validation: `node tests/preview-test.cjs`, `node tests/live-ui-test.cjs`, and the eight mocked Python router tests pass. Both HTML scripts pass JavaScript parsing. Neither real network API results nor Android compilation/device rendering were tested. The environment has no working browser executable, Gradle, Android SDK or Kotlin compiler, so rendered 320 px layout and touch interactions must still be checked in the user's browser/device.

## v0.6 — search, filters and reading flow

- Search modes Title and Tags. The fictional demo requires all whole-word terms, in any order, across title/description or tags respectively; quotes match consecutive words. Search sorting is separate from home rankings.
- Language filters (All, English, Japanese, Chinese), presets and inclusive custom minimum/maximum page count (0–1000), and Hide completed. The demo assigns fictional languages and adds two longer titles for testing.
- Cover overlays show saved page count and a thin red progress bar, or a green completion indicator. Tapping a started title resumes directly at the saved page; completed titles restart at the first page. Long press opens read, details, favorite, mark completed and mark unread actions. Reading history must be enabled to record progress.
- Browser demo adds incremental six-item batches using a near-end intersection observer and manual Load more fallback. Android uses a lazy catalog grid and, in live mode, requests the next API page near the end with a manual fallback. If filtering removes all results from a page, automatic loading stops; Load more remains available.
- Native reader includes keep-screen-awake and five-second auto-hide controls (both configurable); normal swipe-mode composition keeps two nearby pages available. Web screen wake lock is best-effort, depending on browser support.
- Native live search submits documented keyword, exact tag, language and numeric predicates. Actual upstream keyword order, title-only matching and completeness are not documented or verified; no assertion that the upstream search behaves just like the demo. The local PC live test interface was unchanged in v0.6; v0.7 updates its navigation, theme and filters.
- Full archive/offline downloading is deferred; this does not add bulk downloads. In v0.6 the API key was session-only; v0.11 now encrypts and persists the key on Android.
- Validation: run `node tests/preview-test.cjs` (offline search/filter/progress and generated-markup checks) and `python -m unittest -v test_serve.py` inside `local-test` (mocked router tests). Browser UI interaction testing and Android build/device tests remain pending, as the available environment lacks a working Chromium executable, Android SDK and Gradle.

## v0.5 editorial design
The approved editorial concept is now used by the Android demo and live screens and by both browser previews: near-black background, restrained red accent, compact typography, flat underlined ranking tabs, squared covers, and a thin, flat bottom navigation. In v0.5 the home search row was replaced by a search icon on the top bar; the bottom Search destination was still present until v0.7. The search icon is replaced by an explicit close control on Search. Closing preserves the query and returns to the previous browsing destination; it also dismisses the keyboard. The underlying catalog and API behavior are unchanged.

## v0.4 design and privacy
- Dark-only interface. Comfortable: two columns; Compact: four columns. Settings control title and page count visibility.
- Immersive reader: tap to show controls, double-tap to zoom, switch swipe/scroll and reading direction, page slider and full-screen mode. Native mode hides Android system bars; browser mode can optionally request browser fullscreen.
- Local favorites, frequently used and recently used tags. Blocked tags are excluded from discovery and search; live searches add documented negative tag filters and also exclude results when returned tag IDs identify a blocked tag.
- Optional history/reading-position recording and clear history. Native Android settings also clear the image cache, enable Android device credential/biometric lock, and set FLAG_SECURE for app thumbnails and screenshots. Device authentication uses the system prompt, not a custom PIN database.
- Android-specific privacy functions are implemented in source, **not yet tested on a device**; the browser previews do not pretend to support them. At the time of v0.4 the key was session-only; the current v0.11 Android draft now persists it encrypted.

## Live API v2 integration

Based on the provided OpenAPI schema, version 2.0.0+31a48cf. Uses the official `nhentai.net` API (not the .to or .com mirrors). The app uses only read access, including server-side tag search. Popular Today uses its dedicated endpoint; Weekly, Monthly and All time use the documented search sort options and the neutral positive-pages numeric filter when no search term is given. Latest uses the catalog endpoint. Favorites, tag favorites, search filters and history are local. No account writes, downloads, protection bypasses or collection scraping.

The key is entered locally. The Android app persists only an AES-256-GCM encrypted credential payload in private preferences, using Android Keystore-managed, non-exportable key material, and restores it automatically on launch. The local PC test terminal remains session-only. The key is never put in a URL, log file, gallery cache, or sent to CDN servers. The API client identifies itself using the app/version and optional project contact. CDN hosts are discovered with the CDN endpoint; media paths come directly from the API. No guessed file extensions or page paths. API HTTP 429 causes a cooldown; no automatic retry loops. Gallery covers and pages load during normal browsing only.

### Quick PC test (before APK)

1. Install Python 3 if not already installed. No Python packages required.
2. Unzip this project and open the `local-test` folder.
3. Double-click `Start-MangaReader.bat`, or run `py -3 serve.py` in PowerShell.
4. Create an API key in your own account settings and paste it into the terminal prompt (characters hidden). Do not send the key to anyone. Enter an optional contact/project URL for the User-Agent.
5. The browser opens `http://127.0.0.1:8765`. The app is served only on the loopback interface, not published online. Close the terminal or press Ctrl+C when done.

The local test is a separate HTML front end using the v0.7 theme, navigation, filters and documented API routes; it is not an APK. No dependency installation is required except Python 3 itself. The offline demo remains in `preview.html`.

### Android live mode

On first app launch, enter your own API key and optionally a project/contact URL, then tap Connect. The credential and optional contact are encrypted locally and automatically restored on subsequent launches; no repeated entry is needed. When the optional app lock is enabled, a cold start waits for unlock before restoring. The key is not synchronized or backed up by the app. Settings > API connection > Disconnect & forget API key removes the encrypted preference and its Android Keystore key; normal Back/exit does not forget it. If the key is rejected by the provider, disconnect and enter a replacement key. Uninstalling/clearing app data or moving to another device generally requires entering the key again. If encrypted loading or saving fails, the app shows recovery instructions rather than storing plaintext. Select Offline demo to use the fictional catalog. Real covers and reader pages are fetched only during live browsing. The local gallery history and favorites store titles and returned thumbnail paths, not the key.

## Build on Windows / Android Studio

1. Install Android Studio and Android SDK Platform 35; use JDK 17.
2. Unzip the source and open this folder as an existing Android Studio project.
3. Use Gradle 8.9 (Android Gradle Plugin 8.7.3). A binary Gradle wrapper is not bundled; use a local Gradle installation or configure Android Studio to use Gradle 8.9.
4. Sync Gradle, connect an Android device with USB debugging or start an emulator.
5. Run the app. To make a debug APK from a terminal with Gradle 8.9 on PATH:

   ```powershell
   gradle :app:testDebugUnitTest :app:assembleDebug
   ```

   Output: `app/build/outputs/apk/debug/app-debug.apk`.

Minimum Android 8.0 (API 26). Debug build is for testing only; optional local production signing and release configuration are outlined above. No Google Play setup.

If this project is pushed into an independent GitHub repository, the included GitHub Actions workflow builds and uploads a debug APK. No repository has been created or published for this prototype.

## Validation note
The v0.11 source environment does not include Android SDK, Gradle or Kotlin compiler; the native source and tests have not been compiled or run. Android Studio or the CI workflow is required for the first build. Live API access from the development environment returned HTTP 403 before implementation; no actual catalog or media was fetched here. The v0.7 Python local router passed eight mocked upstream/loopback integration tests, both browser scripts passed syntax checks, and the preview and live PC mock UI/data suites passed; full live API and rendered UI tests remain to be done on a user's connection. v0.11 added simulated-update and hostile-URL regressions, two local transport tests, and Android unit tests for version policy and response limits. The two Node suites and all 16 mocked Python tests passed after the second review; Android tests are included (including encryption envelope round-trip, unique IV, tamper, wrong-key and malformed-input cases) but have not run. Verify persistence and deletion on a real Android device before release. Run the local router tests with `python -m unittest -v test_serve.py` inside `local-test`.

## Layout
- `app/src/main/java/no/mangareader/app/Catalog.kt`: models, ranking, tag filtering and demo provider.
- `app/src/main/java/no/mangareader/app/MainActivity.kt`: native UI and local persistence.
- `app/src/test/.../CatalogTest.kt`: ranking and filter tests.
- `preview.html`: standalone browser preview with fictional sample data (not a native APK).
- `local-test/serve.py` and `live.html`: same-origin local live API test.
- `LiveApi.kt` and `LiveReaderApp.kt`: native live client and UI.
