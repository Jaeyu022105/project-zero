# Codex task 11: unique blocks for two biomes (two stages)

You are a builder agent on **Project Zero**, a Minecraft 1.21.1 Forge mod. This starts DESIGN-DOCUMENT §15 "Unique blocks, plants, trees and foliage per biome", two biomes at a time.

## Setup
```
cd C:\Users\Jaime\Downloads\pz-codex-4
git fetch origin
git switch -c codex/11-biome-blocks origin/codex/10-biome-blocks
```
Read `AGENTS.md` (worldgen rule), `HANDOFF.md` (last 3 logs), `DESIGN-DOCUMENT.md` §15 (the unique-blocks bullet: nothing is decoration only), skills `forge-mod-dev`, `add-game-content`, `handoff-update`. Study `registry/ModNature.java`, Codex 5's wood sets (for the Thornwood set), `tools/textures/nature.py`, `tools/biomes/ours.py` + `gen.py`, Codex 10's Bloodmoon and Mana Wastes blocks (same pattern), `worldgen/SaltPoolFeature`, `SaltMoundFeature`, `GiantBambooFeature`.

## Rules
Commit only as `git -c user.name=Jaeyu022105 -c user.email=Jaeyu022105@users.noreply.github.com commit` with no AI lines. Push only to `codex/11-biome-blocks`, never force-push. Build with Java 21 (`$env:JAVA_HOME = "C:\Users\Jaime\AppData\Roaming\.minecraft\runtime\java-runtime-delta\windows\java-runtime-delta"; .\gradlew.bat build --no-daemon`), never commit a failing build. Original 16x16 textures by extending `nature.py`. Worldgen: features touch only 16 blocks around their origin; after worldgen changes run `ours.py` then `gen.py` (vanilla data in `..\mcmeta-1.21.1`, clone it with `git clone --depth 1 --branch 1.21.1-data https://github.com/misode/mcmeta ..\mcmeta-1.21.1` if missing; see `.agents/prompts/codex-1.md` for the exact commands) and `gen.py` must report no cycles. Every new block gets a crafting use (recipe), loot table, lang name, creative tab entry and tags.

## Stage 1: Salt Mirror Flats
- **Salt block** (white-pink crystalline stone; with polished salt, salt bricks, slab, stairs, wall), and **salt** item (from mining salt block or salt crust; uses: preserves food, a recipe turning `raw_beast_meat` + salt into `salted_meat` that keeps well and feeds more, and salt bricks).
- **Brine reeds** (2-tall reed plant growing in the shallow mirror water, waterloggable lower half; drops `brine_reed`, used for paper and a woven `reed_basket` block/storage-style decorative block with a recipe).
- Use salt blocks in `SaltMoundFeature` cones and as rocks in the flats; brine reed patches at pool edges, via `ours.py`.
**Checkpoint 1:** generators, build, commit `feat(nature): salt blocks and brine reeds for Salt Mirror Flats`, push. Past about 60% budget? Go to Finish.

## Stage 2: Spirit Bamboo Sea
- **Spirit bamboo planks** and set (planks, slab, stairs, fence, fence gate, door, trapdoor) crafted from the pale node blocks or a new `spirit_bamboo_block` harvested from the giant culms (change `GiantBambooFeature` to use it for culms if it fits the look; keep it pale green-gold).
- **Lotus pad** (lily-pad-like, with a pink lotus flower variant giving pink dye) on still water in the biome, and **paper lanterns** (`spirit_lantern`, hanging or standing, light 13, recipe with paper + spirit bamboo) used in place of vanilla lanterns in the lane stone lanterns.
**Checkpoint 2:** generators, build, commit `feat(nature): spirit bamboo set, lotus and lanterns`, push.

## Finish
Append `### Session Log — 2026-11-29 (Codex 11: biome blocks)` to `HANDOFF.md` (changes, build and `gen.py` results, say plainly you couldn't look in game, what to check in `runClient` on a new world). Update `PROGRESS.md` and `DESIGN-DOCUMENT.md` §15 (mark the two biomes' unique blocks built). Commit `docs: handoff for Codex 11`, push, reply with stages done and budget left.
