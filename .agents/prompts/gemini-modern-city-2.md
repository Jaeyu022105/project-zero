# Gemini prompt: what is left of the modern city (§34e to §34h, §36)

Replaces `gemini-modern-city-structure.md` and `gemini-city-structure.md`; run neither of those. Codex already put a first lotus park, a first skywalk and a vending menu on `main` (commit `80e0385`), so this prompt asks only for what is missing: terraced streets, a skywalk and a park you can really walk through, and the bicycle. Claude is building the vending machines, escalators and elevators (§37), so they are not in here.

**When to run it:** any time after `01fc6917` is on `main`. Paste everything below the line into Gemini CLI, run from the repo root.

---

You are working on Project Zero, a Forge 1.21.1 Minecraft mod (gates and leveling, Souls-like bosses, towns that grow into cities). Read this whole prompt before you change anything. If a line here conflicts with what you think would be better, **follow this prompt** and write your idea in the report.

## 0. Rules for this session

1. **Start from the newest code.** `git checkout main`, `git pull origin main`. Then run `git branch -r --contains 01fc6917`. The list must include `origin/main`. If it doesn't, or git says the commit is unknown: **stop, change nothing, and say so.** If `git status` shows changes you didn't make, leave those files alone and never commit them.
2. **Work on `main` only.** Never force-push. Merge `HANDOFF.md`, `DESIGN-DOCUMENT.md` and `PROGRESS.md` by hand, never with `--ours` or `--theirs`. Stage files by path, never `git add -A`.
3. **Read first:** `AGENTS.md`, `GEMINI.md`, the last three `HANDOFF.md` logs, `DESIGN-DOCUMENT.md` §36 (continents), §34, §16a and §15b, `tools/scene/README.md`. Load `.agents/skills/forge-mod-dev/SKILL.md` and `.agents/skills/add-game-content/SKILL.md`.
4. **No terrain changes.** No terrain feature, biome, noise or carver. The city adapts to the land it gets. The only ground work allowed is what `SettlementGrading` already does around lots.
5. **No art.** No textures, models, icons or poses. Use the §34a blocks (`ModStreetscape`), which are finished. Anything new gets a placeholder and `TODO(claude-art)`.
6. **Second continent only, City and Metropolis only.** Tasks 2 to 4 build only where `plan.modern` is true **and** `plan.tier >= 3` (in the planner: `modern && tierNum >= 3`). `tier >= 3` alone also matches the kingdom's Ducal City and Royal Capital, which must get none of this. Where §34 still says "Tier 3-4" for §34e to §34h, this rule wins; correct those lines in §34 in your first commit.
   **Prove it after every task from task 2 on:** build kingdom cities with `tools/scene/CityDump.java` (`-Dcontinent=1`, tiers 3 and 4, seeds 5 and 9) and the second continent's small towns (`-Dcontinent=2`, tiers 1 and 2) before and after your change, from the same `main`. The output files must be identical. Put the result in your report.
7. **Chunk rules.** A piece reads and writes only its own chunk and the ones beside it. Fence, rail and stair shapes are set by hand, because world generation does not update them. A choice that must match across chunks comes from the lot's or plan's seed (`ModernBuildings.pick`), never from `ctx.rng`.
8. **Everything is walkable without jumping.** Height changes are half steps or stairs. The owner has already had to report bridges that could not be crossed.
9. **Do not touch** stations and rail (`worldgen/rail/`), bridges, combat, magic, mobs, airports, the plane and flights (`building/Airport`, `transport/`), the continent package (`worldgen/continent/`), `KingdomBuildings`, generated worldgen files, `WaterfrontPlanner`, or the promenade and railing code in `SettlementTerrainBuilder` beyond calling it. **Claude is working right now on** vending machines (`city/Vending*`, `client/VendingScreen`), subway stations (`SubwayStation`), the station templates (`tools/worldgen/stations*.py`), `CapitalBuildings`, and `officeBlock`, `departmentStore` and `shopRow` in `ModernBuildings`. Leave all of those alone.
10. **Don't invent features.** Put ideas under "Ideas, not built" in your report.
11. **Build with** `gradlew build` on Java 21. Don't push code that doesn't compile. Push to `origin main` and report the hash.
12. **Be honest about testing.** Report only what you ran, with its real output. Anything else is "not tested in game".

