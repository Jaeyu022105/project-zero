# Gemini prompt: the sea depths (zones, first sea wave, leviathans) and the Mire Hydra

Owner idea of 2026-12-21, designed in `DESIGN-DOCUMENT.md` §33 (Claude). This is build step 1 of §33g. Run it on `main` at the commit "Design §33: the deep sea, the hydra and the mythic bestiary" or later. Paste everything below the line into Gemini CLI, run from the repo root (`C:\Users\Jaime\Downloads\project-zero`).

---

You are working on Project Zero, a Forge 1.21.1 Minecraft mod (Solo Leveling style gates and leveling, Souls-like bosses). Read this whole prompt before you change anything. If a line here conflicts with what you think would be better, **follow this prompt** and write your idea in the report instead.

## 0. Rules for this session (all of them apply to every task)

1. **Start from the newest code.** `git checkout main`, `git pull origin main`. `git log` must contain the commit "Design §33: the deep sea, the hydra and the mythic bestiary". If it doesn't, stop and say so.
2. **Work on `main` only.** Merge `HANDOFF.md`, `DESIGN-DOCUMENT.md`, `PROGRESS.md`, `ROADMAP.md` by hand when they conflict. **Never** `--ours`/`--theirs` on them.
3. **Stage files by path.** Never `git add -A` or `git add .`. Leave alone modified files you didn't touch.
4. **Read first:** `AGENTS.md`, `GEMINI.md`, the last three `HANDOFF.md` logs, and in `DESIGN-DOCUMENT.md`: **§33 (all of it, this is your spec)**, §17d (sizes and arena rules), §22b (affinities), §22d (lair rules), §30 (the `wave` package you build on). Load `.agents/skills/forge-mod-dev/SKILL.md`, `.agents/skills/add-game-content/SKILL.md` and `.agents/skills/game-feel/SKILL.md`.
5. **No art.** No models, textures, poses, icons or particle art. Use placeholder renderers (a scaled box or an existing model) and put `TODO(claude-art)` on every renderer, model layer, texture path and item model. Claude builds every model, texture and animation afterwards. You only add the **synced state** the animations need (listed per creature) and the part names in a comment.
6. **No terrain.** Do not add or change any terrain feature, biome, noise or carver. Zones are read from existing biomes and water depth. The drowned temple is a structure placed into existing marsh terrain (like other lairs).
7. **Original names only.** Use exactly the names in §33. No names, sounds or designs from any game.
8. **Don't invent features.** Only what this prompt asks. Ideas go under "Ideas, not built" in your report.
9. **Do not touch** combat movesets and `PlayerPoses`, magic, towns, trains, guilds, NPCs, wyrms (`mobs/drake`), or the existing §30 mobs except to reuse their base classes.
10. **Numbers live in `*Rules` classes** with a comment on intent (`SeaRules`, `HydraRules`), never inline.
11. **Build with** `gradlew build` (Java 21: `Downloads\project-zero-leftovers\build-main.bat`). Don't push code that doesn't compile.
12. **Push to `origin main` yourself**, report the hash, confirm with `git log origin/main -1`.
13. **Be honest about testing.** Only what you ran, with real output; "not tested in game" otherwise. Boot a dedicated server on at least two seeds.
14. **Dedicated server safety:** client code stays in `client/` and client-only registration.

## What the owner said (2026-12-21)

> oohh and maybe we can take inspiration from subnautica for sea monsters and also add a hydra, and other mythological beast and chinese beast inspiration

> for inspiration you dont need to change colors or blocks or shapes just change a few details and for terrain none at all just make sure it adapts our biomes

---

## Task 1. Sea zones (§33a)

**Files:** new package `com.projectzero.sea`: `SeaZone` (enum + `static SeaZone of(Level, BlockPos)`), `SeaRules`, `SeaEvents`; client `client/sea/SeaFog`.

- Zones exactly as the §33a table: SUNLIT_SHALLOWS, KELP_REACHES, THE_BLUE, THE_DROP, FROZEN_REACHES, OUTER_DEEP, plus NONE for non-sea water. Decide from the biome (use biome tags, including our Karst Tower Bay) and the **water depth above** the position (scan up to the surface, capped at 64 blocks). Cache per chunk section if it is costly.
- OUTER_DEEP: deep ocean farther than `SeaRules.OUTER_DEEP_RADIUS` (9000) from the continent centre. If there is a continent-centre helper already, use it; otherwise use world spawn and leave `TODO(continents)`.
- `/pz sea zone` prints the zone at the player's feet (op only).
- **Water fog by zone** (client): fog end distance multiplied by `SeaRules.FOG_SCALE[zone]` (1.0, 0.85, 0.6, 0.35, 0.7, 0.35). Night Vision and Conduit Power still apply on top. The Tideglass Helm (Task 3) moves one step lighter.
- **Breath:** in FROZEN_REACHES, air drains 1.5× unless open air is within 2 blocks above the head.
- Never break or place blocks for any of this.

