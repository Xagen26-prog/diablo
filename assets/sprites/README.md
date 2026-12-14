# Forest sprite atlas

File: `assets/sprites/forest_atlas.svg`

- Canvas: 384 x 768.
- Cell size: 128 x 128.
- Background: transparent.
- Sprite origins: columns x = 0, 128, 256; rows y = 0, 128, 256, 384, 512, 640.

| Cell | Sprite |
|---|---|
| (0,0) | Broad green tree |
| (1,0) | Dark green tree |
| (2,0) | Autumn tree |
| (0,1) | Bush |
| (1,1) | Grass tuft |
| (2,1) | Flower patch |
| (0,2) | Mossy rock |
| (1,2) | Fallen log |
| (2,2) | Mushrooms |
| (0,3) | Stream segment |
| (1,3) | Campfire |
| (2,3) | Rune portal |
| (0,4) | Hero idle pose |
| (1,4) | Hero walking pose |
| (2,4) | Forest wolf |
| (0,5) | Skeleton |
| (1,5) | Treasure chest |
| (2,5) | Barrel |

This original vector atlas is rasterized at runtime with NanoSVG and uploaded to an OpenGL texture by SpriteRenderer. The desktop forest scene draws several atlas cells. Depth sorting and Android asset packaging are still pending. The two hero poses are placeholders for a proper multi-frame walk/attack animation set; the fire, stream and portal also need dedicated frame sequences for full animation.
