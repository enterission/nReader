# Security policy

## Supported versions

Please use the latest stable signed APK from [GitHub Releases](https://github.com/enterission/nReader/releases/latest). Security fixes are normally delivered in new stable releases; older versions are not actively maintained.

## Reporting a vulnerability

Report security issues privately through [GitHub Security](https://github.com/enterission/nReader/security/advisories/new) if private vulnerability reporting is available.

If that option is unavailable, open an issue asking for a private contact method without disclosing vulnerability details. Do not post API keys, signing credentials, personal library data, private downloads or exploit details in public issues.

Include the affected version, Android version, device model, affected feature, reproducible steps using non-sensitive examples, and the potential impact. Please allow time for investigation and remediation before public disclosure.

## Privacy and safeguards

- No advertising or analytics SDKs, and no developer-operated usage telemetry.
- API credentials are encrypted at rest using Android Keystore-backed keys and excluded from backups.
- Library data is local by default; optional account synchronization communicates with the content provider. Live browsing uses the provider and validated media hosts; update checks use GitHub.
- App lock, optional recent-app preview protection and optional history controls help protect local privacy. They do not provide device-wide anonymity or independent encryption of all local content.
- Download only official signed APKs; Android verifies the signing certificate on in-place updates. Use the accompanying SHA256SUMS.txt to check file integrity.

See [README](README.md) for installation and privacy details.

## Development history

The [historical security review through v0.46](docs/archive/security-review-through-v0.46.md) is preserved for reference. It contains historical findings, test plans and limitations, not a current certification or a guarantee that every vulnerability has been identified.
