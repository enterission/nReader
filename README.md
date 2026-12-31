# nReader — v0.39

An independent open-source Android reader prototype, built with Kotlin and Jetpack Compose. MIT license; no analytics or advertising. Live mode uses the documented nhentai.net API v2. Public browsing requires no saved personal API key when the provider permits it. Connect a key to opt into account favorite synchronization.

## Current version — v0.39 (private release candidate)

The approved Design B makes Gallery layout, Search and Settings share a subdued Velvet Noir background and border in the Home/For you and Latest releases headers. The existing pink gallery icon, button positions, dimensions and touch targets are retained. The Search field, Filters and floating Refresh retain their v0.38 Soft Rose style.

VersionCode **42**. See [RELEASE-v0.39.md](RELEASE-v0.39.md). Signed releases always use the normal unshrunk build after the v0.38 benchmark comparison; R8 remains available only as an optional unsigned test. No signing, application ID, permission, dependency, data schema or cache changes. Do not publish or enable update discovery until device checks and explicit release approval.

## v0.38 (historical)

Settings now groups reading activity and the personal counter under Statistics, and downloads, disposable cache and backup under Data & storage. Hidden manga remains separate. Home's For you tab retains its language and recommendation state; its Refresh action floats above navigation, with room for the last gallery row. Soft Rose accents unify the boxed gallery cycle, main Search field and Filters button.

The original Soft Pulse startup animation and lock screen are unchanged. The image pipeline has a heap-aware strong-cache budget, bounded concurrent decodes, measured-size cover requests, and transient zoom variants. The offline index is built on demand, validates existing files and stores only list metadata; full page URLs/ratios are reconstructed for the opened download. No files, preference formats, signing keys or disk-cache limits change.

VersionCode **41**. See [RELEASE-v0.38.md](RELEASE-v0.38.md) for historical release and benchmark preparation. The optional signed R8 candidate was discontinued in v0.39. The offline preview's `?startup=1` still demonstrates Soft Pulse.

## v0.36 (historical)

UI refinement and performance: gallery layout control in the Home/For you and Favorites headers, unchanged language controls, compact tag landing cards, combined Display & reader settings, and a smaller/more subdued counter background. Non-owning cover preview references, release of replaced Details thumbnails, deferred counter and offline-library loading, reduced redundant list processing, cache expiry cleanup and CDN reuse. Existing data, startup signature, privacy, signing and the single Velvet Noir theme are retained.

VersionCode **39**. See [RELEASE-v0.36.md](RELEASE-v0.36.md) for scope and verification. Native CI, signing and physical-device performance checks are separate steps. The repository remains private; do not enable the update repository or publish a release yet.

## v0.35 (historical)

See [RELEASE-v0.35.md](RELEASE-v0.35.md). VersionCode **38**.

## v0.34 (historical)

Centered Tags and Appearance menus; 1–4 gallery columns with an adaptive 2×2 selector; common language tabs, consistent navigation and reader direction labels, transactional Advanced search reset, startup logo during actual loading. Optional volume-button paging, white-margin trimming and configurable side tap zones in Reader settings; confirmed individual removal from History without affecting favorites, bookmarks, collections or downloads. No new provider, no telemetry, no change to application ID or signing key.

VersionCode **37**. See [RELEASE-v0.34.md](RELEASE-v0.34.md) for verification status. The repository stays private. Public GitHub Releases and the live update end-to-end test are deferred. Leave repository variable `NREADER_UPDATE_REPOSITORY` unset for private test builds (including the signed workflow). Only set it to the official public owner/repository when the public release is approved; attach the signed `nReader.apk` to a stable numeric release tag. No access token is required or embedded.

## v0.33 (historical)

Maintenance-focused release: compact New collection action, size-aware thumbnails, short-lived validated CDN configuration cache, background optional counter load, incremental result indexing and private-library serialization reuse. Download status observes changes separately from the main gallery; the verified service result avoids an extra complete-title scan. Existing application ID, signing certificate, downloaded files, preference and backup formats, API rate limits and reader gestures remain unchanged.

VersionCode **36**. See [RELEASE-v0.33.md](RELEASE-v0.33.md) for the implementation, test checklist and remaining verification. Native release lint is now a separate step in ordinary Android CI, after the debug APK upload. Optional R8 comparison remains off by default. No measured speedup or APK reduction is claimed.

## v0.32 (historical)

- Favorites now links to separate artist and group registers; tag favorites remain under Tags. Existing typed preferences and recommendation weights are retained.
- Long press on a detail cover reuses gallery actions, except View details. Long press on a collection offers Rename and Delete. Reader pages do not gain a menu; the direction label and arrow share one horizontal row.
- Short app returns reuse Home state; revalidate after a longer absence. Pending cover shimmer shares one lifecycle-aware frame clock; no added content delay.
- Cold-start library decoding, pagination merges and sync preparation move off the UI thread. Downloads use indexed lookups, independent selected-title verification and incremental updates after a completed transfer.
- Cache identical tag-prefix requests; respect Retry-After dates/deltas and conservative per-client search budgets. Existing network origins, permissions and signing remain unchanged.
- Guard unreadable registers against accidental overwrite, keep full tag IDs within validated bounds and roll back attempted preference writes on import failure when possible.
- VersionCode **35**. See [RELEASE-v0.32.md](RELEASE-v0.32.md). Physical-device benchmarking, Kotlin compilation and signed release verification remain required.

## v0.31 (historical)

