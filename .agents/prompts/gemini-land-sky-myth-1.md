# Gemini prompt: land and sky myth beasts, Continent 1 (§33e, build step 2 of §33g)

Owner direction of 2026-12-22, designed in `DESIGN-DOCUMENT.md` §33e "Land and sky additions" (Claude). Run it on `main` at the commit "Design §33e: land and sky myth beasts" or later. Paste everything below the line into Gemini CLI, run from the repo root (`C:\Users\Jaime\Downloads\project-zero`).

---

You are working on Project Zero, a Forge 1.21.1 Minecraft mod (Solo Leveling style gates and leveling, Souls-like bosses). Read this whole prompt before you change anything. If a line here conflicts with what you think would be better, **follow this prompt** and write your idea in the report instead.

## 0. Rules for this session (all of them apply to every task)

1. **Start from the newest code.** `git checkout main`, `git pull origin main`. `git log` must contain the commit "Design §33e: land and sky myth beasts". If it doesn't, stop and say so. Other people work in this folder too: if `git status` shows changes you didn't make, leave those files alone and never commit them.
2. **Work on `main` only.** Merge `HANDOFF.md`, `DESIGN-DOCUMENT.md`, `PROGRESS.md`, `ROADMAP.md` by hand when they conflict. **Never** `--ours`/`--theirs` on them.
3. **Stage files by path.** Never `git add -A` or `git add .`.
4. **Read first:** `AGENTS.md`, `GEMINI.md`, the last three `HANDOFF.md` logs, and in `DESIGN-DOCUMENT.md`: **§33e (your spec: the Greek, Norse and Chinese tables and the "Land and sky additions")**, §33g, §17d (sizes and arena rules), §22b (affinities), §22d (lair rules), §30 (the `wave` package you build on), §31c (natural spawns). Load `.agents/skills/forge-mod-dev/SKILL.md`, `.agents/skills/add-game-content/SKILL.md` and `.agents/skills/game-feel/SKILL.md`.
5. **No art.** No models, textures, poses, icons or particle art. Use placeholder renderers (a scaled box or an existing model) and put `TODO(claude-art)` on every renderer, model layer, texture path and item model. Claude builds every model, texture and animation afterwards. You only add the **synced state** the animations need (listed per creature) and list the part names in a comment on the entity class.
6. **No terrain.** Don't add or change any terrain feature, biome, noise or carver. Beasts spawn in our existing biomes. Lairs are structures placed into existing terrain, like the other lairs.
7. **Original names only.** Use exactly the names in §33e. No names, sounds or designs from any game, film or book.
8. **Don't invent features.** Only what this prompt asks. Put ideas under "Ideas, not built" in your report.
9. **Do not touch** the sea package (`sea/`), the hydra (`mobs/hydra/`), combat movesets and `PlayerPoses`, magic, towns, trains and stations, guilds, NPC minds, or wyrms (`mobs/drake`). Reuse their base classes and helpers only.
10. **Numbers live in a `MythRules` class** (one per family is fine: `MythRules`, `MarblewidowRules`...), each with a comment on its intent, never inline.
11. **Build with** `gradlew build` (Java 21: `Downloads\project-zero-leftovers\build-main.bat`). Don't push code that doesn't compile.
12. **Push to `origin main` yourself**, report the hash, confirm with `git log origin/main -1`.
13. **Be honest about testing.** Only report what you ran, with its real output. Anything else is "not tested in game". Boot a dedicated server on at least two seeds.
14. **Dedicated server safety:** client code stays in `client/` and in client-only registration.

## What the owner said

> oohh and maybe we can take inspiration from subnautica for sea monsters and also add a hydra, and other mythological beast and chinese beast inspiration (2026-12-21)

> for inspiration you dont need to change colors or blocks or shapes just change a few details and for terrain none at all just make sure it adapts our biomes (2026-12-21)

> when i said hydra, chinese and greek mythological creaturs i didnt just mean sea creatures btw (2026-12-22)

