# Ashen Realms — Ashen Engine

A custom C++20 2.5D action-RPG engine targeting **Android and Windows**.

This repository is moving from the earlier Godot prototype toward a purpose-built engine. The old prototype is not being treated as the foundation of the new runtime.

## Engine direction

- C++20 and CMake.
- SDL3 for platform services (window/activity lifecycle, input, timing, audio access).
- Engine-owned sprite renderer: OpenGL 3.3 Core on Windows and OpenGL ES 3.0 on Android.
- Isometric-style 2.5D world with ground-point depth sorting, height layers, camera, and large map chunks.
- Data-driven maps, sprites, animation, enemies, items, and UI.

SDL3 is a platform library, not the game engine. Rendering, world, animation, collision, UI, and gameplay systems are designed as Ashen Engine modules.

## Current status

**Design phase.** The architecture baseline is in [docs/ASHEN_ENGINE_ARCHITECTURE.md](docs/ASHEN_ENGINE_ARCHITECTURE.md). No playable engine build is claimed yet.

## Development milestones

1. **M0 — Foundation:** Windows and Android app startup, graphics context lifecycle, game loop, logging, and input.
2. **M1 — 2.5D renderer:** sprite atlas, camera, isometric projection, depth sorting, map tiles, and debug overlays.
3. **M2 — Vertical slice:** player movement, collision, touch controls, one enemy, combat, and drops.
4. **M3 — RPG systems:** inventory, equipment, skills, progression, and save/load.
5. **M4 — Visual upgrade:** skeletal animation, lighting, particles, moving foliage, and map streaming.

The first priority is a reliable M0 on both platforms. Gameplay and visual complexity come only after the startup and lifecycle tests pass.