- Home has the same compact language bar as For you. Session memory retains loaded rows, scroll and decoded visible thumbnails on quick lock/resume. Longer absence revalidates without blanking the grid. Pending covers use a reduced-motion-aware diagonal shimmer, never a content delay.
- Favorites → Collections: named local lists, multi-list membership, create/rename/delete. Open the existing gallery actions via long press or Details overflow. Collection membership and creator preferences are included in manual backups; they are not synced to an account.
- Favorite artists and groups use the existing tag preference register; the saved screen separates Tags, Artists and Groups. For you explains confirmed ranking signals from the long-press menu, without another request.
- Settings submenu spacing and status layouts, flame counter and short filter fade refine the existing Velvet Noir interface. VersionCode **34**, same application ID and signing configuration. See [RELEASE-v0.31.md](RELEASE-v0.31.md). Native compilation and on-device verification remain release gates.

## v0.30 (historical)

- Flat detail actions and reader controls, directional label, compact page navigation; existing viewport, gesture and favorite behavior preserved. Tap the bookmark icon to save or remove the current page, and expand saved pages inline in Details or Favorites → Bookmarks.
- Flat long-press menu, shared confirmation treatment, settings submenus with flat selection marks and action rows; gallery layout is unchanged. Storage totals use actual private download/cache/staging byte counts with a proportional, color-matched bar.
- Selecting an included/excluded tag clears its transient results and keyboard, without applying the builder or losing active selections. Initial tag loading is distinguished from a completed empty result or failed request; the existing bounded memory cache can seed results.
- Reduced-motion-aware loading placeholders for empty gallery grids, pending covers, recommendations and the tag register. No added content delay, no image pulse in the reader. The lock-only feather is somewhat stronger, with unchanged launcher artwork.
- VersionCode **33**, same application ID, signing configuration and backup schema. See [RELEASE-v0.30.md](RELEASE-v0.30.md). Native compilation and physical-device verification remain required.

## v0.29 (historical)

- Compact Home typography and For you affordance; ripple feedback is confined to the active navigation icon. Home explicitly exits For you. A normal tag browse no longer shows Edit; actual advanced selections retain it.
- Consistent flat tag menus, side-by-side Include/Exclude summaries, grouped filter segments and collapsed custom range. No change to selection, language or page-range rules.
- Transparent lock-only signature with feathered burgundy pulse; launcher icon and biometric/PIN logic unchanged. Reduced motion and background lifecycle are respected.
- Foreground download notification updates with numeric pages only and a progress bar, no title, cover, ID or tag. No new notification channel or external data.
- Settings → Hidden manga and Storage & cache. Manage downloads, see private byte totals, clear Coil and cover caches independently, or confirm cleanup of recognized incomplete stages when the transfer gate is free. Completed files and preferences remain separate. New backup export defaults to `nReader-backup.json`; older backup format and import compatibility stay unchanged.
- For you retains a valid in-memory session and renders a useful fresh first batch earlier; local profile parsing runs off the UI thread. Existing language metadata cache and pacing remain. Home uses a bounded first-page snapshot; one automatic update scheduler. Adjacent swipe preloading stays bounded. No speed guarantees without device benchmarks.
- VersionCode **32**, existing application ID and signing workflow unchanged. See [RELEASE-v0.29.md](RELEASE-v0.29.md) for verification and known limits.

## v0.28 (historical)

- Compact Home and For you controls, explicit Refresh, separate language strip, active bottom-navigation marker, initial cover skeletons and subtle favorite/count animations.
- Multiple local page bookmarks per title, accessible in the reader, details and Favorites → Bookmarks, with explicit page jumps independent of the history setting.
- Hide manga from gallery menus or details; Settings → Privacy → Hidden manga restores visibility. Hidden IDs and blocked tags are independent filters, including recommendations and saved libraries. Hiding does not delete favorites, downloads, bookmarks or account data.
- Saved tag registers stay alphabetically sorted without letter headings; the public A–Z register is unchanged. Clear compact counter +/-; the first four detail tags remain visible with optional expansion.
- Reading statistics use retained local history. The lock signature pulses only while active, with reduced-motion support. No release offline-demo entry; account settings explain API favorite sync.
- Smaller first recommendation request budget, background recommendation scoring, retained existing result rows and reuse of the completed-offline index. No extra network calls for bookmarks or hiding.
- Optional v1 backup fields preserve bookmarks and hidden entries; older backups leave these entries unchanged. Counters remain independent and excluded from backups.
- Android versionCode **31**, unchanged application ID, release key, nReader.apk and signing workflow. The source and fictional HTML preview are separate; actual Android compilation, signed update and real-device/provider verification remain release gates. See [RELEASE-v0.28.md](RELEASE-v0.28.md).

## v0.27 (historical)

- **For you:** append recommendations as you scroll (up to 1,200 per session; refresh for another session), independent All/English/Japanese/Chinese filtering, rotating popular/recent/related sources and a weighted mix of stronger, varied and discovery picks. Previously suggested titles are deprioritized; favorites, completed and blocked titles are excluded. Requests are bounded and reuse existing pacing/cache. Availability and variation depend on the provider's actual result sets.
- **Offline reading:** one explicit per-gallery transfer at a time, with a generic, private Android foreground-service notification. Keep the existing Cancel action. Screen-off/background downloads are designed to continue; OS interruption preserves validated pages and the next explicit Download resumes when the same page links still apply. Cancelling deliberately removes the incomplete prefix. No automatic retries or speed increase. Existing completed downloads keep their format.
- **Private storage:** downloads remain solely in `noBackupFilesDir/offline_galleries_v1`, not MediaStore, external storage, image cache or backups. One-title transfer, 750 ms pacing, guarded HTTPS media transport, 32 MiB/page, 1 GiB/gallery, 4 GiB total, 100 MiB free reserve. Android may stop the foreground service due to platform limits or user/system action. No title, cover or ID in notifications.
- **Interface:** compact Home, independent language controls, Favorites/Downloads tabs, saved-tag search hints, Settings subpages and numbered gallery layout. Reader controls use clearer arrows, smaller slider and a five-second Undo after an explicit first/last jump. Preserve the current Swipe/Scroll choice and position on mode change.
- **Fap counter:** optional, enabled by default, per-title local count with Undo, totals and Most fapped ranking in Settings; not used for recommendations, account sync or exports. Reset separately. Android sandbox/device security applies, not a separate encrypted vault.
- Android versionCode **30**, unchanged application ID, permanent release signing and `nReader.apk`. Use signed release artifacts for update tests. HTML is an offline simulation with fictional data. Native build, signing, provider and physical-device checks must still pass. See [RELEASE-v0.27.md](RELEASE-v0.27.md).
- Verify provider terms and content rights before making the project public; download only if authorized.

