# nReader v0.41 — library header hotfix

VersionName **0.41**, VersionCode **44**. Based on the public v0.40 release. Existing application ID, signing certificate, network, data, preferences, storage, API, reader, performance cache and startup behavior unchanged.

## Implemented

- Favorites and History now use the same header action surfaces, sizes, tints and order as Home: Gallery layout, Search, Settings. Remove the old inline control from Favorites sorting and separate grid toolbar from History.
- In Favorites, Downloads and opened Collections use the same one header layout control. Collection overview, Bookmarks and saved creator registers do not receive a nonfunctional gallery control. The saved creator compact back header is unchanged. Grid-column settings remain global; sort actions and scroll state are retained.
- Keep Search/Filters styling from v0.40. No changes to Tags, Related galleries, Home feeds, the floating Refresh, biometric lock or counter.
- Update version, README, changelog and offline preview.

## Verification and release gate

- Offline preview tests cover exactly one header gallery action on all affected gallery views, no action on non-gallery registers, correct position relative to Search/Settings and continued layout cycling. Native unit tests cover destination and library-section logic; native execution and release lint are CI gates.
- Run the normal signed release workflow, approve existing signing, and install the new signed APK over public v0.40. Verify Favorites (including sorting, Downloads, Collections and Bookmarks), History, Home, Search and Settings on the phone.
- Publish only after device acceptance, using the stable tag `v0.41`, correct signed `nReader.apk` and matching `SHA256SUMS.txt`. Keep v0.40 available. Validate update discovery on v0.40 before upgrading to v0.41. No automatic public publication is performed.
