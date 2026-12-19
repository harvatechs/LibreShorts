# LibreShorts Release Checklist & Signing Instructions

## Signing Status
- `keystore.properties` is not present in the repository, so `app-release-unsigned.apk` and `app-release.aab` are unsigned.
- Never use debug keys for production distribution or commit keystores into source control.

## Signing Instructions (Release)
1. Create `keystore.properties` in the repository root (`./keystore.properties`, git-ignored):
   ```properties
   storeFile=path/to/release.keystore
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=YOUR_KEY_ALIAS
   keyPassword=YOUR_KEY_PASSWORD
   ```
2. Run:
   ```powershell
   .\gradlew.bat :app:assembleRelease :app:bundleRelease
   ```
3. Verify signature with `apksigner verify --verbose app/build/outputs/apk/release/app-release.apk`.

## Privacy & Network Data Inventory
- **Media & Metadata**: Direct requests to YouTube via NewPipeExtractor (`NewPipeMediaServiceRepository`) for Shorts streams, search, channel Shorts tabs, and comments.
- **SponsorBlock / DeArrow / RYD**: Optional third-party endpoints (`RetrofitInstance.externalApi`) when enabled in Settings.
- **Local Storage (Room v26)**: Watch history, watch positions, search history, local follows, Shorts eligibility evidence (24h TTL), saved Shorts, liked Shorts, hidden creators, and hidden Shorts remain on-device.

## Rollback Plan
- Upstream reference baseline: [LibreTube](https://github.com/libre-tube/LibreTube) commit `fdaac35017df039df00f74571d5375d9e0d9c6e8`.
- Room v25 -> v26 uses additive `AutoMigration(from = 25, to = 26)` without destructive drops.
