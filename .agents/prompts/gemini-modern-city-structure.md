# Gemini prompt: modern city structure on the second continent (§34e to §34h, §36)

**Do not run.** Replaced by `gemini-modern-city-2.md` (2026-12-22): part of this is already on `main`.

Replaces `gemini-city-structure.md`. The owner decided on 2026-12-22 that the first continent is one huge kingdom and modern cities belong on the second continent (`DESIGN-DOCUMENT.md` §36), so everything here is for the second continent only.

**When to run it:** after the beasts prompt (`gemini-land-sky-myth-1.md`) is finished and pushed, and after the continent work is on `main` (commit `1a0cd5b`). Paste everything below the line into Gemini CLI, run from the repo root.

---

You are working on Project Zero, a Forge 1.21.1 Minecraft mod (gates and leveling, Souls-like bosses, towns that grow into cities). Read this whole prompt before you change anything. If a line here conflicts with what you think would be better, **follow this prompt** and write your idea in the report.

## 0. Rules for this session

1. **Start from the newest code.** `git checkout main`, `git pull origin main`. Then run `git branch -r --contains 1a0cd5b`. The list must include `origin/main`. If it doesn't, or git says the commit is unknown, the continent work is not on main yet: **stop, change nothing, and say so.** Do not merge that branch yourself. If `git status` shows changes you didn't make, leave those files alone and never commit them.
2. **Work on `main` only.** Never force-push. Merge `HANDOFF.md`, `DESIGN-DOCUMENT.md` and `PROGRESS.md` by hand, never with `--ours` or `--theirs`. Stage files by path, never `git add -A`.
3. **Read first:** `AGENTS.md`, `GEMINI.md`, the last three `HANDOFF.md` logs, `DESIGN-DOCUMENT.md` §36 (continents), §34, §16a and §15b, `tools/scene/README.md`. Load `.agents/skills/forge-mod-dev/SKILL.md` and `.agents/skills/add-game-content/SKILL.md`.
4. **No terrain changes.** No terrain feature, biome, noise or carver. The city adapts to the land it gets. The only ground work allowed is what `SettlementGrading` already does around lots.
5. **No art.** No textures, models, icons or poses. Use the §34a blocks (`ModStreetscape`), which are finished. Anything new gets a placeholder and `TODO(claude-art)`.
6. **Second continent only, City and Metropolis only.** Tasks 1 to 3 build only where `plan.modern` is true **and** `plan.tier >= 3` (in the planner: `modern && tierNum >= 3`). `tier >= 3` alone also matches the kingdom's Ducal City and Royal Capital, which must get none of this. Where §34 still says "Tier 3-4" for §34e to §34h, this rule wins; correct those lines in §34 in your first commit.
   **Prove it after every task:** build kingdom cities with `tools/scene/CityDump.java` (`-Dcontinent=1`, tiers 3 and 4, seeds 5 and 9) and the second continent's small towns (`-Dcontinent=2`, tiers 1 and 2) before and after your change, from the same `main`. The output files must be identical. Put the result in your report.
7. **Chunk rules.** A piece reads and writes only its own chunk and the ones beside it. Fence, rail and stair shapes are set by hand, because world generation does not update them. A choice that must match across chunks comes from the lot's or plan's seed (`ModernBuildings.pick`), never from `ctx.rng`.
8. **Everything is walkable without jumping.** Height changes are half steps or stairs. The owner has already had to report bridges that could not be crossed.
9. **Do not touch** stations and rail (`worldgen/rail/`), bridges, combat, magic, mobs, airports, the plane and flights (`building/Airport`, `transport/`), the continent package (`worldgen/continent/`), `KingdomBuildings`, generated worldgen files, `WaterfrontPlanner`, or the promenade and railing code in `SettlementTerrainBuilder` beyond calling it.
10. **Don't invent features.** Put ideas under "Ideas, not built" in your report.
11. **Build with** `gradlew build` on Java 21. Don't push code that doesn't compile. Push to `origin main` and report the hash.
12. **Be honest about testing.** Report only what you ran, with its real output. Anything else is "not tested in game".