## v0.26 — Offline reading (historical)

Introduced private downloads, local offline library and reader favorite button. See [RELEASE-v0.26.md](RELEASE-v0.26.md) for the original version's notes.

## v0.25 (Android and offline preview)

- **Polish & Stability:** Midnight Glow launcher icon with the readable nReader wordmark, almost-black plum gradient and no underline. Adaptive icon uses a smaller safe-area composition; larger signature on the lock screen, compact aligned Home wordmark and 44 dp For you hit area with a smaller visual chip. App-lock hint appears directly below App locked; security policy and lower Unlock action unchanged.
- Favorite and Blocked tags are now mutually exclusive. Blocking removes the star; the star is disabled until unblocked. Legacy saved/imported overlapping tags are normalized with block taking priority. No unrelated data is removed; existing backup format and application ID are preserved.
- Removed unused former tag-usage hooks, consolidated tag state rules, preserved successful bounded catalog/tag cache entries on Retry. For you ranking, reader and gallery design unchanged.
- API/provider pacing, package ID, signing secrets and certificate verification unchanged. Android versionCode **28**. CI builds use the active repository name (for the owner: `enterission/nReader`). Release asset is exclusively `nReader.apk`; development artifact is `nreader-debug`. No legacy APK aliases because no public release has been made.
- Preview and offline mock tests are part of the regular GitHub Actions builds. See [RELEASE-v0.25.md](RELEASE-v0.25.md) for testing and verification.

## v0.24 (Android and offline preview)

- Compact **For you** on Home, using the existing gallery grid. Local ranking uses starred tags, saved favorites, enabled reading history and language preferences. It excludes completed, already-saved and blocked results at generation, deduplicates candidates and limits provider catalog/related calls to four per explicit load, plus the existing shared optional language catalog. No background profile service or additional account writes. Small or empty results are possible.
- Separate **Find tags**, **Browse all tags**, **Favorite tags** and **Blocked tags** surfaces; the last two open local searchable registers with counts, using the existing row treatment. Advanced search and the compact gallery layout stay intact.
- Dark plum book launcher icon, enlarged lock-screen icon; lower Unlock action retained.
- OkHttp 4.12.1 patch and automatically generated inventory/OSV report for resolved Maven modules. Review advisory matches; a clean scan does not establish security.
- Permanent signing workflow: choose **Actions → nReader signed release → Run workflow → main** after the debug build passes. Set up the private `Release` environment as documented in [RELEASE-v0.24.md](RELEASE-v0.24.md). Download `nreader-signed-release`, not the debug artifact or the internal unsigned artifact. No automatic public release.
- VersionCode **27**, original application ID, no destructive data migration. A first production-signed install cannot replace an APK signed with a different debug certificate. Back up local data before any uninstall; the export excludes the API key. Future updates must use the same release key and increasing versionCode.

## v0.23 (Android and offline preview)

- Security & Performance release candidate. Custom range and Random manga share a compact 44 dp action row and wrap on narrow displays or enlarged text. Custom fields expand only on request; Advanced search is unchanged.
- The actual launcher icon stays on the lock screen. Unlock moves toward the lower part of the usable display, with scrollable fallback for compact/landscape layouts. Creator labels and first text lines use matching alignment.
- A reader-mode handoff creates fresh viewport states from the selected page and rejects old-generation callbacks. Page slider, arrows and persisted position use the same active state; bottom padding after the last scroll page allows it to align at the top. No gaps are added between pages. Pinch/double-tap and page fitting are retained.
- Image transport limits new successful bodies to 32 MiB, rejects explicit HTML/JSON content types, and inspects common PNG/JPEG/GIF/WebP headers (24,000 px side maximum, 120 MP area maximum; JPEG metadata capped at 512 KiB). These are conservative safety limits, not comprehensive image validation. Unknown formats use the transfer cap and Coil's existing sampled decoder. Existing disk entries are not revalidated by the HTTP interceptor.
- App-private Coil cache is explicitly bounded (128 MiB disk, 18% heap memory cache); small cover previews stay bounded separately. Image requests are removed from composition/cancelled when locked/backgrounded. Active pages start immediately; existing adjacent Swipe pages get a short 180 ms delay. No new API calls, additional prefetch radius, or automatic account writes. Explicit account sync can finish as before.
- Duplicate catalog/tag IDs are removed, invalid catalog rows skipped with an explicit error if none usable (strict details and account-favorite paths), page counts bounded, and language metadata failures have a 60 second cooldown. 429 waiting uses monotonic time. Large result lists retain ordering; no favorites/history are truncated or migrated.
- CI uses verified SHA-pinned actions and Gradle 8.9 distribution checksum, dependency reports, optional candidate dependency verification metadata and optional unsigned shrunk APK comparison. See [RELEASE-v0.23.md](RELEASE-v0.23.md). No production signing key or verified dependency lockfile is fabricated.
- VersionCode **26**, original application ID, encrypted key storage, preferences, backup format, permissions and update policy retained. For you is deliberately deferred to v0.24. No public repository or release is created. Offline/mock tests and source checks only; Android CI and actual device/API behavior remain to be verified.

