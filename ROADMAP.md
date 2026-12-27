# Roadmap

This roadmap outlines the current direction of **LibreShorts** and highlights concrete, self-contained tasks for first-time and returning contributors.

If you would like to pick up an item, see the 5-step quickstart in [CONTRIBUTING.md](CONTRIBUTING.md) and browse the [`good first issue`](https://github.com/harvatechs/LibreShorts/labels/good%20first%20issue) label.

---

## Phase 1 — Distribution & Community Readiness
- [x] Configure release signing secrets and attach a signed `app-release.apk` (`com.isovryx.libreshorts`) with `SHA256SUMS.txt` on GitHub Releases
- [x] Publish `obtainium.json` and Obtainium one-click install badge in `README.md`
- [x] Prepare `fdroid/com.isovryx.libreshorts.yml` and align `fastlane/` metadata for IzzyOnDroid, F-Droid, and Droid-ify
- [ ] Submit LibreShorts to **IzzyOnDroid** and open an **F-Droid** inclusion MR (after signed release APK is published)
- [ ] List LibreShorts on `apps.obtainium.imranr.dev`
- [ ] Set up Weblate / Crowdin or a concise `strings.xml` translation PR guide

## Phase 2 — Small UI, Accessibility & Testing Wins
- [ ] Gesture customization options (toggle double-tap like, single-tap pause, swipe sensitivity)
- [ ] Theme accent color variants in Settings
- [ ] TalkBack content descriptions and keyboard navigation polish across Home, Explore, Saved, and Profile
- [ ] Edge-case unit tests for `ShortsPolicy` (non-Shorts, premieres, livestreams, malformed URLs)
- [ ] Unit tests for Usage Timer and Parental Mode state transitions
- [ ] `FAQ.md` and README translations

## Phase 3 — Medium Engineering
- [ ] Reproducible build verification for F-Droid and IzzyOnDroid
- [ ] Adaptive tablet and foldable layout polish (portrait feed + Explore grid)
- [ ] Optional local feed export/import (JSON backup and restore of Room v26 data)

## Out of Scope / Not Planned
- Google / MicroG login or cloud tracking profiles
- Advertising SDKs, analytics, or behavioral telemetry
- Addictive engagement-maximizing recommendation algorithms
- Offline downloading or muxing media for external playback
- Non-mobile platforms (iOS, Desktop, Android TV)