**Acceptance:** `/pz sea zone` gives the right zone in warm ocean shallows, a kelp forest, deep ocean, an ocean ravine floor, frozen ocean, and Karst Tower Bay. Fog visibly closes in going down a ravine. Server boots without client classes.

## Task 2. A swimming base on the attack framework

**Files:** `wave/base/WaveSwimmer.java` (new, extends what `WaveHostile`/`WaveAnimal` do, using vanilla `WaterAnimal`-style 3D swimming: `WaterBoundPathNavigation`, a `SmoothSwimmingMoveControl`-like control, no drowning, slow death on land unless the kind says amphibious).

Shared pieces every sea creature uses:
- **Zone spawning:** a spawn rule that checks `SeaZone` and the depth band; register spawns through our existing wild spawn path (§31) or a biome modifier, whichever the §30/§31 mobs use. Respect the vanilla water-creature cap.
- **Grab and drag** (`SeaGrab`): holds a player in front of the mouth part, moves them along with the mob (server authoritative, synced position, the player can't swim out), deals damage over time, releases after N ticks, on a hit to a named part, or on X poise damage. Re-grab cooldown. Used by Kelpwarden, Hollowcry and the hydra.
- **Call sound** hook: a looped long-range positional sound event per leviathan (`projectzero:sea.hollowcry_call` etc.) audible to 128 blocks, played on a timer while it roams and faster when hunting. Register the sound events with `TODO(claude-sound)`; Claude makes the sounds. No HUD marker, no subtitles beyond the default.
- **Glow layer flag** in synced data so Claude's renderer can draw the glow at full bright in the Blue and below.
- **Boat grab:** if a grabbing mob targets a player in a boat, the boat breaks (drops as an item) and the player is grabbed.

## Task 3. Air items

- **Tideglass Helm** (helmet): +30 s of air (use `Attributes`/an effect that slows air loss, your pick, say which), lightens zone fog one step. Recipe: 3 barnacle shell (Task 4, Moorback) + 2 glass + 1 prismarine shard, shaped like a helmet.
- **Gillroot Draught**: 3 minutes of Water Breathing, sold by the herbalist (add it to the herbalist's existing trade list only), not brewable.
- Item models and textures: `TODO(claude-art)`.

## Task 4. The first sea wave (§33b)

Build each with its kind and affinity JSON (`data/projectzero/affinities/`), enemy attack JSONs (`data/projectzero/enemy_attacks/<mob>/`, five-phase format), loot table with its own parts (names below), lang lines, Hunter's Notes entry, spawn eggs. Sizes per §33f. Synced animation state: one `action` byte like the §30 mobs (IDLE, SWIM, ATTACK_x, GRAB, HURT, DEATH and the extra states listed).

| Mob | Zone / depth | Rank | Must do | Parts | Extra synced state |
|---|---|---|---|---|---|
| Puffbell (peaceful) | Shallows, Kelp, Frozen | — | swim into it: +6 bubbles of air once, then 60 s refill; harm pops it | puffbell_jelly | `full` |
| Lanternray (peaceful) | Blue, Drop | — | follows a swimming player 30–60 s; 25% of them swim to the nearest underwater cave air pocket or chest-bearing ruin within 48 blocks | lanternray_wing | `following` |
| Silt Snapper | Shallows, Kelp floors | D | buried HIDE state on sand/gravel (like `DelveEelEntity`), lunge when a player swims within 4 above, 30 ticks stuck after a miss | snapper_jaw | `buried`, `stuck` |
| Kelpwarden | Kelp | C | patrols kelp; SeaGrab drag 6 blocks into kelp; picks up dropped items/ore within 8 blocks and keeps them; drops them all on death | kelpwarden_hide | `carrying` |
| Platehead | Blue | C | rams from 10+ blocks; frontal non-Blunt hits deal ×0.2 (use the existing frontal-guard helper if the Scalekin has one); slow turn | platehead_helm | `charging` |
| Lampsnuffer | Drop | B | 40-tick glow wind-up then pulse in 10 blocks: removes Night Vision and Conduit Power for 6 s, drains 15 mana; a hit on the `eye` part during the wind-up or any Storm hit cancels it | snuffer_eye, snuffer_shell | `pulsing` |
| **Hollowcry** (leviathan) | edge of the Blue over the Drop | A | multipart (head + 4 links + tail, like `SerpentSegmentEntity`); roams a 64-chunk region, call sound; charge + SeaGrab (8 blocks down, 3 s shake); releases on a hit to the `maw` part or 25 poise; throat weak point ×1.75; loses interest outside its zones; one per region, a new one 3 in-game days after a kill | hollowcry_plate, hollowcry_hook, hollowcry_frill | `jaws_open`, `calling` |
| **Moorback** (gentle giant) | Blue | — | 40 long, slow loop, surfaces every 3–5 min so its back isle breaks the water; players can stand on its back (moving platform: carry standing players with it); no block placing on it; a loot cache on its back refilling each in-game week (loot table `moorback_cache`); shearing/using a pickaxe on its flank gives barnacle_shell (cooldown per player 5 min); when hurt it dives 5 min; never attacks | barnacle_shell | `surfacing`, `diving` |

The Moorback's back isle (coral, sand, 2–3 small trees, a wrecked rowboat) is **part of its model**, not blocks. Claude draws it. For you: the walkable surface is a box collider at the right height.

**Acceptance:** each spawns in its zone on a fresh world (`/pz sea zone` to check), attacks/behaves as listed; Hollowcry's call is heard before it arrives; a Hollowcry grab on a player in a boat breaks the boat; standing on a Moorback carries the player along without jitter on a dedicated server with a second client.

## Task 5. Vashra, the Mire Hydra (§33d)

**Files:** `mobs/hydra/`: `MireHydraEntity`, `HydraHeadPart` (part entity, like `TitanPartEntity`), `HydraRules`, `HydraCapstoneBlock`, `HydraBrazierBlock`; lair structure `mire_hydra_temple` in Sunken Ruins Marsh registered with the lair framework (`lairs/`, `LairLord`, `/pz lair test mire_hydra`).

Follow §33d exactly. The parts that are easy to get wrong:
- **Heads are part entities with their own health.** Body has the boss bar. Body takes ×0.5 while more than 3 heads live.
- **Severed → stump → regrow two** after `HydraRules.REGROW_TICKS` (240) unless **cauterised**: any SUN damage tag, Burn ailment (`AilmentService`), fire aspect weapon, flaming arrow, fire charge, a torch or flint and steel used on the stump part, or a weapon set alight by a brazier. Cauterise is a flag, ignoring the Aquatic Sun resistance. Cap at 9 heads; at 9 regrowth stops and attack speed goes up 20%.
- **The Elder Head** can't be severed until the body is under 15%. When it falls it regrows the hydra to 40% in 20 s unless a player channels a `HydraCapstoneBlock` next to it for 2 s (interrupted by damage). Sealing ends the fight as a kill (normal lair death, drops, first-kill trophy).
- Phases at 60% and 25% as §33d. Phase 2 moves the body into the centre pool and makes heads emerge from the side pools (teleport the head anchors between pools, with a splash tell of 15+ ticks).
- **Braziers:** right-click with a torch to light; touching a lit brazier with a held melee weapon sets it alight for 10 s (counts as cauterising).
- Attacks (JSON, five-phase): `head_barrage`, `neck_sweep` (not parryable, jumpable), `bog_spit` (poison puddle 6 s), `drag_under` (SeaGrab into a pool, 2 s), `rearing_crash` (wave, knockback, stagger, long recovery).
- Arena: 60 across, centre pool + 5 side pools, colonnades, 6 braziers, 3 capstones. Clearance check at spawn per §17d. Reset and seal per lair rules.
- Drops: first kill `elder_hydra_eye` (accessory, regen after damage, off while Burned); always `hydra_fang`, `peat_crust_plate`, `regrowth_gland`, Awakening Shard. Hunter's Notes line "burn what you cut".
- Synced state for Claude's animation: per head `alive/stump/regrowing`, head count, `submerged`, `rearing`.

**Acceptance:** `/pz lair test mire_hydra`: cut a head without fire, two grow back in 12 s; cut one and burn it, none grow back; at 9 heads it stops growing; body damage is halved with 4+ heads alive; the Elder Head regrows the hydra unless a capstone is used; the fight resets if the player dies or leaves.

## Task 6. Docs

- `HANDOFF.md` session log; mark what you built in `DESIGN-DOCUMENT.md` §33 with **[Built]** and the class names, the way §30 does; update `PROGRESS.md` lists.
- In your report, list every `TODO(claude-art)` and `TODO(claude-sound)` you left, with file and line.
