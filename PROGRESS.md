# Project Zero Progress

Where the project stands against the plan, in one page. `DESIGN-DOCUMENT.md` is the plan (what we're building), `ROADMAP.md` is the build order, `HANDOFF.md` has the details of every session. This file is the short answer to "what's done, what's happening, what's next".

**Every agent keeps this file current** (AGENTS.md §3): when you finish or start a piece of work, move it between the lists below, and when the owner adds to the plan, add a line to the plan log at the bottom in the same commit as the design doc change.

Last updated: **2026-12-05**

---

## Done

**Character and the System**
- Leveling 1 to 100, XP from every mob (gate monsters ×3, bosses ×10), 5 points a level, soft-capped stats, status window (K).
- Random jobs by rarity at level 10, chosen in the Library domain (orbiting face-down cards).
- Skills: mana, cooldowns, 4 basic skills, 10 job signature skills (with Shadow Step afterimage first draft on `gemini/sealed-zones`), Skillbooks, Skills window with 3 presets (J, R to cycle).
- Titles and milestones, milestone skills.
- System notices (bottom right), level ceiling at 100, storming a breaking gate, corruption spread around dungeon breaks, fireflies.
- Top-right minimap (first version): north-up terrain, rank-colored nearby gates, player dots, objective-marker hook, biome tint, coordinates, and cave layer.
- Codex 13 foundation: single-player map tiles key off the save folder; jumps, directional flight and custom-shield guard poses have first-pass animation fixes; Marks wallet and commands; Association reception counter (`AssociationDeskBlock`, non-craftable), rank license, rank-based selling and eight starter Association quests with saved objective progress.
- Hunter's Association Frontier Office (`main`, §16c): placeable 23×17×8 Frontier Office building (`AssociationCharterItem`, `/pz association build [facing]`, `AssociationBuilder` rotated to all 4 facings), four staff NPC roles (Receptionist, Quest Clerk, Appraiser, 3 Lounge Hunters), joined cork Bounty Board wall with free-pinned tilted notices (`BountyBoardRenderer`), pinning slips back onto the board (with 5s abandon confirmation for active stamped slips), map-style first-person bounty slip reading (`BountySlipView` + `BountySlipHandRenderer` + third-person hold pose + live quest progress sync), server-wide Ranking Board (`AssociationRankingData`), and reception-only desk screen (`TODO(claude-art)` for slip paper face, target sketches, and board notice/pin polish).
- Reusable NPC dialogue & Association buy/sell trading (`main`, §16, §16c): server-authoritative `npc/dialogue/` framework (`DialogueSpeaker`, `DialogueService`, `DialogueScreen` with typewriter reveal, side-stacked choices, 6-block auto-close, NPC facing), stateful dialogue trees for all four Association staff roles (register, license reissue confirm, rank progress, bounty stamp/deliver/turn-in/abandon, non-repeating rumors, variant-voiced advice), and `TradeScreen` (BUY + SELL tabs) with data-driven `frontier_supplies` shop, per-player daily stock (`projectzero:shop_stock`), and rank-locked offers (`TODO(claude-art)` for dialogue box and trade screen polish).
- Combat review fixes (Codex 12, `codex/12-world-map`): weapon draw-window prediction, old-item classification, bash/riposte separation and held-shield validation, and attack-speed-scaled tool wind-ups.
- World map and discovery (§11, Codex 12): server-saved per-player/per-dimension chunk discovery, regional map charting, loaded-chunk-only cached terrain tiles, full-screen `M` map with pan/zoom, known gate/waypoint/zone/objective/player markers and toggles, and discovered terrain on the minimap.
- Waypoint stones (§16f): craftable rune marker, dimension restrictions, per-dimension saved locations, player attunement, owner rename/delete controls in the list, validated safe travel with cooldown, and cyan minimap markers.
- Equipment: 8 accessory slots with rolled stats, mob drops, GEAR screen.
- Awakening Stones and crystal formations, Awakening Shards, Shard Vessel charging, Reawakening vision, reroll that keeps 3 random skills.
- Monster parts and monster crystals: player-kill drops from vanilla mobs, rank-scaled part rolls, rank-matched gate crystals, cooking recipes, original textures, sell values and tooltips (§18).
- Companions foundation and screen: saved summon/pet roster, Spirit Hound leveling hook, Beastcaller-only SUMMONS screen, random companion stat growth, server-validated stat spending, Bond Crystal reset, and stored/displayed gear slots (§13).
- Backpacks (§12): Leather Satchel (9), Hunter's Pack (18), and Rank Pack (27), with recipes, original placeholder icons, a dedicated persistent equipment slot, item-owned container contents, B-key menu and server-side no-nesting/capacity rules.
- Backpack screen fix: System-style player inventory and hotbar slots at the real menu positions, clear divider/label spacing, and a cyan hover treatment.
- Worn backpacks: original 64×32 textures and distinct third-person satchel, bedroll pack and crystal-trimmed rank pack models; tracking clients sync the equipped pack, with step bounce, turn sway, landing settle and a quiet opening rustle.
- Weighty melee attacks: client wind-ups by weapon weight, server-validated strike-frame hits, keyed first/third-person poses, and impact feedback; block breaking remains immediate.
- Parry, poise, riposte and hard-start backend (`gemini/sealed-zones`, §10, §2): server-authoritative guard/parry timing (Sense + Agility window, plain block, block/whiff recovery, 1-tick release fix, `/pz parry debug`), transient mob poise/stagger (keeps gravity/knockback and reload safety, 3-parry boss stance break, `/pz poise`), `ParryableAttack` rules + unparryable tags + `markUnparryable` boss API, 20t riposte finisher (`MeleeAttackPacket` hook), `HardStartRules` (`projectzero:hardStart` gamerule), and `/pz combat dummy`.
- Weapon classes (`gemini/weapon-classes`, §12b): 16 melee classes (`WeaponClass`, `WeaponClassRules`, `#projectzero:weapon_class/*` item tags with vanilla swords/axes/mace/trident/tools), class-driven wind-ups, poise damage, transient `ENTITY_INTERACTION_RANGE` reach bonuses, hammer/mace 3x guard-break poise hook, and gray `Class: <Name>` item tooltips (`TODO(claude-art)` for per-class swing poses).
- Hunter shields (`gemini/weapon-classes`, §12b, §10): `buckler`, `round_shield`, `kite_shield`, `tower_shield` (`ShieldKind`, `ShieldRules`, `HunterShieldItem`, crafting recipes, 3D front/back models with a grip and vanilla-style hand placement from `tools/textures/shields.py`), parry window/plain-block/projectile/raised-slow trade-offs, and shield bash via `MeleeAttackPacket` (`TODO(claude-art)` for the bash pose).
- Armor weight & player poise (`gemini/weapon-classes`, §12b): `ArmorWeight`, `ArmorWeightRules`, `#projectzero:armor_weight/{light,medium,heavy}` tags, transient movement-speed & knockback-resistance modifiers, `PoiseRules.playerPoise` melee wind-up interrupt thresholds, parry window +1/-1 and heavy +1 wind-up penalty, and `ARMOR: <WEIGHT>` on `StatusScreen` (`TODO(claude-art)`).
- Slashes on the run (`gemini/weapon-classes`, §12b): sprinting melee hits keep sprint without flicker (`SPRINT_KEEP`), add a class-scaled forward lunge (`WeaponClassRules.runLunge`), keep normal hunger drain, and play `PlayerAnim.RUN_SLASH` placeholder (`TODO(claude-art)` for legs-still-running animation).
- Skywood and Baobab building sets: stripped logs, wood, slabs, stairs, fences, gates, doors, trapdoors, buttons, pressure plates, feature-growing saplings, crafting, loot, tags, original textures and item-specific placement animations (§15).
- Player animations for every movement and held item; enemy blood and skill marks; boss weakness table.
- Enemy attack framework, first gate boss & first gate monster (`main`, §10, roadmap 8 & 12): data-driven five-phase `combat/enemy/` state machine (`EnemyAttack`, `EnemyAttackRegistry`, `EnemyAttackController`, `EnemyApproachGoal`, `/pz enemy debug|attack <id>`), **Riftbound Sentinel** (`projectzero:riftbound_sentinel`, two phases at 50% HP, boss bar, dungeon tunnel `projectzero:rift_seal` lock + reset via `BossArenaLockService` + `DungeonSavedData`, E..B land gates + dungeon break wave 5, `sentinel_crystal_plate` drop), and **Rift Scavenger** (`projectzero:rift_scavenger`, pack 2-attacker cap, pounce whiff backoff, E..C gate pool, `scavenger_talon` drop). Placeholder models/skins/poses/textures marked `TODO(claude-art)`.
- Goblins & Hobgoblins pack-role monsters + framework pack upgrades (`main`, §10, §22f, roadmap 8 / 35): ranged projectile attacks (`projectzero:sling_stone`, aim-locked at signal, shield-blockable, parryable), shared per-target attack tokens (`EnemyAttackTokens`, separate melee/ranged pools), knockback on hit, load-time range-gap check; **Goblins** (Cutter with 15% theft + NBT persistence, Slinger, Hexer LOS curse, Totem-bearer + 3-hit/1-hammer `GoblinWarTotemEntity`, `GoblinPack` leader/half-dead flee, E/D/C gate packs & Baobab Savanna/Tsingy natural E-rank spawns); **Hobgoblins** (Shieldbearer front-120° shield wall with bounce & triple-poise hammer guard-break, Spearman behind shieldbearer, Captain 40t horn + armor buff + shield-wall formation + 2-token swings, C-rank gate squads); `/pz mob pack goblin|hobgoblin <rank>`, 5 Appraiser parts (`goblin_ear`, `hexers_charm`, `totem_shard`, `hobgoblin_shield_boss`, `captains_horn`). Placeholder art marked `TODO(claude-art)`.
- Hanging Mist Sect NPCs, ranks, trials & techniques (`main`, §22c, §21b, roadmap 36): `projectzero:sect_member` (10 roles) anchored to `projectzero:sect_post` (plus `steps_foot` and `stillness_seat` structure markers), daily routine (`SectSchedule`), Herbalist `sect_herbs` pill shop (`clear_breath_pill`, `steady_root_pill`, `light_body_pill`), `/pz sect camp|rank|reset`, reusable `NpcAffinity` warning/cold-shoulder, `SectRank` progression + daily chores + 4 rank titles + `StatusScreen` sect line, 4 trials (Thousand Steps, C-rank non-lethal Senior Disciple Sparring, dusk-to-dawn Stillness vs `projectzero:mist_wraith` with seated parry/riposte, Elder's Lesson), `SkillSource.SECT` (survives job rerolls), and 6 learnable techniques (Cloud Step, Falling Leaf, Still Water Breath, Iron Palm, Rooted Stance, Ninefold Staff + locked `mist_mirror` placeholder). Placeholder art marked `TODO(claude-art)`.

**Gates and dungeons**
- Rank-colored rifts with a dark throat filling the circle and inward mana streams; sea gates; ancient stone-ring gates with carved rank-lit stone details and terrain-safe placement.
- Dungeon dimension: big multi-chamber cave dungeons in 8 world themes, mana crystals, chests, return and exit rifts.
- Gate aging (surges, rank-ups) and dungeon breaks (waves plus a boss outside).
- Sealed zones (`gemini/weapon-classes`, §9): B/A/S natural-spawn open-world domes (15/20/25% chance, `projectzero:sealedZones` gamerule), 10s warning shimmer, cylinder+hemisphere dome pushback & Ender Pearl/Chorus/Waypoint/Gate/dimension-travel blocking, ring-by-ring terrain corruption, active-player wave spawning (`>= 16` blocks from players, `#projectzero:sealed_zone_immune`), zone boss spawn with lost-boss respawn recovery, boss-death clearing with Awakening Shard + bonus chest (rank-weighted Skillbook roll) + 45s outer-ring-first healing, reload persistence, `/pz zone` commands, and rank-colored minimap rings (`TODO(claude-art)` for dome/sky/minimap visual polish).

**World**
- Large biomes, taller terrain (to y 383), detail on 36 vanilla biomes, roots on vanilla trees, falling leaves.
- 17 biomes of our own: Capwood, Elderwood (with World Trees), Sky Pillars, Skyfall Isles (with Skywood), Cloud Forest, Baobab Savanna, Tsingy Blade Forest, Karst Tower Bay, Salt Mirror Flats, Geyser Basin, Ice Cathedral, Crystal Tundra, Mana Wastes, Bloodmoon Steppe, Spirit Bamboo Sea, Sunken Ruins Marsh, Shattered Sky Plateau.
- **Bloodmoon Steppe unique blocks [Built] 2026-11-29:** blood grass, blood fibre recipes and the Thornwood tree/building set, with crooked-tree worldgen and damaging thorns. **Mana Wastes unique blocks [Built] 2026-11-29:** light-4 mana glass and panes, a shard/sand mix smelted into glass, mana lamp, and bonemeal-spreading crystal moss/carpet registered for composting and placed in craters/on the ground. **Salt Mirror Flats [Built] 2026-11-29:** salt block and brick set, salt mining, preserved-meat recipe, brine reeds and woven baskets. **Spirit Bamboo Sea [Built] 2026-11-29:** harvestable culm block and bamboo building set, lotus patches and pink dye, light-13 lanterns in grove lanes.

## In progress

- **Minimap rework and slanted HUD [Implemented, build pending] 2026-12-03** (§11): the minimap turns with the view (N key or `ui.minimapNorthUp` for north-up), has a bold outlined center arrow, a compass bezel with turning N/E/S/W, smooth sub-block movement, other players as facing arrows, and a slanted area tab that slides in on a new biome or sealed zone. HP and MP moved to a slanted player frame top left, with party rows ready for a future party system. Needs a build and an in-game look on the owner's PC.
- **Animation polish [Implemented, build passed] 2026-12-01:** stronger walk/run, sprint, idle, jump, fall, landing, crouch and turning accents in first and third person; distinct block/entity interactions and block placement; unique poses for 14 active skills; full-body sword/axe/slam chains with torso bracing and leg counter-steps; Colossus Breaker hit and ground wave aligned to its strike pose, with block debris and nearby camera quake. Build passed with the owner's Java 21 runtime; in-game review is still pending.
- **Gemini's reset backlog** (`.agents/prompts/gemini-reset-backlog.md`): Tasks 1 to 6 are done on their task branches (System notices bottom right, level ceiling at 100, storming a breaking gate, corruption spread, fireflies, companions foundation and screen). Task 7 (bamboo and plateau polish) moved to Claude.
- **Spirit Bamboo Sea polish [Built] 2026-11-27:** thick 2x2/3x3 culms with node rings, per-grove lean and height, leaf sprays, noise lanes with stone lanterns (now fitted with Spirit Lanterns), moss floor; biome enlarged by mapping Flower Forest to it.
- **Shattered Sky Plateau polish [Built] 2026-11-27:** flat table, stepped misty chasms, big slabs and arches (in-game look not yet checked).
- **Unique blocks, plants, trees and foliage per biome** (DESIGN-DOCUMENT §15): Codex 10 built the Bloodmoon Steppe and Mana Wastes blocks; Codex 11 built Salt Mirror Flats and Spirit Bamboo Sea. Remaining biomes still need their unique craftable plants, foliage, trees or minerals.
- **Claude, polish pass on every existing biome** (DESIGN-DOCUMENT §15): built rounds 1 to 4 cover Bloodmoon Steppe, Baobab Savanna, Salt Mirror Flats, Geyser Basin, Crystal Tundra, Mana Wastes, Capwood, Elderwood, Cloud Forest, Ice Cathedral and Sunken Ruins Marsh. The separate Codex pass completed the remaining four: Sky Pillars arches and valley boulder heaps; Skyfall Isles splash pools and sky fragments; Tsingy weathered needle tips, rubble and slot pools; Karst Tower Bay low sand-coved islets and sea arches. The Spirit Bamboo Sea and the Shattered Sky Plateau each have their own polish thread.
- **Codex art pass 4, fantasy block reshapes [In progress]** (§17): textures and non-cube models for the spirit lantern, mana lamp, open reed basket, lotus pads/bloom, brine reeds, thornwood thorns, firefly bush, mana crystal cluster, and waypoint stone. Corrected generated UVs, double-plant halves, overlapping parts, rune depth, duplicate texture generation, and mana-glass block model binding; build and asset parsing pass. Final in-game placement review is pending. The separate gate portal/FX update now has a centered, opaque planar face with dark faceted blocks pulsing in and out, bilateral inward mana streams, refreshed carved-stone/paving details, and terrain-safe placement; inspect it in game.
- **Cinematic block texture refresh [In progress]** (§17): added the pixel-art style guide, shared Pillow helpers and contact/tiling/animation sheets. Refreshed custom wood sets, biome stone/crystal/moss/salt/plant textures, System blocks and rank portal animations; the gate has an opaque planar face with numerous smaller, randomly scattered dark blocks fluctuating through it, plus raised outer lips. Species foliage and saplings have distinct forms, leaf canopies use translucent species-specific full-face patterns with varied sides and visible core gaps instead of sparse floating cutouts, placed wood doors have species motifs, Violet Cap has six unique face textures and a block-shaped held model, Awakening Crystal uses full-face animated facets with a rebuilt two-block altar model and partial transparency; Mana Glass panes have translucent placed models and a dedicated inventory sprite; salt crust, polished salt, raw mana ore and Thornwood logs have unique material textures, worn-backpack atlases are fully painted, and brine reeds retain source water at either half and place in shallow source-water blocks. Capwood now gets denser firefly shrubs, and Skyfall Isles join the ambient firefly feature. Owner-only rename/delete controls are available in the waypoint list. Script and resource checks pass; inspect the results in a client before marking the pass complete. Item textures remain for their separate pass.
- **Unique textures per block [Planned]** (§17a, owner rule 2026-11-30): redraw the last shared drawings so no two different things look alike: Baobab/Skywood trapdoors, stripped Baobab/Skywood logs, stripped log ends, the four door items, and the Hunter's Pack / Leather Satchel icons. `tools/textures/check_unique.py` lists 5 clash groups.

## Next, from the plan

In roughly this order (see `ROADMAP.md` for the full list):

1. Continue the remaining unique plants, foliage, trees and minerals per biome (§15); Bloodmoon Steppe, Mana Wastes, Salt Mirror Flats and Spirit Bamboo Sea are now built. Then add crater basins.
2. First gate monsters with full animation sets, using the built material drop and crystal system (§18, roadmap 8).
3. First Souls-style boss (§10, roadmap 12), plus Claude's visual polish for parry/guard/riposte poses per weapon class, sparks/clang, client hitstop hook, and mob stagger animations.
4. Civilizations: lowest-tier town first, with the shabby-shed spawn, house waypoint stones, an Awakening Stone in the center, Association buildings, staff NPCs and basic NPC roles (§16a to 16d).
5. Expand quest content with escorts, civilization discovery and subway routing; test location markers and completed quest rewards in game (§11, §16c).
6. Trains between civilization tiers, then subways (§16f).
7. Skill point progression and level-gated skill upgrades, then the skill workbench and chosen-and-stacking skill retention on reroll (§4, §6); crafting stations like the Synthesizer.
8. Build out 3D portal motion and use the same dimensional VFX approach for skills and other magic effects (§9, §17); finish the cinematic art passes and review block, item, FX, and reshaped-block work in game.
9. Later: land and apartments, builder schematics with holograms and worker NPCs (§16e), auctions, arenas, magic stores, civilization-locked NPCs, continents as dimensions with airports and planes, 5 mythical bosses per continent (§16g).
10. Later, from the 2026-12-02 additions: magic combat (§19), Mirror Dungeons and sealed zones (§9), continent map data and travel routes (§11, §16g), continent progression gating (§16g), the continent-select world screen (§20), the raised dragon (§13), and the hidden realms behind the plane takeover (§16f, §16h).
11. Minimap rework (§11): move it to the top left, raise its detail and readability with ideas from popular minimap mods, then show approaching hostile mobs within a Sense-scaled radius.
12. JEI support once the items are finished (§14).

## Plan log

Additions and changes to the plan, newest last. One line each, with the design doc section.

- 2026-11-26: Project start: leveling, stats, jobs by rarity, Awakening Stones, gates by color and size, Monarch path (§1 to §9).
- 2026-11-30: Owner clarified the visual bar for the art overhaul: portals should read as dimensional openings, and imagined materials/species should have distinguishable textures and silhouettes (§17).
- 2026-11-26: Shard Vessel, Library domain, equipment and accessories, summons and pets, stat soft caps (§3, §5, §6, §12, §13).
- 2026-11-27: Giant and extreme biomes, biome roadmap rounds 3 to 5, underground biomes, fireflies (§15).
- 2026-11-27: Level ceiling at 100, civilizations above and below, main path, travel draft (§2, §16).
- 2026-11-27: System notices bottom right, storm the gate, corruption spread, companions screen (§9, §11, §13).
- 2026-11-27: **Owner's big expansion:**
  - Polish every existing biome; enlarge the Spirit Bamboo Sea; crater basins (biomes inside a ring of mountains) (§15).
  - Unique blocks, plants, trees and foliage per biome, each with crafting uses (§15).
  - Cinematic texture pass after the biomes (§17).
  - Backpacks (§12) and a skill workbench (§4).
  - Reroll: the player picks 3 skills to keep, and kept skills stack per job across rerolls (§6).
  - Mob drops: an item plus body parts (teeth, claws, fur, edible meat), all sellable; monster crystals (§18).
  - Minimap top right with quest markers (§11).
  - Civilization tiers; spawn in a shabby shed in the lowest tier; a waypoint stone in every house; an Awakening Stone in every civilization's center (§16a).
  - NPC roles (blacksmith, artisan, merchant, realtor, builder, guard...) that get better in better civilizations; civilization-locked NPCs (elven enchanters, priests' blessings); crafting stations like a Synthesizer (§16b).
  - Hunter's Association: registration inside the building, licenses, rank discounts, quests, buying loot (§16c).
  - Currency, magic stores with stat items, auctions, arenas (§16d).
  - Realtors (land, apartments), builder schematics with a hologram preview and worker NPCs (§16e).
  - Transport: costly trains between tiers (wait for all ticket holders, seats, skippable ride), continuous Japanese-style subways with escalators, planes between continents unlocked at the highest civilization; craftable waypoint stones that can't go in dungeons (§16f).
  - Continents, each its own dimension with its own biome set, spawn continent is the player's choice; 5 hidden mythical bosses per continent (§16g).
- 2026-11-27: Rope bridges that sag between anchors and sway and shake as you walk; players can build them (§15).
- 2026-11-27: Elves live in tree houses; their main civilization is built around the World Tree (§16a).
- 2026-11-29: No vanilla mobs: every summon, pet, gate monster and boss will be our own; vanilla stand-ins (Spirit Hounds, gate zombies, part drops) get replaced (§13, §18).
- 2026-11-30: Every block and item has its own texture; nothing of a different nature shares one, recolors don't count; custom shapes welcome when they fit (§17a).
- 2026-11-30: Minimap moves to the top left and gets a detail/readability pass inspired by popular minimap mods; higher Sense shows approaching hostile mobs on the map from farther away (§3, §11). JEI support once the items are finished (§14).
- 2026-12-01: Owner added a vanilla combat overhaul: retune player and enemy attack patterns and timing for a distinctive Project Zero feel, carrying enemy patterns into original mob replacements (§10).
- 2026-12-01: Owner requested stronger gate visuals: no rotating swirl, visible mana sucked into a dimensional throat, carved circle and surrounding stones, and ancient gate placement that preserves terrain (§9).
- 2026-12-01: Owner corrected the gate visual: the dark surface should fill the opening behind the rim; armor and worn gear should follow the animated body without clipping (§9, §17).
- 2026-12-01: Owner added skill points earned at level-up intervals and skill upgrades unlocked at level milestones (§4).
- 2026-12-01: Owner asked for 3D portal animation and a dimensional motion approach for other magic effects (§9, §17).
- 2026-12-02: **Owner's combat and world expansion:**
  - Continents are progression: each has a level band, a hostile trait, element leanings and a seal needed to fly on; mythical bosses can't be cheesed early (§16g).
  - Map overhaul: full-screen world map with discovery and a continent view, minimap restyle (§11).
  - Magic combat: shoulder camera on wind-ups, magic circles, element hit effects, wands (cheap, weak) vs staffs (level-gated, strong), cinematic ultimate skills (§19).
  - Mirror Dungeons (owner's "double dungeon"): a hidden trial behind a dungeon that re-awakens the job to its advanced form or rarely a Monarch class (§5, §8, §9).
  - Sealed zones: open-world dungeons that dome off part of the overworld until the boss dies (§9).
  - Continent-select world creation screen (§20).
  - Raised dragon summon: caught mid-fall from a sigil, momentum-based flight (§13).
  - Secret plane takeover into two hidden realms, heaven-like and hell-like, with clues from airport NPCs (§16f, §16h).
  - Other AIs may draw art first; Claude polishes and wires it in (§17c).
  - Subways are the quick way to reach far biomes on a continent for Association quests (§16f).
  - Parry with a short timing window, poise break and riposte; some attacks can't be parried (§10).
  - A hard start: a new low-rank player is nearly helpless even in E-rank gates, so they must grind, parry and learn combos (§2, §9).
  - Our own 3D hunter armor (light, medium, bulky heavy with big shoulder pads; shoulder and cloak slots; ranked, civilization and boss sets), shields, and every weapon class (§12b).
  - Notes from the owner's learning-set videos: dragon flight chase camera and wingtip wind trails (§13); a System dialogue in the starry void before the continent choice (§20).
  - Combat style from the dragon video: weapons worn on the body with draw/sheathe, swap flourishes, big colored slash arcs, glowing weapons with sparks, slashes on the run, an optional chase camera (§12b).
  - Shadow Step leaves a fading shadow afterimage where the player stood (§4).
  - Slash effects in three layers from the third reference video: white-core trail gone in 0.2 s, varied arc angles, a ground wave on the combo finisher (§12b).
  - The dragon's downdraft ripples water, leaves a wake and spray, and flattens grass when flying low; our own effects, no shader needed (§13).
  - Red gate worlds hold ruins of old, fallen civilizations with loot, lore murals and vaults (§9).
- 2026-12-03: Two more inspirations next to Solo Leveling, with original names: a crafting road (Forgewright job, named legendary crafts, hidden jobs, items that grow with you, world firsts, NPC affinity) and sword skills (pre-motion stances, post-skill freeze, chaining, Switch in parties, floor-boss towers, weapon sharpness, hidden dual-wield) (§1, §21).
- 2026-12-03: The Hunter's Association is a full NPC-staffed building (receptionist, quest board and clerk, appraiser, ranking board, lounge, master's office), not a craftable bench (§16c). Minimap rework: rotates with the view, bold center arrow, compass ring, cleaner look, location banner, matching HUD bars (§11). Notes from five new learning-set videos, including the sea-ruin look for red gate worlds (§9, §21e).
- 2026-12-03: Frame-by-frame notes from all six new learning-set videos (melee effects, spell scale, weapons and armor, mobs and bosses, UI and HUD, world and weather) replace the short summary (§21e).
- 2026-12-03: Bounties are paper notices on the Association's board; take the slip, bring it to the quest clerk to stamp and start the quest, return to a clerk to collect (§16c).
- 2026-12-03: The Association building grows with each civilization's tier: hunter stores, a butchery, a material exchange for animal and monster parts, and training rooms in bigger cities (§16c).
- 2026-12-03: Two World Trees, both much bigger (~250 tall): a living one with leaves in the Elderwood and a petrified dead one in the Mana Wastes, inspired by the learning set but our own in shape and color (don't copy reference builds). Later: ring arches and a capital city around the living one. Civilizations and the Association should scale much bigger than the Frontier Office (§15, §16c, §21e).
- 2026-12-04: The living World Tree's canopy should fill the sky from below: many more branches and leaves.
- 2026-12-04: Biome lords with lairs (first: an Ape King inspired by the Monkey King, in a cave in the Sky Pillars), the Pillar Way bridges between the pillars, a monk sect (Hanging Mist Sect) whose NPCs teach learnable skills through trials, five mythical beasts (our own versions of Fenrir, Cerberus, Nidhogg, the world serpent and a crystal dragon), monster families (goblins, hobgoblins, orcs, Duskborn dark elves, slimes, mutated plants, Rootwalker tree giants, wyverns), and affinities on every mob with Frost, Blight and Slash/Pierce/Blunt (§22).
