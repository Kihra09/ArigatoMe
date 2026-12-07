# ArigatoMe (J2ME Loader fork) - menu and control inventory

Read-only audit. Flags: DEAD, UNREACHABLE, STALE, DUPLICATE, MISLABELED. Unflagged = looks wired.
Paths are under app/src/main/java/ru/playsoftware/j2meloader (abbrev. `j/`) and javax/microedition/shell (`s/`).

## 1. Main menu / home screen
### Main menu tree (MenuModel.FOLDERS; 15 top-level entries; icon grid/labelled/list/tabbed via "Main menu view")
- Games - opens game list (showList 0)
- Camera - opens Camera screen
- Video - opens Files > Videos folder
- Music player - opens Music screen
- Radio - RadioApp
- Photos - Gallery screen
- All files - Files screen (first run asks Memory location)
- Themes - ThemesApp
- Phone settings - Settings > Phone settings
- Emulator settings - Settings > Emulator settings
- Date and time - Settings > Date and time
- Backup phone data - Settings > Sync and backup
- Arcade - ArcadeApp
- Game store - GameStoreApp
- Web (folder): Browser, Bookmarks, Maps
### Defined menu ids that are in NO folder (MenuModel.ITEMS) - only reachable if a shortcut/home bar points to them
- Collection (APPS) - game list "apps" kind - UNREACHABLE from menu
- All settings (SETTINGS) - Settings root - not in menu; reachable via home "..." chip > Settings
- Calculator, Alarm clock, Stopwatch, Voice recorder, Phonebook, Notes, Calendar, To-do list, Countdown timer, Converter, World clock, Game log, Equalizer, E-mail, Text messages, Multimedia msgs, Chat, Groups, Speed dials, Recent calls, Call duration, Packet data counter, Store, Facebook - all UNREACHABLE (not in any folder; Equalizer not either). 24 apps built but unlisted.
- Profiles, Display, Connectivity (ids) - UNREACHABLE; also onMenuItem opens Settings root only because SettingsApp ignores pending pages "Profiles"/"Connectivity" (MISLABELED target)
- Video clips, Music files, Tones, Recordings, Graphics - UNREACHABLE (open Files folders)
- Change phone (PHONES), Resume game, Game tools, Game gallery - reached from other places (see 4, home bar, "..." etc.)
- THEMEFILES (id 46) has no Item (null) - shows blank name in app pickers (MISLABELED)
### Main-menu behaviour
- Left soft key in menu (Options): Main menu view (Grid / Grid with labels / List / Tabbed), Sort A-Z, Arrange (move mode), Reset order
- Centre key: Open (or "Drop" while moving); Right key: Back (closes folder, then home)
- Tap cell opens; vertical drag scrolls; tab mode: tap tab strip
### Home screen
- Top bar chip "<phone name> v" - opens Phones app (saves home screenshot first)
- Top bar chip "..." - menu: Settings, Fullscreen (Normal / Hide top bar / Hide status bar / Fullscreen both), Exit (icon is the Settings icon - MISLABELED icon)
- Round swap button on bezel (top-left) - quick switch to previous phone
- Soft left "Options" - home options: [Game options, Remove from home (only on a favorite)], Change phones, Add widgets, Profiles, Help, Change keypad
  - Add widgets: Clock, Date, Battery, Now playing, Weather, Last game, Streaks (toggle, check mark)
  - Profiles: PhoneState.PROFILES list (silent etc.)
  - Help: help_text message; Change keypad: T9 / QWERTY
- Soft centre: Menu (or Open on icon/shortcut); soft right: Back (press twice to exit; plays shutdown anim)
- Games bar (4 slots): Games, Game tools (assistant), Game gallery, Resume game (only when a game is running) - toggle "Games bar on home screen"
- Favorite icons (up to 8) + 4 recent games: tap launches; long-press (450 ms) drag to move/swap cell
- Widgets (clock, date, battery, now playing, weather, last game, streaks): long-press drag to another free row; tap does nothing (display only)
- Status bar (signal/battery/headset/playing): display only
- Phone keypad keys on home: Home key (QWERTY) -> home; Recents key -> games sorted by recent; Contacts and Messages keys -> Games (MISLABELED: both just open Games)
- Number keys in Menu select item by number; 0 is never delivered (see Problems)
- Keys: Soft left/right can be remapped to apps via prefs sk_left/sk_right, nav_up/down/left/right - no UI sets them (DEAD, see Settings)
- Back button: closes menu/app, else "press back again" exit
- Lock: auto-lock/lock screen (LockView) - Menu then * to unlock
- showGoTo ("Go to" shortcut list) - UNREACHABLE (never called)
- First-run: onboarding (theme, keypad size, keypad mode), setup (phone size), 4-card tour (OK next, back skip)

