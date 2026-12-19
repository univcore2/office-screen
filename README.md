# Pocket Arcade HD — Android manual-mode arcade display

Open the app and it immediately plays silent, original 8-bit-style games in portrait full screen. No menus, manual controls, ROMs, Internet permissions, ads or external game assets. The display stays awake while the app is in the foreground.

## Games
- **Starline:** automated space patrol with live targeting, laser bursts, parallax star layers, planetary scenery and animated explosions.
- **Mossbound:** automated jumping and coin collection through a sunset jungle with ancient ruins, trees and layered mountain scenery.
- **Neon Rally:** automated neon city racing with traffic avoidance, a curved perspective road and a moving skyline.

The display adjusts to the phone's aspect ratio. All artwork is procedurally drawn on a crisp 256-pixel-wide canvas, upscaled with nearest-neighbor sampling, preserving the retro pixel look. A new game starts every 45 seconds. Double-tap to skip to the next scene; swipe from the system edge and press Back/Home to exit.

## Build a free debug APK using GitHub Actions

This archive is GitHub-ready: it already contains the workflow `.github/workflows/build-apk.yml`.

1. Extract the entire ZIP into a folder. Its root must contain `settings.gradle`, `app/`, `build.gradle`, and `.github/workflows/build-apk.yml`.
2. Sign in to GitHub and create a **new repository**, private or public as you prefer. A private repo is recommended for your own app.
3. Upload all extracted contents to the repository root, including the hidden `.github` folder. Use GitHub Desktop or Git if browser uploading omits hidden files. Do **not** upload the ZIP itself. For GitHub Desktop, add the extracted project as a local repository and publish it.
4. Open the repository's **Actions** tab, select **Build Android APK**, select **Run workflow**, and choose your default branch. A push to main or master also triggers the build.
5. Wait for the run to finish. Open the successful run, scroll to **Artifacts**, and download **Pocket_Arcade_HD_APK**.
6. Extract the downloaded artifact ZIP. It contains `Pocket_Arcade_HD.apk`.
7. Transfer the APK to your Android phone. Open it and allow installation from the chosen file manager/source if Android asks.
8. Launch **Pocket Arcade** from the phone's app list.

The workflow uses JDK 17, Gradle 8.9, AGP 8.7.3 and Android SDK Platform 35. It builds a debug-signed APK, verifies it using apksigner and uploads the artifact. It does not publish the app or require a signing secret.

**Note:** GitHub Actions availability and free usage limits depend on your GitHub account. Each fresh GitHub runner may produce a different debug signature; uninstall an earlier build first if Android refuses to update it. If you need persistent upgrade signing, configure a stable release keystore (not included in this project).

## Local build (optional)
Use Android Studio with SDK Platform 35. Open the project, select JDK 17 and Gradle 8.9, sync, then Build APK(s). You may also run the included `build-apk.ps1` in Windows PowerShell after installing Android SDK. The generated APK is `app/build/outputs/apk/debug/app-debug.apk`.

## Test the game without installing
Open `app/src/main/assets/arcade.html` in a browser. The browser preview is the same game engine, but the Android wrapper provides portrait lock, immersive mode and keep-screen-on.

## Validation status
The three game simulations and automatic scene rotation were locally executed and inspected, and project XML/YAML files were validated. An Android SDK is not installed in the creation environment, so the GitHub workflow and Android APK have not been built or run on a physical device here. The APK will be available once your GitHub Actions build succeeds.
