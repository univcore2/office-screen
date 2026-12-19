# Pocket Arcade 5.0 — silent portrait arcade screensaver

Launch the Android app and gameplay starts immediately. No setup, controls, ROMs, emulation, recordings, TAS movies, network access, login or advertising. The display remains awake while the app is visible.

## Five original arcade demos
- Starline: autonomous orbital patrol with moving enemies, laser fire and explosions.
- Mossbound: automated hopping and collecting in forest ruins.
- Neon Rally: automatic driving and traffic avoidance through a neon city.
- Crystal Circuit: self-playing paddle game with colourful destructible crystals.
- Abyss Courier: automatic underwater gem collection and obstacle avoidance.

All five are original simulations with procedurally drawn, sharp 256-pixel-wide art. Each runs for 45 seconds before the next begins. Double-tap to skip to the next demo. Swipe from the system edge and use Back/Home to leave. The Android display is locked to portrait and has no audio output.

## Build APK with GitHub Actions
1. Open Actions > Build Android APK and start a run (pushes to main also build).
2. Open the successful run and download the Pocket_Arcade_APK artifact.
3. Extract Pocket_Arcade.apk and install it on your Android phone.

The workflow checks all five original scene simulations, builds a debug-signed APK and verifies its signature. If installing over an older app is refused because the debug signature differs, uninstall the old app first. Uninstalling deletes the older app's private data, including previously imported files and recordings; v5 does not read, upload or erase that data.

## Browser preview
Open app/src/main/assets/arcade.html in a browser. The same game engine is built into the Android app, and the Android wrapper supplies full-screen mode, portrait orientation and keep-screen-on behavior.

## Verification
The original game simulations and scene switching were tested, with rendered representative frames inspected. Android hardware behavior still needs checking on a physical phone.
