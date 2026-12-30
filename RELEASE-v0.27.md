# nReader v0.27 — test candidate

VersionName 0.27 · versionCode 30 · applicationId no.mangareader.app

Commit summary: `v0.27 — Personal feed, background downloads and UI polish`

## Build/update

Fetch/Pull origin before copying the contents of the new project into the existing clone. Do not overwrite your .git folder, add a signing keystore, or change GitHub secrets. Commit and push. Confirm Android CI and signed release workflows are green; run the signing workflow if needed. Download the `nreader-signed-release` artifact containing nReader.apk, verify the expected certificate fingerprint, then install over the signed v0.26. Do not uninstall first. Do not make the repository public until this checklist passes.

## Physical device acceptance

- [ ] Signed v0.26 → signed v0.27 update succeeds; favorites, saved tags, history, API key, existing downloads and settings remain. Export/import remains functional.
- [ ] For you scrolls beyond its first batch without duplicate rows, loading loops or jumpy scroll. Refresh produces a different mixture where eligible candidates exist. Strong favorite interests still matter; weaker interests and recent uploads have a chance. Language selection is independent of Search. Blocked/favorited/completed galleries are excluded.
- [ ] A rate limit stops automatic loading and gives an informative retry path. Try no network, few matches and unknown language metadata.
- [ ] Start an authorized download. Put phone to sleep and switch app; verify generic notification, progress after return, no title/cover/ID on notifications or device gallery. Deny notification permission and test again on Android 13+. Stop the service/process and resume by tapping Download. Cancel explicitly; confirm partial prefix removed and no incomplete gallery in Downloads.
- [ ] Test complete offline reading in airplane mode, existing v0.26 completed libraries, delete and blocked downloads. Test changed page links, invalid image/missing file, storage limits and provider pacing.
- [ ] Swipe/Scroll preference persists between titles and after reopen. Mode switching keeps position. Tap first and last edge arrows from a middle page; Undo restores the original page and completion state. Undo disappears after five seconds, normal access and pinch/zoom remain.
- [ ] Counter starts enabled; increment, undo, repeat, hide/re-enable, verify totals and ranking, open entries. Block a tag and verify counter titles/covers hide. Reset confirms and does not affect favorites/history. Export does not include private counters; no remote sync.
- [ ] At 320 and 390 dp, check Home header/For you touch feedback, language row, Favorites/Downloads, saved-tag search text, Settings subpages, gallery layout buttons, lock screen and reader controls.
- [ ] Inspect signed release dependency review, manifest, signing fingerprint and APK SHA-256. Confirm update check points to official GitHub release; private repositories are not publicly readable by the app.
- [ ] Review provider terms and rights before any public distribution.

## Workspace verification

Offline preview tests (including new v0.27 cases), local mock PC UI tests, dependency scanner test, and all 16 mock API server tests passed. Kotlin tests added for recommendation filtering/paging and counter ranking. Android Gradle/SDK are not installed in this workspace; native JUnit, Android compile, lint, signing and actual device behavior are not yet verified. No real provider API or assets used in these tests.
