# arigatoMe

A fork of J2ME Loader (GPL-3.0 / Apache-2.0 parts, see LICENSE) that plays J2ME .jar games on Android.

Changes from upstream:
- Renamed to arigatoMe, new package id `com.arigatome.app`, new original icon/colors
- Network is used only for what you start: theme downloads, the game-info/cover database and the game store. No crash upload or analytics.
- Phone-style UI: home screen, menus, standalone Themes app, game assistant, card/grid/list game views, offline game database
- GitHub Actions workflow builds an installable APK

Because this is a fork, the source must stay available under the same license, and the original copyright notices must be kept.

## Build the APK
1. Create a new GitHub repository and push this folder to it.
2. Open the Actions tab, run "Build arigatoMe APK".
3. Download the `arigatoMe-apk` artifact when it finishes.
(Or open the folder in Android Studio and build the `openRelease` variant.)
