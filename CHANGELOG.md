# Changelog

## v0.46 — Privacy & history

- Add Hide app previews (Android 13+, enabled by default) and Immediately auto-lock.
- Clarify history controls; clear both local history stores and saved positions without touching other libraries.
- Reset For you recommendation sessions when history is cleared or toggled; refresh only on entering the visible feed.
- Dismiss sensitive dialogs on lock and wait for an unlocked, resumed activity before backup I/O stages.
- Version code 49; no new permissions, dependencies, endpoints or signing changes.

## v0.45 — Loading & UI polish

- Reuse the shared, draw-only cover shimmer for Trending tags, Browse all tags and Advanced search. Match the existing register layout; no animation over existing results or on failure.
- Add metadata skeletons to loading Details, and a compact skeleton Details screen for direct ID lookups without a preview. Keep real metadata, title, ID and cover where available.
- Keep up to three compact Trending results (one per period, isolated by active filters and API client) visible during revalidation. No additional network requests, schedule, dependencies or ranking changes.
- Explain sample-based Trending tag frequency while retaining percentage-point scores.
- Existing launch, reader and pagination indicators stay unchanged. Version code 48; no change to user storage, app ID or signing.

## v0.44 — Discovery

- Enlarge the Home brand (36dp icon, 27sp text) inside the existing 48dp header, with smaller variants for narrow widths.
- Group Browse all, Trending, Favorite and Blocked tags without trailing counts; place Advanced search and Latest releases directly below.
- Open Advanced search from Tags and return to its originating screen when canceled or closed.
- Estimate Trending tags for Today, Weekly and Monthly against an All time sample. Reuse eligible Home/API samples, resolve at most 100 tag IDs in a single lookup, and keep at most eight compact pages and 512 tag lookups in the 30-minute session cache. No new image requests or background jobs.
- Accept stable release tags with either uppercase or lowercase V without changing their URL.
- Version code 47. No change to the app ID, signing, dependencies or existing user storage.

## v0.43 — UI polish

- Center and enlarge the Home logo; remove the Popular subtitle.
- Move the Gallery layout switch into the Search header, retain active filter actions and compact the search and filter controls.
- Compact Favorites creator and sorting controls while retaining touch targets.
- Group Tags destinations and center the separate Latest releases action adaptively.
- Refine the counter button, preserve its existing particle animation, enlarge the label and Statistics icon.
- Use consistent hentai/title wording in visible app and preview text; no storage, API, data or signing changes.

## v0.42 — Interface consistency

- Separate Include and Exclude selections into independently expanding columns.
- Align Search language, ranking, tag summary, Reset and gallery controls with the shared design.
- Harmonize Tags and saved-creator search fields and Tags header actions.
- Keep recommendations in groups of four or six when available, with consistent heading and gallery control.
- Match configurable tap-zone selectors to the existing Velvet design.

## v0.41 — Library header consistency

- Move Gallery layout into the Favorites and History headers, left of Search and Settings. Match the existing Home button backgrounds, sizes and colors.
- Keep a single layout control on regular Favorites, History, Downloads and an opened Collection. Hide it on non-gallery registers; preserve sorting, saved data, navigation and global 1–4 column behavior.
- VersionCode 44. Existing normal signed release workflow, update source, startup, theme and data unchanged.

## v0.40 — Search polish & public release preparation

- Match the main Search field and Filters to the three catalogue header controls: subdued dark background, matching border and muted icons. Keep the 44dp dimensions, 8dp corners, rose active-filter border/icon/count, Search actions and other surfaces unchanged.
- Retain the normal unshrunk signed release workflow, original signing identity and existing GitHub update configuration. VersionCode 43.
- First public release candidate; publish only after signed build and device acceptance.

## v0.39 — Consistent header & release preparation

- Design B: matching subdued Velvet Noir surfaces for Gallery layout, Search and Settings in the Home/For you and Latest releases header. Existing icon sizes, positions, hit targets, gallery cycle and navigation remain.
- Keep Soft Rose in the actual Search field and Filters, and retain the floating Refresh and Soft Pulse startup unchanged.
- Signed release builds always use the normal unshrunk configuration; retain optional unsigned R8 experiments only. VersionCode 42. No public release or update configuration change.

