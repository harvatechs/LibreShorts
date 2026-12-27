# Contributing to LibreShorts

Thank you for your interest in contributing to **LibreShorts**! Whether you are translating strings, testing releases, designing themes, improving UI/UX, writing documentation, optimizing playback, or fixing accessibility issues, thoughtful contributions are always welcome.

Please read and follow our [Code of Conduct](CODE_OF_CONDUCT.md) to help keep all discussions respectful, constructive, and welcoming.

For security vulnerabilities, **do not open a public issue**. Please review [SECURITY.md](SECURITY.md) instead.

---

## Quickstart for Contributors (5 Steps)

LibreShorts targets `compileSdk = 36` with **Gradle 9.4.1 / AGP 9.2.1 / Kotlin 2.3.21**. Follow these 5 steps to get a green test run in minutes:

1. **Install JDK 21** — Use **Eclipse Adoptium Temurin 21** (e.g., `21.x.x-temurin`). Verify with `java -version`.
2. **Install Android SDK components** — Install the following via Android Studio SDK Manager or `sdkmanager`:
   - `platforms;android-36`
   - `build-tools;36.0.0`
   - `platform-tools`
3. **Clone and point Gradle to your SDK** — Clone the repo and either export `ANDROID_HOME` or create `local.properties` in the repo root:
   ```properties
   sdk.dir=/absolute/path/to/Android/Sdk
   ```
4. **Pick a scoped issue** — Filter by [`good first issue`](https://github.com/harvatechs/LibreShorts/labels/good%20first%20issue) or check [ROADMAP.md](ROADMAP.md). Non-code PRs (translations, docs, accessibility audits, theme ideas) are just as welcome as Kotlin PRs.
5. **Run unit tests in one command**:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
   *(On Windows PowerShell: `.\gradlew.bat :app:testDebugUnitTest`)*

Optional local checks before opening a PR:
```bash
./gradlew :app:lintDebug :app:assembleDebug
```

---

## Guiding Principles

LibreShorts exists to prove that short-form video software can respect **user privacy**, **focus**, and **digital wellbeing**. Every contribution should align with these principles:

- **Privacy First:** Never introduce analytics SDKs, ad trackers, hidden telemetry, or unnecessary network calls.
- **Strict Shorts Policy:** Preserve `ShortsPolicy` guarantees: only confirmed Shorts belong in the feed.
- **On-Device Control:** Keep user data (saved items, likes, history, follows, hidden lists) local to the device.
- **Minimalism & Wellbeing:** Avoid dark patterns, addictive engagement hooks, or unnecessary complexity.
- **Respect Upstream Credit:** LibreShorts is forked from [LibreTube](https://github.com/libre-tube/LibreTube) under GPL-3.0. All contributions must remain compatible with the GNU GPL v3.0 license.

---

## Non-Code Contributions

You do not need to write Kotlin to make a big impact:

- **Translations:** Update `app/src/main/res/values-*/strings.xml` via PR (Weblate/Crowdin setup is tracked in our Good First Issues).
- **Documentation & Guides:** Improve `README.md`, add FAQ entries, or translate docs.
- **Testing & Bug Reports:** Test new releases on different Android versions/screen sizes and report findings in [Issues](https://github.com/harvatechs/LibreShorts/issues) or [Discussions](https://github.com/harvatechs/LibreShorts/discussions).
- **Accessibility & Design:** Suggest TalkBack improvements, contrast tweaks, or theme accent ideas.

We recognize **all** contributors—code and non-code—in our release notes (`.github/release.yml`) and [`.all-contributorsrc`](.all-contributorsrc).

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
- [ ] Relevant unit tests pass (`./gradlew :app:testDebugUnitTest`).
- [ ] Lint passes without introducing new errors (`./gradlew :app:lintDebug`).
- [ ] Debug APK builds cleanly (`./gradlew :app:assembleDebug`).
- [ ] No secrets, keystores, `local.properties`, or personal data are committed.
- [ ] Documentation is updated if behavior, configuration, or privacy impact changed.

---

## Licensing of Contributions

By submitting a pull request or patch to LibreShorts, you agree that your contribution will be licensed under the **GNU General Public License v3.0 (GPL-3.0)**, matching the repository's [LICENSE](LICENSE).
