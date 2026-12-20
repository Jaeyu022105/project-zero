# Project Zero Roadmap

The build order, agreed with the owner on 2026-11-26. `DESIGN-DOCUMENT.md` says *what* each feature is; this file says *when*. Update the status marks as work lands. Split: **Gemini** = systems, data, saving, server logic. **Claude** = visuals, models, animation, world generation, structures, mobs, review and tests.

Status: ✅ done · 🔨 in progress · ⏳ next · ⬜ later

## Phase 0: Foundations
- ✅ Leveling, stats, status window (K)
- ✅ Random jobs by rarity at level 10
- ✅ Awakening Stone (2-block shrine), Awakening Shard, reroll
- ✅ Crystal formations (small / large / colossal), solid core, crystal clusters
- ✅ Reawakening vision (mirror sea, sea of cards, rarity aura)

## Phase 1: The System core
1. ✅ **Library domain job choice.** Grand library, orbiting face-down cards, flip reveal, freeze/timeout/logout safety.
1b. ✅ **Shard Vessel (charging shards for rarer rerolls), DESIGN-DOCUMENT.md §6.** Vessel item, data components, XP diversion on kill, 6 charge tier tables, weighted draw, tooltips, commands (Claude art/golden vision sea later).
2. ✅ **Skills foundation.** Mana & regen, cooldowns, 4 slots & Z/X/C/V keys, JSON skills, Skillbook item, job-reroll 3-skill retention, placeholder HUD (Claude HUD/icons later).
3. ✅ **Basic skills + one signature skill per job.** 4 basic skills (Dash, Second Wind, Focus, Bloodlust) + 10 job signature skills built & verified (Claude custom VFX later).
4. ✅ **Titles and milestones.** `MilestoneTracker`, JSON titles (`data/projectzero/titles/*.json`), 6 starter titles + `colossus_breaker` milestone skill, `/pz title` & `/pz milestone` commands, clickable `TITLE` field in `StatusScreen`.
4b. ✅ **Equipment and accessories** (gauntlets, rings, amulets, earrings, belts, charms with rolled stats, dropped by mobs), DESIGN-DOCUMENT.md §12. 8 active slots + locked Relic slot, `AccessoryData` component, `AccessoryMenu`/`AccessoryScreen`, `AccessoryLootModifier`, 9 starter items, `StatusScreen` `GEAR` button & `(+X)` bonus stats, `/pz gear roll` built & verified (Claude item art & worn arm models later).

