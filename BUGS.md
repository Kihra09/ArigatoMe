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
