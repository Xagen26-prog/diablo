# Ashen Realms — Ashen Engine

A custom C++20 2.5D action-RPG engine targeting **Android and Windows**.

This repository is moving from the earlier Godot prototype toward a purpose-built engine. The old prototype is not the foundation of the new runtime.

## Engine direction

- C++20 and CMake.
- SDL3 for platform services (window/activity lifecycle, input, timing, audio access).
- Engine-owned sprite renderer: OpenGL 3.3 Core on Windows and OpenGL ES 3.0 on Android.
- Isometric-style 2.5D world with ground-point depth sorting, height layers, camera, and large map chunks.
- Data-driven maps, sprites, animation, enemies, items, and UI.

SDL3 is a platform library, not the game engine. Rendering, world, animation, collision, UI, and gameplay systems belong to Ashen Engine.

## Current status

**M0 foundation code added.** The C++ entry point, SDL3 startup/window/input loop, OpenGL clear-screen pass, logging, CMake configuration, and Windows CI workflow are in place.

Important: the code has been committed, but no successful Windows or Android build is claimed yet. Android Gradle/activity packaging and device lifecycle verification remain unfinished. See [docs/M0_BUILD_AND_STATUS.md](docs/M0_BUILD_AND_STATUS.md).

## Milestones

1. **M0 — Foundation:** app startup, graphics context, game loop, logging, input, and platform lifecycle.
2. **M1 — 2.5D renderer:** sprite atlas, camera, isometric projection, depth sorting, map tiles, and debug overlays.
3. **M2 — Vertical slice:** player movement, collision, touch controls, one enemy, combat, and drops.
4. **M3 — RPG systems:** inventory, equipment, skills, progression, and save/load.
5. **M4 — Visual upgrade:** skeletal animation, lighting, particles, moving foliage, and map streaming.

The first priority is a reliable startup on both platforms. Gameplay and visual complexity come after the startup and lifecycle tests pass.
