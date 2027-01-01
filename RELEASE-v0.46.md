# nReader v0.46 — Privacy & history

VersionName **0.46**, VersionCode **49**, based on v0.45.

- New Hide app previews option on Android 13+ and Immediately auto-lock.
- Clear history and saved reading positions without affecting other library data.
- Reset For you recommendations on history toggle or clear; no history-based recommendations when disabled.
- Dismiss sensitive dialogs when locked and defer backup operations until foreground and unlocked.

## Acceptance before public release

1. Run native debug CI, tests and release lint; install signed APK over v0.45.
2. Test Android 13+ recents with preview protection on/off and confirm ordinary screenshots still work. On older Android confirm explanatory note and unchanged screenshots.
3. Test immediate and five-second lock, quick app switch, biometric and device PIN, dialog dismissal and preserved scroll position.
4. Disable history, confirm no new positions, confirm retained history and favorites, clear history and verify both modes, bookmarks, downloads, counter and cache. Re-enable and confirm normal progress. Confirm For you loses old reasons and suggestions, only reloads when visible and still uses favorites/tags.
5. Open export/import file picker, background beyond lock timeout and return; ensure no backup I/O until unlocked. Test cancel and valid/invalid files.

No physical-device or performance measurements are claimed.
