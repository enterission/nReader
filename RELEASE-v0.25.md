# nReader v0.25 — Polish & Stability

## Publish only after verification
1. Fetch/pull origin. Copy the complete contents of this version's MangaReader folder into the existing GitHub Desktop repository. Keep .git and independently verified dependency metadata. Commit and push.
2. Wait for **Android debug build**; its artifact is now nreader-debug. This is not a production signed update.
3. Run **Actions → nReader signed release → Run workflow → main**. Use the existing Release environment and the same signing key, passwords, alias and fingerprint configured for v0.24. Never put secrets in source.
4. Download **nreader-signed-release** and extract **nReader.apk** and SHA256SUMS.txt. Inspect the signature report and dependency review. Do not use the unsigned artifact or debug APK for the update test.
5. The signed build uses the actual GitHub repository performing the build. In the owner's renamed repository this is enterission/nReader; if building a different repository, check the compiled origin before issuing releases. Local Gradle builds can still use -PmangaReaderUpdateRepository=OWNER/REPOSITORY. No public release has been created.
6. For a future public release, attach only the verified nReader.apk, under stable tag v0.25 (or the subsequent matching stable version); no old APK alias is needed because no previous public release exists.

## Physical device checklist
- **Back up before testing.** Install signed v0.25 over signed v0.24 without uninstalling. Application ID no.mangareader.app; versionCode 28 > 27. Same certificate is required. Verify gallery favorites, history, reading positions, tags, API credential, settings and lock. If Android rejects it, do not uninstall to bypass the check: inspect signing fingerprints and versionCode.
- Confirm old tags that were both favorite and blocked are now only blocked. Block an active favorite tag, verify star is removed and disabled. Unblock, verify no automatic favorite. Star manually. Check ordinary Tags, local registers, Advanced search and For you after refresh.
- Export/import a backup and verify unrelated user data. Import an older backup with overlapping tag records; blocked wins. Existing backup format unchanged; API credentials are not exported.
- Verify smaller For you chip, same touch target and same ranking/gallery behavior, compact aligned Home wordmark, new app icon under the device's mask, lock screen wordmark and settings hint above Unlock. Test PIN/biometric and compact/landscape or large text.
- Check Retry with temporary errors: no uncached failure is incorrectly retained, no unnecessary cache invalidation, and provider wait remains respected. No new API requests beyond existing flows.
- Regression: Home/search/tag paging, details, recommendations, reader mode handoff, gestures, language sorting, Guest/API mode and account sync. No modifications to the recommendation algorithm or reader internals.

## Verification limitations
Offline HTML preview, mocked local PC UI and mocked dependency-audit tests passed. The vector icon was rendered for inspection; native Android resource compilation, native JVM unit tests, live API, dependency resolution, release signing and in-place installation require GitHub Actions and a physical Android device. No live content, signing secrets or repository deployment were accessed.
