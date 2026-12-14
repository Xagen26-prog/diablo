# Forest Scene Art Integration

## Current implementation

The current Ashen Engine forest scene is rendered procedurally with OpenGL geometry so it works on both desktop OpenGL and Android OpenGL ES 3.

Implemented in `engine/render/ForestScene.cpp`:
- layered forest floor, clearings, dirt path, trees and grass;
- wind motion on foliage, reeds and grass through the animated vertex shader;
- stream surface, water highlights and waterfall ribbons;
- wooden footbridge;
- small cabin with warm window/lantern colors;
- rune portal with a blue magical core;
- campfire flame layers and sparks;
- mossy rocks and flower patches.

The animation is driven by the existing game-loop time value passed to `ForestScene::Render`; no external timer or platform-specific animation system is required.

## Important art note

The generated forest screenshots are visual references, not clean sprite sheets. They contain a complete scene and HUD in one flattened image, so they cannot safely be split into reusable transparent assets without cutting interface elements and background pixels into the sprites. The current implementation therefore recreates the key scene elements as independent procedural geometry.

## Next art pipeline

1. Generate clean transparent asset sheets for trees, rocks, plants, props, hero and enemies.
2. Slice each sheet into individual PNG assets with metadata.
3. Add a texture-atlas loader and sprite batching.
4. Replace procedural placeholders with the final art while retaining wind, water, fire and portal animation.
5. Add skeletal or frame-based character animation and depth sorting.

## Status

The forest scene additions are committed to the `ashen-engine-foundation` branch. Windows/Android runtime appearance and performance still need device testing; CI success is not a substitute for testing the actual game on a PC and phone.