## v0.38 — Release candidate, Soft Rose & memory

- Combine Reading statistics and Fap counter into Statistics; preserve Most fapped and explicit counter reset. Combine Storage & cache and Backup into Data & storage; keep Hidden manga separate.
- Put the sparkle after For you and move Refresh to a small floating button with bottom clearance on For you only.
- Soft Rose for the boxed gallery cycle, main Search field and Filters; retain existing actions, language bar and touch targets.
- Heap-aware decoded-image cache budget, bounded parallel decoding/transformation, explicit cover request dimensions, cached shimmer gradient, and no strong-cache writes for zoom upgrades.
- Defer whole offline index until needed and hold only validated list metadata; resolve full local pages on selection; prune expired redundant API cache on resume. Defer optional language metadata further.
- Add separate optional signed R8 candidate and numeric-only local memory breakdown script. VersionCode 41. No public release, signing change, storage migration or baseline change.

## v0.37 — Home navigation, Tags & Soft Pulse

- Move gallery layout to the Home header in a small Velvet Noir box, left of Search and Settings; show Refresh only on For you, immediately to its left.
- Use Today, Weekly, Monthly, All time and For you as one row; retain the sparkle, language bar and independent recommendation state.
- Move Latest releases to a separate Tags destination with independent pagination, scroll and back navigation. Search still includes its existing Latest ranking.
- Center and enlarge the responsive Tags cards, with real register counts and a divider before Latest releases.
- Soft Pulse: static original logo and text, feathered book-only outline, synchronized glow, immediate first beat and a 2-second cycle. No artificial loading delay, page turning or lock-screen changes.
- VersionCode 40. Preserve existing data, signing, privacy, settings and v0.36 optimizations.

## v0.36 — UI Refinement & Performance Update

- Move shared gallery layout control to the Home/For you and Favorites headers; leave language controls unchanged.
- Tag landing: primary Browse all tags card; Favorite and Blocked cards side by side.
- Combine Appearance and Reader as Display & reader; retain all settings.
- Smaller, subdued counter background with unchanged icon, touch target and animation.
- Non-owning cover preview index; release thumbnail after a full Details image succeeds.
- Defer counter statistics until needed and completed-download scan until Home resolves (direct access remains immediate).
- Release inactive reader reference; prune expired session cache entries; avoid redundant hidden filtering and catalogue CDN lookup.
- Observe scroll only on paginated grids; suppress automatic requests from column reflow until scrolling resumes.
- VersionCode 39. Reader trim, zoom, position persistence and large-library write performance await device profiling; no speculative changes.

## v0.35 — Gallery controls and counter polish

- Restore compact Search language choices and X close button; keep All, JP, CN, EN.
- Enlarge the 2×2 Appearance cards; cycle the single shared gallery setting directly from galleries, including the recommended section.
- Keep the cold-start signature until the first catalogue result (including empty or error); avoid replay on short unlock.
- RTL by default only on new installs; retain existing saved directions. Compact Details fallback.
- Keep validated update notice on check failure; a single What's new entry opens the release dialog.
- New increment-only local counter artwork and animation; remove per-title decrement, keep confirmed reset in Settings.
- Fix preview Reset after unsuccessful Random. History removal already clears reading position without deleting saved items.
- VersionCode 38; no public release, Obtainium, FapWrap or automatic backup.

## v0.34 — Private UI and update-readiness test

