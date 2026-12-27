# Release Instructions

The following steps describe how to create a new signed release of **LibreShorts** (`com.isovryx.libreshorts`) with SHA-256 checksums for GitHub Releases, Obtainium, IzzyOnDroid, and F-Droid.

## Prerequisites
- All commit messages should follow the [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/) specification.
- Configure the following GitHub Actions secrets for CI signing:
  - `ANDROID_RELEASE_SIGNING_KEY` (base64-encoded keystore)
  - `ANDROID_RELEASE_KEY_ALIAS`
  - `ANDROID_RELEASE_KEYSTORE_PASSWORD`
  - `ANDROID_RELEASE_KEY_PASSWORD`
- Ensure GitHub Actions workflows have **Read and write permissions** in repository settings.

For local Windows signing instructions, SHA-256 verification, and data inventory, see [docs/release-checklist.md](docs/release-checklist.md).

## Release Process
1. Update `versionName` and `versionCode` in `app/build.gradle.kts`.
2. Update `CurrentVersion` and `CurrentVersionCode` in `fdroid/com.isovryx.libreshorts.yml`.
3. Add release notes in `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
4. Verify tests, lint, and release builds:

   **Windows (PowerShell):**
   ```powershell
   .\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
   ```

   **Linux / macOS:**
   ```bash
   ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
   ```
5. Verify the signed APK signature with `apksigner verify --verbose app/build/outputs/apk/release/app-release.apk`.
6. Generate `SHA256SUMS.txt` (done automatically by `.github/workflows/build-release.yml` on tag push).
7. Merge the release PR into `master` and tag the release:
   ```bash
   git tag v1.0.1
   git push --tags
   ```

## Distribution Checklist
- [ ] Signed `app-release.apk` and `SHA256SUMS.txt` attached to the GitHub Release (avoid shipping debug-only builds as Latest).
- [ ] Verify Obtainium one-click install link picks up `app-release.apk`.
- [ ] Submit / update **IzzyOnDroid** and **F-Droid** metadata (`fdroid/com.isovryx.libreshorts.yml` and `fastlane/`).
- [ ] Credit code and non-code contributors (translators, testers, theme designers) using GitHub's generated release notes (`.github/release.yml`).
