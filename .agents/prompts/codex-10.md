# Codex task 10: unique blocks for two biomes (two stages)

You are a builder agent on **Project Zero**, a Minecraft 1.21.1 Forge mod. This starts DESIGN-DOCUMENT §15 "Unique blocks, plants, trees and foliage per biome", two biomes at a time.

## Setup
```
cd C:\Users\Jaime\Downloads\pz-codex-4
git fetch origin
git switch -c codex/10-biome-blocks origin/codex/9-worn-backpack
```
Read `AGENTS.md` (worldgen rule), `HANDOFF.md` (last 3 logs), `DESIGN-DOCUMENT.md` §15 (the unique-blocks bullet: nothing is decoration only), skills `forge-mod-dev`, `add-game-content`, `handoff-update`. Study `registry/ModNature.java`, Codex 5's wood sets (for the Thornwood set), `tools/textures/nature.py`, `tools/biomes/ours.py` + `gen.py`, `worldgen/DeadTreeFeature`, `ManaWasteFeature`.

## Rules
Commit only as `git -c user.name=Jaeyu022105 -c user.email=Jaeyu022105@users.noreply.github.com commit` with no AI lines. Push only to `codex/10-biome-blocks`, never force-push. Build with Java 21 (`$env:JAVA_HOME = "C:\Users\Jaime\AppData\Roaming\.minecraft\runtime\java-runtime-delta\windows\java-runtime-delta"; .\gradlew.bat build --no-daemon`), never commit a failing build. Original 16x16 textures by extending `nature.py`. Worldgen: features touch only 16 blocks around their origin; after worldgen changes run `ours.py` then `gen.py` (vanilla data in `..\mcmeta-1.21.1`, clone it with `git clone --depth 1 --branch 1.21.1-data https://github.com/misode/mcmeta ..\mcmeta-1.21.1` if missing; see `.agents/prompts/codex-1.md` for the exact commands) and `gen.py` must report no cycles. Every new block gets a crafting use (recipe), loot table, lang name, creative tab entry and tags.

## Stage 1: Bloodmoon Steppe
- **Blood grass** (short plant, dark red, replaceable like grass, drops red dye fibre `blood_fibre` with shears or rarely by hand) and **tall blood grass** (2 tall).
- **Thornwood**: a red, thorny tree species. Log, planks, stripped log, wood, slab, stairs, fence, fence gate, door, trapdoor, sapling, and `thornwood_thorns` (a leaf-like block of thorny twigs that hurts like a sweet berry bush when walked through). A crooked tree config or feature, a few per chunk in the biome.
- Uses: `blood_fibre` makes red dye and is a string substitute in one recipe (bow string or lead); planks follow the wood-set recipes.
- Add them to Bloodmoon Steppe (ground cover and trees) through `ours.py`.
**Checkpoint 1:** generators, build, commit `feat(nature): blood grass and Thornwood for Bloodmoon Steppe`, push. Past about 60% budget? Go to Finish.

## Stage 2: Mana Wastes
- **Mana glass** (a block that forms in blast craters: translucent violet, faint light 4; smelting amethyst shards + sand gives it too; uses: mana glass panes, and a recipe for a glowing `mana_lamp`).
- **Crystal moss** (a carpet and a full moss block, pale violet, glowing faintly, spreads like moss with bone meal; use: a crafting ingredient for `mana_lamp` and compost).
- Put mana glass into `ManaCraterFeature` bowls in place of tinted glass, and crystal moss patches on the ground in the biome.
**Checkpoint 2:** generators, build, commit `feat(nature): mana glass and crystal moss for Mana Wastes`, push.

## Finish
Append `### Session Log — 2026-11-29 (Codex 10: biome blocks)` to `HANDOFF.md` (changes, build and `gen.py` results, say plainly you couldn't look in game, what to check in `runClient` on a new world). Update `PROGRESS.md` and `DESIGN-DOCUMENT.md` §15 (mark the two biomes' unique blocks built). Commit `docs: handoff for Codex 10`, push, reply with stages done and budget left.