## v0.22 (Android and offline preview)

- Today uses the same paginated search ranking endpoint as the other popularity feeds. Actual upstream pagination must be confirmed on a phone.
- Advanced search replaces Build your search and remains inside Filters. Tapping tag names includes/toggles them; minus excludes, favorite is right-aligned, and block/unblock remains in the ordinary Tags register. Included/excluded rows are tinted and selections collapse by default. No extra search toolbar or menu is introduced. An Edit action appears only on the existing Active tags row.
- Filter drafts transfer to Advanced search. Cancel restores the previous language/page/hidden-completed filters and tag selection; Show results commits the draft.
- Recommended galleries use six or four complete rows where possible, with smaller result sets shown without manufacturing entries. If five eligible entries are returned, four are shown. The display adapts to gallery columns. Four-column gallery flags stack below the page count when the card is too narrow, without moving the heart.
- Compact Details/Settings headers, whole gallery-ID copy target, 310 × 58 dp maximum Unlock action, and reading-direction options only for Swipe. The API connection uses a compact header, protected key field, clear setup instructions and collapsed optional contact URL. Authentication and encrypted credential handling are unchanged.
- The v0.21 reader and zoom implementations are unchanged. VersionCode **25**. Offline preview and PC mock tests passed; native build and phone testing remain pending. Public update origin and permanent signing remain user-controlled; see [RELEASE-v0.22.md](RELEASE-v0.22.md).

## v0.21 (Android and offline preview)

- Gallery language flags gain a small translucent black backdrop; page and heart overlays stay in place.
- Detail cover and Read/Continue share the same guarded action. Reading options offer Start from first page for an unfinished gallery. Recommended manga uses six eligible provider results, loaded only when the section becomes visible. Recommendations are memory-only, deduplicated, filtered and keep the detail back stack and scroll position. Offline preview uses fictional examples.
- Swipe fits and centers complete pages; the high-resolution overlay and pan bounds use the same centered coordinates. Scroll remains edge-to-edge and sequential. Compact first/previous/next/last controls, a passive page counter and thin slider replace the old toolbar; Swipe/Scroll and conditional direction controls are separated at the top. Pinch and double-tap remain; the redundant Zoom button and hint are removed.
- The lock screen has the actual launcher icon and a Velvet Noir unlock button. Android's own biometric/PIN dialog, lock delay and secure-screen behavior are unchanged.
- Automatic update checks also run on app foreground entry after unlock, subject to the existing daily cooldown. The CI variable `NREADER_UPDATE_REPOSITORY` optionally configures the public update repository at build time. No repository is assumed or made public automatically.
- Android versionCode **24**. Application ID, existing storage formats, signing configuration, credential and network protections remain intact. Offline preview regression tests and mock PC tests pass. Native build, live recommendations schema and physical device checks are **pending**. See [RELEASE-v0.21.md](RELEASE-v0.21.md) before distribution.

## v0.20 (Android and offline preview)

- Popular and A–Z now share a flat, two-line tag register. Counts sit below the name and the slightly heavier rose chevron is aligned on the left. The entire navigation area responds to touch or keyboard focus. Favorites and More remain separate 44dp controls.
- Blocking and unblocking are accessible from the three-dot menu; blocked tags have a visible label and cannot open results. The existing blocked-tag preferences, favorite data and search behavior are preserved.
- A–Z has sticky section headings and the existing Jump to letter control. Alphabetic grouping preserves the provider's order and stable row keys. Automatic tag pagination detects the trailing tag keys rather than counting new heading rows, preserving lazy loading. No additional API requests or new network endpoints were introduced.
- Build your search uses the same two-line metadata, but has no misleading navigation arrow; plus/minus remain directly available. On narrower phones and enlarged text, builder actions wrap below the tag. The tag overview and fixed search remain unchanged.
- Android versionCode **23**; no changes to application ID, signing, permissions, credential storage, reader, media/network policy, local favorites/history formats, or backup schema. Offline HTML and mocked PC tests cover the new design and functionality. Native compilation and on-device touch/layout validation are still required.

### v0.20 physical-device checklist

1. Open Browse all tags on a small phone; verify left navigation chevron, name and count, touch highlight, long names, and that favorites/More do not open results.
2. Block a tag through More, verify its blocked status and disabled navigation, then unblock it. Check favorite and blocked-tag lists remain consistent.
3. Switch Popular/A–Z, scroll across multiple section boundaries, jump to a letter and search by prefix. Check the active letter stays pinned and the list keeps paging normally.
4. Tap a tag, choose language and ranking, then return and check the previous tag-list position/letter. Verify Build your search has immediate +/− controls, including at small widths and enlarged text.
5. Upgrade in place with a compatible signing certificate (export a private backup first if necessary). Confirm version 0.20, retained settings, history, favorites and blocked tags.

## Retained v0.19 features