## 2. Settings app (home/SettingsApp.java)
Root page "Settings" (6 rows): 
- Phone settings -> page
- Date and time -> page
- My theme -> page
- Sync and backup -> page
- Send crash log - shares crash.log (reads crash.log; MainActivity writes last_crash.txt - see Problems)
- Quick tour - shows 4 tips
- Game info key - MobyGames API key input
Soft left = Select (same as OK); number keys pick row n.
### Phone settings (5)
- Phone -> phoneDetails
- Look and feel -> Fullscreen, Accent color, AMOLED black, High contrast, Font size, Font outline, Menu icons
- Home and menu -> Wallpaper, Weather, Main menu view, Recent games on home screen, Games bar on home screen
- Controls -> controlFeel
- Restore factory settings -> factory
#### Phone (phoneDetails, 14)
- Name (rename), Icon, Phone body, Brand (restarts), Phone look (restarts), Phone type, Screen size, Landscape screen (switch), Reset this phone, Export phone, Import phone, Delete this phone
#### Controls (controlFeel, 11)
- Touch area, D-pad center (fire) zone, Hold delay, Key repeat start, Vibration, Idle fade of keypad, Thumb-follow D-pad, Edge swipe switches layout, Lock layout editing, Landscape controls (Box keys / Classic / Phone skin), Landscape keypad size
#### Restore factory settings (2): Settings only, Settings and data (both ask lock code, then confirm, restart)
#### Display rows (shared builder displayRows, 18): Fullscreen, Screen transitions, Animated wallpaper, Big clock backdrop, AMOLED black, Accent color, Wallpaper, Weather, Menu icons, Font size, Display size, High contrast, Font outline, Main menu view, Recent games on home screen, Games bar on home screen
- Via the Phone settings sub-pages only 12 are shown. Screen transitions, Animated wallpaper, Big clock backdrop, Display size are UNREACHABLE (only in `display()` page, which only the unlisted Display menu id opens)
### Date and time (6): Time (needs auto-update off), 24-hour clock, Date format, Time zone, Auto-update of time
### My theme (9): Wallpaper, Start screen, Main menu, Home screen (each: Choose picture or GIF / Remove), Picture dimming, Export theme, Import theme, Reset my theme
### Sync and backup (4): Back up phone data, Restore from backup (restarts), Back up games, Import games from folder
### Emulator settings (2): Streak reminder (toggle), Keep phones running (battery settings)
### Pages that NO menu reaches - UNREACHABLE
- profiles() "Profiles" (list of profiles) - but Home > Options > Profiles exists separately (DUPLICATE)
- tones() "Tones": Ringing tone, Message alert tone, Keypad tones, Ringing volume, Vibrating alert, Play ringing tone - UNREACHABLE (keypad tones/vibrate prefs are read by PhoneKeypadView, so they cannot be changed here; ringtone only via Files > Set as ringtone)
- homeScreenPage() "Home screen": Shortcut bar, Shortcut 1-4 - UNREACHABLE and prefs sc_on/sc_N are read nowhere (DEAD)
- shortcuts() "My shortcuts": Left selection key, Right selection key, Navigation key (Scroll up/down/left/right), Go to menu - UNREACHABLE; so sk_left/sk_right/nav_*/goto_ids can never be set
- connectivity(): WLAN, Bluetooth, Network, Mobile data - UNREACHABLE
- phone() "Phone": Automatic keyguard, Memory status, Phone settings, Emulator settings, Application settings - UNREACHABLE (auto-lock can never be enabled)
- appSettings(): Manage apps, Phone files folder, Sync and backup, Show Micro3D message, Save log - UNREACHABLE (only child of phone())
- moreOptions(): Resolution, Landscape screen, HD by default, Upscaling, MIDI music - UNREACHABLE (HD/upscale/MIDI soundbank have no menu; in-game Tools has HD, Upscaling)
- enhancements(): Headset, Charger (info rows, no action) - UNREACHABLE
- configuration(): Default internet access point, MMS access point, Browser home page, Carrier settings - UNREACHABLE
- security(): Phone lock, Change lock code, Lock keypad now, Lock at start-up - UNREACHABLE (lock code can never be set; "lock_on_start" is also wiped in onCreate)
- Also pendingPage "Profiles" and "Connectivity" fall through to root (page handlers missing)