Do the tasks in order. Commit and push after each one.

## Task 1. Terraced districts (§34e)

- In a modern Tier 3-4 plan, find blocks of homes on a slope of 4 to 14 blocks across the block. Line their lots up in rows along the slope, each row on its own level.
- Between rows: `TILE_TERRACE_WALL`, which already gets a stone balustrade.
- Each street up the slope gets a `TILE_STAIR_LANE` two wide beside it, with a landing at every row.
- Every home keeps a path to its door (`TILE_FOOTPATH` rules, §16a).
- **Done when:** in offline test cities on sloped land (`-Dcontinent=2`), every door in a terraced block can be walked to from the square without a jump. Write that check into `tools/scene/CityDump.java`.

## Task 2. The skywalk (§34f)

- New `worldgen/civ/SkywalkPlanner`. Pick the highest ridge inside the city radius or up to 40 blocks beyond it, at least 12 blocks above the square. None there: no skywalk. Keep it off the airport lot, the station and the rail line.
- A path 60 to 160 long, three wide, of `BOARDWALK_PLANKS` with `BOARDWALK_SLAB` for half steps, 1 to 5 blocks above the ground on dark log posts every four blocks. `BOARDWALK_RAILING` both sides. A `PROMENADE_LAMP_POST` with lantern every 12 blocks.
- One lookout deck, 7 by 7, at the point with the clearest view of the square, with two seats facing it.
- Stairs or a stair lane at both ends, joined to a street or footpath.
- Never cut a tree trunk without removing the tree (see `SettlementTreeCleanup`).
- **Done when:** a walk check goes from the square to the lookout and back without a jump.

## Task 3. Lotus park (§34g)

- New building type `LOTUS_PARK`, one per modern City or Metropolis, lot about 27 by 23, on level ground within 120 blocks of the square.
- Pond 1 to 2 deep inside a stone rim, watertight on every side. Lily pads for now, `TODO(claude-art)` for lotus flowers.
- Pavilion: four posts, `JADE_ROOF` hip roof, floor of `BOARDWALK_PLANKS`, reached by a three-wide boardwalk with railings.
- Paving paths, café chairs, promenade lamps, the town's own planted tree species. Two NPC leisure perches (§16b).

## Task 4. Working vending machine (§34h)

The machines already stand only in modern shop rows. Don't place more of them.

- `VendingMachineBlock` opens a small menu on right-click, from either half. Server-authoritative: the server checks distance, price and balance, takes Marks and gives the item.
- Stock and prices in `data/projectzero/vending/*.json`: three drinks and three snacks to start, using items the mod or vanilla already has. A machine's list comes from its position, so it does not change.
- Plain screen with `TODO(claude-art)`.
- **Done when:** buying with too few Marks, a full inventory, and from too far away each fail cleanly with no Marks lost.

## Task 5. Bicycle (§34h)

The item and entity work in every dimension. Don't place bicycles in towns.

- `BicycleEntity`, one rider, item to place and pick up, crafted from iron, leather and string.
- Speed: sprint speed ×1.6 on `ModCity` paving, asphalt and boardwalk, ×1.0 on grass and dirt, ×0.6 on sand and snow. Climbs half steps and slopes without stopping, stops at a full block. Coasts when you let go, does not turn on the spot.
- No attacking or casting while riding. A hit of any size puts the rider off, with no fall damage.
- Synced for Claude's model: wheel turn, steering angle, lean, pedalling. List the part names in a comment on the class.
- Numbers in `BicycleRules`.

## Report

1. Commit hash of each task.
2. What you ran and its real output, with the before and after comparison from rule 6.
3. What is not tested in game.
4. Every `TODO(claude-art)` with its file.
5. Ideas, not built.