- Center top-level Tags and Appearance without scaling controls; preserve scroll fallback.
- Add one-column gallery mode, 2×2 layout selector, and compatible backup import/export; prefer full cover in single-column tiles.
- Order language controls All, JP, CN, EN; unified visible style; consistent LTR/RTL and Details fallback header; Back from Search.
- Reset also clears included/excluded tags and advanced search on Apply; cancellation remains transactional.
- Pulse existing lock signature only during actual cold-start loading, respecting reduced motion.
- Cache confirmed update notices across restart; opt-in public release repository, left unset for private testing.
- Optional volume buttons for previous/next page in the active reader; normal volume elsewhere.
- Optional conservative white-margin trimming on displayed reader images, including offline and zoom, with originals kept intact.
- Optional configurable left/right tap zones; center toggles controls, double-tap still zooms.
- Long-press History: Remove from history with confirmation, clearing the selected reading position only.
- VersionCode 37; no public release, Obtainium integration, FapWrap, automatic backup or signing/key changes.

## v0.33 — Performance and maintenance

- Optional counter loads independently in the background; unreadable counter data is retained. Short-lived validated CDN configuration reuse on cold start.
- Parse saved gallery metadata once and preserve encoded rows; reuse unchanged sections of the private extras register. No change to backup or preference schemas.
- Size-aware cover previews, item-specific gallery inputs, incremental paging indexes, and less repeated recommendation processing. Explicit For you refresh invalidates only its first chosen catalog page.
- Defer the initial offline index briefly on Home; reuse independently validated completed transfers. Progress updates stay local to the indicator. Existing private files, checkpointing and network pacing unchanged.
- Compact centered New collection action. Release lint in debug CI and lint reports on failure; improved optional unsigned R8 comparison. Signing job unchanged.
- VersionCode 36; includes both v0.32 CI fixes. Native build, physical-device tests and benchmarks required.

## v0.32 — Maintenance and refinement

- Separate Artists and Groups buttons under Favorites; no extra bottom-navigation tabs.
- Shared detail-cover long press, collection rename/delete long press, horizontal reader direction control.
- Shared pending-only shimmer, retained Home state, optimized local download lookup and incremental index updates.
- Cached tag-prefix requests, conservative rolling search limits, HTTP-date Retry-After, bounded recommendation and pagination work.
- Background initial library parsing and merge work, indexed bookmarks, guarded malformed registers and backup recovery on failed commits.
- Keep release signing, application ID, private storage and existing settings/backup formats. No color filter or new provider.
- VersionCode 35. Device and native build verification still required.

## v0.31 — More personal, same compact reader

- Shared compact Home/For you language control; preserve matching Home rows and scroll over quick lock/resume, refresh existing loaded catalog after longer absence.
- Pending-only diagonal plum cover shimmer (1.4 s at normal animation scale), short filter fade, visible flame counter and centered/settings submenu refinements.
- Local Collections under Favorites: create, rename, delete and multi-collection membership via existing gallery actions. Hidden/blocked content stays hidden; no favorite, download or reading-progress side effects. Included in manual backups.
- Favorite tags, artists and groups share the existing preference register. Creator stars in Details and truthful local recommendation explanations on the For you long-press menu. Account sync remains favorites-only.
- VersionCode 34; unchanged app ID, signing, credential storage, transport and downloads. Targeted regression checks; broader optimization deferred to v0.32. Native build and device validation remain required.

## v0.30 — Velvet Noir refinement

- Flat detail/reader actions; direct per-page bookmark toggles and inline saved-page navigation. Consistent Favorites/Downloads/Bookmarks selection.
- Shared flat menu, settings action rows and compact confirmations; proportional private-storage totals. Stronger feathered lock glow.
- Clear transient tag results when adding Include/Exclude filters. Distinguish pending, ready-empty and failed requests; reuse bounded cache and animate only pending placeholders.
- VersionCode 33; unchanged app ID, signing, API and storage formats. Native build and device tests remain release gates.

## v0.29 — Consistent Velvet Noir and responsive navigation

- Compact Home, new bottom-nav touch feedback, flattened Tags/Advanced search and grouped filter controls; direct browse vs advanced Edit distinction.
- Home exits For you; retain matching recommendation session and show first useful fresh batch earlier. Profile JSON parsing off main thread; bounded Home snapshots and centralized automatic update checks.
- Transparent, feathered lock mark with unchanged launcher icon; numeric-only download progress notification.
- Dedicated Hidden manga and Storage & cache settings; isolated image-cache cleanup and guarded incomplete-stage cleanup; `nReader-backup.json` export name with unchanged backup format.
- VersionCode 32; signing, app ID, user data and transfer pacing unchanged. Native/mobile testing is a release gate.