## 3. Phones app and Themes app
### PhonesApp (home/PhonesApp.java)
- Phone tile (2 per row): tap/OK switches to that phone (goes straight back to its game if running)
- "Turn off" button per tile; soft left "Turn off" for focused tile
- Tile live screenshot + state ("In use", "Idle", game title, music)
- "New phone" button - name prompt, creates and activates phone. List is not refreshed afterwards (STALE until reopened)
- "Phone settings" button - opens legacy PhoneSettingsActivity
- D-pad moves focus; refresh every 1.5 s
### ThemesApp (home/ThemesApp.java)
- Row "Default" - preview then Apply
- One row per theme (built-in + imported) with thumbnail; tick on active - preview screen with "Apply" / "Back" buttons; key 5 = apply, key 0 = back (0 never delivered: DEAD)
- Row "Download more themes..." - downloadFlow
- Row "Import themes (.nth / .zip)..." - file picker
- Soft left "Delete" - deletes selected imported theme (built-in refuses; "Default"/action rows toast)
- OnWindowFocusChanged rebuilds list

## 4. Games app / game list / Game page / Game assistant
### Game list (applist/AppsListFragment, state LIST)
- Header icons: Install (+ "Add game"), view toggle (list / grid / card), gallery icon (Screenshot album), gamepad icon + chevron (Game assistant); long-press shows hint toast
- Category tabs ("All" + categories); * and # cycle category
- Swipe left opens assistant (list, header, card page)
- Soft left Options: Install game (.jar/.jad), Search games, Game options
- Game options (per game, 15-17 entries): Resolution, Add/Remove favorites, Move earlier*, Move later* (*if favorite), Mark as app/game, Game info, Rate compatibility (Works well / Has glitches / Broken / Clear rating), Report broken game, Back up saves, Restore saves, Share saves, Restore from file, Move to other phone, Add shortcut (pin), Rename, Category, Reinstall (only when resdata exists), Delete
- DUPLICATE favorites: "Add to favorites" in Game options writes `fav_<path>` (what the home screen uses), but the Game page star and card list use `pref_favorites` set - two independent favourite lists
- Number keys 1-9 launch nth game; OK launches selected
- Manage apps dialog (multi-choice: Move, Delete) - showManageApps only reached via legacy action bar / intent, no phone-UI entry (see Problems)
- Legacy toolbar menu (R.menu.main: search, view, sort, manage apps, settings, help, save log, exit) - action bar is hidden: UNREACHABLE. Context menu: `if (true) menu.clear()` - DEAD
### Game page (card mode, applist/GamePageView)
- Strip of game icons (tap select), swipe/left/right step, star (favorite), long-press title/card menu: Add/Remove favorites, Rename, Delete
- Play button; cover tap = fullscreen viewer; screenshot thumbnails tap = viewer, long-press = Set as cover / Delete screenshot
- Uses raw Android AlertDialogs (not phone-screen menus)
### Game assistant (home/GameApps.Assistant, menu id GAMEASSIST)
- "< Games" back; page dots
- Goal lines: Today (pick Off/30 min/1 h/2 h), This week (Off/3/5/10/20 h)
- Streaks card (StreakModule): prev/next week arrows, day slot tap (toast), main button (Claim reward / Restore streak / See more), pills Longest streak, Next reward
- Level line - opens Arcade
- Chips: Collection book, Quick play, Download games (store), Arcade, Weekly recap (share image), Search, status chips (Playing/Finished/Backlog/Dropped counts), #tag chips
- Streak list rows, Recently played cells (launch), Favorite game, Playtime chart (tap bar -> game page), Last 7/30 days toggle, Last 12 weeks, Sessions
- Achievements: 6 local chips (First game, 10 hours, 100 launches, 7-day streak, 5 games played, 10 screenshots) - DUPLICATE of the 18 badges in Arcade
- Not played yet list (launch)
- Buttons: Continue playing, Sort games (Recently played/Most played/A-Z), Filter (All/Favorites/Not played yet/Working), Export stats, Share card, Get all game info
- Per-game detail: Status chips (toggle), Tags (+ Tag, tap to remove), Get/Refresh game info, 14-day and 12-week charts, screenshots, buttons Play, Rename, Delete (no confirm via host.deleteGame - uses list confirm)
- Collection book page; list page (tag/status/search)
- Swipe right / left key / back returns to Games
### Game gallery (GameApps.Gallery, menu id GAMEGALLERY)
- Grid of screenshots by game; tap = full view with "Use as game icon" / "Default icon"; long-press = delete confirm; back closes
### Game store (GameStoreApp)
- Rows: "Download from a link" (https .jar), list from server index, status rows; OK downloads + installs

