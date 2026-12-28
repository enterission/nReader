# Changelog

## v0.11 — Updates & security

- Added automatic stable-release checks via the official, build-configured public GitHub repository, at most once per day when opening the app. The user can turn checks off and check manually from Settings > Updates.
- Added in-app update notification, release notes, and a button to open the official release in the browser for downloading a signed APK. No automatic installation. Drafts, prereleases and older/equal versions are ignored or reported as unsupported.
- Hardened remote response limits, CDN URL handling, local PC content security policy, privacy/backup rules and initial lock-screen protection.
- Added release-signing configuration, secret-file exclusions and Dependabot configuration. A real repository, release signing and physical Android verification are still required.
- Added a compact missing-key notice on the offline home screen and step-by-step key instructions on the Android connection screen. The standalone preview shows the instructions without accepting secrets.
- Second security review: independent non-redirecting media client with DNS checks, protection for key entry and locked UI, strict local web origin checks and hidden-terminal input only.
- No changes to the Velvet Noir theme, navigation, tag builder, search, gallery card layout, favorites, or reader design.

- Android credential convenience: remember the API key and optional contact with Android Keystore-backed authenticated encryption, automatically reconnect on launch, and explicitly forget the key from Settings. No plaintext fallback; standalone preview and PC test do not persist real credentials.
