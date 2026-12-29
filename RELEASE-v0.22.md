# nReader v0.22 — first public release checklist

**Status: release candidate, not a public release.** Source package includes versionName 0.22/versionCode 25, offline preview and CI debug workflow. The public update origin is intentionally unset until the owner confirms it.

## 1. Test the candidate in the existing private repository

1. Fetch/pull first in GitHub Desktop. Make sure the latest committed project is present before copying the contents of the ZIP's MangaReader folder into the existing repository (including dotfiles). Resolve any local differences deliberately; never force-push just to remove a conflict.
2. Commit: `nReader v0.22 – Advanced search, pagination and release polish`.
3. Push and wait for the Android debug workflow. Require both unit tests and APK build to pass. Download its debug artifact for private testing only.
4. On a real Android phone verify:
   - Today loads a second page without duplicating items; verify Guest and connected modes.
   - Advanced search keeps valid filter drafts until Show results, restores prior values on Cancel, and allows inclusion by tapping names. Verify minus, right-side favorite star, blocked tags and active-row Edit.
   - Swipe centers a short page and fits a tall page without cropping. Pinch/double-tap, pan, return to 1x and change pages; test Scroll too.
   - First/previous/next/last, slider, end boundaries, reading direction and mode switching. Resume from the correct page after backgrounding and after locking.
   - Detail cover and Read/Continue do the same thing, restart starts at page one, Back from a recommendation restores the prior Details and its scroll. Verify metadata, blocked tags and language flags.
   - Guest and connected API modes, authorized connection only. Confirm the optional related-gallery endpoint works with real data; mock/offline previews are not evidence of live compatibility. Failure should not block reading.
   - Verify lock screen uses the icon, biometric/device PIN succeeds, cancellation does not unlock, lock delay and existing credential protection still work.
   - Verify existing favorites, history, settings and API key survive an in-place update signed with the same certificate.

## 2. Confirm the official public source

The source repository does not have to be public to distribute releases. If you prefer a separate public release-only repo, use that exact owner/repository. Review all public material, historical commits, upstream usage and distribution conditions before making anything public.

GitHub repository **Settings → Secrets and variables → Actions → Variables → New repository variable**:
- Name: `NREADER_UPDATE_REPOSITORY`
- Value: `OWNER/REPOSITORY` for the intended public release repo (no URL, no secret).

The debug workflow reads this variable via Gradle's project-property environment mechanism. It is compiled into the app; with no value, the app explicitly disables update checks. A local signed build can instead pass the Gradle property directly. Do not add a personal GitHub access token to the app.

## 3. Create a production key on your own computer

Use Android Studio **Build → Generate Signed Bundle / APK → APK → Create new** (release variant) or your existing private production signing workflow. Store the keystore outside both the source repository and any ZIP. Keep an encrypted backup and securely retain its alias/passwords. Never share or commit the signing key.

**Important:** existing debug builds generally use a different certificate. Android normally will not update them in-place with the new production APK. Export/verify a backup before any migration. Do not uninstall the test app until you have verified the backup and understood what it contains. Starting with the first signed public release, keep the app ID, signing key/certificate and a strictly increasing versionCode.

From an environment with Gradle 8.9, JDK 17 and Android SDK 35, run `gradle -PmangaReaderUpdateRepository=OWNER/REPOSITORY :app:testDebugUnitTest :app:lintRelease :app:assembleRelease` with the documented signing environment variables, or use Android Studio with the equivalent project property and signing setup. Verify the signed release, certificate fingerprint and SHA-256 before publishing. Rename only the verified APK to `MangaReader.apk`; this is the asset name the existing update checker recognizes.

## 4. Publish and test a release

- Finish the release gate in SECURITY.md, including dependency review and signature verification.
- In the confirmed public update repository create a GitHub Release tagged `v0.22` (stable, not draft/pre-release) and attach the signed `MangaReader.apk`. Add the relevant changelog.
- To test update detection properly, use two controlled signed versions with the same app ID and certificate and increasing versionCode. An APK which was never built with the configured update source cannot discover it by itself. Use a separate test repository/build or controlled releases for testing; do not publish pretend versions.
- Ensure installing the new APK preserves user data. An automatic check only notifies the user; downloading and Android installation are user-confirmed. No silent installation.

Do not publish an untested or debug-signed APK, or change visibility simply because an offline preview test passed.