## v0.28 — Bookmarks, private visibility and compact polish

- Bookmarks at any page, grouped in Favorites → Bookmarks; jump to exact page independent of history. Local hide/unhide across discovery and existing libraries; saved data remains intact. Both new registers are included in manual backups.
- Compact For you Refresh and language controls, new Home chevron, bottom navigation highlight, cover loading placeholders, saved tag list without alphabet headers, expandable tags and inline counter +/−.
- Reading statistics from retained history, subtle lock glow/favorite/count animations, clear API sync information and debug-only offline demo.
- Smaller initial recommendation batches, background scoring and reuse of download index. VersionCode 31; signing unchanged. Native CI/device verification pending.

## v0.27 — Personal feed, background downloads and polish

- Personal feed: independent language filter, stable appended rows, rotating recommendation sources, weighted diversity and fresh refreshes; bounded request budget and deduplication.
- Background downloads: non-exported foreground service, generic private notification, a bounded partial wake lock and validated resumable staging. Retain v0.26 completed format, rate limits and single download at a time.
- Compact Home, For you chip press feedback, saved-tag hints, Favorites/Downloads tabs and Settings subpages with numbered gallery choices.
- Reader: clearer single/edge arrows, compact slider and five-second Undo for edge jumps. Persist reading mode and page.
- Local Fap counter, enabled by default; per-title count/Undo, totals, most-used list, optional hide and confirmed reset. No backup, recommendation or sync integration.
- VersionCode 30; signing configuration and application ID unchanged. Native compilation, signed update, actual provider and device tests remain release gates.

## v0.26 — Offline reading

- Explicit per-gallery private downloads, progress, cancellation and complete-only publication. Favorites includes a Downloads library with storage totals, delete actions and hidden blocked entries.
- Reuse downloaded metadata, cover and pages without network access; use local reading progress and favorites. Downloads never enter the public gallery, media storage, backup export or disposable image cache.
- Download transport uses the same HTTPS/DNS/redirect, byte and image-size policy as streaming, with sequential paced transfers, rate-limit handling, private staging and storage limits.
- Reader heart at the far right in both modes; direction arrow remains Swipe-only. Save the last selected Swipe/Scroll mode. Make Advanced search a compact bordered action.
- VersionCode 29; unchanged application ID, release certificate configuration and release asset name. Native build, real-device offline and signed update verification remain pending. Provider terms for saving/distributing content must be verified before public release.

## v0.25 — Polish & Stability

- Midnight Glow launch/lock logo, compact Home wordmark and For you chip; add App lock settings hint.
- Blocked tags remove and disable the favorite star; sanitize legacy saved and imported conflicting tags.
- Share tag preference logic and remove unused usage hooks; retain valid bounded caches when retrying failed requests.
- Use nReader.apk and nreader-debug; update checks bind to current repository in CI. VersionCode 28, unchanged app ID and permanent signing process.
- Add regression tests and run offline suites in CI. For you algorithm, reader and gallery design unchanged.

## v0.24 — Personal discovery & permanent signing

- Add a compact For you feed using the existing gallery grid and bounded, local recommendation ranking. Respect starred/blocked tags, favorites, enabled history and languages.
- Separate Find tags from three searchable navigation menus; saved tag lists use the standard register. Advanced search unchanged.
- Darker launcher mark and 50% larger lock-screen icon.
- OkHttp 4.12.1; resolved Maven dependency inventory and automated OSV advisory reporting.
- Manual main-only signed release with isolated signing job and SHA-256 certificate check; no publishing. VersionCode 27; existing data format compatible, with optional tag IDs for recommendations. Native CI and phone verification pending.

## v0.23 — Security & Performance

