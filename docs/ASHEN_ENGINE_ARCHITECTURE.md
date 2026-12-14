# Ashen Engine — architecture draft

Status: design baseline, not yet a playable engine.
Target platforms: Android and Windows.
Game presentation: 2.5D isometric-style action RPG.

## 1. Goals

Ashen Engine is a small, purpose-built C++ game engine for the Ashen Realms action RPG. It owns the game loop, rendering pipeline, world representation, animation, collision, asset loading, UI, and save data. It uses platform libraries only for operating-system services; it does not embed Godot, libGDX, Unity, or Unreal.

Primary goals:
- One C++ codebase for Android and Windows.
- Stable portrait-first gameplay, with layouts that can adapt to wider screens.
- A readable 2.5D world: 2D art, depth sorting, height layers, shadows, and dynamic lighting.
- Data-driven content so maps, enemies, items, and animations can be added without rewriting engine code.
- A small first milestone that boots reliably before large gameplay systems are added.

## 2. Technology baseline

- Language: C++20.
- Build: CMake.
- Platform layer: SDL3 for windowing, touch/mouse/keyboard/gamepad input, timing, and audio device access.
- Graphics: engine-owned sprite renderer using OpenGL 3.3 Core on Windows and OpenGL ES 3.0 on Android.
- Android packaging: Android NDK + Gradle/SDL Android activity.
- Asset formats: PNG textures/atlases, JSON metadata, TTF/OTF fonts, and OGG audio.
- Tests: host-side unit tests for math, sorting, asset metadata, and gameplay-independent systems.

The renderer is ours; SDL3 is a platform-services dependency, not the game engine. Keep platform-specific code behind interfaces. If GLES driver coverage becomes a problem, evaluate a backend abstraction later rather than starting with multiple renderers.

## 3. Runtime layers

```
AshenGame
  ├─ Core
  │   ├─ App, main loop, clock, logging, events
  │   └─ Math, handles, resource lifetime
  ├─ Platform (SDL3)
  │   ├─ Window / Android lifecycle
  │   ├─ Input (touch, mouse, keyboard, gamepad)
  │   └─ Audio device
  ├─ Renderer (owned by Ashen Engine)
  │   ├─ OpenGL / GLES device
  │   ├─ Sprite batches, atlas, shaders
  │   ├─ Camera, render layers, lighting
  │   └─ Debug overlays
  ├─ World
  │   ├─ Isometric grid and map chunks
  │   ├─ Entities and components
  │   ├─ Depth sorting and collision
  │   └─ Navigation / movement
  ├─ Animation
  │   ├─ Frame animation
  │   ├─ Skeletal animation (later milestone)
  │   └─ Animation state machines
  ├─ UI
  │   ├─ Anchors / scaling
  │   ├─ Touch controls
  │   └─ Inventory and HUD widgets
  ├─ Audio
  ├─ Assets
  └─ Game
      ├─ Player, enemies, combat
      ├─ Items, skills, progression
      └─ Save / load
```

## 4. 2.5D world model

The world is 2D data rendered with an isometric-style projection:
- Store world position as (x, y, elevation).
- Use a configurable isometric projection to convert world coordinates to screen coordinates.
- Sort actors and props by their ground-contact point, not by sprite center.
- Give tall objects separate ground and canopy/foreground layers so characters can pass behind trunks and in front of foliage.
- Keep collision shapes on the ground plane; elevation affects rendering and selected interactions, not basic movement.
- Use map chunks so large forests can be streamed without loading the entire world.

Initial art pipeline: sprite sheets + atlas metadata, with consistent pivot/foot points. Add normal maps and dynamic 2D lights after the basic renderer is stable.

## 5. Coordinate and screen rules

- World coordinates are independent of pixels.
- Renderer owns camera projection and viewport scaling.
- UI uses normalized anchors and safe-area insets.
- Portrait is the first layout target; desktop can use a wider viewport without changing gameplay simulation.
- Simulation uses a fixed timestep; rendering uses the frame clock with interpolation.

## 6. Reliability rules

- No gameplay code may call OpenGL directly; it submits render commands to the renderer.
- No game system may depend directly on SDL event structures; input is translated into engine actions.
- All resources have explicit ownership and error reporting.
- Missing assets show a visible placeholder and a clear log message instead of crashing.
- Android pause/resume and graphics-context recreation are first-class lifecycle events.
- Keep a smoke-test scene that can run with only a player placeholder and one test map.

## 7. Milestones

### M0 — Foundation
- CMake project builds for Windows and Android.
- SDL3 window/activity starts and shuts down cleanly.
- OpenGL/GLES context is created and restored after pause/resume.
- Clear screen, frame timing, logging, and input events work.
- CI builds at least the Windows target; Android build is added once NDK/SDK configuration is verified.

### M1 — 2.5D renderer
- Texture loading and sprite atlas.
- Camera and viewport scaling.
- Isometric projection and ground-point depth sorting.
- Static map tiles, props, and animated sprite strips.
- Debug view for pivots, collision shapes, and draw order.

### M2 — playable vertical slice
- Player movement and collision.
- Touch joystick plus keyboard/gamepad input.
- One enemy with basic navigation and hit reaction.
- Attack timing, health, and simple drops.
- Stable 60 FPS target on a representative Android device, with adaptive quality if needed.

### M3 — RPG systems
- Inventory, equipment, items, skills, progression.
- Save/load and content data validation.
- More enemy types, effects, and audio.

### M4 — visual upgrade
- Skeletal animation where it improves the art pipeline.
- Normal-mapped sprites, dynamic lights, particles, foliage motion.
- Map chunk streaming and larger forest regions.

## 8. Proposed repository layout

```
ashen-engine/
  CMakeLists.txt
  CMakePresets.json
  cmake/
  engine/
    core/
    platform/
    renderer/
    world/
    animation/
    audio/
    assets/
    ui/
  game/
    src/
    data/
  assets/
    textures/
    atlases/
    fonts/
    audio/
    maps/
  tests/
  tools/
  docs/
```

## 9. First implementation decision

Do not port the old prototype wholesale. First create a clean M0 shell and prove:
1. Windows build opens a window and clears the screen.
2. Android build opens the same engine shell.
3. Both targets use the same game loop and engine interfaces.
4. Android pause/resume does not crash or leave a stale graphics context.

Only after M0 passes should the renderer and game systems be layered on top.
