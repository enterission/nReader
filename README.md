<div align="center">

<img src="docs/nreader-icon.png" alt="nReader" width="144" height="144">

# nReader

**A free, open-source nhentai reader for Android.**

Discover, organize and read hentai with a compact interface designed for one-handed use.

[![Download nReader](https://img.shields.io/badge/Download-nReader.apk-D88BB5?style=for-the-badge&logo=github&logoColor=white)](https://github.com/enterission/nReader/releases)

[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-382E41?logo=android&logoColor=white)](https://github.com/enterission/nReader/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-382E41?logo=kotlin&logoColor=white)](#build-from-source)
[![License: MIT](https://img.shields.io/badge/License-MIT-382E41)](LICENSE)
[![Android CI](https://github.com/enterission/nReader/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/enterission/nReader/actions/workflows/android.yml)

[Features](#features) · [Installation](#installation) · [Updates](#updates) · [Privacy](#privacy--security) · [Build from source](#build-from-source)

</div>

---

nReader is a free, open-source nhentai reader for Android featuring advanced search, personalized recommendations, customizable reading controls, favorites, collections, bookmarks and offline reading.

No ads, no analytics, no tracking and no nReader or nHentai account required.

Optionally connect your personal nhentai API key to sync favorites with your account on the nhentai website.

**For adults only (18+).** nReader is an unofficial client and is not affiliated with nhentai. It does not host or distribute content.

## Screenshots

Cover art and sensitive gallery metadata have been redacted.

<table align="center">
  <tr>
    <td align="center" valign="top"><a href="docs/screenshots/nreader-home.webp"><img src="docs/screenshots/nreader-home.webp" alt="Home" width="237"></a><br>Home</td>
    <td align="center" valign="top"><a href="docs/screenshots/nreader-for-you.webp"><img src="docs/screenshots/nreader-for-you.webp" alt="For You" width="237"></a><br>For You</td>
    <td align="center" valign="top"><a href="docs/screenshots/nreader-tags.webp"><img src="docs/screenshots/nreader-tags.webp" alt="Tags" width="237"></a><br>Tags</td>
  </tr>
</table>

<table align="center">
  <tr>
    <td align="center" valign="top"><a href="docs/screenshots/nreader-filters.webp"><img src="docs/screenshots/nreader-filters.webp" alt="Filters" width="237"></a><br>Filters</td>
    <td align="center" valign="top"><a href="docs/screenshots/nreader-advanced-search.webp"><img src="docs/screenshots/nreader-advanced-search.webp" alt="Advanced search" width="237"></a><br>Advanced search</td>
  </tr>
</table>

<table align="center">
  <tr>
    <td align="center" valign="top"><a href="docs/screenshots/nreader-details.webp"><img src="docs/screenshots/nreader-details.webp" alt="Gallery details" width="237"></a><br>Gallery details</td>
    <td align="center" valign="top"><a href="docs/screenshots/nreader-settings.webp"><img src="docs/screenshots/nreader-settings.webp" alt="Settings" width="237"></a><br>Settings</td>
  </tr>
</table>

## Features

| Discover | Read |
| :--- | :--- |
| Today, Weekly, Monthly and All time rankings | Horizontal swipe and continuous vertical scroll |
| Personalized **For you** recommendations | Right-to-left and left-to-right swipe reading |
| Latest releases and filtered random discovery | Pinch and double-tap zoom |
| Unified search for titles, tags, artists, groups and gallery IDs | Optional automatic white-margin trimming |
| Advanced search with included and excluded tags | Optional volume-button navigation and configurable tap zones |
| English, Japanese and Chinese language filters | Fullscreen-style reading, page slider and saved reading position |

| Organize | Make it yours |
| :--- | :--- |
| Favorites, collections and page bookmarks | Clean dark interface |
| Favorite artists, groups and tags | Switch between 1–4 gallery columns |
| Reading history and reading statistics | Optional local personal counter |
| Blocked tags and hidden hentai | Device PIN or biometric app lock with configurable delay |
| Authorized offline downloads and storage management | Manual backup and restore of supported local library data |
| Optional account favorite synchronization | In-app update notifications from GitHub Releases |

## Installation

**Requires Android 8.0 (API 26) or later.**

1. Open [GitHub Releases](https://github.com/enterission/nReader/releases).
2. Select the latest stable version and download **`nReader.apk`** from its Assets section.
3. Open the downloaded APK and follow Android’s installation prompts. If necessary, temporarily allow installation from the browser or file manager you used.
4. Open nReader. You can browse as a guest when public access is available from the provider.

Use the official signed release APK, not the source-code ZIP, a debug build or an unsigned CI artifact. When upgrading, install over the existing app to preserve your local data. Android verifies the application signature; if an update is rejected, do not uninstall the existing app to bypass that check.

### Connect your account (optional)

An API key is only needed for authenticated access, including account favorite synchronization, or if the provider restricts guest access.

1. Sign in to your own account on the official provider website.
2. Create an API key in your account settings.
3. In nReader, open **Settings → Connection & sync → Connect API key**.
4. Enter the key and tap **Connect**.

The key is stored locally using Android Keystore-backed encryption. Never post it in an issue, screenshot or public log.

## Updates

nReader can notify you when a new stable version is published on GitHub. Open **Settings → Updates** to check manually or enable automatic checks.

Automatic checks are limited to once per day. An update notification opens the official release page, where you can review the changes, download the signed APK and confirm installation with Android. Updates are not silently installed, and no additional updater app is required.

[View all releases and changes](https://github.com/enterission/nReader/releases) · [Full changelog](CHANGELOG.md)

## Privacy & security

- **No ads or telemetry:** nReader has no advertising or analytics SDKs and does not send usage statistics to an nReader service.
- **Local by default:** favorites, collections, bookmarks, hidden hentai, preferences, recommendation signals, reading history and personal statistics are stored on your device. Optional favorite synchronization sends only the relevant account operations to the provider when explicitly requested.
- **Protected credentials:** API credentials are encrypted at rest with Android Keystore-backed keys. They are not sent to GitHub or image-CDN hosts and are excluded from app backups.
- **App lock:** use Android's device PIN or supported biometrics, with an adjustable auto-lock delay, including Immediately.
- **Screen privacy:** optionally hide recent-app previews on Android 13 and later (on by default); normal screenshots and recordings are unchanged.
- **Reading history:** disable new history and progress without deleting existing records, or clear all reading history and saved positions. For you excludes history while saving is disabled and discards old recommendation sessions when history is cleared or toggled.
- **Private downloads:** authorized offline files and cache are managed inside app-private storage. Manual backups are separate from downloaded files and may contain private library data; keep them secure.
- **Network access:** the reader contacts the configured content provider and its validated media hosts for live browsing, and GitHub for update checks. These services receive ordinary connection metadata. nReader is not a VPN or anonymity service.

See the [security documentation](SECURITY.md) for implementation details, safeguards and limitations. Please report vulnerabilities privately rather than posting exploit details or credentials in a public issue.

## About this release

**Source version: v0.46** · Version code **49**

The first public release is based on the tested v0.38–v0.39 development series: responsive gallery layouts, the merged Statistics and Data & storage settings, a floating For you refresh action, the refined startup animation, tuned image memory handling and consistent header and search controls. Official APKs use the normal, unshrunk release configuration.

The v0.46 source update adds privacy controls, history-aware recommendation reset and app-lock-aware backup handling. See the [latest public release](https://github.com/enterission/nReader/releases/latest), [v0.46 release notes](RELEASE-v0.46.md) and [changelog](CHANGELOG.md) for details, benchmark context and release history. Benchmark results depend on the device, network and usage; they are not a performance guarantee.

## Build from source

<details>
<summary><strong>Android development setup</strong></summary>

### Requirements

| Tool | Version |
| :--- | :--- |
| JDK | 17 |
| Gradle | 8.9 |
| Android Gradle Plugin | 8.7.3 |
| Kotlin | 2.0.21 |
| Android SDK | Platform 35, Build Tools 35.0.0 |
| Minimum Android version | 8.0 (API 26) |

Clone the repository and open it as an existing Android Studio project, or use a local Gradle 8.9 installation on your PATH. A binary Gradle wrapper is not bundled.

```sh
git clone https://github.com/enterission/nReader.git
cd nReader
gradle :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. It is for development only, not an official release.

### Local tests

```sh
node tests/preview-test.cjs
node tests/live-ui-test.cjs
python3 tests/audit-test.py
cd local-test
python3 -m unittest test_serve
```

The [standalone HTML preview](preview.html) uses fictional sample data. The separate [local PC test](local-test/) is a development diagnostic, not the production Android UI; it runs only on localhost.

### Release pipeline

The [Android CI workflow](.github/workflows/android.yml) builds and tests the debug APK and checks release lint and dependencies. The [signed release workflow](.github/workflows/signed-release.yml) builds the unshrunk APK, runs release checks, and uses an isolated approval-gated job to sign and verify the registered certificate.

The official update source is configured at build time through the repository variable `NREADER_UPDATE_REPOSITORY` (owner/repository, not a secret). For independent source builds, the equivalent Gradle property is `mangaReaderUpdateRepository`. Keep it unset unless you control the intended release repository.

Keep signing credentials outside the source repository. Official releases must retain the original application ID and signing certificate, use an increasing Android version code, and attach `nReader.apk` to a stable release tag matching the app version. Include `SHA256SUMS.txt` alongside it. See [security notes](SECURITY.md) and [release preparation](RELEASE-v0.46.md).

</details>

## Feedback & contributions

Found a bug or have a suggestion? [Open an issue](https://github.com/enterission/nReader/issues) with your app version, Android version, device model and steps to reproduce. Remove sensitive data and use non-sensitive examples when sharing screenshots.

Contributions are welcome. Please discuss substantial changes in an issue first so they fit the existing design and privacy model.

## License

nReader's source code is licensed under the [MIT License](LICENSE). This license does not grant rights to third-party hentai, artwork or other provider content.

---

<div align="center">

**nReader** · Built for a better reading experience.

[Download](https://github.com/enterission/nReader/releases) · [Changelog](CHANGELOG.md) · [Report an issue](https://github.com/enterission/nReader/issues)

</div>