- Paired Custom range / Random manga, lower Unlock, aligned Artist and Group labels. Advanced search unchanged.
- Preserve page and reject stale viewport events on Swipe/Scroll transition. Final scroll-page alignment, slider/arrow handoff and preview tests.
- Bounded HTTP image streams, common raster header checks, explicit Coil cache sizes and foreground/unlock request gating. Prioritize the active Swipe page without expanding adjacent prefetch.
- Harden gallery/tag parsing, retain unique page ordering and avoid repeated optional language requests.
- Pin CI actions, check official Gradle distribution SHA-256, export dependency reports, prepare verification metadata for review and optionally compare a shrunk unsigned release. No automatic signing or public publishing.
- Android versionCode 26; no preference, backup, API origin or account migration. For you deferred to v0.24. Native CI, real API/device tests and production gates remain pending.

## v0.22 — Compact Advanced search and release candidate

- Paginated Today through the ranked search endpoint; provider support still requires live testing.
- Rename to Advanced search, keep the Filters entry, make tag-name area toggle inclusion, color rows, move favorite star right, remove block menu from builder. Direct Edit in existing Active tags row only.
- Transfer filter drafts into builder; commit on Show results, restore on Cancel. Disable redundant exclusion of blocked tags.
- Six or four recommended galleries, adapt columns to complete rows; stack flag on narrow cards to avoid overlay collisions.
- Larger Unlock button, full Gallery ID copy target, compact Details/Settings headers, conditional Swipe direction, and cohesive API connection screen with optional contact field collapsed.
- Reader/zoom, storage formats, authentication, update policy and app ID unchanged. VersionCode 25. Offline/mock tests passed, native/live checks outstanding.

## v0.21 — Refined reader and release preparation

- Translucent flag backgrounds, cover-to-read action and discreet restart option.
- Six related galleries with viewport-triggered loading, memory caching, provider order, blocked-tag filtering and detail back/scroll restoration. Live endpoint compatibility remains to be tested.
- Centered, uncropped Swipe pages and matching zoom overlay/pan geometry; continuous Scroll stays intact. First/previous/next/last controls, thin slider, passive page count, separate Swipe/Scroll and conditional direction; remove redundant hint and Zoom button.
- Velvet Noir lock screen with launcher icon; underlying Android authentication and secure flags unchanged.
- Foreground automatic update check with existing daily limit; optional explicit CI update repository variable. Public release signing is not performed here.
- VersionCode 24. Offline and mock tests pass; Android CI, physical device, live authorized API and signed update testing pending.

## v0.20 — Velvet Noir tag register

- Flat two-line tag navigation in Popular and A–Z, left-aligned rose chevron, full navigation hit area, touch feedback and separate favorite/options controls.
- Move block/unblock to contextual More menu; blocked rows are clearly marked and cannot open a search. Keep existing favorite and block storage.
- Flat sorting tabs, sticky alphabetical headings, original jump-to-letter and fixed tag search; preserve API order and use real trailing tag keys for lazy pagination.
- Build your search retains visible include/exclude actions and wraps on narrow screens.
- VersionCode 23. Offline and mock regression tests pass; native CI and physical-device checks remain pending. No reader, security, credential or API changes.

## v0.19 — Reader stability and polish

- Replace competing tap/transform pointer handlers with one recognizer for pinch, double-tap and zoomed panning in both reading modes; add pure transform math regression tests.
- Replace full-width reader header with floating Back and page-counter badges, and compact the bottom controls. Tap a gallery to open Details; Continue is explicit, including saved page 1.
- Retain the exact decoded list thumbnail in bounded session memory and display it until the first reader page has successfully decoded. Failed upgrades do not hide the thumbnail.
- Always place search ranking and language controls together in the fixed Search header, including tag-origin results. Keep current query and ranking when choosing a language. Reuse unchanged tag results on return.
- Compact clickable creator links, one Connection & sync section with Guest/account-specific actions, and the approved full-bleed adaptive launcher icon; keep in-app mark.
- VersionCode 22. Preserve saved data, network and credential protection. HTML and mocked tests pass; CI/native device verification remains required.

