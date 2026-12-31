# nReader v0.37 — Home navigation, Tags & Soft Pulse

Private Android test candidate. VersionName **0.37**, versionCode **40**.

## Approved changes

- Home header: dynamic Popular / For you subtitle, conditional Refresh (only on For you), boxed shared 1–4 gallery cycle, Search, Settings. The actions on the right remain anchored.
- Home tabs: Today, Weekly, Monthly, All time, For you with its sparkle icon. Remove the old separate For you / Popular row. Keep the All, JP, CN, EN language design and existing recommendation state.
- Move Latest releases to the Tags landing menu. Latest remains a catalogue feed with the existing API, language choice, shared columns, filtering and gallery actions. Its rows, pagination and scroll state are separate from Home; Back returns to Tags; Search keeps its Latest sort option.
- Responsive centered tag menu: larger Browse all tags, Favorite and Blocked side by side with real counts, and a separated Latest releases card. Portrait and landscape scroll fallback remains available.
- Startup Soft Pulse: original logo and text stationary, softly expanding outline of the book alone and synchronized glow. One two-second pulse cycle, initial phase at the first visible beat. No page turn. Uses the existing cold-start completion condition and respects disabled animations and foreground state. The native feather uses layered low-alpha vector strokes rather than a per-frame blur; exact visual parity still needs a phone check. Existing lock screen unchanged.

## Verification
- Offline preview Node regression tests: passed (including new Home header order, active For you, Latest navigation, shared layout, language selection, tag cards and Soft Pulse markup).
- Local live UI Node regression tests: passed (mocked).
- Dependency scanner tests: passed (mocked).
- Local Python router tests: passed (mocked).
- Android build, unit tests and lint: GitHub Actions must verify; no local SDK/Gradle available.
- Rendered browser layout not verified here (Chromium binary unavailable). The offline preview supports `?startup=1` for the animation demonstration; manual continuation is preview only, never a native loading gate.
- No physical-device, signed APK, performance or live network measurements claimed.

## Device checks
1. Home (including 320dp width, larger text): all tabs usable; Refresh only in For you; Search, Settings and boxed layout stay in position. Verify all four columns and unchanged language choices.
2. For you: switch back and forth, change language, refresh and paginate; verify rows and position.
3. Tags: icon/label alignment, real register counts, short/landscape scrolling; Latest has its own gallery, filter, return path and pagination, and does not replace Home rows. Verify Search and Details return to Latest.
4. Cold startup: immediate pulse, stable logo/wordmark, soft book outline, two-second cycle; actual Home readiness dismisses it. Quick app switch/unlock preserves state; reduced-motion setting gives static logo. Device lock is unchanged.
5. Upgrade over v0.36: settings, favorites, history, private counter, bookmarks, collections and downloads intact; use pre-existing signing configuration. Re-run the separate ADB benchmark if desired (v0.33 permanent baseline).

No public repository or release, no update provider change, no signing change, no other approved or postponed feature.
