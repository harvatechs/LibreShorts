# Release Instructions

The following steps describe how to create a new signed release of **LibreShorts**.

## Prerequisites
- All commit messages should follow the [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/) specification.
- Configure the following GitHub Actions secrets (if using CI signing):
  - `ANDROID_RELEASE_SIGNING_KEY`
  - `ANDROID_RELEASE_KEY_ALIAS`
  - `ANDROID_RELEASE_KEYSTORE_PASSWORD`
  - `ANDROID_RELEASE_KEY_PASSWORD`
- Ensure GitHub Actions workflows have **Read and write permissions** in repository settings (if publishing releases automatically).

For local Windows signing instructions, SHA-256 verification, and data inventory, see [docs/release-checklist.md](docs/release-checklist.md).

## Release Process
1. Update `versionName` and `versionCode` in `app/build.gradle.kts`.
2. Add release notes in `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
3. Verify tests, lint, and release builds:

   **Windows (PowerShell):**
   ```powershell
   .\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
   ```

   **Linux / macOS:**
   ```bash
   ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
   ```
4. Verify the signed APK signature with `apksigner verify --verbose`.
5. Merge the release PR into the default branch and tag the release:
   ```bash
   git tag v1.0.0
   git push --tags
   ```