## v0.18 — Velvet Noir refinement and responsiveness

- Compact masthead, unified Search bar, flat language and page presets, collapsible custom range, compact filter footer and gallery gaps; Random uses current draft filters.
- No initial empty Search request, retain matching loaded results, coalesce catalog stages, cancel inactive screens and optional metadata, parse larger API responses on a background dispatcher; reuse known random totals and sample at most three distinct pages.
- Immediate validated list preview in Details, disabled actions until verified details, retry for failed details/covers/reader pages, and independent local favorites/history display.
- Focal-point pinch and double-tap zoom, pan, reset on page change; bounded zoom image upgrade and reduced adjacent composition when zoomed.
- Narrow tag-builder rows and settings layout wrap as necessary; API setup fields before help; duplicate position writes avoided.
- VersionCode 21; storage, credentials, Guest throttle, network/media validation and backup schema unchanged. HTML and mocked tests pass; native build, zoom and real network performance require CI and device verification.

## v0.17 — Reader experience and responsiveness

- Prioritize catalog before optional language metadata; bounded short-lived per-client memory cache for gallery pages, detail and tags; explicit retry clears browse cache. Same-query results stay visible during refresh.
- Cancellable API requests use the existing OkHttp dependency, with fixed official origin, no redirects, bounded bodies, guest pacing and rate-limit backoff. No changes to account-key handling, private sync or media URL validation.
- Detail cover uses cached thumbnail immediately, replaces it only on successful full-image load, and displays an explicit unavailable state if both fail.
- Full-viewport, top-aligned aspect-preserving swipe; natural page height for scroll with validated optional dimensions and decoded image ratio; one adjacent swipe page rather than two to reduce resource use.
- Direct language bar for search, keeping query, selected tags and ranking; live API uses single-language server-side filters. Offline preview demonstrates interactions using sample data.
- Preserves favorite/history storage, all settings and backup format; includes the two user-reported v0.16 GitHub fixes. VersionCode 20. Test on-device after a compatible signed update; export a local backup before uninstalling a mismatched debug APK.
- Preview and mocked PC suites plus 16 Python tests pass. Native tests are included; actual compilation, live fallback, and performance improvements are unverified until CI/device testing.

## v0.16 — Guest mode and refined detail metadata

- Live public Guest mode is the default when no saved API key is available. API connection is optional in Settings. Saved keys remain encrypted, restored automatically, and used only for appropriate API requests. Guest mode cannot access account favorites endpoints or execute sync. Disconnect returns to Guest mode while preserving local data.
- Guest API requests omit authorization and use serialized, paced requests; denial and rate-limit responses are surfaced without bypass. Offline demo remains accessible in Settings.
- Artist/group consolidated in a compact clickable information card; tags wrap separately. A–Z selection uses a highlighted letter and a separate All letters button. Removed the doubled ranking underline in the HTML preview.
- VersionCode 19; preserve application ID, signing requirements, storage identifiers and official update configuration. PC diagnostic remains unchanged. The user confirmed three unauthenticated HTTP 200 JSON response headers; actual payloads, reader and Android build need validation.

## v0.15 — nReader branding and tag register

- App display name is now nReader. The rose book mark is part of the cleaner Home header, with Latest / Today / Week / Month / All time tabs and the explicit Popular time-period label retained. Existing gallery card and reader geometry are unchanged.
- Tags overview now has a prominent Browse all tags card and grouped, collapsible Favorite tags / Blocked tags. Search stays fixed above the scrolling register, including in the tag builder.
- Flat, compact tag register, thin separators, counts on the same line as names, matched action icons, direct Popular / A–Z tabs, alphabetical sections and an A–Z letter filter. Keep include/exclude controls in the builder, blocked-tag behavior and paged loading. The letter filter retains the existing provider autocomplete limit of 50 prefix matches when applicable.
- Android versionCode 18. Preserve application ID, preference names, credential encryption identifiers, update repository configuration and release asset name for compatibility. Native compilation and real device/API tests remain pending. Offline 390 px preview uses fictional v0.16 update examples.

