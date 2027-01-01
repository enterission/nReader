# nReader v0.44 — Discovery

VersionName **0.44**, VersionCode **47**. Based on v0.43, without application ID, storage, signing, new library dependencies or R8 changes.

- Larger responsive Home logo in the existing 48dp header.
- Four grouped tag destinations with no trailing counts; adjacent Advanced search and Latest releases actions.
- Trending tags compares the prevalence of tags in two pages of the selected ranked period with two pages of All time. Only rising tags that appear at least twice are included, and the UI labels the numbers as sampled estimates. Results are not provider-wide activity statistics.
- On entry only, reuse compatible Home/API caches where available. Retain at most eight metadata-only sample pages (40 rows and 256 tag IDs per row), 512 tag lookups for 30 minutes, and 20 displayed trends. One public batch lookup of up to 100 missing IDs, no per-gallery details, cover downloads or fallback crawling. Existing pacing and backoff apply. Known blocked tags and hidden titles are excluded.
- Case-insensitive v/V prefix validation with the actual release tag retained in the URL.

## Acceptance before a public release

1. Run the Android debug CI build and Android unit tests, including TrendingTagsTest and ReleasePolicyTest.
2. On a device, verify the public batch endpoint returns an array for the selected sample; the development environment received HTTP 403, so live compatibility is not yet confirmed. Test guest and optional API account modes. If the endpoint is unavailable, verify Retry does not initiate per-title detail requests; do not publish until live behavior is confirmed.
3. Verify the menu, responsive branding, period choices, tag click, return from search, Advanced search cancel/apply/return, blocked tags and hidden titles.
4. Compare the PowerShell/ADB performance results against v0.33 using a signed update. Check repeated period changes and re-entry; no extra startup network work, no unexpected loading or memory growth.
5. Build with the existing signed release workflow, test an update over v0.43, then publish with tag `v0.44`, `nReader.apk` and matching `SHA256SUMS.txt`.

No live or device benchmark results are claimed in this source revision.
