---
name: design-gate-layout
description: Plan a gate dungeon, dungeon world, red-gate world, boss arena or overworld structure as a layout document (path, encounters, pacing, story in the space) before it is built.
---

# Designing a gate or arena layout (level designer hat)

Adapted from the level-designer role and team-level workflow in Claude Code Game Studios (MIT, see `.agents/CREDITS.md`).

Use this before a builder touches `GateDungeonArena`, a structure, a red-gate world or a boss arena. The output is a layout section in `DESIGN-DOCUMENT.md` (§9 for gates, §10 for arenas, §15 for overworld structures) or a numbered builder prompt.

## 1. The layout document

Each layout has:

- **Name and theme:** which dungeon world (Crystal Grotto, Sunken Ruins, ...) or which fallen civilization, and its palette from DESIGN-DOCUMENT §17.
- **Rank and size it applies to,** and the target clear time (for example: Small E about 5 min, Large S about 25 min).
- **Top-down sketch:** ASCII, one character per 4 blocks, with entrance, chambers, tunnels, side caves, treasure caves, boss cavern and exit rift marked.
- **Critical path:** the route to the boss. The player should always know which way is forward: light, a wider tunnel, crystals growing denser or a sound from ahead. No dead-end mazes on the critical path.
- **Optional paths:** side and treasure caves. Reward curiosity (chest, crystals, lore), never punish a player who skips them.
- **Encounter list:** a table of room, monsters (types and count), rank scaling, and what makes the fight different (height, water, narrow tunnel, ambush from above).
- **Pacing chart:** intensity 0-5 per room, as a text graph. Aim for a sawtooth: build, release in a quiet room, build higher. The quiet room right before the boss is required (a breather and a last chest).
- **Story in the space:** what the ruins say about who lived there, without text. Toppled statues facing the boss room, barricades, an abandoned camp. Ideas only from our own world, never copied scenes.
- **Sound cues:** where the ambience changes, where the boss is first heard. See `sound-and-music`.

## 2. Boss arenas

- Size the floor to the boss's longest attack plus room to dodge sideways (`game-feel` §4): at least 3 dodge lengths beyond the biggest sweep on every side.
- Keep the floor readable: flat or gently stepped, no tall grass hiding feet, light good enough to see wind-up poses.
- Pillars or cover only if the boss design uses them (a charge that breaks pillars, a ranged phase). Do not let a pillar make the fight trivial.
- No cheese spots: pillar-ups, 1-block gaps the boss cannot path into, water the boss cannot enter. Check each one.
- The entrance closes or the boss leashes; the exit rift opens on the dais (§9).

## 3. Minecraft limits

- **Worldgen features read only the 3x3 chunks around their origin** (AGENTS.md worldgen rule). A structure bigger than that must be a jigsaw/template structure or be built in the dungeon dimension, not a single feature.
- Dungeons live in instance slots in `projectzero:dungeon`. Keep a layout inside its slot's bounds and note the slot size it needs.
- Mob pathfinding: tunnels at least 2 wide and 3 tall for anything bigger than a zombie, and leave no 1-block steps a boss cannot climb.
- Sea gates: every room needs an air pocket the player can reach in under 15 s of swimming.
- Performance: count the blocks and lights you add. Note the expected block count so `balance-check`/playtests can compare.

## 4. Review a layout

When asked to review an existing layout: check each part above against the goals given, quote the goal, place every problem by room, and give a concrete fix for each (move, widen, add a light, swap a monster). Return findings, then let the owner decide.