## v0.14 — Velvet Noir refinement

- Consistent outlined rose actions and icons throughout filters, tag browser, favorites sorting, settings, dialogs and gallery quick actions. Compact two-column language/page presets, smaller manual page range and clear Build your search / Random manga actions. Tags overview groups favorite and blocked tag cards above Browse all tags; counts and chevrons align, all tag action buttons share a 44dp target, and overview cards hide while searching.
- Compact cover-first detail metadata: clickable language beside page count, artist/group side by side when space permits, wrapping tags and copyable gallery ID.
- Settings accordion, compact switches, gallery-layout miniatures, and green indicator for a confirmed newer release.
- App lock defaults on for fresh installs with supported device authentication; preserve saved settings and avoid enabling it on unsupported devices. The grace window remains 5 seconds by default.
- Redesigned API connection notice and explicit nhentai.net profile/settings/API key instructions, including the offline app’s Settings > API connection > Connect API key path. Credential protection unchanged.
- New adaptive app icon: rose open-book M on Velvet Noir. Android versionCode 17. Offline 390 px preview updated; no real keys, updates or sync in preview. Native build/device verification pending.

## v0.13 — Gallery details & optional account sync

- Cover-first gallery detail page, responsive cover height, actions directly below, full title, pages and copyable gallery ID.
- Typed artist, group, language and tag links; wrap tags across rows; hide absent sections and omit categories. Back restores the previous detail and search state.
- Experimental opt-in manual account favorite sync: merge first, reconcile later, confirm missing remote favorites individually, allow remote removals only after local heart toggles. Account ID guards against mixing sync baselines. Local history/progress remain private to the device.
- Rate-paced bounded requests, partial-failure messages, cancel support, and reset sync metadata when disconnecting or restoring a backup. No sync keys or account ID in backups.
- Android versionCode 16. Offline preview uses fictional data; native build, real account sync, and device testing remain pending.

## v0.12 — Mobile polish

- Compact rose-tinted reader controls, remove fullscreen/hide buttons; page tap toggles controls, swipe-left default, direction arrow and right-aligned actions.
- Gallery layout: 2, 3 or 4. Preserve card badges and title geometry; add small language flags using bounded language-tag metadata. No favorites count.
- Unified search and numeric gallery ID; place advanced tag builder in Filters, separate the Tags management destination, collapsible include/exclude and fixed results action.
- Optional app lock with customizable grace period (5 seconds default); protect API and locked screens only.
- Local backup/import, validated and bounded, no key or lock settings.
- Carry forward CI SDK check and Kotlin PaddingValues fix; versionCode 15.
- Offline preview updated; PC diagnostic UI unchanged. Live provider coverage, backup, lock timing and build/device behavior must be tested.

## v0.11 — Updates & security

- Added automatic stable-release checks via the official, build-configured public GitHub repository, at most once per day when opening the app. The user can turn checks off and check manually from Settings > Updates.
- Added in-app update notification, release notes, and a button to open the official release in the browser for downloading a signed APK. No automatic installation. Drafts, prereleases and older/equal versions are ignored or reported as unsupported.
- Hardened remote response limits, CDN URL handling, local PC content security policy, privacy/backup rules and initial lock-screen protection.
- Added release-signing configuration, secret-file exclusions and Dependabot configuration. A real repository, release signing and physical Android verification are still required.
- Added a compact missing-key notice on the offline home screen and step-by-step key instructions on the Android connection screen. The standalone preview shows the instructions without accepting secrets.
- Second security review: independent non-redirecting media client with DNS checks, protection for key entry and locked UI, strict local web origin checks and hidden-terminal input only.
- No changes to the Velvet Noir theme, navigation, tag builder, search, gallery card layout, favorites, or reader design.

- Android credential convenience: remember the API key and optional contact with Android Keystore-backed authenticated encryption, automatically reconnect on launch, and explicitly forget the key from Settings. No plaintext fallback; standalone preview and PC test do not persist real credentials.
