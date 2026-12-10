# BUGS.md — Glitch's bug log
Updated every run. Status: FIXED / OPEN. Newest first.

## update141
- FIXED  Grid/list used the game cover as the icon (covers belong to card view only).
- FIXED  Game assistant "About" showed cover + screenshots (card view only now).
- FIXED  Page dots differed between Games page and Game assistant (text glyphs) -> shared `PageDots` view.
- FIXED  Duplicate Theme entries (2 in Settings, "Theme files" in menu) -> one standalone Themes app.
- FIXED  Re-importing the same file created "name (2)" -> same name now replaces (themes also ignore " (n)" suffix).
- FIXED  No way to delete themes -> Themes app Options > Delete (built-ins protected).
- OPEN   Keypad size options not applying / buttons clip (Batch B).
- OPEN   Landscape customizable layout (Batch B).
- OPEN   Save states (exact frame) — design pending.
- OPEN   Whole-emulator audit by Glitch/Pixel/Nate/Mochi (agents rate-limited until 2am Manila).

## update137-140 (fixed)
- Wallpaper custom overridden by theme; delete-phone failing; install dialog not full screen; build failure on new fork (full-tree zip + build-log artifact); stats/cover cache performance.

## Audit findings (Glitch, update141)
- FIXED  ARIGATOME.md claimed "fully offline / INTERNET removed" while manifest has INTERNET (needed for themes/metadata/store) -> docs corrected.
- FIXED  README out of date (themes, card view, assistant, DB) -> rewritten.
- OPEN   Manifest `usesCleartextTraffic="true"` — all our endpoints are https; switch off after confirming no http JAD downloads are needed.
- OPEN   Keypad size is read in 3 places (PhoneKeypadView.sizeFactor, VirtualKeyboard presets, MainActivity menu) with different scales -> unify in Batch B.
- OPEN   Themes already duplicated on disk as "name (2)" from older versions must be deleted by hand once (Themes app > Options > Delete / Files app).
- OPEN   Screenshots in `screenshots/` are older captures; real new ones must be taken on a device (cannot be generated here).

## update142
- FIXED  Theme download / game store broken: they read `themes/` and `store/` from the NEW repo, which only has upstream files -> now read from `ArigatoMeOld/main` until those folders are uploaded to the new repo.
- FOUND  New GitHub repo shows upstream "Version 1.9.1" / J2ME Loader: our updates were never pushed there (branch is `master`, old Termux command pulled `main`).
- OPEN   Layout editor in landscape: `ImageKeypadView.canEdit()` is false for landscape chassis (`ch.land`), so move/resize does nothing there; needs a real customizable landscape layout (Batch B). Waiting for a screenshot of the exact glitch.

