# Sprite atlas integration

The runtime sprite pipeline now has two stages:

1. `SpriteAtlas` parses the SVG atlas and rasterizes it to an RGBA pixel buffer with NanoSVG.
2. `SpriteRenderer` uploads the buffer to an OpenGL / OpenGL ES texture and draws individual 128x128 atlas cells.

The first in-scene pass draws the three tree variants, a bush and flowers over the
procedural forest. This confirms the texture-rendering path in code; actual Windows
and Android runtime validation still depends on the CI build and device testing.

Current limitations:
- The Android CI workflow copies the SVG into the SDL Android project's packaged assets,
  and the engine attempts to load it through SDL_LoadFile. A CI check now inspects the
  resulting APK for `assets/sprites/forest_atlas.svg`. This proves packaging, not yet
  successful rendering on a physical Android device.
- Sprites are still placed manually in a small prototype scene; chunked world streaming,
  robust world-space scaling and batching are not implemented.
- The hero has only idle/walk placeholder cells, not a complete animation set.


## Camera and player prototype

The first camera-follow prototype is connected to both the procedural forest
shader and the sprite shader. The hero uses the atlas idle pose while standing and
the placeholder walking pose while a movement key is held. WASD and arrow keys
move the hero on desktop; the camera eases toward the hero position. Sprite draw order
includes the hero and is sorted by ground-contact Y.

This is an early prototype, not yet a full world/chunk system. The background scene
is still a single procedural field, camera zoom is fixed, and Android still needs
runtime atlas asset loading. The walking atlas cell is a placeholder pose rather
than a multi-frame animation.
