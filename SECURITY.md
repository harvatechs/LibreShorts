# Security Policy

## Supported Versions

Only the latest release and the main development branch of **LibreShorts** receive security fixes.

| Version | Supported |
| :--- | :--- |
| `1.0.x` (latest) | :white_check_mark: |
| `< 1.0.0` / older upstream snapshots | :x: |

---

## Reporting a Vulnerability

**Please do not report security vulnerabilities through public GitHub issues, discussions, or pull requests.**

Instead, please report them privately using GitHub Private Vulnerability Reporting:

1. Open the repository's **Security** tab at [harvatechs/LibreShorts Security Advisories](https://github.com/harvatechs/LibreShorts/security/advisories/new) and submit a private report (sole supported channel for confidential disclosures).

### What to Include
To help us triage and fix the issue quickly, please include:
- A clear description of the vulnerability and its potential impact.
- Affected version (`versionName` / `versionCode` or commit SHA).
- Step-by-step reproduction instructions or a minimal proof of concept.
- Android version and device/emulator details, if relevant.

---

## Response Process

- We will acknowledge receipt of your report as soon as possible.
- Once confirmed, we will work on a fix and coordinate disclosure before publishing details.
- Credit will be given to reporters who wish to be acknowledged after the fix is released.

---

## Security Scope

In scope for LibreShorts:
- Client-side Android security issues (`com.isovryx.libreshorts`).
- Local data exposure or improper storage in the Room v26 database or shared preferences.
- Intent/deep-link handling issues (`RouterActivity` / exported components).
- Unsafe network requests, accidental telemetry, or privacy leaks violating [PRIVACY_POLICY.md](PRIVACY_POLICY.md).
- Build/signing configuration issues (such as accidental exposure of release credentials).

Out of scope:
- Issues originating solely from YouTube's servers or third-party services not controlled by LibreShorts.
- Denial-of-service or rate-limiting behavior on upstream public media endpoints.
- Vulnerabilities inherited unmodified from upstream dependencies (though we welcome reports so we can update or patch dependencies; please also notify the respective upstream project, such as [LibreTube](https://github.com/libre-tube/LibreTube) or NewPipeExtractor).

---

## Safe Verification & Keystore Hygiene

- Never commit `.jks`, `.keystore`, or `keystore.properties` files to version control.
- Always verify release APK signatures using `apksigner verify --verbose` before installing or distributing builds.
