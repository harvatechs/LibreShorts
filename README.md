<div align="center">

<img src="assets/banner.png" width="100%" alt="LibreShorts Banner" />

<h3>Open-source, portrait-only YouTube Shorts viewer for Android.<br />Zero tracking, no Google account, built-in usage timers.</h3>

<br />

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Platform: Android](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026)-green.svg)](app/build.gradle.kts)
[![Built With: Kotlin](https://img.shields.io/badge/Built%20with-Kotlin-7F52FF.svg)](build.gradle.kts)
[![CI](https://github.com/harvatechs/LibreShorts/actions/workflows/ci.yml/badge.svg)](https://github.com/harvatechs/LibreShorts/actions/workflows/ci.yml)
[![Latest Release](https://img.shields.io/github/v/release/harvatechs/LibreShorts?label=Release)](https://github.com/harvatechs/LibreShorts/releases/latest)
[![Obtainium](https://img.shields.io/badge/Obtainium-One--Click%20Install-4A148C?logo=android&logoColor=white)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/harvatechs/LibreShorts)

[Install](#install--updates) • [Comparison](#why-libreshorts) • [Screenshots](#more-screenshots) • [Privacy](#privacy) • [Features](#features) • [Build Setup](#building-from-source) • [Contributing](#contributing) • [Credits](#credits--attribution)

<br />

| Home Feed | Usage Timer & Settings | Explore |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home.png" width="240" alt="LibreShorts Home Feed" /> | <img src="docs/screenshots/settings.png" width="240" alt="LibreShorts Usage Timer and Settings" /> | <img src="docs/screenshots/explore.png" width="240" alt="LibreShorts Explore" /> |

</div>

> **Demo GIF coming soon:** A 10–15s screen recording showing smooth vertical paging and zero-frame-flash playback (`docs/screenshots/demo.gif`) is planned to sit alongside these screenshots. PRs welcome!

---

## Install & Updates

| Source | Status | Link |
| :--- | :--- | :--- |
| **GitHub Releases** | Available (`v1.0.0` signed, 9.09 MB) | [Download `app-release.apk`](https://github.com/harvatechs/LibreShorts/releases/latest) · `SHA256SUMS.txt` |
| **Obtainium** | Live (one-click import) | [Add to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/harvatechs/LibreShorts) · [`obtainium.json`](obtainium.json) |
| **IzzyOnDroid** | Ready to submit | Tracking in [Issues](https://github.com/harvatechs/LibreShorts/issues) |
| **F-Droid / Droid-ify** | Ready to submit | [`fastlane/`](fastlane/) · [`fdroid/`](fdroid/com.isovryx.libreshorts.yml) |

> **Verified signature (`v1.0.0`):** `app-release.apk` (`com.isovryx.libreshorts`) is APK Signature Scheme v2 + v3 signed with SHA-256 checksums published in `SHA256SUMS.txt`. Signer certificate SHA-256: `f78ebed4949cce936c7644641f8c340430133cc5a97f94ec8798816b55a8f2d1`.

---

## Why LibreShorts?

| Dimension | **LibreShorts** | **Official YouTube App** | **NewPipe / Full Clients** |
| :--- | :--- | :--- | :--- |
| **Shorts-only focus (`ShortsPolicy`)** | Yes — strict portrait-only Shorts viewer; long-form, livestreams, and premieres filtered out | No — mixes Shorts with full videos, ads, and upsells | No — general-purpose video client; Shorts are secondary |
| **Account required** | No — zero Google login | Yes (for full features, likes, saved, history) | No |
| **Analytics / tracking** | None — zero ad SDKs, telemetry, or behavioral profiling | Extensive — Google telemetry, ad profiling, watch tracking | None / minimal |
| **Local Usage Timer & Parental Mode** | Built-in — on-device timer, Parental Mode, Following-only auto-feed | Limited — account-linked Digital Wellbeing | Not built in |
| **SponsorBlock / DeArrow support** | Yes — optional, toggleable in Settings | No | Varies by client/fork |

---

## Mission & Project Narrative

> **LibreShorts is an independent open-source initiative. It is not created to attack, harm, defame, or interfere with the commercial operations of any brand, individual, or livelihood.**

Modern short-form social media feeds are engineered to capture attention and maximize engagement metrics at the expense of human focus. LibreShorts demonstrates that a calmer, user-directed alternative is technically achievable and practical—no infinite profiling, no Google account, and built-in digital wellbeing controls.

### Open Notice to Social Media Platforms

Build and ship meaningful features that enhance human wellbeing rather than optimizing purely for attention and revenue. **Resolve these core issues in your own products, and we will gladly close this project.**

Until then, LibreShorts stands as an independent, community-driven viewer that prioritizes user agency, calm design, and local-first privacy.

---

## More Screenshots

| Onboarding | Saved | Profile |
| :---: | :---: | :---: |
| <img src="docs/screenshots/onboarding.png" width="240" alt="LibreShorts Onboarding" /> | <img src="docs/screenshots/saved.png" width="240" alt="LibreShorts Saved" /> | <img src="docs/screenshots/profile.png" width="240" alt="LibreShorts Profile" /> |

---

## Privacy

**LibreShorts stays independent from Google and minimizes data collection as much as possible.**

- **Minimal network requests:** The app only sends the minimum amount of data necessary to load feeds, search results, comments, and the YouTube Shorts you choose to play, without tracking your behavior inside the app. Because requests go directly to YouTube without a proxy, your IP address is visible to YouTube.
- **No behavioral telemetry:** No analytics SDKs, no ad tracking, no background engagement profiling, and no Google account required. Optional third-party services (SponsorBlock, DeArrow, Return YouTube Dislike) are controllable in Settings.
- **On-device library:** Your saved Shorts, likes, watch history, search history, local follows, and hidden creators/clips are stored locally on your device in Room (SQLite v26).

For full details on how data is handled, read the [Privacy Policy](PRIVACY_POLICY.md).

---

## Features

- **Vertical Shorts Feed (`Home`)**
  - `For You` (local, non-profiling ranking), `Following`, and sequence playback modes.
  - Single-owner `ExoPlayer` vertical pager with generation-token binding and poster-until-first-frame rendering for smooth, responsive playback.
  - Single-tap play/pause, double-tap swirl-heart like, and long-press options (captions, playback speed, mute, hide clip/creator, share).
  - Draggable comments bottom sheet.
- **Strict Shorts Policy (`ShortsPolicy`)**
  - Only confirmed Shorts (`EXPLICIT_SHORT_FLAG` or `NATIVE_SHORTS_TAB`) are admitted.
  - Standard long-form videos, livestreams, premieres, and unconfirmed links are automatically rejected or withheld.
- **Explore**
  - 300ms-debounced `"Search LibreShorts"` search across Shorts and Creators with adaptive portrait grids.
- **Saved**
  - Persistent on-device bookmark grid with instant Undo support.
- **Profile**
  - Private local library containing Liked Shorts, Watch History, Following, Hidden Creators, and Settings.
- **Wellbeing & Safety Controls**
  - Built-in Usage Timer, Parental Mode, Auto-Feed (Following Only), Data-saver mode, and full local history/cache reset controls.
- **Calm, Dark-First UI**
  - Portrait-locked experience with `Theme.LibreShorts`, Reduce Motion support, and optional haptic feedback.
- **Privacy-Respecting Integrations (Optional)**
  - Optional third-party integrations (SponsorBlock, DeArrow, Return YouTube Dislike) remain controllable via Settings.
- **Lean, Focused Footprint**
  - Legacy upstream features outside the Shorts mission (such as auto-update checks, offline download services, and queue/playlist activities) have been removed or disabled.

---

## App Identifiers & Technical Stack

| Property | Value |
| :--- | :--- |
| **Release Package ID** | `com.isovryx.libreshorts` |
| **Debug Package ID** | `com.isovryx.libreshorts.debug` |
| **Version** | `1.0.0` (`versionCode = 73`) |
| **Minimum SDK** | Android 8.0 (API 26) |
| **Target / Compile SDK** | Android 16 (API 36) |
| **JDK** | Eclipse Adoptium JDK 21 (Temurin 21) |
| **Gradle / AGP / Kotlin** | Gradle `9.4.1`, AGP `9.2.1`, Kotlin `2.3.21` |
| **Local Database** | Room v26 (additive migration from v25) |

---

## Building from Source

### Prerequisites
- Android Studio (latest stable) or command-line Android SDK (`platforms;android-36`, `build-tools;36.0.0`, `platform-tools`)
- Eclipse Adoptium JDK 21 (Temurin 21)
- Set `sdk.dir` in `local.properties` or configure the `ANDROID_HOME` environment variable

### Build Commands (Windows PowerShell)
```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease :app:bundleRelease
```

### Build Commands (Linux / macOS)
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease :app:bundleRelease
```

> **Note:** Release builds require a local `keystore.properties` file (git-ignored). Never commit keystores or signing credentials to version control. See [docs/release-checklist.md](docs/release-checklist.md) for signing instructions.

---

## Repository Structure

```text
LibreShorts/
├── app/                   # Android application module (Kotlin, XML, Room, Media3)
├── assets/                # Brand assets (banner.png, logo.png)
├── baselineprofile/       # Android baseline profile module
├── docs/                  # Architecture audit, build status, release checklist, screenshots
│   └── screenshots/       # Verified app screenshots used in this README
├── fastlane/              # F-Droid / IzzyOnDroid / store metadata and changelogs
├── fdroid/                # Draft F-Droid build recipe metadata
├── gradle/                # Gradle wrapper and version catalog
├── .github/               # Issue templates, PR template, release notes config, CI workflows
├── .all-contributorsrc    # All Contributors configuration
├── obtainium.json         # Obtainium one-click import configuration
├── .gitattributes         # Git line-ending attributes
├── .gitignore             # Ignored local build, IDE, and keystore files
├── build.gradle.kts       # Root Gradle build configuration
├── CODE_OF_CONDUCT.md     # Community standards
├── CONTRIBUTING.md        # 5-step quickstart and contribution guide
├── LICENSE                # GNU General Public License v3.0
├── PRIVACY_POLICY.md      # Detailed privacy policy and disclaimer
├── README.md              # Project overview and documentation index
├── RELEASE.md             # Release and versioning instructions
├── ROADMAP.md             # Good First Issue roadmap and out-of-scope features
├── SECURITY.md            # Security vulnerability reporting policy
└── settings.gradle.kts    # Gradle project settings and module includes
```

---

## Contributing & Community

Contributions of all kinds are welcome—**code, translations, bug reports, testing, theme ideas, accessibility fixes, and documentation**.

1. Start with a [`good first issue`](https://github.com/harvatechs/LibreShorts/labels/good%20first%20issue) or check the [Roadmap](ROADMAP.md).
2. Read the 5-step Quickstart in [CONTRIBUTING.md](CONTRIBUTING.md).
3. Join conversations in [GitHub Discussions](https://github.com/harvatechs/LibreShorts/discussions) (`Feature Requests`, `Playback Issues`, `Ideas`).
4. Follow our [Code of Conduct](CODE_OF_CONDUCT.md). For security issues, follow [SECURITY.md](SECURITY.md) instead of opening a public issue.

### Contributors

We celebrate non-code contributions alongside code—especially **translators, testers, documentation writers, and theme designers**. Every contributor is recognized in our release notes and tracked via [`.all-contributorsrc`](.all-contributorsrc).

<!-- ALL-CONTRIBUTORS-LIST:START - Do not remove or modify this section -->
<!-- prettier-ignore-start -->
<!-- markdownlint-disable -->
<!-- markdownlint-restore -->
<!-- prettier-ignore-end -->
<!-- ALL-CONTRIBUTORS-LIST:END -->

---

## Credits & Attribution

LibreShorts is a fork of **[LibreTube](https://github.com/libre-tube/LibreTube)** (audited baseline commit `fdaac35017df039df00f74571d5375d9e0d9c6e8`), licensed under the **GNU General Public License v3.0 (GPL-3.0)**.

Massive credit and gratitude go to the **LibreTube maintainers and contributors** for building and maintaining the open-source foundation that made LibreShorts possible.

LibreShorts also relies on open-source libraries including **NewPipeExtractor**, **AndroidX Media3 / ExoPlayer**, **Room**, and **Retrofit**.

---

## Privacy Policy & Disclaimer

- **Privacy Policy:** Detailed information on data collection, local storage, direct network requests, and optional third-party services is available in [PRIVACY_POLICY.md](PRIVACY_POLICY.md).
- **No Affiliation / No Endorsement:** LibreShorts is an independent open-source project. It is **not affiliated with, authorized by, sponsored by, or endorsed by YouTube, Google LLC, or any of their affiliates or subsidiaries**. All trademarks, service marks, and intellectual property belong to their respective owners.
- **No Malice or Defamation:** This project is published strictly as an educational, research, and digital-wellbeing demonstration. It does not intend to harm, defame, or interfere with the commercial operations of any individual, brand, or platform.
- **Software Provided As-Is:** This software is distributed in the hope that it will be useful, but **without any warranty**, without even the implied warranty of merchantability or fitness for a particular purpose. See the [LICENSE](LICENSE) for full terms.

---

## Documentation Index

| Document | Purpose |
| :--- | :--- |
| [CONTRIBUTING.md](CONTRIBUTING.md) | 5-step quickstart, commit conventions, and PR checklist |
| [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) | Community standards and enforcement guidelines |
| [SECURITY.md](SECURITY.md) | Vulnerability reporting and security policy |
| [PRIVACY_POLICY.md](PRIVACY_POLICY.md) | Data handling, local storage, and disclaimer |
| [LICENSE](LICENSE) | Full GNU General Public License v3.0 text |
| [ROADMAP.md](ROADMAP.md) | Good First Issue roadmap and out-of-scope features |
| [RELEASE.md](RELEASE.md) | Release, signing, and checksum workflow |
| [obtainium.json](obtainium.json) | Obtainium import config for direct GitHub Releases tracking |
| [fdroid/com.isovryx.libreshorts.yml](fdroid/com.isovryx.libreshorts.yml) | Draft F-Droid / IzzyOnDroid inclusion metadata |
| [docs/source-audit.md](docs/source-audit.md) | Upstream audit and architecture overview |
| [docs/build-status.md](docs/build-status.md) | Completed milestones and verified build artifacts |
| [docs/release-checklist.md](docs/release-checklist.md) | Release signing instructions and data inventory |

---

## License

LibreShorts is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)**.

You may copy, distribute, and modify the software as long as you track changes/dates in source files and release any modifications or derivative works under the same GPL-3.0 license. See the full [LICENSE](LICENSE) file for details.