- Reader uses one Initial-pass multi-touch recognizer for 1–4× pinch, double-tap, and panning; single-finger scroll and swipe remain native. While a transform is active, page gestures and position updates are gated. Separate floating Back/page-count controls replace the full-width top bar. The compact rounded bottom menu preserves page jumping, mode, zoom and direction. Neither bar permanently consumes layout space.
- A normal gallery tap always opens Details; explicit Read/Continue (including page 1) or the long-press shortcut opens the reader. Completed galleries still offer Read again.
- Live Details retains the exact decoded list thumbnail in a bounded, session-only memory buffer (at most 16 entries and about 12 MiB), then upgrades to the first page only after successful decoding. It no longer hides the thumbnail behind an alpha-staged cover request. Use the existing secure Coil loader for both URLs. A failed upgrade keeps the usable thumbnail; no-image failure offers retry.
- Search has a real shared fixed header in both live and offline mode: ranking row immediately followed by direct language choices, then the collapsed active-tags summary. Language selection and sorting share filter state; direct language selection replaces previous positive language tags, and navigating back retains prior query and scroll. Tag list results can be reused after returning if the request key is unchanged.
- Artists and groups use compact clickable wrapping links with no full-width creator card. Settings combines the duplicate connection/sync groups into **Connection & sync**; Guest mode exposes one connection action and account sync controls appear only with a saved key. Sync remains opt-in and manual.
- New full-bleed Velvet Noir adaptive launcher icon reconstructed as scalable vectors from the approved sweeping-page design. The in-app brand mark is unchanged. VersionCode **22**, same application ID, preferences, encryption, network/media policy and backup schema.
- Offline HTML tests and mocked PC/Python tests were run; Android gesture math tests are included for CI. No Android SDK/Gradle or physical device was available in the build environment. The cover fallback, touch arbitration and actual launcher masks still require verification on a physical device.

### v0.19 physical-device regression checklist

1. Before replacing a debug APK, export a backup if a different signing certificate might require uninstalling. Verify version 0.19 and existing data after install/update.
2. Open a gallery whose thumbnail is already visible. The large thumbnail should appear immediately, then sharpen/change to the first page. On slow/offline media, retain the thumbnail; if neither image can load, show Retry rather than an unexplained black cover.
3. Read a page, return to Details, then the gallery grid. Tap the card again: Details first, Continue restores the same saved page. Test saved page 1, completed, and long-press Read.
4. In both Swipe and Scroll, pinch from 1× to 2–4×, pan with one finger, pinch back to 1×, and double tap. Ensure no unintended page navigation; swipe/scroll again at 1×. Tap to show floating controls; test slider, direction, mode switch and auto-hide.
5. Tap a tag from the tag register and Favorites, use Build your search, and tap an artist/group/language from Details. Check that the ranking and languages are visible, switching rankings retains selected language, and Back restores the previous results/scroll.
6. Open Settings > Connection & sync in Guest mode and with a saved key; verify only one connect action in Guest, account sync off until enabled, disconnect confirmation and retained local data. Verify the PIN/biometric and key-screen protection still work.
7. Verify the new icon in the phone launcher (round and squircle masks if available), not only in the app header. Check all screens at small width and magnified text.

## Retained v0.18 features

- Compact Home/Search chrome, 6 dp gallery margins, flat language bar, one-row page presets on normal screens, custom range collapsed by default, and fixed Reset / Apply filters footer. Random uses the draft filters for that selection, without silently changing the displayed search state. Smaller screens and enlarged text can wrap into two rows.
- Opening Search alone performs no catalog request. Matching loaded queries reuse the existing list; navigation cancels nonessential catalog/tag work and optional flag metadata gives way to foreground requests. The Home first page may refresh on return after 90 seconds; the existing per-client memory caches remain bounded. Shared API stages recheck their cache under a cancellable mutex. Catalog, detail, tag and CDN parsing run off the UI thread. Guest pacing, fixed HTTPS origin and account gates are unchanged.
- Known, already-visible catalog thumbnails/titles appear immediately in Details while metadata loads. Read and favorite changes stay disabled until the detail response is validated; blocked results are not displayed. Image and detail failures have explicit retry controls; favorites/history display local metadata even if the catalog failed, and can resolve CDN configuration independently.
- Reader: focal-point pinch and double-tap zoom, 1–4× scale, pan while zoomed, reset on page change, bounded higher-resolution decode for only the active zoomed image, and one adjacent Swipe page with adjacent composition suppressed during zoom. Scroll remains lazy; no bulk prefetch or new persistent cache. Physical gesture behavior, image resolution and performance require device verification.
- Narrow tag-builder rows wrap actions under the name/count; Settings categories are denser, lock delay choices wrap when needed, and optional key entry appears before its collapsible instructions. Automatic updates give the initial catalog priority, with a delayed fallback. No data-format changes.
- Android versionCode **21**, same applicationId, preference names, encryption identifiers and backup schema. Source and offline preview regression checked; CI compilation and live Android/API validation are required. The 390 px offline preview uses only fictional data and the old local PC diagnostic remains distinct.

## Retained v0.17 features