## 5. Arcade and Achievements/Progress (home/ArcadeApp.java, Progress.java)
- Menu: header card (Level, XP, bar), Daily challenge card, 6 game pills, Badges pill, tip text; left soft key empty
- Blob Dash (runner): tap/5/up = jump (double jump); game over tap/5 restarts
- Snek: swipe/arrows/2468 steer; tap/5 only restarts
- Pop 2048: swipe/arrows; tap/5 only restarts
- Beat Stream: tap top half / bottom half or 2 / 8 / arrows; hit line judge
- Stream Run: swipe left/right lanes, up jump, down slide; tap = jump
- Neon Racer: left/right lanes, up/tap = nitro
- Each game: top-right "x back" tap (top 34 px) leaves; Right soft key/back also leaves
- Badges (18): Hello!, Collector, Big collector, On a roll, Week warrior, Unstoppable, Marathon, Speedy blob, Super speedy, Long snek, Mega snek, Halfway there, Legend, On beat, Streamer sprint, Road hog, Level 5, Level 10 (view only)
- Progress.update toasts new badges; Pop 2048 calls Progress.score twice (record flag computed first, harmless)
- Daily challenge: text only, no tap

## 6. Other apps in the main menu (and unlisted apps, see 1)
- Music player (MusicPlayerView): touch Play/Pause, Stop buttons, tap song = play; keys up/down select, left prev, right next, * add songs, # delete; Options: Stop, Shuffle on/off, Repeat (off/one/all), Delete. No on-screen Prev/Next buttons (touch users cannot skip)
- Photos (GalleryView): swipe, pinch zoom, double-tap zoom; # delete; Options: Delete, Share, Set as wallpaper, Rotate 90, Slideshow
- Camera (CameraView): centre key = shutter (no touch shutter), up/down zoom, left/right effect; Options (9): Timer, White balance, Effect, Quality, Burst, Shutter sound, Flip camera, Record video / Stop video, Gallery
- All files (FilesView): 8 folders (Images, Videos, Music, Recordings, Tones, Themes, Received files, Games); tap/OK opens; Options: Import files/here, Check Bluetooth files (root), Rename, Delete, Share / Bluetooth, Set as ringtone / message tone (Tones only), Memory (Use app folder / Choose a folder)
- Radio (RadioApp): station rows (tap plays), Options: Play/stop, Next, Previous, Refresh; left/right = prev/next
- Browser (BrowserApp): speed-dial tiles; address bar tap = Go to; Options (11): Go to, Speed dial, Back, Forward, Reload, Save as speed dial, Remove speed dial (home only), Mode Mini/Full, Images on/off, Text size, Compose e-mail; number keys 1-9 scroll/nav (0 never delivered)
- Bookmarks: list of web_marks; OK opens in browser; no delete/Options (shares list with speed dial)
- Maps (OviMapsApp): pan/pinch; Options: Mark here, Zoom in, Zoom out, My pins, Clear pins, Go to home area, Web map mode / Tile map mode
- Calculator: 20 on-screen buttons (C +/- % / 7-9 x 4-6 - 1-3 + 0 . del =)
- Alarm clock: Hour +/-, Min +/-, On/Off
- Stopwatch / timer: Start/Stop, Lap, Reset, Mode, +1 min, -1 min (-1 min cannot go below 1 min)
- Voice recorder: Record/Stop (saves to Recordings folder; status text says "Music Player" - MISLABELED)
- Phonebook / Text messages: Contacts/Messages switch button, New; tap entry = Delete only (no Edit/Call/Send); messages are fake local notes
- Notes: New memo; tap = Edit / Delete
- Calendar: prev/next month, tap day = note editor; OK key does nothing
- To-do: Options: Add task, Edit, Priority, Delete, Clear done; OK toggles done
- Countdown timer: Start/Pause, Reset; Options: Set time, Interval, Reset; number keys set minutes (0 -> 0 minutes bug)
- Converter: keypad only; Options: Category (6), From unit, To unit, Swap, Clear; # delete, * decimal; digit 0 unreachable
- World clock: Options: Add city, Remove selected
- Game log: list of last played; no Options
- Equalizer: 8 presets (Normal, Bass boost, Rock, Pop, Jazz, Classical, Treble boost, Vocal)
- E-mail: Write new message, Open mailbox (external intents)
- Multimedia msgs: New multimedia message, Open messaging app; Chat: Open chat (facebook messages)
- Groups: Add / Rename / Delete (OK also opens options)
- Speed dials: key 1 "Voice mailbox" does nothing (DEAD); keys 2-9 assign/dial
- Recent calls: Dialled, Received, Missed - all three open the same call log (DUPLICATE)
- Call duration: Phone on time, This session (STALE: values computed once), Open call log
- Packet data counter: 4 counters (STALE until Clear), Options: Clear
- Store: two info rows; "Get games" opens Games; any unknown id also falls through to this Store page

