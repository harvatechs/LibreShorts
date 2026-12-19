<div align="center">

<img src="assets/banner.png" width="100%" alt="LibreShorts Banner" />

<br />

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Platform: Android](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026)-green.svg)](app/build.gradle.kts)
[![Built With: Kotlin](https://img.shields.io/badge/Built%20with-Kotlin-7F52FF.svg)](build.gradle.kts)
[![Fork of: LibreTube](https://img.shields.io/badge/Credit-LibreTube-FC165C.svg)](https://github.com/libre-tube/LibreTube)

[Mission](#mission--project-narrative) • [Screenshots](#screenshots) • [Privacy](#privacy) • [Features](#features) • [Build Setup](#building-from-source) • [Contributing](#contributing) • [Credits](#credits--attribution) • [License](#license)

</div>

---

## Mission & Project Narrative

> **LibreShorts is an independent open-source initiative. It is not created to attack, harm, defame, or interfere with the commercial operations of any brand, individual, or livelihood.**

This project exists to **showcase what is possible** and to send a clear, respectful message to platform creators and brands: optimizing feeds around **brain fog, brain rot, dopamine misuse, and compulsive capture** at the expense of human focus is not a responsible choice.

Based on everyday observation and widely documented digital-wellbeing concerns, modern short-form social media feeds are heavily engineered to capture attention and maximize engagement metrics. LibreShorts demonstrates that a calmer, user-directed alternative is technically achievable and practical.

### Open Notice to Social Media Platforms

**This is an open notice to social media platforms:** build and ship meaningful features that enhance human wellbeing rather than optimizing purely for attention and revenue. **Resolve these core issues in your own products, and we will gladly close this project.**

Until then, LibreShorts stands as an independent, community-driven proof of concept that prioritizes user agency, calm design, and local-first privacy.

---

## Screenshots

| Onboarding | Home Feed | Explore |
| :---: | :---: | :---: |
| <img src="docs/screenshots/onboarding.png" width="240" alt="LibreShorts Onboarding" /> | <img src="docs/screenshots/home.png" width="240" alt="LibreShorts Home Feed" /> | <img src="docs/screenshots/explore.png" width="240" alt="LibreShorts Explore" /> |

| Saved | Profile | Settings |
| :---: | :---: | :---: |
| <img src="docs/screenshots/saved.png" width="240" alt="LibreShorts Saved" /> | <img src="docs/screenshots/profile.png" width="240" alt="LibreShorts Profile" /> | <img src="docs/screenshots/settings.png" width="240" alt="LibreShorts Settings" /> |

---

## Privacy

YouTube has an extremely invasive [privacy policy](https://support.google.com/youtube/answer/10364219) which relies on collecting and using user data in ways many users consider unethical. A vast amount of personal information is stored and analyzed, ranging from ideas, music taste, viewing habits, and content preferences to political opinions and much more than most people realize.

**LibreShorts aims to improve user privacy by remaining independent from Google and minimizing data collection as much as possible.**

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
| **JDK** | Java 17 / 21 (Eclipse Adoptium JDK 21 verified) |
| **Gradle / AGP / Kotlin** | Gradle `9.4.1`, AGP `9.2.1`, Kotlin `2.3.21` |
| **Local Database** | Room v26 (additive migration from v25) |

---

## Building from Source

### Prerequisites
- Android Studio (latest stable) or command-line Android SDK (`compileSdk = 36`)
- JDK 17 or JDK 21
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
├── fastlane/              # Store/release metadata and changelogs
├── gradle/                # Gradle wrapper and version catalog
├── .github/               # Issue templates, PR template, funding placeholder, and CI workflows
├── .gitattributes         # Git line-ending attributes
├── .gitignore             # Ignored local build, IDE, and keystore files
├── build.gradle.kts       # Root Gradle build configuration
├── CODE_OF_CONDUCT.md     # Community standards
├── CONTRIBUTING.md        # Contribution guide and commit conventions
├── LICENSE                # GNU General Public License v3.0
├── PRIVACY_POLICY.md      # Detailed privacy policy and disclaimer
├── README.md              # Project overview and documentation index
├── RELEASE.md             # Release and versioning instructions
├── ROADMAP.md             # Planned and out-of-scope features
├── SECURITY.md            # Security vulnerability reporting policy
└── settings.gradle.kts    # Gradle project settings and module includes
```

---

## Contributing

Contributions are welcome and appreciated, whether bug reports, design improvements, documentation updates, accessibility fixes, or code changes.

1. Read our [Code of Conduct](CODE_OF_CONDUCT.md) to help keep the community welcoming and respectful.
2. Read [CONTRIBUTING.md](CONTRIBUTING.md) for setup guidance, commit conventions, and pull request standards.
3. For security issues, **do not open a public issue**. Follow [SECURITY.md](SECURITY.md) instead.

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
| [CONTRIBUTING.md](CONTRIBUTING.md) | How to contribute code, issues, and improvements |
| [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) | Community standards and enforcement guidelines |
| [SECURITY.md](SECURITY.md) | Vulnerability reporting and security policy |
| [PRIVACY_POLICY.md](PRIVACY_POLICY.md) | Data handling, local storage, and disclaimer |
| [LICENSE](LICENSE) | Full GNU General Public License v3.0 text |
| [ROADMAP.md](ROADMAP.md) | Planned and out-of-scope features |
| [RELEASE.md](RELEASE.md) | Release and versioning workflow |
| [docs/source-audit.md](docs/source-audit.md) | Upstream audit and architecture overview |
| [docs/build-status.md](docs/build-status.md) | Completed milestones and verified build artifacts |
| [docs/release-checklist.md](docs/release-checklist.md) | Release signing instructions and data inventory |

---

## License

LibreShorts is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)**.

You may copy, distribute, and modify the software as long as you track changes/dates in source files and release any modifications or derivative works under the same GPL-3.0 license. See the full [LICENSE](LICENSE) file for details.