Do the tasks in order. Commit and push after each one.

## Task 1. Keep the park and the skywalk out of the kingdom

Both check city size only, so today they also appear in the first continent's kingdom cities.

- `SkywalkPlanner.place`: change `if (plan.tier < 3) return;` to `if (plan.tier < 3 || !plan.modern) return;`
- `SettlementPlanner`, the "quiet pond park" block that places `LOTUS_PARK`: place it only when `tier.modern()`. The lines after it must still run for kingdom cities.
- **Done when:** kingdom cities of tiers 3 and 4, seeds 5 and 9, contain no `LOTUS_PARK` lot, no `BOARDWALK_PLANKS` and no skywalk. This task is the one time kingdom output is meant to change. Take the "before" for rule 6 after this commit.

## Task 2. Terraced districts (§34e)

- In a modern Tier 3-4 plan, find blocks of homes on a slope of 4 to 14 blocks across the block. Line their lots up in rows along the slope, each row on its own level.
- Between rows: `TILE_TERRACE_WALL`, which already gets a stone balustrade.
- Each street up the slope gets a `TILE_STAIR_LANE` two wide beside it, with a landing at every row.
- Every home keeps a path to its door (`TILE_FOOTPATH` rules, §16a).
- **Done when:** in offline test cities on sloped land (`-Dcontinent=2`), every door in a terraced block can be walked to from the square without a jump. Write that check into `tools/scene/CityDump.java`.

## Task 3. Finish the skywalk (§34f)

`SkywalkPlanner` exists. In Claude's reading of it: it starts at the centre of the square and runs straight at the ridge, so it would go through buildings; nothing joins it to a street; and `HANDOFF.md` says no offline test city has produced one yet. Fix it, don't start again.

- Route: 60 to 160 long along the highest ridge inside the city radius or up to 40 blocks beyond it, at least 12 blocks above the square. It starts at the edge of the built area, at a street or footpath, never at the square. It must not cross any lot, the airport, the station, the rail line or a street. No ridge: no skywalk.
- Keep what it already builds: three wide, boardwalk planks with slabs for half steps, 1 to 5 blocks above the ground, posts every four blocks, railings on both sides, a lamp every 12.
- One 7 by 7 lookout with the clearest view of the square and two seats facing it. The railing goes round the end of the lookout too, so nobody walks off it.
- Posts on both sides of the deck, not one down the middle. Lamps stand beside the walking line, not in it.
- If a tree is in the way, move the route or remove the whole tree (`SettlementTreeCleanup`). Today it leaves logs standing in the deck.
- **Done when:** at least two of ten seeds tried produce a skywalk, and a walk check goes from the square to the lookout and back without a jump on each of them. Name the seeds in your report.

## Task 4. Make the lotus park walkable (§34g)

`ModernBuildings.lotusPark` exists. In Claude's reading of it, two places need a jump: the step from the street (floor 0) onto the boardwalk (floor 1), and the pond's stone rim, which stands two high right across the boardwalk at `z = 7`. The boardwalk also has no railing over the water.

- Bring the boardwalk up from the street with a half step, and open the rim where the boardwalk crosses it. The water must stay in.
- Railings on both sides of the boardwalk over the water, and round the pavilion deck except where the boardwalk joins it.
- `parkTree(ctx, 3, d - 4)` and `parkTree(ctx, w - 4, d - 4)` stand in the pond. Put them on the bank.
- Lamp posts there have no lantern on top: build them four high with a lantern, like the other promenade lamps.
- A paved path round the pond, with two café chairs on it. Keep the two leisure perches.
- Use `ModNature.LOTUS_PAD` and `ModNature.FLOWERING_LOTUS` in place of lily pads. Both blocks already exist, so no new lotus art is needed.
- **Done when:** a walk check goes from the street to the pavilion and back without a jump, and no water block of the pond touches air at its side or below it, in cities on three seeds.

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