## update143
- NEW    Real save states (heap snapshot + saved data, thumbnail, 3 slots + Auto). Game tools > Saves & sound: Save state, Load state, Auto save when leaving, Auto load on start. Ported from the supplied sourcecode.zip (English labels, atomic slot write, busy guard, 20 s freeze watchdog).
- NEW    Landscape "Box keys": box-shaped keypad theme keys (numbers left, L/R + 8-way pad with F right), fully editable in the layout editor (move, W/H, fade, undo/redo, reset), saved per layout slot. Settings > Landscape controls: Box keys / Classic / Phone skin.
- NEW    Every build is published as a GitHub release (build-N) by the workflow.
- FIXED  Settings that did nothing removed: Packet data, Headset profile, Automatic answer, Charger keep-awake, Access point type, PIN request, Fixed dialling, Call restrictions, dead Call page.
- FIXED  Game tools: duplicate Screen layout / scale / rotation / resolution entries (now only in Display); Tilt label did not refresh; in-game "Landscape controls" toggle ignored box mode.
- FIXED  Review round (Glitch #2): codec re-created live objects; list/map entries became null; inner-class outer refs dropped; one bad class aborted a save; old slot deleted before new one was complete; double save race; thumbnail lost on exit; finger sliding off a key could never press again; undo step per repeat.
- FIXED  `javac.*.args` debris removed from the repo.
- OPEN   Save states are a best-effort heap snapshot: thread stacks, timers and audio are not saved; games that use their own threads for logic may restore wrongly (key replay fallback).
- OPEN   Box keys overlap slightly on screens narrower than 2:1 (move/resize in the editor).
- OPEN   Not yet built or run on a device: please send the build-log artifact if the build fails.

## update144
- FIXED  Load state only showed "Loading state..." and never loaded: the game was restarted with a delayed Config.startApp that raced the old game's cleanup. Now uses MidletThread.startAfterDestroy (old game cleaned up first, then restarted), like the working JavaEmu build; data restore + heap restore run on the fresh game.

## update145
- NEW    Proper release: app version is now 2.0.0 (versionCode 144), no "-open" suffix; the workflow publishes a normal release "arigatoMe 2.0.0" (tag v2.0.0, file arigatoMe-2.0.0.apk, marked Latest). Bump `versionName` in app/build.gradle for the next release.
- FIXED  Upstream release.yml (needs signing secrets) failed on every push -> removed.

## update146 (version 2.0.1)
- FIXED  Load state only restarted the game (heap never restored): `applyPendingState` copied the saved-data folder first; games without a data folder made that copy throw, so the snapshot was never registered. Snapshot is now registered first, the data copy is guarded, and the slot always has a `data/` folder. "Restoring state..." toast shows when the restore starts and any failure shows its reason.

## update147 (version 2.0.2)
- FIXED  Build failure in 146: stray `}` after `applyPendingState` in MicroActivity.java (5 javac errors, "unnamed class"). Whole tree now passes a javac syntax check before each zip (new step in Glitch's routine).

## update148 (v2.0.3)
Fixed
- Back in a game no longer asks "Exit?" every time: Back / Menu key opens a PPSSPP-style Pause menu (Resume, Save state, Load state, Game tools, Screenshot, Restart, Exit); Back again resumes. Long-press still exits.
- Back on the home screen needs a second press within 2 s ("Press back again to exit").
- Save/Load toasts now say "Saved" / "Loaded" (no KB size).
- Audio after Load state: players that were playing at save time are started again and the mute flag is cleared.
- 3-bar game bar has one-tap Save state and Load state buttons.
New / open
- Audio resume is best effort: players the game creates later than the saved moment cannot be matched.
- Pause menu does not freeze the game while open.

## update149 (v2.0.4)
Fixed
- Pause menu now really freezes the game (menu pause flag, no 20 s auto-resume), and it is released when the activity is destroyed.
- Game tools: Left/Right keys or tapping the arrows at the right of the title switch between the 5 groups (tabs).
- PlayerRegistry no longer calls getState() while holding its lock (deadlock risk found in review).
Open
- Pause ends when an item is picked (Save, Load, Tools open over a running game).

## update150 (v2.0.5)
Fixed
- Build failed with "Minimum supported Gradle version is 9.6.0, current 8.7": the remote repo still had the other project's gradle wrapper (mixed repo). Full tree restore ships the 9.6.0 wrapper.
New
- Fast-forward button in the 3-bar game bar.
Checked
- Back in Settings screens and the main app steps back one level; only the home screen exits (needs two presses).

## update151 (v2.0.6)
Fixed
- The 3-bar button now opens the PPSSPP-style Pause menu directly (Resume, Save state, Load state, Fast-forward, Game tools, Screenshot, Restart, Exit). Back from Game tools returns to it.
- New matching icons (ic_pm_*) for the pause menu and save/load/restart tools; drawn in the menu text colour.
- Load state is faster: restore starts 0.7 s after the game shows its screen instead of 3 s.
Open
- Load state still restarts the game first, so it cannot be instant.

## update152 (v2.0.7) - batch A
Fixed
- Game info: titles now match ignoring case, punctuation, sizes like (240x320) and a leading "the", with a prefix fallback; the database's publisher field is no longer shown as "genres".
- Themes: every theme row has a small preview icon; tapping a theme opens a full preview (title bar, list, selected row, soft keys) with Apply / Back. Nothing is applied until you press Apply.
- Review fixes: preview overlay swallows stray taps and keypad input, thumbnail loading no longer races or duplicates, theme unpacking is thread-safe, faster title index.
New
- Arcade: Beat Stream (endless rhythm, 2 lanes, speeds up) and Stream Run (endless 3-lane runner with jump/slide). Two new badges.
Open
- Game info covers/screenshots still download from kihra09.github.io/j2me-metadata-db (could not be reached from the build server).

## update153 (v2.0.8) — batches B, C, D
- B: T9 keypad Home/Recents keys; QWERTY rebuilt in T9 style and themed; swap button restyled; new `BezelArt` themed opaque bezel. Not device-tested.
- C: Rotate screen restored (Pause menu, Game tools, Settings); new resolution presets with switch (⇄) for 320x240/640x360/800x480; fullscreen centres the screen with controls kept at their side. Not device-tested.
- D: Neon Racer low-poly 3D arcade racer (swipe lanes, tap = nitro). Perspective projection is hand-coded; tune speeds/collision boxes on device.
- Open: instant load state, cleartext traffic, keypad size options, `c3-00.png` was deleted (apply `git rm` if the zip doesn't remove it).

## update154 (v2.0.9)
- Landscape: default is now the phone skin (T9 keys beside the screen) with a themed bezel like portrait; size editable in Settings > Controls > "Landscape keypad size" (Tiny..Large). Box keys stay selectable under "Landscape controls".
- Fonts: one size everywhere. Font size (very small..very large) x Display size (small/medium/large) now drive every menu, incl. game tools, 3-bar menu, assistant. Text no longer follows the phone resolution (`Fonts.px/u/f/t`).
- Game quit when rotating/restarting: the restart now waits until the phone releases the game (`MicroActivity.relaunch`).
- Game tools: Save/Load state rows removed (they stay in the Pause menu); the game stays frozen while tools menus are open; touch Back goes up one level; "Nothing to capture" toast.
- Known/not fixed (audit): several unreachable Settings pages (profiles, tones, shortcuts, connectivity...), duplicate "Screen scaling" rows with different labels, British/American spelling mix, raw language tag in Display language.

## update155 (v2.0.10)
- Removed: Screen scaling rows, language row (Settings + legacy preference), game-only rows from Emulator settings (Speed, Show FPS, Screen filter, Sharper text, Game vibration, Game tools toggle, More options).
- Game tools > Display now has Screen filter, Upscaling, Sharper text, Vibration (filter/upscaling/text apply on game restart).
- American spelling (color, center, gray...) across UI strings.
- Still unreachable (no menu links to them): profiles, tones, home-screen shortcuts, "My shortcuts", connectivity, enhancements, configuration, security. Awaiting the user's call: delete or link.

## update156 (v2.0.11)
- Settings: deleted the unreachable pages (profiles, tones, home-screen shortcuts, My shortcuts, connectivity, phone, more options, enhancements, configuration, security). Screen transitions moved to Look and feel; Animated wallpaper and Big clock backdrop to Home and menu; Phone settings has "Application settings". Crash log now reads the file MainActivity writes.
- In-game: removed the dead game-bar panel, showExtras, showScreenLayout, the legacy action-bar menu, Limit FPS and stick/button size menus. Game tools no longer duplicate Pause (Fast-forward, Landscape, Screenshot, Restart); Screen filter and Control notes only in Game profile. Landscape controls default off for Box keys/Classic (phone skin).
- Mini apps: removed the 24 unlisted built-ins (Calculator, Alarm, Stopwatch, Recorder, Phonebook, Notes, Calendar, To-do, Timer, Converter, World clock, Game log, Equalizer UI, E-mail, SMS, MMS, Chat, Groups, Speed dials, Recent calls, Call duration, Data counter, Store, Facebook) and Collection, plus 20 icons. The Equalizer engine stays for the Music player. Unknown menu ids now open the Game store.
- Favorites: one list (`pref_favorites`); old `fav_<path>` flags migrate once.
- Keys: 0 now reaches apps (Browser "0 = Go to", Themes preview "0 = back", Maps). QWERTY Contacts/Messages keys are left/right soft keys on home (same as in-game). "..." menu Exit has an exit icon.
- Bookmarks: Options > Delete. Phones list refreshes after New phone.
- Not done: Music touch Prev/Next, Camera touch shutter (say if you want them next batch).
- Game store (Market) removed completely: GameStoreApp, `store/` folder, main-menu entry, "Download games" chip in the Game assistant, its icon. Themes download is separate and stays.

## update157 (v2.0.12)
- Fullscreen everywhere: swipe UP from the bottom edge folds the keypad (fullscreen), swipe DOWN from the bottom edge brings it back. Same on the home screen and in games; the old "swipe down on keypad hides" is gone. The handle pill in games still toggles on tap.
- Home screen fullscreen keeps a 480x800 shape (800x480 in landscape), centered; games keep their own resolution. D-pad, soft keys, call/end, Home and Recents stay on the folded image keypad.
- Fullscreen is remembered: per game (`fs_<game>` in pad_layout) and for home (`fs_home`).
- Untested on device: the bottom edge may overlap the Android gesture-navigation zone; the swipe zone is the bottom 56 dp of the app area. Code-drawn (non-image) keypads have no Home/Recents in folded mode.

## update158 (v2.0.13)
- Game info DB: base URLs now try GitHub Pages first, then raw.githubusercontent (main) for version.json, metadata.json.gz, covers and screenshots; a stale `meta_base` pointing at the old repo is ignored; the "short read" check no longer deletes gzip-encoded downloads; installing a game now downloads its cover/screenshot right away (before, only opening the game page did). Repo checked: 5,763 covers / 5,760 screenshots, every reference resolves, version 2026.12.02.
- Load state: the saved screenshot of the slot covers the screen while the game restarts and the snapshot is restored (hidden when done, 9 s fallback). The restore itself is unchanged.
- Music: touch Prev/Next buttons. Camera: on-screen round shutter (also stops video).
- Compatibility: "Report broken game" is now "Send compatibility report": opens a prefilled GitHub issue (label compat) with game, jar hash, rating, phone, resolution, app version. Issues are public.
- Games: sort by Newest year first or Genre (uses Game info); "Find duplicates" in the Game assistant (same cleaned title, tap one to delete); Settings > Controls > Keypad size (portrait) for the T9/QWERTY pad.
- Cleartext traffic stays ON on purpose: J2ME games use http:// connections; every call the app makes itself is https.
- Not done: official 3D/Bluetooth/MMAPI test list (needs real devices and games).

## update159 (v2.0.14)
- One achievement system: the Game assistant now shows the same 18 badges as the free games (tap a badge for what it needs); the 6 local chips are gone. XP and level are shared.
- Arcade is now "Free games" inside the Games app (Game assistant chip and the level line). It is no longer on the main menu.
- CI: `tools/check_resources.py` runs first in the build and fails when code points at a missing drawable/string/layout (the update155 failure). Removed 136 unused strings (all languages), 27 unused icons, 7 unused drawables.
- Tour has 6 cards (fullscreen swipe, free games).
- Community compat: `Send compatibility report` issues (label compat) are collected by the "Compat ratings" Action into `compat/ratings.json`; the Rate compatibility menu shows "Community: n works, n glitches, n broken" for that jar.
- Metadata repo: `tools/metadata-db/` holds a workflow + check script for Kihra09/j2me-metadata-db (checks every cover/screenshot exists, writes version.json on every push). Copy them there.
- Game page menus (favorite/rename/delete, screenshot menu) are in-phone menus now.
- Not done on purpose: splitting MicroActivity/MainActivity (too risky without a compiler), translating strings (no language setting), removing Save/Load state from Pause (kept, ask).
- Still Android dialogs: legacy settings screens, a few storage-permission prompts. The installer is a full-phone-screen page (not a floating popup).

## update160
- MobyGames removed completely (code, Settings row, API key). Game info comes only from the offline j2me-metadata-db.
- Text input (rename phone, new phone, all MiniApps.input) now typed inside the phone screen: number keys multi-tap, # = backspace, arrows move cursor, left soft = OK, right soft = Cancel. Falls back to a dialog only in legacy screens.
- Batch installer fills the phone screen like the single installer.
- UNTESTED on device.

## update162
- Landscape default is now the theme-drawn keypad (3x4 number block left, soft keys/D-pad/call-end right) inside the bezel; keys never cover the screen. Old 'Phone skin' still selectable in Settings. Existing saved choices are kept.
- Resolutions: 240x320, 320x240, 360x640, 640x360, 480x800, 800x480 (+ old small ones) as direct picks, plus 'Custom size...' (WxH). Per game via game page; default via Settings > Screen size.
- Duplicate finder removed.
- Fullscreen swipe zone taller (80dp).
- UNTESTED.
- Home: small tap tab at the bottom centre hides/shows the keypad (games already had one).

## update164
- Load state faster: shorter fixed waits (700->250 ms, relaunch 1600->700 ms), faster key-replay fallback.
- Settings > Keypad opacity (100/80/60/40%).
- Already existed (no change): crash log viewer, haptics, fast-forward, search, scale type, backup, key presets.
- UNTESTED.

## update165 (includes 164)
- Auto game size: when an installed jar's hash matches the metadata DB and the entry has a screen size in `r` (like 240x320), that size becomes the game's starting resolution. Never overrides a size the player picked; title-only matches are ignored. Change it any time on the game page (Custom size / presets).
- Safe mode: two crashes in a row reset the look (fullscreen, opacity, landscape layout) on next start; the streak clears after 8 s of stable running.
- Weekly Action 'Upstream check' opens an issue when J2ME Loader has new commits. Put the last merged upstream commit SHA in tools/upstream_base.txt.
- Already existed: FPS counter, gamepad mapping.
- UNTESTED.

## update166
- Resolution and orientation are separate: no resolution forces landscape any more. Orientation comes only from Game options (portrait / landscape / rotate). Removed the 360x640 -> 640x360 auto flip, the 'Switch to' row and the resolution flip on rotate.
- Covers/screenshots: games whose saved info was old-style (not from the offline DB), had no cover yet, or came from an older DB version were skipped forever. Now they are looked up again (game page, 'Get all game info', and quietly 6 s after start). Data in j2me-metadata-db checked: 214052 entries, 0 missing cover/screenshot files.
- UNTESTED.

## update167
- Game info: raw.githubusercontent (main) is now tried first, Pages second.
- New button Games > Check game info connection: shows HTTP status of each source, DB size/version, and how many installed games have a hash / info / cover.
- UNTESTED.

## update168
- LIKELY ROOT CAUSE of dead game info: the database now has ~214,000 entries (19 MB text); the app parsed it all in memory (out of memory on phones). Now streamed: only entries with a cover/screenshot plus entries matching installed games (hash/title) are kept.
- Warning toast if the database could not be loaded; Games > "Update game info database" forces a fresh download and re-lookup and shows the result (or the reason it failed).
- Rewind (beta): Settings > Rewind points (15/30/60 s) makes quiet saves into a hidden slot; Pause > Rewind loads the last one. It is a save-state restore (restarts the game), not instant, and the game stutters briefly at each point.
- UNTESTED.

## update170
- Reverted the load-state timing changes from update164 (restore wait, key replay, relaunch delay). They were too aggressive and broke Load state / Rewind. Back to the original waits.

## update171 (includes 170)
- Screen resolution never decides landscape/portrait now: removed the "Landscape screen" row, the (landscape)/(portrait) labels and the width/height swap when the phone type changes. Orientation is only the game option (Rotation / Rotate screen).
- Game tools > Layout and controls: Save settings profile... / Load settings profile... (name typed in the phone screen; load restarts the game).

## update172
- Load state: the snapshot only held static fields, so games that keep their state inside the MIDlet object or the game Canvas (most of them) restored nothing. Now the live MIDlet and current screen, with everything they reach, are saved too (state format v4; old slots still load).
- UNTESTED. If it still fails: Settings > Last crash / adb logcat tag StateHook shows why.