## 7. In-game (javax/microedition/shell)
### 3-bar button (top-right bezel) -> Pause menu (GameTools.showPause, 9 items)
- Resume, Save state, Load state, Fast-forward, Rotate screen, Game tools, Screenshot, Restart game, Exit game
- Save state / Load state: 4 slots (Auto, 1-3) picker - these should be removed per the standing instruction
- Menu key (tap) and Back key (tap) also open it; long-press Menu/Back = exit confirmation; Back again resumes
- QWERTY Home key = pause menu; Recents key = Game tools; Contacts/Messages keys = soft keys; red End key = exit confirm
### Game tools (GameTools.show, 5 groups + sort toggle)
- Left/right keys or arrows on title switch groups; Back returns to pause menu
- Display (11): HD, Game scale, Resolution, Landscape / portrait, Rotation lock, Show FPS, Screen filter (applies on restart), Upscaling, Sharper text, Vibration, Battery saver
- Speed (2): Speed (0.5x-3x), Fast-forward
- Layout & phones (4): Layouts, Edit layout, Next layout, Quick switch phone
- Saves & sound (6): Auto save when leaving, Auto load on start, Back up saves now, Restore saves..., Soundfont for this game..., Sound when behind
- Capture (4): Screenshot, Record screen, Restart game, Tilt keys
- Order: Default / A-Z toggle
### Game bar panel (setupGameBar, UNREACHABLE)
- Close, Save state, Load state, Fast-forward, Screenshot, Landscape, Change phones, Game tools - built but gameBarPanel is never made visible (3-bar button goes to pause menu). "Change phones" from inside a game is therefore not reachable (only quick switch)
### Layout editor (edit bar, shown by Edit layout)
- Text hint; Hand, Screen, Pad size, Layouts, Copy; W-, W+, H-, H+ (hold-repeat), Fade, Solid, Reset, Done; Undo, Align, Grid, Mirror; Redo, Multi, Preview, Tint, Label, Styles; Key settings, Add key, More
- Key settings (11): Press, Hold, Double tap, Auto-fire, Combo, Shape, Button color, Label color, Feedback, Picture skin / Remove, Delete/Show/Hide key
- Add key: Button, Analog stick, Swipe zone
- Styles: Save this layout as style, Rename, Delete; Layouts list: Default, Layout A-D, saved styles, Manage styles
- More keypad tools (12): Copy layout to other orientation, Resize a group, Idle fade, Key tester, Save layout as file, Load layout file, Gamepad buttons, Landscape controls, Control notes, Layout lock, Show key labels, Game profile
- Landscape controls here defaults to Box keys; Settings > Controls defaults to Phone skin (MISLABELED default/inconsistent)
- Game profile (12): Screen filter, Frame limit, Touch offset, Font size, Volume boost, Control layout, Control notes (DUPLICATE of More), Export profile, Latency probe, Key event log, Audio check, Reset profile
- Gamepad buttons map: A, B, X, Y, L1, R1, L2, R2, Start, Select + Use for all games
### Resolution dialog (PhoneProfiles.showResolutionDialog)
- Default, Switch to WxH (if flippable), plus ScreenSizes presets; also in Game options and Tools
### Other gestures
- Slide handle (bottom edge of screen): drag to hide/show keypad
- Pull-down shade from top: time, battery, weather, now-playing controls (prev, play/pause, next, stop; radio stop)
- Edge swipe on screen edges: next control layout (pad_edge)
- Phone bezel swap button (top-left): quick switch to previous phone
- Gamepad (external) key map; tilt keys
- Menu button auto-fades after 3 s, tap wakes it
### Legacy action-bar menu (midlet_displayable) - UNREACHABLE (actionBarEnabled forced false, toolbar hidden)
- Exit, Magic tool (Screenshot, Limit FPS, Screen size, Keypad size, Keypad layout, Phone keyboard, Screen filter), Screen size, Save log, Lock orientation, IME keyboard, Screenshot, Limit FPS, Virtual keyboard options (Edit mode, Scale mode, Finish, Keypad size, Layout switch, Hide buttons)
- Limit FPS dialog therefore unreachable (Game profile "Frame limit" covers it)
- showExtras ("Game tools" 13-item list incl. Stick size, Button size, Copy layout) - UNREACHABLE (never called); Stick size / Button size have no other entry; showScreenLayout also never called