- The user-built v0.16 APK passed its GitHub build and the user confirmed that Guest browsing and reading worked on their Android phone. Reported issues: slower initial catalog, missing large cover and excessive reader margins.
- Public catalog and CDN are requested before optional language metadata. Browse, detail and tag responses use bounded, session-only LRU caches (45 seconds for catalog pages, two minutes for details and tags; up to 16/6/12 entries). Language mapping is cached per connection for 15 minutes. Identical-query refresh keeps valid existing results visible; different queries clear old results. Explicit retry clears the browse/tag cache.
- Reuse the existing Coil image cache and validated catalog thumbnail. On the detail screen, display the thumbnail immediately and replace it only when the larger cover loads successfully. If both fail, indicate that the cover is unavailable. No validation restrictions were relaxed.
- Swipe uses the full available reader viewport with aspect-preserving, top-aligned images. Scroll uses optional provider dimensions and then actual decoded aspect ratios instead of a fixed page ratio. Keep stable observed ratios during the reading session. Only one nearby Swipe page is composed on either side; no bulk downloads or prefetching.
- Direct All / EN / JP / CN search language bar shares filter state with the existing filter sheet. It submits the selected language through the existing server-side predicate, preserving the title/tag/artist/group query and ranking. Preview and demo are fictional.
- The existing OkHttp dependency now handles cancellable API calls. Keep the fixed HTTPS API origin, headers, no redirects, bounded response body, timeouts, guest pacing, 429 backoff, and account endpoint gating. Superseded calls are canceled; no stale result is published. Native provider compatibility still needs device testing.
- Incorporates both user-reported GitHub fixes: TagUi padding overload and the pinned tag search with 6 dp register spacing. Android versionCode 20, same application ID and preference names, same backup schema and credential identifiers. No migration of personal data or new permanent API cache.
- Favorites have no time-based expiry. Normal closure, reboot, and image-cache clearing do not remove favorites. In-place updates need the same application ID and signing certificate. GitHub-hosted debug runners can create different signing certificates; **export a backup (Settings > Backup > Export) before removing or replacing a test build**. Import the backup after installation if necessary. Keep the backup private: it includes favorites and reading history but excludes credentials and app-lock settings.
- The 390 px HTML preview demonstrates the language bar and edge-to-edge sample reader, not real image/CDN behavior or performance. Example update is v0.18. The legacy PC diagnostic remains unchanged. Native compilation, actual cover fallback and performance need confirmation in GitHub and on-device.

## Retained v0.16 features

- Guest mode starts with the live public catalog, using no Authorization header. Settings > Connection & sync > Connect API key is optional. A previously saved key is restored automatically; account sync requires a key and explicit opt-in. The app does not treat a saved key as proof of authentication. Disconnect returns to Guest mode without deleting local favorites or history.
- Guest JSON requests are serialized with a two-second minimum interval between request starts as an initial conservative client-side policy. HTTP 401/403 are reported without bypass or credentialless fallback; HTTP 429 retains the prior cooldown. Provider limits may be lower.
- The user received HTTP 200/application/json from three public endpoints on their own connection. This confirms HTTP status and MIME type only; JSON schema, search, tag and detail endpoints, image URLs and actual reader behavior still need device testing.
- Artist/group links are consolidated into one compact card, with tags wrapping separately. The alphabet picker uses an A–Z grid, clear selection and a separate All letters action. The duplicate HTML ranking underline is removed.
- Android versionCode 19, same application ID and saved-data identifiers. The 390 px fictional preview defaults to the Guest mode simulation; API setup, connected account, sync and v0.17 update examples are explicitly simulated. No real keys are accepted by the preview. The older PC diagnostic remains unchanged and still requires a key.

## Retained v0.15 design and features
- Display name **nReader**; Velvet Noir remains the design theme, not part of the app name. The Home header shows the rose book mark and simplified search/settings actions. Latest is the first tab; Today remains the default, and the Popular time-period label remains explicit.
- Browse all tags is the main action on Tags, with the two management accordions below. Search is fixed above the scrolling register. The register has flat rows, subtle dividers, right-aligned title counts, discreet favorite/block actions and direct Popular / A–Z tabs. A–Z adds letter sections and an optional letter picker. In the builder, include/exclude still appear and the Show results action remains fixed. Non-tag autocomplete results retain a type qualifier.
- Tag search, provider pagination, debounce, and the existing up-to-50-result prefix autocomplete limit remain unchanged. In the preview, all results are fictional.
- Android versionCode 18. **Compatibility:** keep application ID `no.mangareader.app`, existing preferences, Keystore/credential encryption identifiers, the existing update repository configuration and `MangaReader.apk` release asset name. A compatible signing certificate is still required for in-place updates. No change to gallery cards, reader, API storage or sync policy. The source folder and older PC diagnostic UI retain the historical MangaReader name.
- The standalone 390 px preview simulates a fictional v0.16 update, lock, sync and backup. Native build and physical device testing remain pending.

## Retained v0.14 design and features
- Unified Velvet Noir filter, sorting, tag management, dialog and quick action styles; clear Build your search and Random manga buttons, two-column preset grid and compact custom range.
- Large detail cover and Read/favorite buttons stay in place. Metadata is condensed: language alongside pages, artist/group side by side where space permits, tags wrap downwards.
- Seven settings groups (where applicable), compact choices and switches, and green Updates status only when a newer official release is confirmed. On fresh installs, app lock defaults on only if Android supports the app's credential/biometric authentication; explicit previously saved settings remain unchanged.
- Redesigned API notice and step-by-step instructions for finding an existing or new authorized personal API key at nhentai.net. The key is still encrypted and persisted by the native app; preview does not accept real credentials.
- Adaptive rose open-book M icon. Android versionCode 18. The preview uses a fictional v0.16 update and mock lock/sync/backup only. Native compilation and device testing remain pending.

