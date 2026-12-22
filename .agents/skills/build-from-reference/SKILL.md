---
name: build-from-reference
description: Turn a reference (video, painting, photo, real building) into a Project Zero structure, landmark or template that looks built by hand and sits in the terrain.
---

# Building from a reference

Use this before writing any structure template, landmark, town building or worldgen piece that copies the feel of a reference.

## 1. Owner rule (2026-12-21)
Keep the reference's colours, blocks and shapes; change a few details (layout, a tower, a prop) and every name. Terrain references are used as they are, fitted to our biomes. Never put another creator's name or watermark in the mod.

## 2. Read the reference as shapes
1. Find the big masses first: tower, hall, roof, wing. Write their sizes in blocks before any detail.
2. Then the lines: roof pitch, eaves, gables, buttresses.
3. Then the details last: windows, trim, props, wear.
A tracery window is a pointed arch, two or three lancets, and a circle above; a manor is a tall block, a lower wing and a steep spire.

## 3. Sketch, then build
- Rough the masses in one plain block (the clips use wool) so proportions can be judged alone.
- Replace with real materials using partial blocks for depth: slabs for ledges, stairs for slopes and arches, walls for mullions and tracery, trapdoors and shelves for thin frames, fences for bars.
- Give every flat wall depth: a 1-block step at floor lines, frames proud of the wall, roofs with an overhang and a snow or moss lip.

## 4. Sit it in the land
- No floating corners or cut cliffs: grade the ground or add a plinth.
- Dress the base with layered rocks of 2 to 3 sizes, bigger ones low, then fill gaps with bushes, ferns and young trees (the "6 hours of rocks" clip).
- Paths reach every door; bridges have piers and railings (see settlements memory and §16).
- Add life: a lit window, smoke, a fence gap, a graveyard, a cart.

## 5. Finish in layers (gorge clip, 2026-12-22, DESIGN §34)
Add one layer at a time over the whole build and look at it after each:
1. Mottle the main material with 2 or 3 near tones in patches, never random single blocks.
2. Moss on top faces and in damp corners.
3. Vines and roots hanging from edges.
4. Plants with space between them: a few tall, small ones around each.
5. Wear where people walk or touch: mixed board tones, chipped edges.
6. Mist, motes and a warm light.
Let the biome choose the plants (`NatureDressing.climateAt`): no moss or ivy in dry places. Use position noise for every choice so pieces match across chunk borders.

## 6. From a painting
Paintings give mood and massing, not exact sizes. Pick the main shape, read its proportions against the people in the picture, then add Minecraft-scale detail (shutters, ladders, snow on ledges) that the painting only hints at.

## 7. Check
Render a preview with the tools in `tools/worldgen/` (for example `landmarks.py`) or `tools/ancient_gate/` from at least two angles and compare with the reference side by side before committing.

`tools/worldgen/world_preview.py` draws a landmark template or a piece of a saved world with the real block models and textures. Always look at a landmark in a normal generated world too: lakes, cliffs and other features only show up there.
