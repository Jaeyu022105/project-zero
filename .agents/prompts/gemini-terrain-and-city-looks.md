# Gemini task: terrain shaping and Tier 3-4 city looks

Read `AGENTS.md`, `GEMINI.md`, `HANDOFF.md` and **DESIGN-DOCUMENT.md §15, §15b and §16a** first. The rules from `.agents/prompts/gemini-12h-backlog.md` ("Rules for every task") still apply: build with the JDK 21 path, test in a loaded world, commits authored by Jaeyu022105 with no co-author or AI lines, no new dependencies. Pull the latest `origin/main` before you start and merge back into `main` when done (never resolve HANDOFF.md with `--ours`). Follow AGENTS.md "Owner rule: references are inspiration, not copies".

The owner sent a reference set on 2026-12-18 (clips of Terraforged/Tectonic-style terrain, an alpine valley, a rainy old-town street and a hillside port city). **Inspiration only: never copy a build, a preset or a datapack.** Change shapes and palettes so the result is ours. The owner liked the Terraforged-style landscape clip most, so Part A comes first. What it shows (stills): endless rolling hills under dense, even forest; meandering rivers and clusters of lakes seen from above; mist in the valleys; long snowy mountain ranges with a river winding down the valley between them; snow plains with peaks behind. That is the target feel, built from our own density functions, not a copied preset.

Claude already built (don't redo): the landmark system (`worldgen/landmark/`), three landmarks, and sea stacks on cool coasts (`SeaStackFeature`). Use `TownZones.touchesTown` for any new big feature.

## Part A: terrain (do this first)

Work in `data/minecraft/worldgen/noise_settings/overworld.json` and our density functions. Change one thing at a time and check it in a fresh world before the next; keep screenshots (F2) of before and after from the same seed and spot for the HANDOFF entry. Seeds `1`, `42`, `20261218`.

1. **Rolling forested hills.** Lowlands today are either flat or noisy. Add a gentle, long-wavelength roll (hills 6-16 blocks high, 150-300 blocks apart) to the inland lowlands, so forests and plains read as endless rolling country you can see far across. No new jaggedness. Plains keep open grassy rolls; forests stay dense over them.
2. **Meandering rivers and lake clusters.** Rivers that bend in wide loops through the lowlands, and groups of lakes linked by them (the aerial look of the clip), some lakes with a rocky bank on one side. Not just flat ponds. Either through the aquifer / fluid level settings or a lake feature placed before vegetation; your call, say why in HANDOFF. Lakes must never generate in towns (check `TownZones`).
3. **Exposed rock layers on cliffs.** Where the surface is steep, show banded rock (stone, andesite, tuff, a little calcite) in `ModSurfaceRules` instead of grass on vertical faces, so cliffs read as rock.
4. **Wider river valleys.** Rivers sit in valleys with sloped banks a few blocks wide, not trenches. Tune the river/erosion part of `depth`/`offset`, carefully.
5. **Taller alpine ranges with a tree line.** Peaks in the high-continentalness, low-erosion zones climb higher and sharper (we have height to y 383). Trees thin out above about y 200 and stop by about y 230; above that bare rock and snow (surface rules + a placement filter on our tree features; vanilla features must not be reordered, see the crash guard in §15).
6. **Do not** touch the tsingy needles or floating snow slabs in this task: the owner will send a separate prompt for those.

Test: fly over 2,000 blocks of each seed; no "Feature order cycle", no chunk errors in the log, towns and the spawn town still blend into the ground, `/locate structure projectzero:tiered_hollow` still finds sites (it needs fairly flat ground).

## Part B: Tier 3-4 city looks (after Part A is in)

Work in `worldgen/civ/` (`SettlementPlanner`, `BuildingKit`, `BuildingRecipes`, `BiomeCivPalette`, the tier JSONs). Tier 1-2 stay as they are. Leave `TODO(claude-art)` wherever a new block, texture or detailed façade is needed; Claude draws and polishes. Keep the town blending rules (§16a: no flat pads, roads follow the land).

1. **Terraced hillside districts.** On slopes, cities step up the hill in terraces held by stone retaining walls, with stair lanes between terraces and the civic buildings at the top.
2. **Harbour quarter** when the city touches the sea or a big lake: a stone quay along the water, timber piers, a dock crane (timber frame + chain), stacked crates and barrels, a fish market stall.
3. **Domed civic halls.** One or two big buildings with a dome. Our palette: weathered green copper or dark slate domes with a lantern on top, not blue wool.
4. **Tall tenement rows** (4-5 storeys) along main streets, with corner turrets on the corner buildings and shop fronts on the ground floor.
5. **Streets with kerbs.** Main streets of cobble with a raised kerb (slabs) and a gutter line, lamp posts at a steady spacing, a stone arch spanning the main road where it enters the city, and a plaza with a statue or fountain, benches, a post box and bins (props as simple block arrangements now, `TODO(claude-art)` for real models).

Test: `/pz town build 3` and `/pz town build 4` on a hillside and on a coast; walk every street; no floating props, no doors facing a wall, every house reachable. HANDOFF entry with screenshots, mark §15b "Terrain shaping and city looks" `[Built]`.