## Retained v0.13 and earlier features
- New large, aspect-preserving cover on the detail page, with Read and favorite directly below. Full title / pages / copyable ID, artist, group, language and tags below; typed clickable metadata, wrapping chips and back navigation to the previous detail and search position.
- **Optional manual favorite synchronization (experimental):** Settings > Connection & sync > Sync favorites > Sync now. Off by default. First sync merges local and account favorites; later syncs reconcile additions and explicit removals. Locally removed items are sent only when previously synced and explicitly toggled off. Missing remote favorites are confirmed individually before local deletion. Account changes, canceled or failed requests and malformed lists show a status; previously completed account writes cannot be rolled back, so retry to reconcile. No changes to local favorites on a network failure. Very large lists can take several minutes; requests are paced to respect the documented rate limit and bounded to 400 pages/10,000 IDs.
- Sync uses fixed HTTPS API paths for the account ID and favorite list/check/add/remove operations, documented in the November 2026 generated client reference (https://pkg.go.dev/github.com/bitwopi/nhentai-api-client/api). No third-party backend. The API key is sent only to the official API for authentication, along with the app contact/user agent, favorite IDs when changing favorites and normal network metadata; reading history, progress and favorite tags remain local. Disconnect/forget or backup import disables sync and discards the previous sync baseline (not local favorites).
- **Test using a disposable account before trusting live synchronization.** The upstream contract was reviewed via a generated public API client; no live account was used, so API behavior, feature flags, permissions and writes must be tested in CI/device testing. The preview's Connection & sync control is explicitly simulated.
- Compact Velvet Noir reader bottom controls, thin page slider, swipe/scroll + zoom + direction arrow aligned right; tap page to hide/show. On fresh install, swipe left for next page. Existing saved direction is respected.
- Gallery layout 2 / 3 / 4 columns. Page count, heart and centered title strip keep their positions. Small language marker next to page count. Live list language is resolved from the documented language-tag catalog (bounded to four pages once per connection); unavailable metadata is omitted. No per-cover requests and no popularity/favorite count added.
- One search input for titles, tags, artists or groups. Offline catalog matches all four; live sends a single provider keyword search (provider matching behavior remains unverified; typed qualifiers are still passed through). Numeric ID opens the exact gallery via the documented detail endpoint; blocked tags still apply. Filters contain Build your search and Random with active filters.
- Tags tab is now browsing and management, not the tag builder. Dedicated builder is opened inside Filters; include/exclude counts collapse, Show results stays at the bottom, cancellation restores selection. 
- Auto-lock after 5 seconds by default (5 s / 15 s / 30 s / 1 min / 5 min), elapsed time measured on return; cold starts require authentication when enabled. Ordinary screens permit screenshots; API entry and active lock screen remain protected.
- Local JSON backup/import via Android document picker; only allowlisted display/reader settings, favorites, tags and progress. Explicit confirmation before replacing local data; maximum 4 MiB. API credential, contact, lock settings and image cache are excluded. Backups contain private reader data and are not encrypted; keep them private, and do not upload them publicly. The preview simulates backup, lock and account sync settings.
- Build fixes from the successful v0.11 GitHub test included (SDK directory check and Kotlin padding). Android versionCode 18. Android SDK/Gradle are not available in this workspace; compile and device-test v0.15 with Actions. The standalone HTML is a fictional 390px design preview. The older local PC API test stays at v0.11 for diagnostics, not as the current Android UI.

## v0.11 — Updates & security

- Settings > Updates displays the installed version, a toggle for automatic checks, a manual check button and release status. Once the public repository is configured, the app checks on startup (at most once every 24 hours, with a manual-check option) and shows an in-app dialog with release notes if a newer stable version is found.
- **Download update** opens the official GitHub release in the device browser; select the APK and confirm installation in Android. The app does not download or install packages in the background and does not ask for package-install permissions. The update endpoint is independent of live browsing and is never sent the API key, reading history or search activity. GitHub naturally receives network metadata.
- The offline 390 px preview now demonstrates the update dialog using an explicitly fictional v0.16 example; it makes no network requests and downloads no APK. The local PC client has a note explaining that real updates are Android-only. The offline Home screen shows an API-key warning; Connect API explains how to get a key. The actual native app accepts the key, but the browser preview intentionally does not.
- Security fixes and limitations are documented in [SECURITY.md](SECURITY.md). See [CHANGELOG.md](CHANGELOG.md). The second review adds a compact offline API warning and key instructions, secure credential-screen handling, stricter native media requests and local PC origin checks. Existing search, tag, gallery card and reader design is unchanged.

### Enable updates for an official public release

Until a public update repository is explicitly configured, the checker stays disabled and clearly reports an unconfigured update source until the official repository is set at build time:

```powershell
gradle -PmangaReaderUpdateRepository=OWNER/REPOSITORY :app:assembleRelease
```

Replace OWNER/REPOSITORY with the actual public GitHub owner and repository name, without a URL. Alternatively, set `mangaReaderUpdateRepository=OWNER/REPOSITORY` in local Gradle properties. This is not a secret; it is compiled into the app. Publish a GitHub **Release**, not only a Git tag, with a numeric tag matching the APK's versionName (e.g. `v0.11`, `v0.11.1`, `v1.0`). Attach the correctly signed release APK named **nReader.apk** and describe changes in the release body. The app uses GitHub's latest stable release endpoint without authentication. It does not use release-supplied links; it constructs the release URL from the configured owner/repo and the validated tag.

### Release signing (not the debug APK)

- Create a production keystore privately using Android Studio's Generate Signed Bundle / APK flow. Keep the keystore and its password outside the repository and back them up securely. Do not send them to anyone. This project does not generate or contain a production signing key.
- Android Studio can sign an APK itself. If using Gradle directly, provide the four private environment variables `MANGAREADER_KEYSTORE` (absolute path), `MANGAREADER_STORE_PASSWORD`, `MANGAREADER_KEY_ALIAS`, `MANGAREADER_KEY_PASSWORD` via a secure local workflow. Do not type secrets into public scripts or commit them. A partial configuration fails; with no signing configuration Gradle's normal release output is unsigned, not debug-signed. Verify the file rather than assuming it is signed.
- Keep applicationId `no.mangareader.app`, use the same production signing certificate and increase versionCode on each public update (v0.25 = 28). An APK signed with a debug key cannot normally upgrade in place to a release APK signed with a different key. Avoid uninstalling if it would lose data; test this before public distribution.
- Verify the signed release with the Android SDK build-tools `apksigner verify --verbose --print-certs` and review the security release gate in SECURITY.md. Use the verified release APK named nReader.apk before attaching it to a GitHub Release.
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

Based on the provided OpenAPI schema, version 2.0.0+31a48cf. Uses the official `nhentai.net` API (not the .to or .com mirrors). The catalog uses read access, including server-side tag search. The optional manual favorite sync uses authenticated favorite add/remove operations only after the user enables it and starts sync. Popular Today uses its dedicated endpoint; Weekly, Monthly and All time use the documented search sort options and the neutral positive-pages numeric filter when no search term is given. Latest uses the catalog endpoint. Favorites are local unless account sync is enabled and manually triggered. Tag favorites, search filters and history remain local. No account writes outside explicit favorite sync, downloads, protection bypasses or collection scraping.

The key is entered locally. The Android app persists only an AES-256-GCM encrypted credential payload in private preferences, using Android Keystore-managed, non-exportable key material, and restores it automatically on launch. The local PC test terminal remains session-only. The key is never put in a URL, log file, gallery cache, or sent to CDN servers. The API client identifies itself using the app/version and optional project contact. CDN hosts are discovered with the CDN endpoint; media paths come directly from the API. No guessed file extensions or page paths. API HTTP 429 causes a cooldown; no automatic retry loops. Gallery covers and pages load during normal browsing only.

### Quick PC test (before APK)

1. Install Python 3 if not already installed. No Python packages required.
2. Unzip this project and open the `local-test` folder.
3. Double-click `Start-MangaReader.bat`, or run `py -3 serve.py` in PowerShell.
4. Create an API key in your own account settings and paste it into the terminal prompt (characters hidden). Do not send the key to anyone. Enter an optional contact/project URL for the User-Agent.
5. The browser opens `http://127.0.0.1:8765`. The app is served only on the loopback interface, not published online. Close the terminal or press Ctrl+C when done.

The local test is a separate HTML front end using the v0.7 theme, navigation, filters and documented API routes; it is not an APK. No dependency installation is required except Python 3 itself. The offline demo remains in `preview.html`.

### Android live mode

On first app launch, Guest mode opens automatically unless a saved key can be restored. To connect an account, open Settings > Connection & sync > Connect API key, enter your own authorized key and optionally a project/contact URL, then tap Connect. The credential and optional contact are encrypted locally and automatically restored on subsequent launches; no repeated entry is needed. When the optional app lock is enabled, a cold start waits for unlock before restoring. The key is not synchronized or backed up by the app. Settings > Connection & sync > Disconnect & forget API key removes the encrypted preference and its Android Keystore key and returns to Guest mode; normal Back/exit does not forget it. If the key is rejected by the provider, disconnect and enter a replacement key. Uninstalling/clearing app data or moving to another device generally requires entering the key again. If encrypted loading or saving fails, the app shows recovery instructions rather than storing plaintext. Select Offline demo in Settings > Connection & sync to use the fictional catalog. Real covers and reader pages are fetched only during live browsing. The local gallery history and favorites store titles and returned thumbnail paths, not the key.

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

If this project is pushed into an independent GitHub repository, the included GitHub Actions workflow builds and uploads a debug APK. The user has created their repository and verified a v0.11 debug build; v0.20 needs a new CI run.

## Validation note

For v0.17, the Node preview regression suite (including the direct language filter), the older mocked PC UI suite and 16 mocked Python router tests passed. Added native tests for cache expiry, LRU, session isolation and valid page ratios. Native build and real API/device behavior must be verified in GitHub and on the phone. User-reported v0.16 build and Guest browsing/reading were successful. No live API calls or media were fetched during the v0.17 development session.

For v0.16, the Node preview and older mocked PC UI regression tests and 16 mocked Python tests passed. New native unit tests cover absent authorization and guest account endpoint gating; they require the Android CI build. No actual API response body, media, Android installation or rendered browser UI was accessed here.

For v0.15, the Node standalone preview regression suite (including nReader branding, fixed tag search, compact tag register, alphabet sections, detail navigation, favorites sorting, settings accordion, API instructions and simulated updates/sync), the older mocked local PC UI suite and 16 mocked Python server tests passed. FavoriteSyncTest is included for GitHub CI; no Android SDK/Gradle/Kotlin compiler or functioning Chromium binary was available here, so actual compilation, visual rendering and device/API validation are outstanding.

The v0.11 source environment does not include Android SDK, Gradle or Kotlin compiler; the native source and tests have not been compiled or run. Android Studio or the CI workflow is required for the first build. Live API access from the development environment returned HTTP 403 before implementation; no actual catalog or media was fetched here. The v0.7 Python local router passed eight mocked upstream/loopback integration tests, both browser scripts passed syntax checks, and the preview and live PC mock UI/data suites passed; full live API and rendered UI tests remain to be done on a user's connection. v0.11 added simulated-update and hostile-URL regressions, two local transport tests, and Android unit tests for version policy and response limits. The two Node suites and all 16 mocked Python tests passed after the second review; Android tests are included (including encryption envelope round-trip, unique IV, tamper, wrong-key and malformed-input cases) but have not run. Verify persistence and deletion on a real Android device before release. Run the local router tests with `python -m unittest -v test_serve.py` inside `local-test`.

## Layout
- `app/src/main/java/no/mangareader/app/Catalog.kt`: models, ranking, tag filtering and demo provider.
- `app/src/main/java/no/mangareader/app/MainActivity.kt`: native UI and local persistence.
- `app/src/test/.../CatalogTest.kt`: ranking and filter tests.
- `preview.html`: standalone browser preview with fictional sample data (not a native APK).
- `local-test/serve.py` and `live.html`: same-origin local live API test.
- `LiveApi.kt` and `LiveReaderApp.kt`: native live client and UI.
