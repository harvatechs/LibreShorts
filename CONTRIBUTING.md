# Contributing to LibreShorts

Thank you for your interest in contributing to **LibreShorts**! Whether you are reporting bugs, improving UI/UX, writing documentation, optimizing playback, or fixing accessibility issues, thoughtful contributions are always welcome.

Please read and follow our [Code of Conduct](CODE_OF_CONDUCT.md) to help keep all discussions respectful, constructive, and welcoming.

For security vulnerabilities, **do not open a public issue**. Please review [SECURITY.md](SECURITY.md) instead.

---

## Guiding Principles

LibreShorts exists to prove that short-form video software can respect **user privacy**, **focus**, and **digital wellbeing**. Every contribution should align with these principles:

- **Privacy First:** Never introduce analytics SDKs, ad trackers, hidden telemetry, or unnecessary network calls.
- **Strict Shorts Policy:** Preserve `ShortsPolicy` guarantees: only confirmed Shorts belong in the feed.
- **On-Device Control:** Keep user data (saved items, likes, history, follows, hidden lists) local to the device.
- **Minimalism & Wellbeing:** Avoid dark patterns, addictive engagement hooks, or unnecessary complexity.
- **Respect Upstream Credit:** LibreShorts is forked from [LibreTube](https://github.com/libre-tube/LibreTube) under GPL-3.0. All contributions must remain compatible with the GNU GPL v3.0 license.

---

## Before You Start

- Search existing issues and pull requests to avoid duplicate work.
- For major features or architectural changes, open an issue first to discuss whether the idea fits the project's vision.
- Keep pull requests focused and scoped to a single concern whenever possible.

---

## Development Setup

### Prerequisites
- **Android Studio** (latest stable) or command-line Android SDK (`compileSdk = 36`)
- **JDK 17 or JDK 21** (Eclipse Adoptium JDK 21 verified)
- Configure `sdk.dir` in `local.properties` or set the `ANDROID_HOME` environment variable.

### Useful Commands

**Windows (PowerShell):**
```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```

**Linux / macOS:**
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

---

## Commit & Pull Request Conventions

Please format commit messages and pull request titles using [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/):

- `feat:` New feature or user-facing enhancement
- `fix:` Bug fix
- `docs:` Documentation changes
- `refactor:` Code restructuring without behavior changes
- `test:` Adding or updating tests
- `chore:` Build, tooling, or maintenance updates
- `ci:` Continuous integration workflow updates

**Example:** `feat: add keyboard navigation support in explore grid`

### Pull Request Checklist
- [ ] Changes follow the project's Kotlin/Android style and stay minimal and focused.
- [ ] Relevant unit tests pass (`:app:testDebugUnitTest`).
- [ ] Lint passes without introducing new errors (`:app:lintDebug`).
- [ ] Debug APK builds cleanly (`:app:assembleDebug`).
- [ ] No secrets, keystores, `local.properties`, or personal data are committed.
- [ ] Documentation is updated if behavior, configuration, or privacy impact changed.

---

## Licensing of Contributions

By submitting a pull request or patch to LibreShorts, you agree that your contribution will be licensed under the **GNU General Public License v3.0 (GPL-3.0)**, matching the repository's [LICENSE](LICENSE).
