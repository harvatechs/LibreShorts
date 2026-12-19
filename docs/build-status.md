# LibreShorts Build Status

## Completed Milestones
1. **Baseline & Audit**: Audited upstream LibreTube (`fdaac35017df039df00f74571d5375d9e0d9c6e8`) into `docs/source-audit.md`.
2. **Brand & Identity**: Rebranded to `LibreShorts`, `applicationId = "com.isovryx.libreshorts"` (debug `.debug`), portrait-locked active entry points, generated adaptive/legacy/monochrome/splash icons (`assets/logo.png`), applied dark-first `Theme.LibreShorts` (`#0E0E11` canvas, `#1B1C20` surface, `#292A30` raised, `#FAFAFC` text, `#C4C4CC` secondary, `#FC165C` pink, `#FC453E` coral, `#FF8943` tangerine, `#AC083F` berry, `#FFBA80` peach).
3. **Shorts Eligibility & Persistence**: Implemented `ShortsPolicy.decide` / `ValidatedShort`, `ShortsRanker`, `ShortsRepository`, and Room v26 (`ShortsEvidenceEntity`, `SavedShortEntity`, `LikedShortEntity`, `HiddenCreatorEntity`, `HiddenShortEntity`). Disabled aspect-ratio guessing in `NewPipeMediaServiceRepository.getStreams`.
4. **Vertical Feed & Playback**: Built `ShortsFeedFragment` (`For You` + `Following` + sequence mode), `ShortsPagerAdapter`, `ShortsPlayerManager` (single `ExoPlayer`, generation-token binding, poster-until-first-frame, single-tap play/pause, double-tap like, long-press options, Reduce Motion + haptics), and `ShortsCommentsBottomSheet`.
5. **Explore, Saved, Profile**: Built `ExploreShortsFragment` (300ms debounced search, adaptive portrait grid, Shorts + Creators), `SavedShortsFragment` (local bookmark grid with Undo), `ProfileShortsFragment` (private local library: Liked, History, Following, Hidden Creators, Settings), and restricted `ChannelFragment` / `ChannelContentFragment` to Shorts-only.
6. **Cleanup & Release Outputs**: Disabled upstream `UpdateChecker` and unregistered legacy `AddToQueueActivity`, `AddToPlaylistActivity`, `DownloadActivity`, `DownloadService`, `PlaylistDownloadEnqueueService`, and `OfflinePlayerService` from `AndroidManifest.xml` (source files retained for upstream diff clarity). Built debug APK, R8-minified unsigned release APK, and release AAB.

## Artifacts & SHA-256 (v1.0.0 / versionCode 73)
- `app/build/outputs/apk/debug/app-debug.apk`: `3D07D95238E40033FFDEC0FA8D7C3543EA88217412F329C0CACB42AF2E695756`
- `app/build/outputs/apk/release/app-release-unsigned.apk`: `97570F53CB39D779F5F3670F715623766C219507510D719BAF0F123E67C7E9A9`
- `app/build/outputs/bundle/release/app-release.aab`: `B8BD86CBD4862960A495014989F0B343F62118CE24A2BD83739D4B45EE3CA180`
