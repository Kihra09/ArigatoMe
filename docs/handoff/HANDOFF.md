# arigatoMe — project handoff (2026-12-07)

## 1. What this is
Android app (Java, Gradle wrapper **9.6.0**) = fork of J2ME Loader that plays J2ME .jar games with a phone-style UI (home screen, mini apps, Themes, Phones, game assistant, Arcade, Game tools). Package `com.arigatome.app`. App version in `app/build.gradle`: versionCode 154 / versionName 2.0.10.
- Repo: https://github.com/Kihra09/ArigatoMe, branch **master**. Old repo `ArigatoMeOld` (branch main) holds original themes/tools/store.
- Kihra Maker (a different project) was accidentally mixed into this repo's remote; it belongs in `Kihra09/KihraMaker`. The remote may still contain wrong files (e.g. Gradle wrapper 8.7). A full-tree push fixes it.
- Only real build = GitHub Actions "Build arigatoMe APK" (artifact arigatoMe-apk, task `compileOpenReleaseJavaWithJavac`). No emulator/device was ever available to the assistant: **nothing here is device-tested**.

## 2. The user (Kihra) and standing rules
- Builds and pushes from Termux, folder `~/ami`. Sends build logs as zip; wants short, direct replies.
- Zip is always named `arigatome.zip` (no number; update number only in commit message). Termux command always in a copy-able code block, and every reply ends with how to do it in Termux.
- Ship one batch at a time; only send the finished zip. Do not do everything at once.
- Not to repeat the "nothing was run" disclaimer. Always report bugs found. Remove Save/Load state from Game tools (kept in the Pause menu on purpose, ask if they want it gone).
- American spelling in the UI. No language-change setting. Screen scaling lives only in the game (Game tools / game profile), not Settings. Game-related settings belong in-game; phone/emulator settings in main-menu Settings.
- If they ask "any improvements?" with a request: list suggestions first and wait.

## 3. Ship procedure
Delta zip of files changed since the last applied update:
`git diff --name-only --diff-filter=d <base> HEAD | zip -q arigatome.zip -@` (deleted files need `git rm`/an apply_deletes.sh).
Termux: `cp ~/storage/downloads/arigatome.zip ~/arigatome.zip && cd ~/ami && unzip -qo ~/arigatome.zip && git add -A && git commit -qm "updateNNN" && git push origin HEAD:master`
The assistant's clone (`/home/claude/jl`) has a different history from the remote; it cannot and should not push (a hook keeps nagging about "unpushed commits": ignore).
Full-tree restore of a damaged remote: fresh clone, delete everything except `.git` and `themes`, unzip full-tree `arigatome.zip`, commit, `git push origin HEAD:master`.

## 4. State of the code (this zip = full tree)
Tree = update155 plus one hotfix:
- **Build failure fixed**: update155 failed on CI because a spelling mass-replace (organise→organize) renamed a resource reference `R.drawable.ic_menu_folder_organiser` in `applist/AppsListFragment.java`. Reverted. LESSON: never mass-rename strings in source; resource names/keys must not change.
- Updates so far (all in BUGS.md): 152 game info/theme icons/arcade Beat Stream + Stream Run; 153 (2.0.8) T9 Home/Recents keys, themed QWERTY, bezel (`BezelArt`), resolution presets + landscape switch, Neon Racer (3D arcade); 154 (2.0.9) landscape phone-skin bezel + "Landscape keypad size", unified font size x display size (`util/Fonts`: px/u/f/t), relaunch fix (`MicroActivity.relaunch`), game tools audit fixes; 155 (2.0.10) removed Screen scaling/language/game-only rows from Settings, moved filter/upscaling/sharper text/vibration into Game tools, American spelling.
- User may not have applied 153/154 either: **send the full tree** once and tell them to push it.

## 5. Unfinished work (NOT in this tree)
`WIP-update156-untested.patch` (in this folder; `git apply --binary`) holds a half-done cleanup. Treat as a draft, re-verify before use:
- Settings: deleted unreachable pages (profiles, tones, home screen, shortcuts, connectivity, phone, moreOptions, enhancements, configuration, security) and helpers; "Screen transitions" moved to Look and feel, "Animated wallpaper"/"Big clock backdrop" to Home and menu; Phone settings gets an "Application settings" row; PhonesApp `resync()` for stale list; crash log reading. (syntax-checked only)
- In-game: removed dead game-bar panel, showExtras, showScreenLayout, action-bar menu, Limit FPS, stick/button size menus; Game tools duplicates removed (Fast-forward, Landscape, Screenshot, Restart); Screen filter/Control notes only in Game profile; land_box/land_classic default false. (syntax-checked only; unused strings x_stick_size, x_button_size, home_change_phones, tools_group_speed remain)
- Mini apps: **incomplete, may not compile** (deleted 24 menu icons and edited MenuModel/MoreApps/NewApps/MiniApps/HomeKeypadView before the run was cut off). Safer to redo from the list below.
Remaining requested work (user's last message): remove the 24 unlisted built-in apps (Calculator..Facebook, Equalizer) and Collection; unify favorites (`pref_favorites` should win, migrate `fav_<path>`); collapse Recent calls' 3 identical rows; Speed dial key 1 (remove/fix); QWERTY Contacts/Messages both open Games (relabel/map); "..." menu Exit uses Settings icon; Recorder text says Music Player but saves to Recordings; refresh Call duration and Data counter; HomeKeypadView must pass key 0 (Converter, Browser "0 = go to", Themes preview "0 = back", Timer); add Bookmarks delete, Timer min 1, Music touch Prev/Next, Camera touch shutter. Full inventory with line-level findings: `MENUS.md`.

## 6. Older open items
Instant "Load state" (currently restarts the game, restores ~700 ms after screen shows); keypad size options (T9 pad); assistant discoverability; duplicate finder + genre/year sort; compatibility reports; cleartext traffic; market: user hasn't picked free/open-licence J2ME games to host in `store/` (SourceForge Java ME directory/j2me-games, check licences); "phone switch bug" (top-left bezel button) never specified: fixed what was visible, ask for details if it persists; Game info covers depend on `kihra09.github.io/j2me-metadata-db`; final release checklist; keep BUGS.md updated.

## 7. Technical notes
- Code-drawn UI: `MiniApps`/`ListApp`, `ScreenMenuView` (`screenMenu`, tabs, `backAction`, `onHidePause`), `ScreenHost`. Pause menu = `GameTools.showPause()`; the 3-bar button calls `MicroActivity.showGamePause()`. `StateHook` freezes the game (`pause()/resume()`), `StateCodec` saves heap state, `PlayerRegistry` resumes audio.
- Keypads: `Chassis` (fractional coords over PNGs in `assets/chassis`), `ImageKeypadView`, `PhoneLayout.apply()` (split / hidden / landscape layouts; prefs `land_box`, `land_classic`, `land_size`), bezel in `BezelArt`/`SkinFrame`, `QwertyKeys`/`PadCodes` for key codes.
- Resolution per game: pref `PhoneProfiles.PREF_RES_PREFIX+gameKey` ("WxH"), `ScreenSizes`. Fonts: `util/Fonts`, prefs `pref_font_size`, `pref_display_size`.
- Local syntax check used by the assistant: `javac -proc:none -d out -cp <android.jar> -sourcepath app/src/main/java <files>` and grep for "expected|illegal start|unclosed|reached end|not a statement|else without|orphaned" (missing-library errors are noise). It cannot catch missing resources — also check every `R.drawable/string/...` name exists in `app/src/main/res`.
- Scratch files from the assistant's sandbox (image generator `make.py`, etc.) are not needed; assets are already in the tree.
