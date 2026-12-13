# Ashen Realms — Stage 1
Original top-down 2D action RPG prototype built with Kotlin + libGDX.

## Included
- Android 8+ (minSdk 26), portrait touch controls and Windows desktop test launcher.
- Separated Core, Combat, Input, AI, UI and Data packages inside the Core Gradle module.
- Warrior: 100 HP, rage, basic attack, area strike and dash.
- Three enemy types (melee, ranged, fast) with patrol → chase → attack AI.
- Smooth camera follow, TMX obstacle collision, HP bars, floating damage numbers, critical hits, enemy/hero death and restart.
- JSON balance configuration and original shape-based placeholder art.

## Build APK
Requires JDK 17 and Android SDK Platform 35:
`gradle :android:assembleDebug --no-daemon`
APK is generated in `android/build/outputs/apk/debug/`.

## Desktop
`gradle :lwjgl3:run`

## Controls
Android: left stick; right attack / area strike / dash; top-right pause.
Desktop: WASD/arrows move, Space attack, Q area strike, E dash, Esc pause.
After defeat, tap or press Space to restart.

## Stage boundary
No loot, inventory, other playable classes, bosses, procedural maps or save system.

## Art assets needed later
Warrior idle/run/attack sheets; melee/ranged/fast enemy sheets; forest ground tile atlas; trees and rocks; attack/area/dash VFX; skill icons; UI frames; sound effects and ambient forest loop.
