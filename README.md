<div align="center">

  <img src="assets/ic_launcher-playstore.png" width="120" alt="NomaTune Logo"/>

  # NomaTune

  ### The Material 3 Expressive Music Player

  **Stream. Save. Loop. Repeat.**

  A modern Android music player with YouTube Music integration, local file playback, synced lyrics, offline downloads, and a clean Material 3 Expressive interface.

  [![License: GPL v3](https://img.shields.io/badge/License-GPL_v3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
  [![Platform](https://img.shields.io/badge/platform-Android-green.svg)](https://www.android.com)
  [![GitHub release](assets/badges/release.svg?v=7cdc592849be)](https://github.com/Shahdullah/NomaTune/releases)
  [![Total GitHub release downloads](assets/badges/downloads-12242.svg)](https://github.com/Shahdullah/NomaTune/releases)
  [![GitHub stars](https://img.shields.io/github/stars/Shahdullah/NomaTune?style=social)](https://github.com/Shahdullah/NomaTune/stargazers)

  [**📥 Download**](https://github.com/Shahdullah/NomaTune/releases/latest) • [**🌐 Website**](https://nomatune.vercel.app) • [**🐛 Report Bug**](https://github.com/Shahdullah/NomaTune/issues) • [**💬 Discord**](https://discord.gg/6yqZY6xj)

  </div>

  ---

  ## 🌙 What is new in nightly

  Nightly is an auto-built debug APK of NomaTune's development branch: every push triggers a fresh build, and the artifact lands on the rolling [`nightly` release](https://github.com/Shahdullah/nomatune-nightly/releases). The downloads badge above tracks that release and refreshes twice a day.

  Recent additions in nightly:
  - **Profile badges** — streaks, discovery, listening time, loyalty and feature unlocks, with rarity frames, hidden `???` entries and pinning
  - **Pilot card** — shareable card image, top song / top artist / total listening time on the back, and a monthly play challenge
  - **Year in Music** — a story chapter for badges earned during the year
  - **Playback diagnostics** — share the last 200 log lines or file a pre-filled GitHub issue straight from a playback failure

  ## ✨ Features

  ### 🎧 Playback
  - Ad-free streaming with background listening
  - Multiple account support with quick switching
  - Local file & playlist support
  - Fast startup, lightweight performance
  - EBU R128 loudness normalization
  - Tempo, pitch, and playback speed controls
  - Crossfade between tracks
  - System equalizer & spatial audio

  ### 🎤 Lyrics & Discovery
  - Live synced lyrics
  - AI translation & romanization
  - Music recognition (Shazam-style)
  - Real-time listening statistics
  - Import playlists from Spotify
  - YouTube Music account sync
  - Last.fm scrobbling
  - ListenBrainz history sync
  - Discord rich presence

  ### 🎨 Design
  - Material 3 Expressive design language
  - Album-art powered dynamic colors
  - 9 different player styles
  - 8 different player background styles
  - Responsive layouts for any screen
  - Clean browsing, player, artist, album, and lyrics views

  ### ⚙️ Customization
  - Deep playback & interface settings
  - Dynamic color theming
  - Gesture customization
  - Animation & layout tuning
  - Flexible controls

  ---

  ## 📱 Screenshots

  <p align="center">
    <img src="screenshots/home.jpeg" width="22%" alt="Home Screen" />
    <img src="screenshots/now_playing.jpeg" width="22%" alt="Now Playing" />
    <img src="screenshots/lyrics.jpeg" width="22%" alt="Lyrics" />
    <img src="screenshots/settings.jpeg" width="22%" alt="Settings" />
  </p>
  <p align="center">
    <img src="screenshots/stats.jpeg" width="22%" alt="Stats" />
    <img src="screenshots/artist.jpeg" width="22%" alt="Artist" />
    <img src="screenshots/year_recap.jpeg" width="22%" alt="Year Recap" />
  </p>

  ---

  ## 📥 Installation

  ### 🔽 Direct APK
  1. Go to [Releases](https://github.com/Shahdullah/NomaTune/releases/latest)
  2. Download the APK for your device (`arm64` for most modern phones, or `universal` if you’re unsure).
  3. Open the APK and, if Android prompts you, allow **Install unknown apps** for the browser or file manager opening it.

  The **Total downloads** badge is refreshed every 12 hours and counts GitHub release asset downloads across all releases. It does not count unique users or installs.

  ### 📦 Coming Soon
  - F-Droid
  - IzzyOnDroid
  - Obtainium

  ---

  ## 🛠️ Building from Source

  ### Requirements
  - [Android Studio with support for Android Gradle Plugin 9.2](https://developer.android.com/studio/releases#android_gradle_plugin_and_android_studio_compatibility)
  - JDK 21
  - Android SDK 37

  ### Steps
  ```bash
  git clone https://github.com/Shahdullah/NomaTune.git
  cd NomaTune
  ./gradlew assembleGmsMobileUniversalRelease
  ```

  ---

  ## 📄 License

  This project is licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE) for details.



  ## ❤️ Credits & Inspiration

  This project acknowledges and credits @rukamori/ArchiveTune as a primary source of inspiration for design and feature ideas.

  - Repository: https://github.com/rukamori/ArchiveTune
  - Author: @rukamori
  - Base framework: ArchiveTune (https://github.com/rukamori/ArchiveTune)
  - Inspired by: @rukamori/ArchiveTune

  Thank you to rukamori for the inspiration; parts of the UI/UX and some feature concepts were adapted with respect and appreciation. If you are the original author and would like additional attribution or changes, please open an issue or submit a pull request and we'll update this section promptly.



  © 2026 Shahdullah — [github.com/shahdullah](https://github.com/shahdullah)