## Phase 2: The world
5. 🔨 **New terrain:** 17 biomes built; polish pass on all of them, crater basins and unique blocks per biome in progress. Original note: medieval to comic-fantasy biomes (e.g. banner-dotted highlands, giant-mushroom woods, floating-rock fields, crystal tundra). Claude. *Needs the owner's OK on a biome library (TerraBlender), see Open decisions.*
6. ✅ **Gates, ancient/sea variants, aging & dungeon breaks:** free-floating rank-colored rifts (`GateRiftRenderer`), sea gates, carved stone-ring ancient gates (`AncientGate` + worldgen), `GateRank` & `MobScaling`, `XpRewards` rank & level-gap formula, gate aging surges/rank-ups (`projectzero:gateAging`, `AncientGate.setRank`), 5-wave + boss dungeon breaks (`projectzero:dungeonBreaks`), `/pz gate spawn|leave|age|break` & `/pz mob spawn`.
7. ✅ **First dungeon:** `projectzero:dungeon` void dimension, `DungeonSavedData` instance slots, multi-chamber remnant-world cave networks (`GateDungeonArena`, 8 world themes + flooded sea caves, mana crystal clusters, scattered chests, entrance return rift except S-rank, boss exit rift, and overworld gate closure / ancient ruin).
8. 🔨 **First gate monsters:** Rift Scavenger (`RiftScavengerEntity`), **Goblins** (`GoblinCutterEntity`, `GoblinSlingerEntity`, `GoblinHexerEntity`, `GoblinTotemBearerEntity`, `GoblinWarTotemEntity`, `GoblinPack` — E/D/C gates + Baobab Savanna/Tsingy spawns) and **Hobgoblins** (`HobgoblinShieldbearerEntity`, `HobgoblinSpearmanEntity`, `HobgoblinCaptainEntity`, `HobgoblinPack` — C gates with front-120° shield wall & horn formation) built with placeholder art (`TODO(claude-art)`); slimes, plants, Rootwalkers, orcs, Duskborn, wyverns remain (roadmap item 35 🔨). Phase 2 roster round 1 (2026-12-20, branch `claude/phase2-monsters-round1`): Crystal Gnawer, Lantern Crawler, Silkfang Brood + Loom Matron, Tusked Rampager, Gravemoth, Warg flanking; gate pools themed by world.
9. 🔨 **Hidden ruins and hidden dungeons:** physical **Hidden Dungeons** core behind gate boss caverns built (`gates/hidden/`, Great Stone Door, 3 pluggable rule rooms, Trial Room judgement window, multipart Trial Warden, `JobService.advance`, `/pz hidden force|room|reset`); overworld `projectzero:hidden_seal` trigger block + `/pz hidden place <rank>` kept for planned overworld ruin structures (Claude's overworld ruins & Hidden Dungeon art polish remain).
10. 🔨 **Civilizations (Settlements v2, Tier 1 built 2026-12-11):** data-driven 4-tier civilization ladder (`data/projectzero/civilizations/tier1..4*.json`), terrain-hugging `SettlementPlanner` + organic slope-limited roads/bridges, 4 biome palettes (`BiomeCivPalette`), 19-type modular building kit (`BuildingKit` / `BuildingRecipes`), and chunk-by-chunk `SettlementStructurePieces`; Tier 1 Frontier Town (160–220 blocks, 35–50 buildings, 25–40 NPCs with individual beds) built; Tiers 2–4 layouts & Claude architectural art polish remain.
11. 🔨 **NPCs with jobs and homes (Frontier Towns built 2026-12-11):** shared `npc/schedule/` system (`NpcSchedule`, `NpcPlaces` saved on NPC & `TownSavedData`, `NpcScheduleGoal`, `ScheduleRules`, `/pz npc schedule`), 6 Frontier Town civilian jobs (`FARMER`, `WELL_KEEPER`, `CARTER`, `SMITH_HELPER`, `SHOPKEEP`, `TAVERNKEEP`) with house beds & workplaces, Frontier Tavern building + Tavernkeep `TradeScreen` food/drink shop (`tavern_menu.json`) + live-world-state `TavernGossipService`, Association staff hours + Night Clerk, and Ysolde Varn's daily schedule (`TODO(claude-art)` / `TODO(claude-text)`). Higher-tier town professions & custom models remain planned.

## Phase 3: The Souls part
12. 🔨 **First boss:** Riftbound Sentinel built (`combat/enemy/` five-phase framework, two phases at 50% HP, stagger/riposte, `BossArenaLockService` + `rift_seal` dungeon lock/reset, boss bar, E..B land gates + break wave 5, `sentinel_crystal_plate` drop; placeholder art `TODO(claude-art)`); Ruinhorn, the Gatebreaker built as the A/S gate boss (2026-12-20); Varghast, the Unchained Wolf and his Chainpit built (2026-12-20); the other continent bosses remain.
13. 🔨 **Combat feel:** parry, poise, riposte, weapon classes, shields, armor weight, stamina bar, dodge roll with i-frames and Souls-style target lock-on (Y, can be turned off) are built.

## Phase 4: Beyond the gates
14. 🔨 **Red gates (Drowned Colonnade v2 built 2026-12-11):** rare C+ crimson rifts (`projectzero:redGates`) leading into `projectzero:red_gate` (4096-block regions, exit sealed until boss death) and **The Drowned Colonnade v2** (~1000 blocks across, `radius = 500`, chunk-by-chunk streaming `DrownedColonnadePlan`/`DrownedColonnadeChunkBuilder`, 8 districts, intricate detail layer, 24 mural tablets, 3 sealed vaults with distinct mini-bosses, 8 rubble-sealed hidden rooms, 24 caches, lazy proximity mob spawns, 3-bar **The Last Magistrate** boss, `/pz redgate plan|spawn|tp <world> [district]|reset`). Remaining: more fallen-civilization worlds & Claude art/lore pass.
15. 🔨 **New materials and weapon crafting:** Mana Crystal Shard & monster-part crafting recipes built (Weapon Oils, Awakening Shard synthesis, Sect Pills, Hunter/Mana Charms, Hobgoblin Kite Shield); custom stations & extra monster-forged weapons remain for Claude/future passes.
16. ⬜ **Weapon-themed mobs:** monsters whose drops are the parts for specific weapons.
17. ⬜ **Summons and pets**, DESIGN-DOCUMENT.md §13. Pets can start with the first gate monsters (Phase 2); job summons after the skills foundation and first mobs. Gemini: roster, AI, leveling, saving. Claude: creature models, summon sigil effects.

## Phase 5: Living civilizations (owner expansion 2026-11-27, DESIGN-DOCUMENT §16a to §18)
18. ✅ **Lowest-tier town (Frontier Town v2, rebuilt 2026-12-11):** data-driven Tier 1 settlement (`160–220` blocks across, `35–50` varied buildings across 19 types, `25–40` NPCs across 12 `TownJob`s each with their own real bed & distributed leisure perches), terrain-blending `SettlementPlanner` + organic slope-limited roads/bridges/terraced farms + piece-by-piece `SettlementStructurePieces`, 4 biome palettes (`BiomeCivPalette`), 1500-block gentle/water-adjacent spawn search setting world spawn inside the outskirts shabby shed (while the town itself is prosperous), Ysolde's cottage beside the sheds, Association Frontier Office on the Market Square, waypoint stones in every house & shed, `/pz town plan [tier]` & `/pz town build [tier] [name]`, backward-compatible with old v1 saves (`TODO(claude-art)` for building/biome palette polish). Higher tiers (2–4) have JSON data & hooks ready.
19. 🔨 **Hunter's Association:** Marks wallet, rank-based licenses, placeable Frontier Office building (`AssociationCharterItem`, `/pz association build`), staff NPCs (Receptionist, Quest Clerk, Appraiser, Lounge Hunters), wall Bounty Boards & stamped Bounty Slips, Appraiser material selling, server-wide Ranking Board, and reception-only desk are built (`TODO(claude-art)` for art polish); higher-tier buildings, working hours, hunter stores/butchery/training rooms, escorts, and wider quest content remain.
20. ⬜ **NPC roles** (blacksmith, artisan, merchant, guard, realtor, builder) and crafting stations (Synthesizer, skill workbench).
21. 🔨 **Minimap with quest markers**, Association quests: minimap/world-map objective hooks and the first eight Association quests are built; escorts and civilization discovery remain. Still planned: move it to the top left, detail/readability pass, Sense-scaled hostile sensing (DESIGN-DOCUMENT §11).
22. ⬜ **Trains between tiers**, then subways, craftable waypoint stones.
23. ✅ **Backpacks** are built. ✅ **Chosen-and-stacking skill retention on reroll** & **skill points / level-gated skill upgrades** backend (`SkillRules`, `PlayerSkills`, `SkillService`, `/pz skill upgrade|points|keep|kept`; Claude UI buttons in `SkillLoadoutScreen` later).
24. ⬜ **Land, apartments, builder schematics** with hologram and worker NPCs; magic stores, auctions, arenas; civilization-locked NPCs.
25. ⬜ **Continents** as dimensions, airports and planes, 5 mythical bosses per continent.
26. ⬜ **Cinematic texture pass.**

## Phase 6: Magic, continents and secrets (owner expansion 2026-12-02, DESIGN-DOCUMENT §9, §11, §13, §16g, §16h, §19, §20)
27. ⬜ **Pure magic combat** (DESIGN-DOCUMENT §19a, full plan `.agents/plans/MAGIC-COMBAT-PLAN.md` §13):
    - M1 🔨 Casting core: `MagicRules`, `CastService`, `CATALYST` class, wand and staff, Mana Bolt chain, Piercing Ray, spell projectiles, packets, Arcane test wand.
    - M2 🔨 Circles and cast poses v1, bolt and ray VFX, sounds.
    - M3 🔨 Wards: Lattice Ward, Perfect Ward, Ward Break, Mana Skin, Repulse, Blink.
    - M4 ✅ Shoulder camera, aim assist, spell wheel.
    - M5 ✅ School pack 1 (Arcane, Sun, Frost, Storm), reactions, environment bonuses, Arcane damage tag.
    - M6 ✅ Enemy casters and counters (Counterseal, Unweave, Mirror Ward, Goblin Hexer, Duskborn Spellblade, Rift Magus boss).
    - M7 ✅ Mana control: Veil, Ambush, Unveil, Mana Sense, veins and mana-dead zones.
    - M8 ✅ Progression: Mage Circles, Spell Analysis, attunement, mastery, Arcanist job, tier II-V spell upgrades (Circle Trials in M11).
    - M9 🔨 School pack 2: Hex, Soul, Blight, Geomancy, Spatial, Conjuration (tiers I-III built; tier IV+ to do).
    - M10 🔨 Off-hands and gear: tome, orb, catalyst cores, magic store.
    - M10b 🔨 Mage armor and clothing: robes, mantle, cape, Runeloom (in-game check pending).
    - M11 🔨 Mage faction and Circle Trials: the Azure Spire (tower, examiner, tailor, archivist), four-stage trials, tower standing, lessons, ultimates, Skill Workbench (in-game check pending).
    - M12 🔨 Cinematic ultimates with level-scaled size and healing terrain scars: all seven built (Skyfall, Starfall Lattice, Stormcall, Requiem Bell, Winter's Verdict, Dawnbreak, Aegis of Panels); the ritual camera pull-out and our own sounds to do.
    - M12b 🔨 Element specialty and weather-shaping zones: all six built (Conjure Tempest, Whiteout, Heatwave, Miasma, Eclipse, Spirit Tide); ground effects, Heatwave Burn +50% and a real cloud layer to do.
    - M13 🔨 Balance pass done on paper (sustained damage, tiers, bosses, zones; see HANDOFF); playtest tuning of wards and mana, and the art polish, to do.
28. 🔨 **Hidden dungeons** (renamed from Mirror Dungeons 2026-12-10): ✅ physical sealed-off hidden sections behind gate boss caverns, 3 rule rooms, Trial Room + Warden, 11 advanced job forms with signature skills, and Act II's scripted **Kneeling Court** are built; Monarch re-awakening route (`TODO(monarch-route)` + one-holder-per-server authority) and more rule rooms remain planned. ✅ **Sealed zones** (open-world dungeons) are built. Builds on roadmap item 9.
29. 🔨 **Map overhaul:** full-screen map, chunk discovery, regional charting and marker toggles are built; real continent shape/data remains planned.
30. ⬜ **Continent progression:** level bands, hostile traits, seals, boss locks. Lands with item 25.
31. ⬜ **Continent-select world creation screen.**
32. ⬜ **Raised dragon** summon and flight. After the Monarch path and job summons.
33. ⬜ **Plane takeover and the two hidden realms**, with airport NPC clues. After planes (item 25).

## Phase 7: Lords, beasts and monsters (owner idea 2026-12-04, DESIGN-DOCUMENT §22)
34. ✅ **Affinity 2.0:** every mob gets a kind (`MobKind`, `AffinityRegistry` JSONs), Frost and Blight elements, Slash/Pierce/Blunt from `WeaponClass`, melee+skill `[WEAK]`/`[RESIST]` scaling (`AffinityService`), 6 ailments (`AilmentService`), Sun/Frost/Blight weapon oils (`WeaponOilItem`), and Hunter's Notes bestiary (`HuntersNotes`, `/pz notes`, `HuntersNotesScreen`). Placeholder icons/screen styling `TODO(claude-art)`.
35. 🔨 **Monster families** in rounds (round 1 of the Phase 2 roster built: E-D beasts; next round 2 Scalekin, Vowless Knights, Rime Husk, Salt-walker): goblins and hobgoblins first, then slimes, mutated plants, Rootwalkers, orcs and wargs, Duskborn, wyverns. Needs the enemy attack framework (item 12). Codex/Gemini code, Claude art.
36. 🔨 **Sky Pillars set:** Hanging Mist Sect NPCs, lantern posts, daily schedule, ranks, standing/affinity, Thousand Steps, Sparring, Stillness (+ Mist Wraith), Stolen Relics, Elder's Lesson, all seven `SkillSource.SECT` techniques (including Mist Mirror), Mist Macaques, and **Houzhan the Cloudstep Ape** (lair lord, Phase 1/2, Mist Doubles, Pillarstone Staff, Stone Circlet, Founding Scripture) built (`sect/`, `mobs/ape/`, placeholder art `TODO(claude-art)`); monastery/lair structures, Pillar Way physics bridges, water-bridge trial, and Houzhan <20% bridge phase remain.
37. ⬜ **Biome lords** for the other biomes, each in a lair, with Association bounties.
38. ⬜ **The first continent's five mythical beasts:** Varghast (Fenrir-inspired), Trimaw (Cerberus-inspired), Nithrak the Root-Gnawer, the Coil Beneath the Bay, Glasswing the Crystal Dragon (raisable, item 32).

39. ⏳ **Mob art overhaul (Claude, owner 2026-12-05):** real 3D models with depth and detail, shaded skins and correct scale for the Sentinel, Scavenger, goblins, hobgoblins and every later mob; no scaled human bodies. Do this before more monster families get placeholder art.
40. ⬜ **World bosses live outside gates:** biome lords and mythical beasts sit in their own overworld structures, never in a gate or a dungeon break (DESIGN-DOCUMENT §22a).
40b. ⬜ **Shrines, sealed blades and hidden guardians** (DESIGN-DOCUMENT §28, owner reference set 2026-12-19): `GUARDIAN` companion kind and three guardians, the Chained Edge, the Unclaimed Blade and Aurieth, Cragperch towers, the Upturned Palms, the Moon Gate, the Spilled Stacks; the Bound Veilkeeper, Yaresh and the Suspended Saint come with the hidden realms, Act V and red gate worlds.
40c. ⬜ **Size check against the scale ladder** (DESIGN-DOCUMENT §17d, owner rule 2026-12-19, David and Goliath): most built bosses already fit; set the Last Magistrate to ~6 and give every new boss its target size, with multipart hitboxes over ~8 blocks and scaled attack JSONs, sounds and arenas.

41. ⬜ **Staffs and brooms** (DESIGN-DOCUMENT §22i): staff weapon family and a broom; monks use them instead of tridents.
42. 🔨 **NPC daily life for every NPC (Sect + Frontier Towns built 2026-12-11):** `SectSchedule` for Hanging Mist Sect + shared `npc/schedule/` for Frontier Townsfolk, Tavernkeep, Association staff/Night Clerk, and Ysolde Varn. Elves, dwarves, and higher-tier towns remain planned.
43. ✅ **Faction standing** (DESIGN-DOCUMENT §22i; built 2026-12-11): data-driven `data/projectzero/factions/*.json` (`hanging_mist`, `association`, `frontier_towns`, plus placeholder `elves` & `dwarves`), 7 bands (Hostile..Exalted), backward-compatible `NpcAffinity` wrapper, System band notices, gifts/trades/bounties/story/combat-assist/steal/attack/trial-fail hooks, shop price scaling, `StandingRequirement` gates on bounties/shops/sect lessons, `GRANDMASTER_BAND = EXALTED` hook, `StatusScreen` STANDING page (`PROTOCOL_VERSION` 48), and `/pz standing`. Placeholder icons `TODO(claude-art)`.
43b. ✅ **Floor-style towers & Thornkeep** (DESIGN-DOCUMENT §21c, §24f step 4; built 2026-12-11): physical walkable overworld floor tower structure (`projectzero:floor_tower` / `thornkeep`), 5 per-theme floor builders, unbreakable `rift_seal` shell, alternating stairwells behind server-wide Floor Seals, `BossArenaLockService` sealed Raid Doors, multi-bar `FloorBossController` with style shifts & guardian waves, **Briarhold, the Tower's Heart** 3-bar boss, Act III part 1 (*The Stillwater Draught* + Ysolde daily trainer), and `/pz tower build|floor|reset`. Placeholder art `TODO(claude-art)`.
44. 🔨 **Grandmaster paths (Hanging Mist Sect built 2026-12-11):** extensible `grandmaster/` `GrandmasterPath` data type (`hanging_mist` implemented + `elves` Spirit Affinity & `dwarves` hooks; `PROTOCOL_VERSION` 50), Exalted + all sect trials + Houzhan requirements, 1 path per character (switch resets old stat + 14d cooldown), 4 steps with 3-day cooldowns (*The Hundred Mornings*, *The Unfallen Step*, *The Master's Question*, and 3-bar non-lethal 15%-yield Sect Master duel using all 7 sect techniques with no consumables/mounts/summons), slow-growing **Martial Sum** 6th stat displayed on `StatusScreen` only for holders (`TODO(claude-art)`), `mist_grandmaster` title, and `/pz grandmaster`. Elven/Dwarven trials & Claude text/art polish remain planned.
45. ⬜ **Unique boss movesets** using each boss's body and arena (Houzhan's wall-to-wall leaps into a slam); our own moves, inspiration only.

46. ✅ **Much bigger gate portals (owner 2026-12-05; built 2026-12-07 at SMALL 5x7, MEDIUM 8x11, LARGE 12x16, owner may scale further later):** today's rifts are only 2x2 to 3x4 blocks (`GateSize` portal width/height). Target roughly SMALL 5x7, MEDIUM 8x11, LARGE 12x16, with the rift renderer, entry detection, terrain-safe placement, sea gates and the carved ancient-gate rings all rescaled to match. Claude polish task; test in game, since placement and the ancient rings depend on these numbers.

## Phase 8: Owner additions 2026-12-07 (DESIGN-DOCUMENT §23)
47. ⬜ **Open boss arenas:** an `OPEN` mode in `BossArenaLockService` (radius, leash, reset), for biome lords and mythical beasts.
48. ⬜ **Gate spawning by travel:** on by default, per-player rolls that grow with new chunks explored, a cap and spacing, quiet E/D gates that close on their own, rank shifted by biome danger. Owner to approve the numbers.
49. ⬜ **Melee and PvP overhaul:** whole-body motion, weapon-true rules (mass, reach, edge/point/flat, armor), giant-sword set, Souls rules for PvP. Stamina and dodge need the owner's OK.
50. ✅ **Guilds (built 2026-12-11, DESIGN-DOCUMENT §23d):** founding at Association Receptionist (C rank+, Friendly standing, placeholder Marks fee, banner emblem), 5 ranks & Master-editable permissions, Guild Hall Charter (`GuildHallClaims` ready for §16e plots), shared Guild Chest (3–6 rows), Marks bank, data-driven `guild_perks.json`, 2-day social gate claims on minimap & world map, `/g` guild chat + toggle, Ranking Board Guilds tab, `StatusScreen` GUILD page, 3 data-driven NPC guilds with lounge hunters, and `/pz guild`. Placeholder art `TODO(claude-art)`.
51. 🔨 **Wyverns 2.0:** wing-arm anatomy and detailed model (Claude art pass 2026-12-07), young-only taming, 3-day fed growth, saddle & inventory screen, Wyvernhide armor set & glide bonus, bone spear & greatsword, and momentum-based riding/flight + camera hooks built (2026-12-07). Remaining: Claude art/polish for saddle model, rider pose, Wyvernhide 3D armor models, item icons, stamina bar/screen styling, renderer `growthScale()` hook, and camera feel/wind streaks/water-skim splash.

## Later
- ⬜ **Music, once the mod is finished (owner 2026-12-04):** original boss and dungeon music made with ACE-Step 1.5 (MIT, free, local). Tracks: Riftbound Sentinel phase 1, phase 2, 50% transition sting, defeated sting; one ambience loop per dungeon world (8); gate rift hum. The owner's AMD RX 6650 XT isn't supported by ACE-Step's official Windows ROCm route, so the plan is acestep.cpp (Vulkan) on his PC, with acemusic.ai or CPU mode as fallbacks. Claude: setup, prompts, OGG conversion and loop prep. Codex (code only): `ModSounds`, `sounds.json` with `stream: true`, server-driven boss music (arena seal, phase change, death/reset), per-theme dungeon music. Setup guide and prompts: Claude Doc "Project Zero music with ACE-Step".
- Job trials and job upgrades, more jobs, bosses and biomes, mana crystal shard uses, the Monarch path.

## Open decisions (owner)
- ✅ **Accessory slots:** owner approved Curios 2026-11-26, but Curios for 1.21.1 is NeoForge-only, so we build our own 8 slots (saved with the player). Revisit if we ever move to NeoForge.
- ✅ **Biome library:** TerraBlender, approved by the owner 2026-11-26.
