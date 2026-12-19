# LibreShorts Privacy Policy

**LibreShorts is built to protect the privacy, attention, and digital wellbeing of its users.** This Privacy Policy explains clearly what data the app handles, what remains strictly on your device, and what network requests are made in order to function.

---

## Why LibreShorts Exists

YouTube has an extremely invasive [privacy policy](https://support.google.com/youtube/answer/10364219) which relies on using user data in ways many people find unethical. It collects and stores extensive personal data, including ideas, music taste, viewing habits, content preferences, political opinions, and more.

LibreShorts aims to improve user privacy by remaining independent from Google and minimizing data collection as much as possible. The app sends only the minimum amount of data necessary to load and play the Shorts you choose, without tracking your behavior inside the app.

---

## Information Stored Locally on Your Device

LibreShorts stores only the data required to provide its features. All personal library and preference data is kept **locally on your device** in an Android Room (SQLite v26) database and local app preferences:

- Watch history and watch positions
- Search history
- Local follows / subscriptions
- Saved Shorts bookmarks
- Liked Shorts
- Hidden creators and hidden Shorts
- Shorts eligibility evidence cache (24-hour TTL)
- App settings (e.g., Reduce Motion, haptics, playback preferences)

**No Google account is required**, and LibreShorts does **not** build cloud user profiles, run ad SDKs, or collect behavioral telemetry.

---

## Network Requests & Data Handling

### Media & Metadata (Direct Requests)
- LibreShorts connects directly to YouTube via **NewPipeExtractor** (`NewPipeMediaServiceRepository`) to retrieve Shorts streams, search results, channel Shorts tabs, and comments.
- Because requests are made directly from your device without a proxy, YouTube can observe standard network metadata such as your **IP address**. However, LibreShorts does **not** send Google account identifiers, behavioral tracking events, or official-app telemetry.

### Optional Third-Party Integrations
If you explicitly enable optional third-party features in Settings, the app may query their respective endpoints (`RetrofitInstance.externalApi`):
- **SponsorBlock:** Please review the [SponsorBlock Privacy Policy](https://gist.github.com/ajayyy/aa9f8ded2b573d4f73a3ffa0ef74f796) and [Terms of Use](https://gist.github.com/ajayyy/9e8100f069348e0bc062641f34d6af12).
- **DeArrow:** Optional title/thumbnail metadata service ([DeArrow Website](https://dearrow.ajay.app/) / [Privacy Policy](https://gist.github.com/ajayyy/aa9f8ded2b573d4f73a3ffa0ef74f796)).
- **Return YouTube Dislike (RYD):** Optional dislike count metadata service ([RYD Privacy Policy](https://returnyoutubedislike.com/privacy)).

### No Analytics or Advertising
- LibreShorts contains **no advertising SDKs**, **no crash-reporting trackers**, and **no analytics libraries**.
- The upstream `UpdateChecker` has been disabled in this build.

---

## Disclaimer

- LibreShorts is **not affiliated with, authorized by, sponsored by, or endorsed by YouTube, Google LLC, or any of their affiliates or subsidiaries**. All trademarks and intellectual property belong to their respective owners.
- LibreShorts is published as a free, open-source project under the **GNU General Public License v3.0 (GPL-3.0)** for education, research, and digital wellbeing. It is **not intended to harm, defame, or interfere with the commercial operations of any brand, individual, or livelihood**.
- This software is provided **"as is"**, without warranty of any kind, express or implied.

---

## Credits

LibreShorts is forked from **[LibreTube](https://github.com/libre-tube/LibreTube)** and inherits its strong open-source privacy foundation under GPL-3.0.

---

## Changes to This Privacy Policy

Any future changes to how LibreShorts handles data will be documented directly in this file alongside the corresponding source code release. If you have questions or privacy concerns, please open an issue in this repository or review [SECURITY.md](SECURITY.md) for private reporting options.
