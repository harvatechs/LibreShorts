export interface AppScreen {
  id: string;
  label: string;
  meta: string;
  src: string;
  alt: string;
  description: string;
}

export const REPO_URL = 'https://github.com/harvatechs/LibreShorts';
export const RELEASES_URL = `${REPO_URL}/releases`;
export const LICENSE_URL = `${REPO_URL}/blob/master/LICENSE`;
export const SECURITY_URL = `${REPO_URL}/blob/master/SECURITY.md`;
export const CONTRIBUTING_URL = `${REPO_URL}/blob/master/CONTRIBUTING.md`;
export const LIBRETUBE_URL = 'https://github.com/libre-tube/LibreTube';
export const RELEASE_CHECKLIST_URL = `${REPO_URL}/blob/master/docs/release-checklist.md`;

export const APP_SCREENS: AppScreen[] = [
  {
    id: 'onboarding',
    label: 'Onboarding',
    meta: 'First run',
    src: './media/screenshots/onboarding.png',
    alt: 'LibreShorts onboarding screen displaying the three-blade swirl logo and Attention belongs to you message',
    description:
      'Opens with a plain statement of intent. No account sign-in, no interest quiz, and no tracking consent maze before you watch a single clip.',
  },
  {
    id: 'home',
    label: 'Home',
    meta: 'Vertical pager',
    src: './media/screenshots/home.png',
    alt: 'LibreShorts vertical Shorts feed with Following and For You tabs and floating bottom navigation pill',
    description:
      'Single-owner ExoPlayer pager with poster-until-first-frame rendering. Switch between local For You ranking and Following, tap to pause, double-tap to like, or long-press for captions, speed, mute, and hide controls.',
  },
  {
    id: 'explore',
    label: 'Explore',
    meta: 'Search & grid',
    src: './media/screenshots/explore.png',
    alt: 'LibreShorts Explore screen showing Search LibreShorts bar, Shorts and Channels filter chips, and portrait grid',
    description:
      '300ms-debounced search across Shorts and creators in an adaptive portrait grid. Only confirmed Shorts pass ShortsPolicy; livestreams, premieres, and long-form videos are filtered out.',
  },
  {
    id: 'saved',
    label: 'Saved',
    meta: 'Local bookmarks',
    src: './media/screenshots/saved.png',
    alt: 'LibreShorts Saved screen noting bookmarks are stored locally on device',
    description:
      'A private bookmark grid stored on your phone with instant Undo when removing a clip. Nothing syncs to a cloud account.',
  },
  {
    id: 'profile',
    label: 'Profile',
    meta: 'On-device library',
    src: './media/screenshots/profile.png',
    alt: 'LibreShorts Profile screen with Following, Hidden creators, Liked, and History tabs stored locally',
    description:
      'Your personal library stays inside Room (SQLite v26): Liked Shorts, Watch History, Following, Hidden Creators, and Settings.',
  },
  {
    id: 'settings',
    label: 'Settings',
    meta: 'Wellbeing controls',
    src: './media/screenshots/settings.png',
    alt: 'LibreShorts Settings screen with Auto Feed, Television Mode, Data-saver, Parental Mode, Usage Timer, and Privacy controls',
    description:
      'Fine-grained control over your feed and attention: Following-only Auto Feed, Usage Timer, Parental Mode, Data-saver mode, Watch History toggle, and one-tap cache or recommendation resets.',
  },
];

export const BUILD_COMMANDS: Record<'powershell' | 'unix', string> = {
  powershell: `.\\gradlew.bat :app:testDebugUnitTest
.\\gradlew.bat :app:lintDebug
.\\gradlew.bat :app:assembleDebug
.\\gradlew.bat :app:assembleRelease :app:bundleRelease`,
  unix: `./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease :app:bundleRelease`,
};

export const TECH_SPECS: Array<{ label: string; value: string; isCode?: boolean }> = [
  { label: 'Release Package ID', value: 'com.isovryx.libreshorts', isCode: true },
  { label: 'Debug Package ID', value: 'com.isovryx.libreshorts.debug', isCode: true },
  { label: 'Version', value: '1.0.0 (versionCode 73)', isCode: true },
  { label: 'Minimum SDK', value: 'Android 8.0 (API 26)' },
  { label: 'Target / Compile SDK', value: 'Android 16 (API 36)' },
  { label: 'JDK', value: 'Java 17 / 21 (Adoptium 21 verified)' },
  { label: 'Gradle / AGP / Kotlin', value: '9.4.1 / 9.2.1 / 2.3.21', isCode: true },
  { label: 'Local Database', value: 'Room v26 (SQLite, additive migration)' },
  { label: 'License', value: 'GNU GPL v3.0' },
];
