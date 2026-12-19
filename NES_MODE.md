# Pocket Arcade NES Mode (v3.0)

The app uses the open-source JSNES 3.1.0 emulator (Apache 2.0). The APK bundles the emulator, **not any commercial game ROMs, game recordings, characters, levels, or artwork**. Import your own lawfully obtained uncompressed NES cartridges on your phone. ROM files must have the iNES header and be at most 4 MB. The app stores ROM files and recordings privately in Android app storage; it does not upload data or require Internet permission.

## First-time setup
1. Install the APK from the successful GitHub Actions build. If you already installed an older app version signed with a different debug key, Android may require uninstalling that version first.
2. Open Pocket Arcade and tap Import .nes under Contra and select your own Contra ROM. Likewise, import Super Mario Bros. under the second cartridge.
3. Tap Open & record, use the touch controls to reach your first level, enter level number 1, and tap Start level recording.
4. Play the level. At the end, tap Save level. A save-state snapshot and controller input sequence are stored on your phone. Repeat for each level, for both games. One recording can be up to 12 minutes.
5. Return to the menu and tap Start silent autoplay. Levels play sorted by level number, then Contra before Super Mario Bros. The recorded sequence loops. The same menu automatically starts autoplay the next time you launch the app if recordings exist.
6. Double-tap the playback screen or use Android Back to return to the menu.

Recordings replay the exact saved input rather than independently solving the games. The starting state, ROM revision, emulator version and inputs must match. Replacing a ROM clears that game's associated recordings. Full-screen portrait preserves the game's original proportions by default; the optional fill portrait setting stretches the image. Original arcade demos are accessible from the bottom of the emulator menu.

## Build
The GitHub workflow downloads the pinned JSNES package from npm, copies the browser bundle and its license into Android assets, runs an original synthetic test ROM through the level recording/playback path, builds the debug APK and verifies its signature. The artifact is named Pocket_Arcade_NES_APK. The APK is standalone/offline.

The real Contra and Super Mario Bros. cartridges must be tested on your device after import. Neither was bundled or used for the build tests.


## v4.0 — Import TAS movie (no manual gameplay required)

After importing a matching cartridge, choose **Import TAS .fm2** and select your own compatible, lawfully obtained FCEUX movie file. The default is the entire movie, saved as level 1. To create distinct level entries, expand TAS import settings, select the level number, and specify a start/end frame range. Segment preparation simulates all earlier frames from power-on and creates a JSNES save state.

The importer supports text FM2 v3 movies, NTSC, standard single-player controllers, and the optional initial power command. Files up to 8 MB are accepted. Binary, PAL, save-state-based, two-player, FDS and movies with mid-play resets or special commands are rejected. The app compares the available ROM MD5 formats when possible and warns about mismatches. No TAS input files or commercial ROMs are bundled.

**Compatibility is experimental:** FCEUX and JSNES may differ in startup state or timing, so even a checksum-matching movie can desynchronize. The automated tests use an original synthetic ROM and input sequence, not Contra or Super Mario Bros. Verify each movie on your own device. If playback diverges, use the existing JSNES record/save method or a movie recorded with the same emulator. Level segments require you to specify frame ranges; the app does not automatically identify level boundaries. The build artifact is **Pocket_Arcade_TAS_APK**.
