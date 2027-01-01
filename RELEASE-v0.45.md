# nReader v0.45 — Loading & UI polish

VersionName **0.45**, VersionCode **48**, based on v0.44.

- Shared shimmer on Trending tags, Browse all tags and Advanced search, and on missing Details metadata.
- Skeleton Details layout for direct ID lookups without an existing gallery preview.
- Cached results and known metadata remain visible during revalidation; terminal errors keep Retry and remove skeletons. Three bounded Trending results, invalidated on filter/API changes.
- Clarified sampled Trending frequency explanation; unchanged percentage-point scoring, requests and sorting.
- Existing launch, reader page and pagination indicators, application ID, storage, dependencies and signing remain unchanged.

## Acceptance before a public release

1. Run Android debug CI, unit tests and release lint.
2. Test cold and cached tag registers, switching Trending periods, empty/error/Retry paths, navigating away and reopening, and Advanced search. Check that blocked/hidden changes invalidate displayed trends.
3. Test Details via gallery preview and direct ID lookup (success, hidden and failure); real content should replace skeletons and disabled controls should not act.
4. Check device animation scale, reduced motion, long tag names/narrow screens, app lock/background and scrolling. Test signed update over v0.44 before publishing v0.45.

No device or benchmark measurements are claimed in this source revision.
