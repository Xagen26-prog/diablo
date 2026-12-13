# Diablo Mobile — prototype 0.1

A portrait 2D isometric-style action RPG prototype made with Godot 4.7.2.

## Current prototype
- Portrait 720×1280 layout.
- Touch joystick on the lower-left.
- Attack button on the lower-right.
- Enemies chase the player.
- Tap attack to hit the nearest enemy in range.
- Defeated enemies drop experience orbs.
- Level-up increases maximum health.
- Keyboard controls for desktop testing: WASD / arrows, Space to attack.

## Open in Godot
1. Download and extract this repository.
2. Open Godot 4.7.2.
3. Import `project.godot`.
4. Press F6 or F5 to run.

## GitHub
Create a new repository, upload the contents of this folder (not the ZIP file itself), then push to the `main` branch.

The Android export workflow is included in `.github/workflows/android-apk.yml`. It is a starting CI workflow; Android export requires Godot export templates plus a correctly configured Android SDK/JDK. If the workflow fails, open the Actions log and share the first error so it can be corrected.

## Important
This is an early playable prototype with placeholder shapes, not a finished Diablo-like game. Art, animation, sound, inventory, equipment, skills, quests, save system, and larger maps will be added in later versions.


## Kotlin + LibGDX rewrite

The cross-platform prototype lives on the `kotlin-libgdx` branch. It builds an Android APK and a Windows desktop distribution through GitHub Actions.