---

## Task 1. The shared bits

**Files:** new package `com.projectzero.myth`: `MythRules`, `MythEntities` (registration, like `sea/SeaEntities`), `MythStanding`.

- **Spawning:** register every wild beast below through the §31c natural spawn path (`mobs/spawn/WildSpawnPlacements` and its data), with the biomes, group sizes and light/time rules in the tables. Respect the mob caps. Nothing spawns inside towns (use the existing town-area check the §31 spawns use).
- **`MythStanding.isGood(ServerPlayer)`:** true when the player has **no NPC kills in the last 3 in-game days** and **no faction at a hostile band** (`standing/StandingService`, `StandingBand`). If nothing records player kills of NPCs yet, add a small saved counter per player (time of the last NPC kill), written on `LivingDeathEvent` when a player kills one of our NPCs. Lumenhoof uses it now; Tigerwing and Truthhorn will later, so keep it general.
- Each beast gets its **kind and affinity JSON** (`data/projectzero/affinities/`), **enemy attack JSONs** for fighters (`data/projectzero/enemy_attacks/<mob>/`, five-phase format like the hydra's), its loot table with the parts named below, lang lines, a **Hunter's Notes** entry, and a spawn egg. Sizes per the §33e tables. Synced animation state: one `action` byte like the §30 mobs (IDLE, WALK/FLY, ATTACK_x, HURT, DEATH) plus the extra states listed.

## Task 2. Continent-1 myth monsters

Fliers extend `wave/base/WaveFlyer`, walkers `WaveHostile` (or `WaveAnimal` for the shy ones). Ranks follow the tables.

| Mob | Where (biome, time) | Rank | Must do | Parts | Extra synced state |
|---|---|---|---|---|---|
| **Tarnmare** | rivers, lakes and swamp shallows in Sunken Ruins Marsh and Cloud Forest | C | stands in shallow water with a reed "saddle" and looks tame (not hostile until mounted or hit). When a player tries to mount it, it **bolts into the nearest deep water and drags the rider under** (the rider is stuck on its back for 4 s; any hit on the Tarnmare breaks the hold). Then it fights: kicks and a lunging bite. | tarnmare_mane, river_stone_hoof | `lure`, `bolting` |
| **Stiffwalkers** | graveyards, the Monarch's Graveyard, Spirit Bamboo Sea at night | D–B (three ranks: Stiffwalker D, Gravewrapped C, Talisman-Torn B) | they **hop** (no walking animation; 1-block hops). They find players **by breath**: a player who is sneaking and hasn't moved for 1 s is invisible to them (they lose the target and hop around where you were). New item **Binding Talisman** (paper + ink sac + amethyst shard): use it on one and it freezes for 10 s, or until hit. | grave_wrap, talisman_scrap | `frozen` |
| **Shrikeflock** | flocks of 6–10 over Sunken Ruins Marsh and Geyser Basin, by day | C | circle at height, then **volley feathers** at a player (arrow projectiles, 3 per bird, staggered). A **loud noise within 24 blocks** (a bell rung, a firework, a goat horn, the existing Captain's War Horn) scatters the flock for 20 s. | bronze_quill (also a new arrow item, **Bronze Quill Arrow**: a bit more damage than an arrow, recipe 1 bronze_quill + 1 stick + 1 feather → 4) | `scattered` |
| **Snatchwings** | packs of 3 on Shattered Sky Plateau and Tsingy cliffs, by day | D–C | dive and **steal the player's held item** (never quest or story items, never anything with a "bound" or quest tag; if no such tag exists, add an item tag `projectzero:unstealable` and put the story, quest and job-card items in it), then fly to a **nest** (a small pile of sticks and hay placed on a cliff ledge within 64 blocks when the pack spawns; stored in saved data, decays after 3 in-game days with everything in it dropped). Killing the thief drops the item; the nest holds everything stolen. | snatchwing_feather | `carrying` |
| **Onestilt** | Mana Wastes and Bloodmoon Steppe, by day | B | hops on one leg. Its cry (40-tick tell) **sets grass and leaves on fire** in a 6-block cone (fire blocks only on grass, tall grass, ferns and leaves, nothing else). In rain, or after being hit with a water bucket splash or Frost damage, it is **grounded**: no cries, slower, 20 s. | onestilt_plume, bone_beak | `crying`, `grounded` |
| **Hookwing** (wild only) | pairs on Shattered Sky Plateau cliffs | B | dives in pairs; one **grabs and lifts** the player 6 blocks and drops them (use the hold logic from `sea/SeaGrab` as a model, but write a small `myth/LiftGrab`; don't edit `sea/`). Taming comes later, **not now**. | hookwing_feather, hooked_beak | `lifting` |

**Acceptance:** each spawns where listed on a fresh world; Tarnmare drags a would-be rider into deep water; a sneaking, still player is ignored by Stiffwalkers and a talisman freezes one; a goat horn scatters a Shrikeflock; a Snatchwing steals a held sword and the sword is in its nest; an Onestilt's cry only burns plants; a Hookwing lift drops the player from about 6 blocks.

## Task 3. Treasure and wonders

| Beast | Where | Must do |
|---|---|---|
| **Hoardmaw** | any gate, `MythRules.HOARDMAW_GATE_CHANCE` = 2% per gate on generation | never attacks. Runs to the gate's ore and dropped Marks and **eats** them (it records what it ate). It opens its own exit rift after 30 s and escapes. Kill it first and it **bursts** with everything it ate plus a Marks bonus (rank-scaled). Parts: hoardmaw_coin_scale. Synced: `fleeing`, `full` (belly size 0–3). |
| **Lumenhoof** | Spirit Bamboo Sea and Elderwood **at dawn**, very rare (`MythRules.LUMENHOOF_CHANCE`), only near a player for whom `MythStanding.isGood` is true; despawns when the dawn ends | walks beside the player for 60 s (it doesn't trample crops; it leaves small flowers where it walks on grass, which are placed blocks that vanish after 2 minutes). At the end it gives a **blessing** effect for one in-game day (Luck I + slow regeneration), new effect `projectzero:lumen_blessing`. If anyone hits it: it vanishes, the attacker gets a 3-day **curse** (new effect `projectzero:lumen_curse`, Unluck + no natural regeneration) and drops one band with every faction. Synced: `walking_with` (entity id). |
| **Lorehorn** | Continent 1 Hanging Mist pillar tops when foggy, for players at Sect rank Inner Disciple or higher (`sect/SectRank.INNER_DISCIPLE`) | talks (chat in the System's voice). Each visit (one per player per in-game week): fills in **three Hunter's Notes entries** the player doesn't have yet, and gives one **rumour** that names the biome and rough direction of an undiscovered lair lord or guardian. Never fights; can't be hurt. |

**Acceptance:** a test command `/pz myth spawn <id>` spawns any §33e beast at the player (op), and `/pz myth standing` prints `isGood` with the reason. Hoardmaw escapes in 30 s or bursts with what it ate; Lumenhoof only shows up for a good player; Lorehorn fills three notes.

## Task 4. Two lair lords (lair framework, `lairs/`, `LairLord`)

**Marblewidow** (§33e): **Files** `myth/marblewidow/`. Lair structure `marblewidow_garden` in **Salt Mirror Flats**: a ruined sculpture garden of broken colonnades with 8–12 "statues" (petrified hunters, made of stone blocks and armor stands are fine, Claude restyles later); 40 across. `/pz lair test marblewidow`.
- **Gaze:** a synced `mask_off` state. When the mask is off (6 s, on a 15–20 s cycle with a 20-tick tell where she reaches for the mask), every player **whose view points within 25° of her head** builds **Petrify**: Slowness, then at full they are rooted (no movement, no attacks) for 3 s. Looking away (the camera) stops it. A player **blocking with a shield** facing her doesn't build it; blocking with the **Mirrorwall** (`magic/legendary/MirrorwallItem`) **reflects** it and staggers her for 4 s (her weak window).
- Attacks (five-phase JSON): `tail_sweep`, `snake_hair_lash` (short range, many hits), `stone_spit` (projectile that leaves a slowing rubble patch). Kind Construct.
- Statues are **loot chests** after she dies (loot table `marblewidow_statue`). Drops: first kill **Widow's Mask** (accessory: immune to Petrify, Slowness resistance), always marble_scale, stone_snake_lock.
- Synced for Claude: `mask_off`, `gaze_charge` (0–100), action byte.

**Mismane** (§33e): **Files** `myth/mismane/`. Lair `mismane_den` in **Bloodmoon Steppe**: a ring of red rocks around a dry kill-ground, 36 across. `/pz lair test mismane`.
- Three heads, three jobs. **Lion** (front): bite, pounce. **Ram head** (on the shoulder, a part entity): casts a hex (Weakness 6 s) and a fire cone. **Serpent tail** (a part entity at the back): strikes anyone **behind** it (rear 120°). The tail has its own health (10% of the body); **cut it off** (weak point ×1.5) and the rear attacks stop for the rest of the fight. The ram head can be staggered with 30 poise to cancel a cast.
- Phase at 40%: it roars and the ram head casts twice as often.
- Kind Beast. Drops: first kill **Mismane Mantle** (cloak accessory, small fire resistance and +5% damage against Beasts), always mismane_pelt, ram_horn, serpent_tail_fang.
- Synced: `tail_cut`, `ram_casting`, action byte. Part names for Claude: `head`, `ram_head`, `tail1..4`, legs.

**Acceptance:** looking at Marblewidow with her mask off roots you; looking away doesn't; Mirrorwall staggers her; statues give loot after the kill. Mismane's tail strikes only behind it and stops after it is cut; the fight resets per lair rules.

## Task 5. Thricemaw, Bone Ossuary gate boss (A and S)

**Files:** `myth/thricemaw/`. Add it to the Bone Ossuary boss pool for A and S gates through the existing gate boss selection (`gates/GateDungeonArena` and its boss list, however the other world-themed bosses are picked). Scale with `applyBossRankScaling`.
- Three heads on one neck: `cinder`, `rime`, `rot`. **One shared health bar**, but **each head has its own poise** (30 each). A staggered head goes quiet for 10 s (its element's attacks are off).
- Attacks: `cinder_breath` (fire cone), `rime_breath` (frost cone, Slowness), `rot_breath` (blight cloud), `triple_bite` (three quick bites), and **combos** when two heads breathe at once: cinder + rime = a **steam cloud** that blinds (Blindness 3 s in it); rot + cinder = a **toxic flare** (burst of poison damage). A combo can't happen while either head is staggered.
- At 30%: all three **howl** (long tell, 40 ticks); the gate spawns a wave of its undead (from the gate's own mob pool).
- Kind Undead. Drops: first kill **Thricemaw Collar** (accessory: +10% resistance to fire, frost and blight), always chain_mane_link, three_fang.
- Synced: `stagger_mask` (3 bits, one per head), `howling`, action byte. Parts for Claude: `neck`, `head_cinder`, `head_rime`, `head_rot`, legs, tail.

**Acceptance:** `/pz gate test bone_ossuary A` (or whatever the existing test command is) can roll Thricemaw; staggering the cinder head stops fire and the steam combo; the howl at 30% calls undead.

## Task 6. Docs

- `HANDOFF.md` session log; mark what you built in `DESIGN-DOCUMENT.md` §33e/§33g with **[Built]** and the class names, the way §30 does; update `PROGRESS.md`.
- In your report, list every `TODO(claude-art)` and `TODO(claude-sound)` you left, with its file and line, and every new item and effect id.
