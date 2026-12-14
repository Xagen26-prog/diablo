# Sprite atlas integration

The runtime sprite pipeline now has two stages:

1. `SpriteAtlas` parses the SVG atlas and rasterizes it to an RGBA pixel buffer with NanoSVG.
2. `SpriteRenderer` uploads the buffer to an OpenGL / OpenGL ES texture and draws individual 128x128 atlas cells.

The first in-scene pass draws the three tree variants, a bush and flowers over the
procedural forest. This confirms the texture-rendering path in code; actual Windows
and Android runtime validation still depends on the CI build and device testing.

Current limitations:
- Android asset packaging/loading is not wired up yet, so Android still uses the
  procedural fallback.
- Sprites are placed manually in screen space; world coordinates, camera transforms,
  batching and depth sorting are the next renderer tasks.
- The hero has only idle/walk placeholder cells, not a complete animation set.


## Camera and player prototype

The first camera-follow prototype is now connected to both the procedural forest
shader and the sprite shader. The hero uses the atlas idle pose while standing and
the placeholder walking pose while a movement key is held. WASD and arrow keys
move the hero; the camera eases toward the hero position. Sprite draw order includes
the hero and is sorted by ground-contact Y.

This is an early prototype, not yet a full world/chunk system. The background scene
is still a single procedural field, camera zoom is fixed, and Android still needs
runtime atlas asset loading. The walking atlas cell is a placeholder pose rather
than a multi-frame animation.
