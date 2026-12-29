# nReader v0.23 — Security & Performance release candidate

**Version:** 0.23 / versionCode 26. No production release has been published. For you is deferred to v0.24. The Android source and fictional 390 px preview are included; no upstream data or APK is bundled.

## 1. Test in the private GitHub repository

1. Fetch/pull first in GitHub Desktop; make sure the local folder is the intended repository. Copy the contents of the ZIP's MangaReader folder (including dotfiles) over the project; preserve .git and any reviewed repository-specific verification metadata. Do not force-push to resolve a conflict.
2. Commit: `nReader v0.23 – Security, performance and reader stability`.
3. Push. Wait for the Actions unit tests and debug APK build. Download the private `manga-reader-debug` artifact. The separate `nreader-dependency-review` artifact has the resolved runtime/build dependency reports. A green compile alone does not prove runtime compatibility.
4. Before installing a differently signed APK, export a private backup and verify it. Do not uninstall a debug build just to bypass Android signature checks. Installing over the same application ID requires a compatible signing certificate and increasing versionCode.

## 2. Device test priorities

- At a nonzero page, switch Swipe -> Scroll -> Swipe. Repeat quickly; test first/last page, slider jumps, direction changes, restart, both zoom methods and leaving/reopening. The counter/progress must follow the page; the last Scroll page may have trailing black space only after the final page. Verify old saved favorites, key, preferences and history.
- On 390 dp and narrower phones, Custom range + Random share one row unless text size/screen requires wrapping; custom fields stay hidden until tapped. Apply/Reset and Advanced search draft/cancel work unchanged. Artist/group names align at the first line and wrap without truncation.
- Lock/resume with biometric and device PIN; Unlock is lower on tall displays. Verify short/landscape and enlarged-font fallback. Cancel authentication; check the delay, clipboard/key screen protection, and that no background image requests are initiated while locked. Existing explicit account sync may continue.
- Guest and API modes: catalog, Today pagination, language flags, search, block preferences, favorites, detail/cover, recommendations and long image-heavy sessions. Clear image cache before live media compatibility testing. Test offline/failure/429 handling, corrupted images, large but legitimate pages, and recovery. Track startup/time-to-first-cover/page memory on physical device; do not assume a measured speedup from source changes.
- Test recommendations and Advanced search exactly as v0.22; no For you UI in this version.

## 3. Dependency and build integrity

- CI uses pinned official action commits and verifies the downloaded Gradle 8.9 binary ZIP against the pre-published SHA-256. No Gradle setup action/caching dependency. It may take longer on a fresh runner.
- Review `nreader-dependency-review` for actual resolved libraries. Enable Dependabot alerts and dependency graph in the real GitHub repo if supported. Compare advisories and resolve any applicable findings before public distribution. Major upgrades should be tested separately.
- Optionally manually run Actions -> Android debug build -> Run workflow with `prepare_verification` enabled. This writes and uploads **candidate** checksums, not trusted metadata. Independently compare checksums/signatures against the publishers and trusted artifact repositories; review POMs/plugins and all resolved dependencies. Only after verification put the reviewed file at `gradle/verification-metadata.xml` and commit it. Gradle then verifies artifacts in strict mode by default. Do not automatically regenerate verification metadata to silence a failure. Prefer verified signatures as well where supported. No verified dependency metadata could be generated here.
- Optionally manually dispatch `test_shrunk_release` to run lint and assemble **unsigned** normal and R8/resource-shrunk releases, recording sizes. Compare on a compatible local signed test build and device before enabling `-PnReaderShrinkRelease=true` for distribution. Default is off; no measured APK size reduction claimed. Never publish a debug or unsigned artifact.

## 4. Production signing and release
See [SECURITY.md](SECURITY.md) and [RELEASE-v0.22.md](RELEASE-v0.22.md) for the remaining public-release checklist and repository configuration.

- Secure the GitHub account/release repository, use 2FA/passkey and protected branches/releases; enable secret scanning/push protection if supported. Inspect history, terms of the upstream API/content rights and truthful privacy information. Do not publish a repository automatically.
- Set the actual public update repository via `NREADER_UPDATE_REPOSITORY` GitHub Actions variable or `-PmangaReaderUpdateRepository=OWNER/REPOSITORY`. No GitHub token in the app.
- Generate a permanent signing key privately outside the project; keep protected offline backup. No key is bundled. Gradle refuses a production keystore inside the project. Configure environment variables or Android Studio locally as in README.
- Verify release build, certificate fingerprint and APK SHA-256, inspect merged manifest and dependency tree, and test signed install/update with the same certificate and increasing versionCode. Do not use debug signing for a public release. Once validated, attach the signed APK named `MangaReader.apk` to the intended stable release tagged `v0.23`; test update discovery with controlled signed builds. An unconfigured or inaccessible repository cannot produce a valid update notification.

## Verification status

Local verification is limited to source inspection, package integrity, offline JavaScript preview and mocked local PC tests. Native Android compilation/unit tests, release lint, dependency-resolution reports, reviewed verification metadata, shrink comparison, actual API calls, physical UI/biometric tests and signature verification require the real CI/device/build environment. No public certification, performance benchmark or production key.
