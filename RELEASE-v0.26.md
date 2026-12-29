# nReader v0.26 — Offline reading (test candidate)

- VersionName 0.26 / versionCode 29; applicationId remains no.mangareader.app.
- The same manual signing workflow and private Release environment are retained.
- No public release or APK built in this workspace.
- Commit summary: `v0.26 — Offline reading and reader improvements`

## Build and update

1. Fetch/Pull origin before copying the new source into the existing cloned repository (keep its .git directory). Inspect Changes; commit and push normally, never force push.
2. Wait for the Android debug build and dependency review. Do not install the debug artifact over your production-signed app.
3. Actions → **nReader signed release** → Run workflow → main. Use the same keystore and alias/secrets as your previous signed APK. Review success and certificate SHA-256 fingerprint, then download **nreader-signed-release**. Extract **nReader.apk**.
4. Test updating a previously installed production-signed v0.25 without uninstalling. A debug-signed install cannot be updated by a different release certificate. Back up favorites/settings first if a one-time migration is necessary; offline images are never included in the backup.

## Manual acceptance checklist (authorized material only)

- [ ] Verify provider rules allow this private downloading use and distribution before any public release. The official terms could not be verified in this workspace. Do not bypass access controls or rate limits.
- [ ] Successful signed build and install/update. Check version and same certificate; verify favorites, tags, API configuration and prior reading progress survive.
- [ ] In Details, tap download between Read and heart. Confirm only authorized material. Observe progress and cancel; no completed tile appears for an interrupted job. Repeat and complete; green check is visible.
- [ ] Download second title, validate one job at a time. Try disconnecting, backgrounding/locking, and low storage; no partial gallery becomes available. Retry deliberately when permitted.
- [ ] Favorites → Downloads: count and total storage match completed entries. Grid columns and controls match Favorites. Long press → Delete download (or use the completed check in Details). Delete leaves favorite and progress intact. Block a tag: entry remains manageable but has no visible cover/title.
- [ ] Turn on airplane mode, force-stop, reopen and unlock (if enabled). Open Favorites → Downloads, see local cover and details, Read/Continue all pages; both Swipe/Scroll, zoom, favorite and reading history work. Related recommendations may be unavailable offline without affecting the local reader.
- [ ] Return online, confirm downloaded pages are still read locally. Try clearing image cache; completed downloads survive. Uninstall/clear app data removes the offline library.
- [ ] **Private storage:** after download, inspect Android Photos/Gallery and file manager's public Pictures/Downloads folders. No downloaded image must appear. Export library preferences and confirm no image files or API credentials in export. App lock/biometrics still work.
- [ ] Switch Swipe → Scroll on page N, open another title, restart the app. Last mode and existing saved page must be retained. Reader heart is rightmost and immediately updates favorites in both modes.
- [ ] Check compact settings, Advanced search button, metadata and 2/3/4-column grid on 320–390 dp. Test large text and both reader controls visible.
- [ ] Review dependency reports, signed release lint/checks and outstanding security gates. No new runtime libraries added.

## Limits / implementation choices

The foreground-only downloader stores the actual page images in private
`noBackupFilesDir`, alongside a metadata manifest. It uses 32 MiB/page,
1 GiB image data/gallery, 4 GiB total download storage and retains 100 MiB of
free space. Pages are downloaded sequentially with 750 ms between requests.
An interrupted incomplete transfer is discarded, not resumed; the user can
start again. App lock, Guest mode, API credentials, signature and existing
data formats remain unchanged. Downloaded covers use the first local page.
A gallery with missing or inconsistent page metadata fails closed. As before,
online-only operations require connectivity. Local files rely on Android
sandbox/device protections rather than separate at-rest app encryption.

## Verification in this workspace

Fictional HTML preview, mock browser/PC test suite, dependency scanner unit test,
and local mock API server tests pass. New Android policy unit tests are included
for CI, but no Android SDK/Gradle toolchain is available here. No native APK,
physical-device, actual live-provider download, signature verification or
public-release permission is claimed.