## 8. Dialogs and pickers (home/ScreenMenuView, MiniApps.Host)
- host.pick / screenMenu: title, list, selected row, icons; Left soft = Select, Right = Back; touch: tap row, drag scroll; title tabs arrows when tabAction set (Game tools)
- screenConfirm: Yes / No; screenMessage: OK only; showNotice: OK
- screenLeftAction: custom left label
- askCode (Settings): MiniApps.input dialog then "Code wrong" toast
- MiniApps.input: Android AlertDialog with EditText, OK / Cancel (contained in screen)
- Android dialogs outside the phone UI: GamePageView menus, pickStateSlot, showSetLayoutDialog, showKeypadSizeDialog (non-keypad), showLimitFpsDialog, renamePhone, promptNewPhone, installer, manage apps
- Back (menu key/back button) cancels; backAction chains (Tools -> Pause)

## Problems
1. UNREACHABLE Settings pages: Profiles, Tones, Home screen (shortcut bar), My shortcuts, Connectivity, Phone (keyguard, Memory status, Application settings), More options (HD default, Upscaling, MIDI), Enhancements, Configuration, Security (lock code), Display extras (Screen transitions, Animated wallpaper, Big clock backdrop, Display size).
2. DEAD prefs: sk_left, sk_right, nav_*, goto_ids (read, never settable); sc_on/sc_N (never read); auto_lock can never be turned on; lock code cannot be set; showGoTo never called.
3. 24+ built apps (Calculator, Alarm, Stopwatch, Recorder, Phonebook, Notes, Calendar, To-do, Timer, Converter, World clock, Game log, Equalizer, E-mail, SMS, MMS, Chat, Groups, Speed dials, Calls, Duration, Data, Store, Facebook) are not in any main menu folder; Collection (APPS) too.
4. Key 0 is never delivered (HomeKeypadView.wrap range NUM0+1..+9): Converter cannot type 0, Browser "0 = Go to", Themes preview "0 = back", Timer/Maps numbers.
5. Pause menu still has Save state / Load state (standing instruction: remove); MainActivity relaunch_path "Load state" hook; 3-bar game bar panel (incl. Change phones) is never shown; showExtras, showScreenLayout, legacy action-bar menu, Limit FPS, Stick/Button size are UNREACHABLE.
6. DUPLICATE: favourites stored two ways (fav_<path> vs pref_favorites); Restart game / Screenshot / Fast-forward / Landscape in Pause + Tools; Screen filter in Tools (restart) vs Game profile (live); Control notes and Landscape controls in two places; two achievement systems; Recent calls rows all identical; Profiles in Settings (unreachable) vs Home options.
7. Speed dial key 1 "Voice mailbox" DEAD; Contacts/Messages QWERTY keys open Games (MISLABELED); "Exit" in "..." menu uses Settings icon; Recorder status text mentions Music Player but saves to Recordings.
8. STALE: Phones list after New phone; Call duration values; Data counter values; Phones "active" highlight.
9. Landscape controls defaults disagree (Settings: Phone skin; in-game: Box keys); "Game tools" header comment says four groups but five exist.
10. Settings "Send crash log" reads crash.log but crash text is stored in last_crash.txt (possible always "No crash recorded") - verify.
11. Bookmarks cannot delete entries; Timer onNumber(0) sets 0 min; Calendar OK key does nothing; Music player has no touch Prev/Next; Camera has no touch shutter button.
12. Manage apps (move/delete many) has no entry in the phone UI (only legacy menu/intent).
