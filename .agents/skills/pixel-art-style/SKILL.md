---
name: pixel-art-style
description: Draw and review original Project Zero 16x16 block and item textures.
---

# Project Zero pixel art

**Owner rule first (`DESIGN-DOCUMENT.md` §17a):** every block and item has its own drawing. Never make a new block by recoloring another block's pattern; different woods, stones, crystals or items need different shapes on the face (board widths, grain, knots, veins, chips, silhouette). Only tiers or ranks of one thing and parts of one block may share a drawing. Shared helpers may handle shading and tiling, never the layout. When a cube does not fit the feel, give the block a custom model. Run `python tools/textures/check_unique.py` and fix every clash before committing.

- Keep textures 16x16 and readable at eight blocks. Use clustered shapes and a calm area; avoid pixel noise and thin one-pixel outlines on full-block textures.
- Use one top-left light source. Highlights sit on top and left edges; lower and right edges shift cooler and darker. Avoid pure black and white except for very small glints.
- Build each material from a five to seven color ramp. Shift hue through the ramp: cooler shadows, saturated midtones, warmer highlights.
- Keep repeating faces tileable. A full block has no frame or perimeter outline. Use board seams for wood, broad chips and bands for stone, and grouped veins for crystals.
- Use the biome palettes in `DESIGN-DOCUMENT.md` §17: crimson/rust/bone for Bloodmoon Steppe; violet/cyan/cold grey for Mana Wastes; salt-pink/lavender/sky reflection for Salt Mirror Flats; jade/green-gold/warm lantern for Spirit Bamboo Sea; silver/sky-blue/white for Skyfall Isles; ochre/red-earth/sun-bleached for Baobab Savanna; mushroom-red/violet/cyan glow for Capwood; rank colors and cyan `#3FD0FF` for System assets.
- Keep plant, leaf, door and lantern cutout alpha at 0 or 255. Reserve partial alpha for glass, portals, ice and effects.
- Glowing marks use a bright core, saturated middle and darker edge. Glow must remain clustered and the brightest part of its texture.
- Do not use pillow shading, bands of uniform dark-to-light color, random salt-and-pepper noise, more than about sixteen colors on a face, copied art, or traced game assets.
- Do not draw a set of blocks from one template function that only takes colors (for example one `_draw_planks(colors)` for every wood).
- Preview changes with `python tools/textures/sheet.py`; inspect the contact sheet and the 3x3 tiling samples before committing.
