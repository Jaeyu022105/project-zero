# Project Zero Design Document

The game design for Project Zero, a Forge mod for Minecraft 1.21.1. `HANDOFF.md` says what is built today; this file says what we are building toward. When the two disagree about the current state, trust `HANDOFF.md` and the code. When they disagree about direction, this file wins until the owner says otherwise.

Status tags used below: **[Built]** works in the code now, **[Next]** the next thing to build, **[Planned]** agreed but not started, **[Idea]** open, needs the owner's call.

---

## 1. Pitch

Minecraft where you are a Player in the System. Gates open across the world, monsters pour out of dungeons, and you grow by hunting them. Leveling, jobs, skills and titles work like Solo Leveling. Bosses fight like a Souls game: readable wind-ups, punishing combos, stamina and timing matter more than gear.

Three pillars:

1. **The System feels alive.** Blue windows, [System] messages, quests and notifications. The player should feel watched and rewarded by something bigger than them.
2. **Growth is earned in gates.** You can level anywhere, but gates and dungeons are where real progress happens.
3. **Bosses are fights, not damage sponges.** Telegraphed attacks, phases, punishes, and dodging that matters.

**Inspirations** (owner, 2026-12-03): Solo Leveling first, plus two more for mobs, weapons, fighting styles, animations and systems: a crafting-hero web novel (*Overgeared*) and a VR sword-MMO story (*Sword Art Online*). Section 21 lists what we take from each. Like everything else, we take ideas, never names, characters, art or text.

Where we branch off from Solo Leveling: **Awakening Stones** in custom villages let players reroll their job at a price (section 6).

---

## 2. Leveling

- **[Built]** Levels 1 to 100. XP to the next level is `100 + 80 × level^1.85` (`LevelingRules.xpToNextLevel`), so each level is harder than the last: about 180 XP at level 1, 5.7k at 10, 111k at 50.
- **[Built]** Every mob except players gives XP on kill, scaled by max health, ×2 for hostile mobs. Source multipliers (owner decision 2026-11-26, "all mobs, gate mobs give most"):
  - Vanilla mobs ×0.3
  - Other mods' mobs ×1
  - Gate monsters (entity tag `projectzero:gate_monsters`) ×3
  - Bosses (`forge:bosses` tag) ×10
  - Any mob can be given a fixed XP value with `XpRewards.register`.
- **[Built]** Each level gives **5 ability points**. Leveling up fully heals the player and shows a "LEVEL UP!" title and a [System] message.
- **[Idea]** Hunter rank (E to S, then National Level) shown on the status window, derived from level. Gates check rank, not level.
- **[Built] The level ceiling** (`LevelingRules.CEILING_LEVEL = 100`, `PlayerStats.ceilingBroken`, `LevelingService.breakCeiling`; owner decision 2026-11-27): XP stops at **level 100** (`LEVEL CEILING` on the status window XP bar + one-time warning notice; temporary `MAX_LEVEL = 200` pending owner's final cap). To break the ceiling, the player takes a quest from a high-ranked NPC who lives only in an advanced civilization, completes it, and reports back to them (`LevelingService.breakCeiling` is built; the NPC quest itself is **[Planned]** in section 16). Monarch-class jobs have **no ceiling** (`"no_ceiling": true` in job JSON, section 8). Debug: `/pz ceiling status|break|reset` and `/pz level <n>`.

- **[Built] A hard start** (scaling knobs `gates/HardStartRules` + `projectzeroHardStart` gamerule built on `gemini/parry-poise`; combo finisher bonuses **[Planned]**; owner direction 2026-12-02): a fresh, low-rank player should feel weak. Even the lowest gates are dangerous at first, so players have to grind, learn enemy patterns, parry (section 10) and chain combos to survive, and every level and stat point is felt.
  - **Gate monsters outclass a new player:** an E-rank gate monster hits hard enough to kill an unprepared level 1 player in a few hits and takes many hits to bring down. Being careless means dying. Rushing in with a crowd of monsters around means dying.
  - **The way through is skill and grinding:** fighting one monster at a time, reading wind-ups, parrying and punishing, and leveling on weaker mobs outside the gates before going back in. By around the top of the E band (level 15) the same dungeon should feel fair, and later it should feel easy, so the growth is something the player can see.
  - **Combos reward learning:** the melee combo chains (section 10) and early skills should deal noticeably more damage when chained cleanly (a finisher bonus on the last hit of a full chain), so learning them is how a weak player gets through.
  - **Fair, not cruel:** deaths cost time, not hours of progress. Dungeons keep their return rift below S rank, and the first quests point new players to the right place to grind.
  - This changes the tuning goal in section 9 ("an on-level player needs as many hits as vanilla"): at the bottom of each rank band, gate monsters should be clearly harder than that; at the top of the band, about even. Numbers need playtesting.

## 3. Stats

All five start at 10. Points are spent in the status window (key **K**). **[Built]** Soft-cap rebalance **[Built]**.

Balance rule (owner decision 2026-11-26, "rebalance now"): every point helps, but less than the one before (**soft caps**), so all-in builds stay strong without breaking the game at level 100. `p` = points above the base 10. Most curves use `soft(p, k) = p / (1 + p / k)`. All numbers live in `LevelingRules`.

| Stat | Effect | 45 pts (all-in at lvl 10) | 100 pts | 495 pts (all-in at lvl 100) | Later |
|---|---|---|---|---|---|
| Strength | +`2% × soft(p, 200)` of **total** attack damage (weapon included, `ADD_MULTIPLIED_TOTAL`) | +73% | +133% | +285% | Heavier weapons, stagger power against bosses |
| Vitality | +`0.5 × soft(p, 300)` max health (a quarter heart per point at first) | +20 HP (10 hearts) | +38 HP | +93 HP | Stamina pool, poison and bleed resistance |
| Agility | Speed +`40% × p / (p + 60)` (never reaches +40%); attack speed +`1.5 × p / (p + 60)` | +17% speed | +25% | +36% | Dodge roll i-frames, stamina recovery |
| Sense | Evade chance `30% × p / (p + 100)` (never reaches 30%); feels all creatures within `16 + 128p / (p + 100)` blocks (§40e) | 9%, 56 blocks | 15%, 80 blocks | 25%, 123 blocks | Crit chance, seeing hidden gate traps and boss tells |
| Intelligence | Max mana (10 per point), current MP + regen (`1 + 2%/s`) **[Built]** | | | | Skill power |

Before this rule (until 2026-11-26): Strength +0.5 flat damage per point, Vitality +1 HP, Agility +1.5% speed per point with no cap, Sense 0.4% per point capped at 30% (reached at level ~16).

**[Built]** Plain-text HP/MP + active skill cooldown HUD (`SkillHudOverlay`, placeholder for Claude's styled bars). Stamina should drive Souls-style combat later (dodging, blocking, heavy attacks).

## 4. Skills

Three sources of skills, all stored the same way (skill id in `projectzero:skills`):

1. **Basic skills [Built]** unlock at fixed levels for everyone: lvl 3 *Dash* (burst + 6t i-frames), lvl 8 *Second Wind* (30% max HP over 3s), lvl 15 *Focus* (passive +10% damage on first hit against a full-HP foe), lvl 25 *Bloodlust* (+20% damage & +10% speed for 10s).
2. **Job skills [Built]** (starter signature skill per job, granted on assignment; deeper trees **[Planned]**).
   - **[Built] Shadow Step afterimage** (first draft on `gemini/sealed-zones`: `AfterimagePacket`, `client/fx/AfterimageRenderer`, `fx.shadowAfterimage` config; visual polish **[Planned]** for Claude; owner idea 2026-12-02): when a Veilstalker casts *Shadow Step*, a dark shadow copy of the player stays behind at the spot they left, frozen in the pose they had at that moment. It is a translucent, smoky black silhouette with a faint violet edge that wisps away over about 1 second while the player reappears at the target. Other players see it too. It is visual only: mobs don't target it and it has no hitbox. Client option to turn it off, and it respects the Particles setting.
3. **Milestone skills [Built]** come from titles and achievements (section 7; e.g. *Giant Killer* grants *Colossus Breaker*). They are unique and are never lost on a reroll.
4. **Skillbooks [Built]** (`projectzero:skillbook` with `projectzero:skill_id` data component; dungeon loot drops **[Planned]**). Using one teaches a skill. A book can teach a skill from any job, so a player can mix builds.

Skill types: **active** (bound to 4 skill keys `Z`, `X`, `C`, `V`, cost mana, have cooldowns) and **passive** (always on). **[Built]** (Skill mastery gained through use **[Idea]**; weapon mastery is **[Built]**, §26a.)

**[Planned] Skill points and level-gated upgrades (owner idea 2026-12-01):** the player earns skill points after set intervals of character level-ups and spends them to improve skills they have learned. Upgrade tiers become available after reaching specified player level or level-up milestones, so a skill can grow alongside the character. Define the award interval, unlock milestones, costs and upgrade effects when implementation is scheduled.

Up to 4 active skill slots on keys, more slots as the player levels. **[Idea]**

**[Built] Skills window and presets (owner idea, 2026-11-27).**
- Open the Skills window with `J`. Clicking the skill slots in the Status window also opens it.
- Learned active skills are on the left and **3 presets** of 4 slots are on the right.
- Drag a skill onto a slot, or click the skill and then the slot.
- Dragging between slots swaps them. Dragging a slot out, or right-clicking it, clears it.
- Click a preset's header to make it live. `R` cycles to the next preset mid-fight.
- After a swap, casting is locked for 0.5 s (`SkillRules.PRESET_SWAP_LOCK_TICKS`), so swapping is a choice.
- Cooldowns belong to skills, not slots, so swapping can't dodge a cooldown.
- The HUD shows the live preset (I, II, III), and the slots drop in after a swap. Old saves move into preset I.

**[Planned] Skill workbench** (owner idea 2026-11-27): a craftable station for skills, separate from the normal crafting table. Ideas to settle when we build it: copy a known skill into a blank Skillbook (costs mana crystals and monster parts), combine or upgrade Skillbooks, and pick which skills ride along on the next reroll (section 6). Its look follows the System style: a stone desk with a floating blue window over it.

## 5. Jobs

- **[Built]** At **level 10** the System gives the player a **Job Change Quest**. Clearing it assigns a job. For now the quest completes instantly; the trial dungeon is **[Planned]**. (Solo Leveling uses level 40; 10 keeps the early game short. Tune once we can playtest.)
- **[Built] The Library domain (owner idea 2026-11-26).** The job choice is a ceremony, not a chat message. At level 10 the world fades and a "domain" unfolds around the player: a circular library (bookshelf walls rising, floating books, dark starry sky, the player frozen in the middle). Job cards orbit the player; right-clicking one takes it. Cards are **face down**: each card's job is pre-drawn with the rarity weights, so the result is still luck, but it is the player's pick. The chosen card flips to show the job and its rarity (color + glow), the others burn away, and the domain collapses back to the world.
  - Split: Claude builds the domain visuals (arena, card entities and renderer, effects); Gemini builds the server flow (start/freeze/timeout/assign, multiplayer safety).
- **[Built]** **The job is random**, weighted by rarity. The player does not choose it. Jobs are JSON data (`data/<ns>/jobs/*.json`); the data files use their own placeholder names (see `HANDOFF.md`). Rarities and draft weights:

| Rarity | Weight | Example jobs (placeholders) |
|---|---|---|
| Common | 50% | Fighter, Archer |
| Uncommon | 28% | Assassin, Tank, Healer |
| Rare | 15% | Mage, Ranger, Summoner |
| Epic | 6% | Shadow Blade, Elementalist |
| Legendary | 1% | Necromancer (path toward a Monarch) |

- Each job has its own skill tree. Job skills unlock at job levels.
- **[Built] The Proving Gate (solo job trial, 2026-12-11):** (`gates/proving/`, `ProvingRules`, `ProvingArenaBuilder`, `ProvingShadeEntity`, `ProvingGateService`, `GateBlock.PROVING`, `/pz gate proving`). Requested at the Association Receptionist by a hunter with C+ rank, `Friendly` Association standing, an eligible base job with an advanced form, and `ProvingRules.FEE` (`1000` Marks), once per in-game week per player (`COOLDOWN_TICKS = 168_000`). Opens a strictly solo white-edged rift (`TODO(claude-art)`) in the nearest town plaza leading into a quiet pale-stone hall with tall empty plinths (`TODO(claude-art)`), two rooms of the player's rank's gate mobs, and the Trial Chamber housing **The Proving Shade** (`projectzero:proving_shade`, 2 bars via `FloorBossController`, dark faceless humanoid outline `TODO(claude-art)`): mirrors the challenger's job, weapon class, base signature skill, and (on Bar 2) advanced signature skill, scaling HP & damage with **player level**. Victory triggers `JobService.advance(player, "proving_gate")` (or drops an Awakening Shard if already advanced); defeat has normal gate death + weekly cooldown.
- **[Built] Job advancement & advanced forms** (`JobService.advance`, `PlayerJob.advancedJobId`, `AdvancedSkillBehaviors`, `/pz job advance`, `PROTOCOL_VERSION` 46): clearing a hidden dungeon trial (section 9) or the **Proving Gate** re-awakens the player's current base job into its **advanced form** (or later, rarely, into a **Monarch-class** job, section 8). Advancing never rerolls: the player keeps their job line, level, stats, and every existing skill, gaining the advanced form's flat stat bonuses and one new signature active skill on top (shown in the status window as `Base → Advanced`). Rerolling at an Awakening Stone drops the advanced form so the new job starts as a base job.
- **Advanced forms table (names pending owner review):**

  | Rarity | Base Job | Advanced Form (`id`) | Flat Stat Bonus | Signature Active Skill |
  |---|---|---|---|---|
  | Common | Brawler (`brawler`) | **Ironbreaker** (`ironbreaker`) | +3 STR, +2 VIT | *Earthshatter Palm* (cone poise-break + pop-up) |
  | Common | Slinger (`slinger`) | **Windreaver** (`windreaver`) | +3 AGI, +2 SEN | *Vault Volley* (backflip i-frames + 3-bolt fan) |
  | Uncommon | Arcanist (`arcanist`) | **Sigilweaver** (`sigilweaver`) | +4 INT, +2 SEN | *Ley Convergence* (snare pull + mana siphon) |
  | Uncommon | Bulwark (`bulwark`) | **Ironbastion** (`ironbastion`) | +4 VIT, +2 STR | *Shield Reckoning* (taunt + brace + poise blast) |
  | Uncommon | Duelist (`duelist`) | **Blademaster** (`blademaster`) | +3 AGI, +3 STR | *Flashing Feint* (blink flank + poise cross-cut) |
  | Rare | Beastcaller (`beastcaller`) | **Packlord** (`packlord`) | +3 VIT, +2 INT, +2 SEN | *Apex Rally* (companion focus surge + buffs/heal) |
  | Rare | Hexblade (`hexblade`) | **Dreadedge** (`dreadedge`) | +3 STR, +3 INT | *Hex Reap* (curse wave + bonus burst/heal on afflicted) |
  | Epic | Stormweaver (`stormweaver`) | **Galewarden** (`galewarden`) | +4 INT, +3 AGI | *Cyclonic Step* (storm updraft + AoE lightning) |
  | Epic | Veilstalker (`veilstalker`) | **Nightrend** (`nightrend`) | +4 AGI, +3 SEN | *Phantom Flurry* (3-target shadow blink chain) |
  | Legendary | Gravewarden (`gravewarden`) | **Ashsovereign** (`ashsovereign`) | +4 INT, +3 VIT, +2 STR | *Ossuary Tether* (ash pull + Weakness + mana siphon) |
  | Legendary | Sunbreaker (`sunbreaker`) | **Dawnforged** (`dawnforged`) | +4 STR, +3 VIT, +2 INT | *Radiant Anvil* (cleanse + solar poise-shatter slam) |

- Jobs should change *how* you fight, not only numbers. Each job needs at least one signature active skill that feels different in a boss fight.

## 6. Awakening Stones (rerolling jobs)

Our own mechanic, not in Solo Leveling.

- **[Built]** Small Awakening Stone: `AwakeningStoneBlock`, two blocks tall, can be placed anywhere. Since 2026-11-30 it is drawn as a crystal spike almost three blocks high (four leaning side spikes on a dark plinth), so it needs one more free block above it to be placed.
- **[Built] Formations (owner idea 2026-11-26):** village stones are huge iceberg-like crystal formations built from `awakening_crystal` blocks with glowing `awakening_core` veins (`CrystalFormation`). Three sizes: **small** (~10 tall), **large** (~20-25), **colossal** (~36-44). Since 2026-11-30 (owner: "a massive crystal spike") every formation is one thick, nearly straight spire with a few steep spikes hugging its base and broken shards around its foot, instead of a bush of thin needles. The formation textures tile seamlessly so a formation reads as one crystal. Bigger villages get bigger stones. Right-clicking any part of a formation works. Test with `/pz crystal small|large|colossal`.
- Earlier note: Generation in **custom villages** (not vanilla villages) and a System confirmation window are **[Planned]**; right-clicking with an Awakening Shard rerolls directly for now.
- **Rerolling**:
  - **[Built]** Draws a new random job (different from the current one) with the same rarity weights.
  - **[Built]** Resets the player's level back to the level they first got a job (level 10 by default). XP resets to 0, stats reset to base, and stat points are refunded to `(level - 1) × 5`.
  - **[Built]** Keeps **3 random skills** from the previous job (`SkillService.retainRandomJobSkillsOnReroll`). The rest are lost. Basic skills, milestone skills and skillbook skills are always kept.
  - **[Planned] The player chooses the 3 skills, and they stack per job** (owner decision 2026-11-27, replaces the random pick). Before the reroll, a System window lists the current job's skills and the player picks 3 to keep. Kept skills are remembered per job. If the player rolls that job again later, they get 3 more on the next reroll, so the pile grows each time: keep 3 from Slinger, roll Slinger again later, reroll away from it and you now carry 6 Slinger skills, then 9, and so on until the job has none left to give. Kept skills from every job stay usable together, which is how long-lived players build hybrids.
- **[Built] Reawakening vision (owner idea 2026-11-26):** offering the shard plays a short vision instead of an instant reroll (`ReawakeningVision`, about 14 s). The player's eyes close (eyelid overlay), they stand on a dark mirror sea in a starry void with a sea of face-down cards drifting over the water, one card glides up to them, trembles (heartbeat), then flips to show the new job while the rest burn away. Eyes close again, open back home, and a split-second aura bursts around the player in the job's rarity color (bigger for rarer jobs, visible to everyone nearby). The reroll is saved before the vision starts, so a logout cannot lose the shard. Test with `/pz reawaken`.
- **Cost [Built]** (owner decision 2026-11-26): each reroll consumes one **Awakening Shard** on success. Shards drop from gate dungeon bosses (`GateService.onDungeonBossKilled`), plus `/pz shard give` for testing.
- **Shard Vessel: charging a shard [Built]** (owner idea 2026-11-26; Vessel art & golden vision sea **[Planned]** for Claude). A carried item that charges an Awakening Shard for a better reroll, paid for with your own XP:
  - Put a shard into the Vessel. While the Vessel is in your inventory, **half the XP from each kill goes into the shard** instead of to you (the ×0.3 / ×1 / ×3 / ×10 mob multipliers still apply, so gate monsters and bosses charge it fastest). Take the shard out at any time; the charge stays on the shard.
  - The charge fills **five tiers** (Dim, Glowing, Radiant, Blazing, Resplendent). Each tier shifts the reroll's rarity weights toward rarer jobs. Never a guarantee: even a full shard can roll Common. Starting point to tune:

    | Tier | Common | Uncommon | Rare | Epic | Legendary |
    |---|---|---|---|---|---|
    | Uncharged | 50 | 28 | 15 | 6 | 1 |
    | Dim | 44 | 30 | 17 | 7 | 2 |
    | Glowing | 38 | 31 | 20 | 9 | 2 |
    | Radiant | 31 | 31 | 23 | 12 | 3 |
    | Blazing | 25 | 30 | 26 | 15 | 4 |
    | Resplendent | 20 | 28 | 29 | 18 | 5 |

  - Tier thresholds scale with the player's level (a percentage of the XP needed for the next level), so a charge always costs real progress and cannot be farmed early and spent late.
  - Only one shard charges at a time (one Vessel per player). Charged shards stack only with shards of the same tier.
  - Look: the Vessel and shard glow brighter per tier; a charged shard's tier shows in its tooltip. In the Reawakening vision, the sea of cards takes on a warmer, golden shimmer the higher the charge.

## 7. Titles and milestones

- **[Built]** The System tracks milestones (`MilestoneTracker` in `projectzero:milestones`): kill counts by mob type/tag, total kills, boss kills, deaths, highest level reached, rerolls, and gates cleared.
- **[Built]** Reaching a milestone condition in `data/projectzero/titles/*.json` grants a **title** (`[System]` message + on-screen title). A title gives flat stat bonuses, transient attribute modifiers, or combat/XP behaviors (e.g. *Wolf Slayer*: +10% damage to wolves; *Hundred Cuts*: +2 Strength; *Undead Bane*: +10% damage to undead; *Survivor*: +5% max health; *Awakened One*: +5% XP), and can unlock a **unique milestone skill** (*Giant Killer* grants *Colossus Breaker*).
- **[Built]** Only one title can be **equipped** at a time (`/pz title equip|list` or clicking the `TITLE` field in the status window to cycle); its effect applies only while equipped. Unique skills from milestones are kept permanently.
- **[Built]** Titles show on the status window (`TITLE` field, clickable with hover tooltip).

## 8. Monarch path

- **[Idea]** The very end game. A Legendary job advanced through several trials can become a **Monarch**. Monarchs get domain-style abilities (e.g. raising defeated bosses as allies for a Necromancer → Shadow Monarch path).
- **[Built]** Monarch-class jobs have no level ceiling (`"no_ceiling": true` in job JSON): they never need the ceiling-break quest (section 2).
- **[Planned] Hidden Dungeon route** (owner idea 2026-12-02, renamed from Mirror Dungeons 2026-12-10): the second way to a Monarch class. Completing a Hidden Dungeon trial (section 9) can re-awaken the player straight into a Monarch-class job instead of the advanced form (`TODO(monarch-route)` in `HiddenDungeonService`). Odds start very low and grow with the trial's rank, how much of the trial the player cleared without help, and the job's rarity (Legendary jobs have the best odds). **[Built 2026-12-23]** for the Gravewarden, who can awaken as the **Umbral Monarch** (§9g has the odds, Claude's suggestion); the other Monarch classes are still to come.
- **[Planned] Raised dragon** (section 13): a Monarch who raises a slain dragon gets the mod's showcase summon.
- **[Built 2026-12-23] Umbral Monarch** (§9g): raises fallen den bosses, with a chance and three tries per body.
- **[Built 2026-12-31] A crown for every legendary line** (names and numbers are Claude's, not confirmed by the owner). Each has a **domain**, ground where its own rule holds, and a **strike**:

| Monarch | From | Domain | Strike |
|---|---|---|---|
| Meridian | Sunbreaker | High Noon: foes burn, the strongest is scorched every 2 s | Sunlance: a line of fire after a short aim |
| Severance | Edgesage | The Still Edge: every cut lands a second time | Draw of Ten Paces: one step ten blocks long, the cuts open behind it |
| Vesper | Hallowed | Evensong: foes weaken, and nobody on its side dies the first time | Kindly Light: a great heal that also lifts harm |
| Sanguine | Heavenscorn | Red Tithe: foes bleed into the Monarch | Blood Price: pays a fifth of the health for the hardest blow |

- **[Built] The crown window** (`client/CrownScreen`, AUTHORITY on the status window): shows the authorities held; **pass down** to a player within 16 blocks who is level 40 and advanced in the same line, or already a Monarch (asked twice, the heir must accept); **challenge** a Monarch nearby to a formal duel to 1 HP, whose winner takes the loser's own class. A crown duel works even when PvP is off. Two authorities are the most anybody can hold; the second gives its skills, not its job. Code in `den/shade/` (`MonarchAuthority`, `CrownService`, `CrownPowers`, numbers in `ShadeRules` and the skill files).
- Test: `/pz monarch take <class>`, `info`, `window`, `give <heir>`, `seize <loser>`.

## 9. Gates and dungeons

- **[Built]** Gates (`GateBlock` + `GateBlockEntity`, `/pz gate spawn <rank> <size>`, natural spawning gated by `projectzero:gateSpawning` gamerule, default `false`) are portals that spawn in the world. Two things show how dangerous a gate is:
  - **Color** sets the rank (`E..S`: blue E, green D, yellow C, orange B, purple A, **red** S).
  - **Size** (`SMALL`, `MEDIUM`, `LARGE`) sets the portal frame scale, hall size, and monster count.
- **[Built]** Entering a gate teleports the player into a linked instance slot in the `projectzero:dungeon` void dimension (`GateDungeonArena`, placeholder deepslate hall), populated with rank-scaled gate monsters (`MobScaling` + `projectzero:gate_monster` NBT) and a scaled Dungeon Boss (`projectzero:gate_boss` NBT). Killing the boss drops an **Awakening Shard** (+ guaranteed accessory via `AccessoryLootModifier`), increments `gatesCleared`, opens the Dungeon Exit portal, and seals the overworld gate. Multi-room template generation and Souls-like boss attack state machines are **[Planned]**.
- **Look [Built, updated 2026-12-01]:** a gate is a free-floating rift with a planar, fully opaque dark face filling the opening inside the dimensional rank-colored rim (`client/GateRiftRenderer`), no frame or concave throat. Many small, irregularly scattered dark blocks independently surge a short distance through the face and sink back behind it; subtle near-black texture flecks and mana streaks/motes show suction on both faces. Raised outer lips flex with visible parallax; the aperture itself does not swirl. Exit rifts are pale cyan and sea gates glow teal.
- **[Planned] Dimensional motion for other magic VFX (owner idea 2026-12-01):** carry this layered depth, parallax and contracting motion language into skill effects and other magic visuals. Define each effect's motion set during implementation.
- **Dungeons are remnants of other worlds [Built, Claude 2026-11-27]** (`GateDungeonArena`). Every dungeon is big regardless of rank: a cave system of domed chambers joined by winding tunnels, entrance cavern → chain of chambers → huge boss cavern, with side caves and treasure caves. Small is about 4 chambers (~130 blocks end to end), Medium 6, Large 8.
  - Each dungeon rolls a world, weighted by rank: Crystal Grotto, Sunken Ruins, Fungal Hollow, Frozen Tomb, Ember Depths, Bone Ossuary, Sculk Abyss, Mossy Crypt. The world sets the rock, floor, lights, flora and the broken ruins (pillars, arches, wall pieces) left by whoever lived there.
  - **Mana crystals** grow in clusters on the walls (`mana_crystal` block). Mining one drops 1-3 **Mana Crystal Shards** (Fortune works, Silk Touch gives the block) and a little XP. Uses for the shards are **[Planned]** (Gemini): vessel fuel, crafting, trading.
  - **Chests are scattered**: some chambers have one near a wall, side caves are likelier, treasure caves hold 2-3 and glitter with crystals, and the boss dais has a reward chest. Loot: vanilla dungeon table plus a chance of rolled gear, an Awakening Shard, and mana crystal shards.
  - Normal gates have a return rift in the entrance cavern (retreat allowed); **S-rank (red) gates have none** until the boss dies. The exit rift opens on the boss dais.
  - Monsters are vanilla placeholders until our own mobs exist (§10, roadmap).
- **Gate aging [Built]** (owner request 2026-11-27): the longer a gate stays open and uncleared, the stronger it gets, slowly and in steps. Numbers in `GateRules`:
  - Age is server game time since the gate opened (`GateBlockEntity.openTime`), so it only grows while the server runs. No offline growth.
  - Every **7 in-game days** uncleared (about 2 h 20 min of play) the gate **surges** once: its monsters get **+3 levels** (still capped at the rank's max level), and chests roll **+5%** better. Up to **3 surges** per rank.
  - After the 3rd surge plus another 7 days (**28 in-game days**, about 9 h 20 min of play) the gate **ranks up** one step (E→D→C→B→A→S): its `RANK` blockstate changes (the ring color and any ancient gate runes change via `AncientGate.setRank`), surges reset. A dungeon that was already built keeps its layout; its living monsters are rescaled to the new rank, and 25% more are added.
  - [System] message to players within 128 blocks on a surge ("The C-Rank gate grows unstable.") and a title on rank-up. Gamerule `projectzero:gateAging` (default on). Debug: `/pz gate age <days>` on the gate you are looking at.
  - An E gate needs about 140 in-game days (~47 h of play) to reach S. That is the "long, long time".
- **Dungeon breaks [Built]** (gamerule `projectzero:dungeonBreaks`, default **on**; debug: `/pz gate break` on the gate you are looking at):
  - **When:** a gate breaks at its **2nd rank-up** (56 in-game days uncleared, ~19 h of play), or, for an S gate that cannot rank up, at its next rank-up time. It only breaks while a player is within 96 blocks; otherwise it waits (no breaks in unloaded chunks).
  - **What happens:** the gate's blocks get `BROKEN=true` (the rift shakes, flickers and bleeds red; `GateRiftRenderer` draws it). Players within 128 blocks get a red title "DUNGEON BREAK" and a [System] line. Then **5 waves, one every 60 s**: `size.mobCount() / 2 + 2` monsters from the dungeon's pool (sea gates: drowned and guardians) at the gate's rank and surge level appear within 6 blocks of the rift and hunt the nearest player. The **dungeon boss walks out with the last wave**.
  - **Ending it:** kill the boss outside. That gives the normal clear rewards (shard, gear roll, `gatesCleared`) and closes the gate (ruining ancient gate stones). Monsters still inside a built dungeon are removed when the break starts ("they came out"). A broken gate cannot be entered.
  - Balance knobs in `GateRules`: `BREAK_AFTER_RANKUPS = 2`, `BREAK_WAVES = 5`, `BREAK_WAVE_TICKS = 1200`, `BREAK_PLAYER_RADIUS = 96`.
  - **[Built] Storm the gate** (`GateBlockEntity.stormable`, `GateService`; owner idea 2026-11-27): if players kill every monster from the current wave before the next wave appears, the rift steadies (`stormable = true` + `END_ROD` pulses) and can be entered. Inside, the dungeon is still populated. Clearing it from inside (killing the boss there) opens the exit rift, ends the break, and closes the gate, just like killing the boss outside. While anyone is inside, no new waves spawn outside; if everyone leaves without clearing it, the wave timer resumes from where it paused.
  - **[Built] Corruption spread** (`gates/CorruptionService`, `CorruptionSavedData`, `#projectzero:corruptible`; owner idea, 2026-11-27): during a break, the dungeon's inside spreads into the overworld around the rift (`GateDungeonArena.themePaletteFor`). Terrain turns into whatever the dungeon is made of, such as cave stone, crystals and moss, or for sea gates, flooded prismarine and wet stone. The longer the break runs, the further it creeps.
    - **Limits:** it spreads in slow steps (expanding per wave) up to a hard radius (`12..24` blocks by rank E..S in `GateRules.corruptionRadius`). Only natural terrain blocks in `#projectzero:corruptible` are converted. Player builds, containers, block entities, persistent player leaves, and unloaded chunks are never touched. It only runs while a player is nearby, like the break itself.
    - **Cleanup:** every converted block is recorded with its original state in `CorruptionSavedData`. When the boss dies and the break is contained, the corruption recedes outer-ring-first over ~30s (`CORRUPTION_RECEDE_TICKS = 600`) and the original blocks come back. Ancient gate ruins stay. If a break is never contained, the corruption stays at its cap and never grows further.
    - **Tuning:** gamerule `projectzero:breakCorruption` (default on), `GateRules` knobs (`CORRUPTION_SPREAD_INTERVAL_TICKS`, `CORRUPTION_BLOCKS_PER_STEP`, `CORRUPTION_RECEDE_TICKS`), and `/pz gate corruption grow|clear`.
- **Sea gates [Built, Claude 2026-11-27]:** gates that open over ocean water are sea gates (`GateBlock.SEA`, `DungeonRecord.sea`; `/pz gate spawn <rank> <size> sea`). The rift swirls teal. The dungeon is the same cave plan, flooded: every cave floor sits below the entrance floor and the water reaches it, so tunnels are swims and chambers have an air pocket under the dome. Seagrass, kelp and sea pickles below; crystals and chests are waterlogged. Monsters: drowned and guardians; the boss is a drowned, or an elder guardian for A and S. Entering grants 3 minutes of water breathing. The exit rift opens on an island in the boss cavern.
- **Ancient gates [Built, Claude 2026-11-27; redesigned as raised ruins 2026-12-07, needs in-game check]:** some gates are old, and they look it. Owner, 2026-12-07: the old flush ring did not read as ancient; the gate now stands a few blocks off the ground with variety and ruins around it (this replaces the 2026-11-27 "subtle, not a pedestal" note). The rift stands on a **plinth** 2 (small), 3 (medium) or 4 (large) blocks above the land (medium and large are sometimes a step lower; mounds a step higher), in one of four layouts: **stepped dais** (a weathered ziggurat, stairs up the front and back, chipped corners, grass creeping onto the bottom tier), **earth mound** (the dais swallowed by a mound of the local ground, with half-buried stairs and dressed stones poking through), **collapsed terrace** (one corner caved in, its blocks strewn down the slope and across the ground) and **pillar court** (a dais ringed by tall pillars and a guardian pair beside the ring on medium/large; most are snapped and their drums lie where they fell). The ring of carved stones is the same circular band, but whole **sections** of it have fallen (one to three arcs on the shoulders; the keystone and the stones set in the plinth hold), and the stones are rough 3D rock, not a flat hoop: each run of the band is its own block of uneven thickness, some set proud of the front or back, most with one or two rune-free chunks sitting on them tilted about a different axis (x, y or z, 22.5 or 45 degrees). They are weathered: cracked or moss-grown stone mixed in, only about 15% still carry whole rune channels, a quarter are eroded and the rest are bare rock, and an untinted skin of cracks, grime streaks and growth (teal-olive moss, rust dust on sandstone, rime on deepslate). Worn rune plates pave the plinth top and rune seals flank the rift. Around it, 5 to 11 **ruins** lie in the grass: broken and fallen pillars, wall stubs, a fallen arch, half-buried carved stones and rubble piles, all within 15 blocks of the centre (the worldgen write limit). The stones **cling** to the rift and nothing of the rift reaches past them (owner rule): on ancient gates the renderer drops the halo and the bright disc, runs the dark face under the stones' inner edge, and keeps the glowing lip thinner than the stones and inside their outer edge, so it only shows where sections fell. The biome dressing is unchanged (jungle leaves and vines, desert sand drifts, snow, swamp roots, forest moss). The layout code is plain Java (`AncientGatePlan`) so `tools/ancient_gate/preview.py` renders exactly what the game builds; `/pz gate spawn <rank> <size> ancient [layout]` picks a layout for testing. **Where they come from:** rarely with the terrain (about one per 700 chunks on dry, fairly flat land; the dungeon is created the first time someone steps in), 1 in 10 natural gate spawns, and `/pz gate spawn <rank> <size> ancient`. **When cleared** the rift closes but the stones stay: the runes go dark, about a third of the ring stones fall as rubble, the paving cracks, and a dark rune seal marks where the rift hung.
- **[Built] (first world + v2 rules) Red gate worlds** (roadmap item 14; core + first world built 2026-12-11, upgraded to v2 rules 2026-12-13 in `gates/red/`, `PROTOCOL_VERSION` 52, placeholder blocks/models `TODO(claude-art)`): a rare red gate (`GateBlock.RED`, crimson palette flag on `GateRiftRenderer`, rolled at **B+ only** via `RedGateRules` 5% B / 8% A / 10% S behind gamerule `projectzero:redGates` default on) spawns looking like an ordinary gate in its rank's colors with **no approach warning** and turns crimson/seals after a 10-second follow window when entered. Opens into a whole **other world** inside `projectzero:red_gate` (`data/projectzero/dimension/red_gate.json`, turquoise sky/water/fog biome `drowned_colonnade`, custom client sky/lightmap `RedGateSkyEffects` driven by each gate's independent inside day/night clock). Each red gate gets its own region slot spaced `4096` blocks apart (`RedGateSavedData`), generated on first entry; **the way back stays shut until the world's boss dies**, then exit rifts open beside the boss and at arrival. Fallen civilizations load from `data/projectzero/red_worlds/*.json` (`RedWorldRegistry`); debug commands `/pz redgate spawn <rank> [world]`, `/pz redgate tp <world> [district]`, `/pz redgate plan`, `/pz redgate clock <days>`, `/pz redgate seal`, `/pz redgate break`, `/pz redgate reset`.
  - **Red gate rules v2, close to Solo Leveling (owner, 2026-12-12; [Built] 2026-12-13, build passed, in-game check pending).** Our own names and numbers; the feel follows the source.
    - **Looks ordinary until someone enters.** A red gate spawns as a normal rift in its rank's colours, with no warning and no red tint. Red gates roll at **B rank and up** only (none at C or below). The first hunter in starts a **10-second follow window** for the rest of the party; then the overworld rift **turns red and seals**: nobody else can enter, and its mana reading (if a scanner exists) shows `???`.
    - **Nobody leaves until the clear condition is met.** The gate opens again only when (a) the world's boss dies (exit rifts open, as now), (b) the whole raid inside is dead, or (c) it **breaks** (below). No teleport, waypoint, recall item, ender pearl, guild summon, remote guild chest or bank access reaches in or out. Beds don't work and nights can't be skipped.
    - **Time runs faster inside: one day inside is one hour outside** (gamerule `projectzero:redGateTimeRatio`, default 24). Each red gate keeps its own inside clock with a full day and night cycle at normal day length and its own sky. When every online player is inside a red gate, the overworld clock and the mod's overworld timers slow to 1/24 so the ratio holds; with players outside, the outside world runs normally and only the elapsed-time readout applies. On exit the System reports time inside and time outside.
    - **A hostile survival trial, with no help.** Each red world has a data-driven hazard (Drowned Colonnade: a cold lagoon mist at night that builds Chill away from fire or shelter; later worlds: desert heat, snowfield frost). Hunger drains about twice as fast, food is scarce (fish, a few garden plants, little in caches), and starvation can kill on any difficulty. Nights bring more and stronger patrols, and the world's monsters grow a level each inside day.
    - **Dying inside** respawns the hunter outside by the sealed gate (normal death drops, gamerules respected), and they cannot go back in. If the last hunter inside dies, the raid is lost and the gate **breaks** a little later.
    - **Break:** if the raid is lost, or after **7 inside days** without a clear (gamerule `projectzero:redGateBreakDays`), the seal fails. A wave of the world's monsters with one elite captain pours out of the overworld rift (the normal break wave system, §9 above), anyone still inside is thrown out, the inside region is wiped, and the gate closes when the wave is beaten. The boss never comes out.
    - **The edge is a forest, not a wall (owner, 2026-12-19; built by Claude, not compiled).** No visible circle or fog wall. The lagoon runs up a beach (from 52 blocks inside the radius) into a dense, dark forest that starts about 24 blocks inside it: slim dark trunks, some huge 2x2 elder trees with buttress roots, layered dark-oak/azalea crowns, hanging glow-berry vines, ferns, moss and fallen logs (`gates/red/world/RedForestEdge`, plain Java; preview with `python tools/red_gate/preview.py OUT_DIR`). Players can walk in under the first trees, then an **invisible `barrier` ring at the radius** stops them (bound stone under the ground; trunks and leaves crossing the ring stay, since nothing natural breaks inside). The forest keeps going **80 blocks past the barrier** as backdrop, and the client thickens the mist over the last ~110 blocks to the edge so the trees fade out instead of ending: it should look like a piece cut out of an endless world. Worlds generated before this keep their old rim; reset or open a new red gate to see it.
    - **One boss, no side vaults.** The Last Magistrate is the only clear condition of the Drowned Colonnade. The three Sealed Vaults and their titled mini-bosses were removed 2026-12-12 (a Claude invention the owner found redundant next to gates and the five world bosses per continent).
  - **First built world — The Drowned Colonnade v2 (fallen people: the Aurelline, upgraded 2026-12-11):** pale marble ruins swallowed by nature over turquoise lagoon water, expanded to **~1000 blocks across** (`radius = 500` in `data/projectzero/red_worlds/drowned_colonnade.json`) and built **chunk-by-chunk as players explore** (`DrownedColonnadePlan` planned once in ~2 ms and cached, `DrownedColonnadeChunkBuilder` streaming 16×16 chunks with watertight `bound_stone` floor at `wy - 8`, a **dense forest edge** instead of a wall (below), and invisible `BARRIER` ceiling cap at `wy + 148`, keeping entry freeze-free and `/pz instance audit` clean). Eight interconnected districts linked by causeways, broken bridges, and navigable channels (`DrownedColonnadeDetail` + `RedWorldPalette`, `TODO(claude-art)` per district): **The Lagoon Gate** (arrival harbour, sunken quays, toppled lighthouse, sunken boats, mooring posts, customs hall), **The Colonnade Ward** (fluted column avenues, statues, fountains, mosaic bathhouse, Wardens' Camp pavilion), **The Aqueduct Terraces** (3 tiers of walkable arched aqueducts with spilling waterfalls and 3 colossal overgrown stone waterwheels), **The Hanging Gardens** (4 overgrown cliff terraces, flowering trees, ruined verdigris greenhouse dome), **The Temple Tree** (colossal hollow-trunk tree rising to `wy + 122` through a shattered temple with radiating marble-tearing roots, interior spiral climb, and walkable canopy branches reaching the Sky Wards), **The Archive of Weights** (vaulted library, collapsed shelves, giant suspended balance scale-pans, mosaic reading court), **The High Court** (cliff city climbing 82+ blocks via a grand processional staircase flanked by waterfalls and tattered banners up to **The Last Magistrate**'s throne hall), and **The Sky Wards** (7 floating city shards at `wy + 78..122` linked by broken sky bridges). Holds **24** `MuralTabletBlock` tablets (`mural_0..5` finished by Claude, `mural_6..23` placeholder `TODO(claude-text)`), **24** loot caches, **8** hidden rooms behind diggable gravel rubble (`#projectzero:instance_breakable`), lazy proximity-spawned Aurelline mobs by district + ambient lagoon fish/glow squid, and debug commands `/pz redgate plan` and `/pz redgate tp <world> [district]`.
  - **Still planned:** additional fallen-civilization red worlds, lore polish by Claude, and bespoke 3D models/block textures.
- **[Built] Hidden dungeons** (renamed from "Mirror Dungeons" 2026-12-10; owner correction 2026-12-10; core built in `gates/hidden/`, placeholder blocks/models `TODO(claude-art)`): a real, physical **sealed-off section of the same dungeon behind a huge old stone door** in the boss cavern wall—no teleport, no mirror, no portal surface, and no clickable block. (The old dungeon-side `HiddenSealBlock` roll was removed; `HiddenSealBlock` and `/pz hidden place <rank>` remain for planned **overworld** ruins only.)
  - **Finding one:** a rare roll when a gate dungeon is built (`HiddenDungeonRules.hiddenSectionChance`: 2% at E rising to 10% at S; gamerule `projectzero:hiddenDungeons`, default on; `/pz hidden force`). When it rolls, `GateDungeonArena` reserves the `+Z` space beyond the boss cavern and `HiddenSectionBuilder` builds the physical passage, rule rooms, trial hall, and sealed side return corridor in the same dungeon slot wrapped in an unbreakable `rift_seal` shell.
  - **The door:** a huge two-leaf stone door built into the boss cavern wall (`TODO(claude-art)`). Dead wall while the boss lives; after the boss dies, it grinds open step by step with stone dust and cold seam light while the normal exit rift also opens off to the side. Walking through is the choice. Once the party crosses the threshold, the door grinds shut behind them until the trial ends.
  - **Inside (rule rooms):** a descending passage leads into an older, quieter place built from pluggable rule rooms (`gates/hidden/rules/` + `HiddenRuleRoomRegistry`), each with lethal consequences and at most one cryptic System line on entry:
    - **Hall of Turned Faces (`turned_faces`):** `StoneStatueEntity` sentinels freeze while any living player watches them (view cone + LOS) and rush/strike hard when unwatched.
    - **Still Water Gallery (`still_water`):** shallow floor water; walking calmly is safe while sprinting or jumping creates ripples that wake wall sentinels firing at the ripple source (tracked per player).
    - **The Low Arch (`low_arch`):** a heavy slab lifts only while every living player in the room crouches facing the arch for 3 continuous seconds; standing upright near it while it lifts throws you back and resets the slab.
  - **The trial room & judgement:** the final room speaks in the System's judging register (`HiddenTrialScreen`, `PROTOCOL_VERSION` 47) and offers **"Leave with your life"** (opens the sealed side return corridor back to the boss cavern; no advancement; section closes) or **"Be judged"** (seals the room and begins a combined-rules fight with flank statues, water strips, and the multipart `HiddenWardenEntity` carrying 3 glowing breakable `WardenSealPartEntity` seals). Breaking all 3 seals passes the trial, reopens the great door, and calls `JobService.advance` (or grants an Awakening Shard + Rare accessory if already advanced / jobless). Failing means death inside and closes the section for that player. Debug: `/pz hidden force`, `/pz hidden room <id>`, `/pz hidden reset`.
  - **Multiplayer:** anyone in the party may enter while the door is open; only living players in the trial room are judged, each separately.
  - **[Built] Overworld ruins (2026-12-22):** three landmark templates each hide a carved seal at the bottom of a stair: the **Sunken Chapel** (temperate; stair behind the altar to a crypt), the **Leaning Needle** (dry lands; a fallen obelisk, spiral stair under its torn plinth) and the **Cold Barrow** (cold lands; a corbelled chamber in a ring of stones). Seal rank by position: C 60%, B 30%, A 10%. Three Mana Crystal Shards open one, and the dungeon behind it always holds a hidden section.
  - **[Built 2026-12-31] Six rule rooms, three at random per section.** New: **the Counted Steps** (nine rows of slabs, one safe slab each; the way lights up every few seconds, a wrong slab bites and throws you back), **the Last Light** (walk inside a drifting light through a hall whose dark hurts), **the Open Hand** (blades fall on whoever carries anything in either hand). The Kneeling Court keeps its three. Test: `/pz hidden room counted_steps|last_light|open_hand`. The Monarch re-awakening roll works for every legendary line (section 8).
  - **Still planned:** Claude art polish for the door, rooms, statues, and Warden.
- **[Built] Sealed zones** (owner idea 2026-12-02, an open-world dungeon; core loop built on `gemini/sealed-zones`, art polish `TODO(claude-art)`): sometimes a high-rank gate does not open a portal. Instead the dungeon **swallows a patch of the overworld**: a dome of rift light drops over a wide area (around 150 to 400 blocks across, by rank), the land inside takes on the dungeon's theme (like corruption spread, recorded and restored the same way), and monsters spawn in waves across it.
  - **Leaving is always allowed** (Jaime, 2026-12-18; replaces the old "No leaving" rule): the dome marks the zone and the land inside is mana-dead, but players can walk out, pearl, use waypoint stones, enter gates or change dimension at any time. Killing the boss is how the dome lifts, not how you escape.
  - **Warning:** a [System] notice and a visible shimmer give a few seconds of warning before the dome seals.
  - **Clearing it:** killing the boss lifts the dome, gives the normal clear rewards plus a bonus chest, and the land heals outer ring first.
  - **Limits:** never over a civilization's center or a player's claimed land plot (section 16e). Gamerule `projectzero:sealedZones`, default on. The zone only advances while a player is inside or near it.
- Gate monsters go in the `projectzero:gate_monsters` entity tag so they give the ×3 XP.
- Loot: skillbooks, gear, Awakening Shards, mana crystals.
- **Mob scaling [Built]** (owner decision 2026-11-26; `GateRank`, `MobScaling`, `XpRewards`). Vanilla mobs never scale: you outgrow them, like E-rank mobs. Gate monsters scale **by gate rank**; each rank doubles health, damage, and XP, and has a target player level:

  | Rank | E | D | C | B | A | S |
  |---|---|---|---|---|---|---|
  | Health and damage | ×1 | ×2 | ×4 | ×8 | ×16 | ×32 |
  | Target player level | 1-15 | 15-30 | 30-50 | 50-70 | 70-90 | 90+ |

  - Each gate monster gets a **mob level** inside its rank's range (shown on its name tag). Bosses sit at the top of the range.
  - **Level gap XP:** a mob more than 5 levels below the player gives 5% less XP per extra level, down to 10%. Farming easy gates stops paying.
  - Tune with playtests: at the top of a rank's level band, a player with a fitting weapon should need roughly as many hits on an on-rank monster as a vanilla player needs on a vanilla mob of the same type. At the bottom of the band the monster should be clearly harder (see "A hard start" in section 2).

### 9d. Den gates (owner direction 2026-12-23) **[Built 2026-12-23, seen in the game client in the cloud, waiting for the owner's playtest]**

Owner: "in phase 3 also add the gates that we see in solo leveling, add blocks and mobs if necessary like the giant ants". A den gate is a dungeon where **one people lives**: its own rock, its own monsters and its own ruler, next to the eight older worlds that mix families. The ideas are the series'; the names, looks and moves are ours. Code: `den/`, `gates/DenDecor`, numbers in `DenRules`.

| Den | Ranks | Who lives there | Ruler |
|---|---|---|---|
| **Amber Nest** | B, A, S | Amberjaw workers (in columns of 3 to 6), soldiers, spitters, drones | **Ossara, the Brood Queen**; at A and S her heir **Veyrax** after her |
| **Pale Hollow** | D, C | Webstalkers, Silkfang Brood, Loom Matrons, Gravemoths | **Velmira, the Pale Weaver** |
| **Serpent Mire** | C, B | Mire Adders (buried until you are close), Scalekin, Bog Slimes | **Sythra, the Ringed Coil** |
| **Orc Warhold** | B, A | Orcs, wargs, Orc War Drummers | **Urzhak, the Orc Highcaller** |

- **How often:** 45 of 100 land gates of a rank that has dens, those of §9e and §9f included (`DenRules.roll`, fixed by the gate's slot and rank). Sea gates never; E gates only the Lost Line (§9f). `/pz gate test <amber_nest|pale_hollow|serpent_mire|orc_warhold> <rank>` opens one.
- **Path:** the same proven cave network as every land gate, so the way in, the return rift, the boss cavern and the exit rift work as before. What changes is what the rooms are made of and who is in them.

```
  E = entrance and return rift   o = chamber   $ = side or treasure cave   B = boss cavern and exit rift
      $   $
      |   |
  E---o---o---o---B
          |   |
          o---$
```

- **Pacing (0 to 5):** entrance 0, first chamber 2, middle chambers 3 to 4, side caves 1 to 3, boss 5. At A and S the nest has a second peak: when the queen dies the exit stays shut, something opens its eyes in the amber behind her, and the gate only clears once Veyrax is dead.
- **What makes each fight different:**
  - **Amber Nest:** hitting one ant calls every ant within 18 blocks. Brood eggs hatch when touched or broken. Spilled resin slows you. Ossara makes eggs hatch.
  - **Pale Hollow:** webs slow you, cocoons hang from the roof, Velmira brings the roof's silk down in her second half.
  - **Serpent Mire:** the floor itself may hold an adder; sneaking halves the distance at which it notices you. Sythra pulls you in and coils.
  - **Orc Warhold:** a drummer strengthens every orc within 16 blocks, so it is worth killing first. In Urzhak's second half his spirits circle and throw embers.
- **The space tells who lives there:** comb walls and egg clutches thicken toward the queen, wrapped prey hangs in the hollow, stone snakes wind up the temple's pillars, the warhold has beds, war drums, trophy bones and a throne.
- **Sound:** every sound is a vanilla one for now.
- **Loot and use:** each den monster drops a part that is used in at least one recipe (shield, poison splash and arrows, spyglass, glow silk, nest amber, mire lamp, war drum, hide wall, war banner). The heir's blade makes an enchanted diamond sword.
- §24's rule "no ant island" still stands for the story: the Reefborn Brood stays coral and sea-insect. The Amber Nest is an ordinary gate.

### 9e. Four more den gates, after other dungeon manhwa (owner direction 2026-12-23) **[Built 2026-12-23, seen in the game client in the cloud, waiting for the owner's playtest]**

Owner: "can we also implement more dungeon types and monsters from other similar manhwa like dungeon architect and so on". Each gate takes one *idea* the genre keeps coming back to; names, looks and moves are ours.

| Den | The idea | Ranks | Who lives there | Ruler |
|---|---|---|---|---|
| **Drafted Halls** | dungeons that somebody designed, trap by trap | C, B, A | Plinthguards, Callipers | **Orvane, the Last Draftsman** |
| **Relic Tomb** | tomb raiders and cursed treasure | D, C, B | Urnlings, Gilt Wardens | **Merrakhen, the Walled King** |
| **Last Playhouse** | a theatre that never closes | D, C | Stringlings, Understudies | **Corvelle, the Maestra** |
| **Swallowed Deep** | a dungeon that is alive, seen from inside | B, A, S | Palecells, Lashworms | **Ghorrum, the Buried Heart** |

- **Built rooms:** the first three are not caves. Rooms are squares with rounded corners under a level roof, the boss room is a round hall under a stepped dome, and lamps sit on a grid (`Den.builtRooms`, `GateDungeonArena.carveRoom`). The plan of rooms and tunnels is the same proven one as §9d. The Swallowed Deep keeps the caves.
- **Path and pacing:** as in §9d, entrance 0, first chamber 2, middle chambers 3 to 4, side rooms 1 to 3, boss 5. In the halls the first corridor only shows the chalk line; traps start with the first room.
- **What makes each one different:**
  - **Drafted Halls:** spike plates spring a moment after they are stepped on, trip tiles fire the dart faces nearby. Traps take a share of maximum health from **anybody**, so monsters can be led over them, and a trap's kill counts for the nearest hunter. A Plinthguard's stomp sets off every trap around it. Orvane draws lines and circles that go off later, raises walls that fade (or can be broken), and turns part of his floor into spike plates in his second half.
  - **Relic Tomb:** a relic on its stand is a choice: a piece of equipment and mana shards of the gate's rank, and every guard in the room gets up. Wardens kneel until then, or until somebody walks right up to them without sneaking. Some urns are Urnlings. Merrakhen takes less damage while the wardens he called still stand.
  - **Last Playhouse:** puppets come as a cast of 3 to 5 and get up once more after being cut down. Corvelle rakes in twos, pulls in whoever stands still, and her spotlight follows its star.
  - **Swallowed Deep:** bile pools eat at those who stand in them. Palecells come in clots and slow, Lashworms are rooted but reach five blocks. Ghorrum never moves; its heartbeat runs outwards along the floor and has to be jumped.
- **Older dungeons:** a dungeon now writes down the world it was built with. One built before this update keeps the monsters it had, although more gates roll dens now.
- **Blocks and parts:** 26 blocks (12 with shapes or behaviour of their own) and 8 monster parts. Generators `tools/textures/den_blocks_2.py` and `tools/mobs/den_beasts_2.py`. Numbers in `DenRules`.
- **Try one:** `/pz gate test <drafted_halls|relic_tomb|last_playhouse|swallowed_deep> <rank>`.
- **Claude's choices, open to change:** which four ideas, the names, and 45 of 100 gates instead of 35.

### 9f. A third four den gates, after more manhwa (owner direction 2026-12-23) **[Built 2026-12-23, seen in the game client in the cloud, waiting for the owner's playtest]**

Owner: "i love it add more from manhwas". Same rule as §9e: one *idea* each, with names, looks and moves of our own.

| Den | The idea | Ranks | Who lives there | Ruler |
|---|---|---|---|---|
| **Lost Line** | the end of the world begins on the evening train | E, D, C | Straplings, Cablegnaws | **Halvorn, the Last Conductor** |
| **Cold Foundry** | the legendary smith, seen from the wrong side of the anvil | C, B | Slaglings, Spoilheaps | **Brondt, the Unpaid Smith** |
| **Ledger Court** | reapers in black hats who read out the names of the dead | B, A | Namebearers, Cudgelkin | **Haesol, Keeper of the Ledger** |
| **Watching Stage** | stars that watch hunters and pay for a good show | A, S | Starhusks, Voidhounds | **Aurelith, the Fallen Star** |

- **Rooms and pacing:** built rooms (§9e), the same plan of rooms and tunnels as §9d, the same lead-up to the boss.
- **What makes each one different:**
  - **Lost Line:** a step on a ghost rail calls a ghost train. The signals nearby turn red, and 1.6 s later it runs down the track. It takes 20% of a player's health and 40% of a monster's, so it can be used against them. Sneaking over the rails is safe. Straplings hang from the ceiling straps and drop in crowds. Halvorn calls trains across his own arena.
  - **Cold Foundry:** steam vents throw up whoever stands on them, which hurts but also lifts you out of a sweep. The temper anvil gives Strength for a minute, once, and its noise wakes everything within 20 blocks. Brondt glows and only takes 60% of the damage until he is led to a quench trough (3 blocks): then he staggers and stays cold for 13 s. The troughs also put out a burning hunter.
  - **Ledger Court:** a Namebearer that finishes calling a name marks its hunter. The third call takes 40% of maximum health and brings slowness and darkness. Calls are forgotten after 30 s, or at once when a name bell is rung. The bell also staggers the reapers within 12 blocks and breaks Haesol's reading.
  - **Watching Stage:** a favour plate gives Strength, Speed and Regeneration for 20 s to the first who steps on it, **hunter or fighting monster**, and lights up again after 45 s. Aurelith draws constellations whose lines burn, calls in part of the cast, and ends with rings of light rolling over the stage.
- **E gates can be dens now:** the Lost Line starts at E, so new hunters meet one.
- **Blocks and parts:** 32 blocks (7 with behaviour of their own) and 8 monster parts. Generators `tools/textures/den_blocks_3.py` and `tools/mobs/den_beasts_3.py`. Numbers in `DenRules`.
- **Try one:** `/pz gate test <lost_line|cold_foundry|ledger_court|watching_stage> <rank>`.
- **Claude's choices, open to change:** which four ideas, the names, the ranks, dens from E rank. The share stays at 45 of 100 gates of fitting ranks.

### 9g. The frost clan, the red knight and the bosses that change sides (owner direction 2026-12-23) **[Built 2026-12-23, seen in the game client in the cloud, waiting for the owner's playtest]**

Owner: "did we implement everything from solo leveling accordingly? We could have like the ice elves / Igris / Beru" and "Igris and beru could also be bosses, like they were in the manhwa/anime, then be turned by the shadow monarch as an ally, but the turning needs to have a percent success and there is a limit to how many times he can try to arise the same corpse". Counterparts only: names, looks and moves are ours.

| Den | The idea | Ranks | Who lives there | Ruler |
|---|---|---|---|---|
| **Hoarfrost Hold** | the ice elves | B, A | Hoarkin Archers and Blades, Snowmaws | **Hravane, the First Frost** |
| **Vacant Throne** | the red knight guarding an empty throne | C, B, A | Oath Hollows, Pennant Hollows | **Caldrith, the Crimson Vigil** |

The third counterpart, the ant king, is **Veyrax** in the Amber Nest (§9d). He gained two moves: **Devour** (below 75% health he eats a worker for 12% of his health; hit him before he reaches it and he staggers) and **Royal Screech** (calls two workers).

- **Hoarfrost Hold:** away from a fire the cold builds with the game's own freezing; leather keeps it out. A thaw brazier, lit by hand, warms 6 blocks for 40 s and then needs 30 s. The cold ends when the gate is cleared. A Snowmaw that charges into a wall sits down for 3 s.
- **Vacant Throne:** the knights fight **one at a time**; the others salute and wait. Hit a waiting knight and all of them draw for 20 s, or until somebody takes the hilt of an **oath sword** (then it rests 1 minute). Caldrith guards his front (75 degrees each side) and ripostes; from behind he takes 35% more.
- **14 blocks, 7 monsters (2 of them bosses).** Generators `tools/textures/den_blocks_4.py`, `tools/mobs/den_beasts_4.py`. Both bosses have circles and a roof attack (§38): Hanging Winter and Standing Vigil.

**The Umbral Monarch** (`den/shade/`, numbers in `ShadeRules`): the first Monarch class, the Gravewarden's way up.

- **Becoming one:** a Gravewarden who passes a Hidden Dungeon trial may awaken: 1, 2, 3, 5, 8, 12% from E to S, doubled for one who already advanced. One holder per server (§24c); lost by rerolling or 30 real days away. For testing: `/pz monarch take`.
- **The body:** a den boss killed with its Monarch within 48 blocks leaves a body for 3 minutes, showing the calls left and the chance.
- **Rouse the Fallen:** each call has a chance: 60, 55, 50, 40, 30, 20% from E to S, up to 15 points either way for the level gap and up to 5 for Intelligence, never under 5 or over 90. **Three refusals and the body is ash.**
- **Bosses at once:** one, two from level 60, three from 90.
- **Shades** wear a dark version of their own skin, keep their own attacks and are smaller, so they fit the tunnels. They never hurt their Monarch's side. A fallen shade rests 3 minutes and is never lost. They catch up when left behind and sink away when the Monarch changes world.
- **Grades:** Thrall, Vanguard, Champion, Warlord at 0, 20, 60 and 150 kills. C and B bosses start as Vanguard, A and S as Champion. From Champion on they know their second-half moves. Raising the same boss again counts as 25 kills.
- **The rest of the army (owner "continue", built later the same day):** ordinary monsters that die near the Monarch leave a body too, for 1 minute (16 at most lie about). One word calls the nearest boss and **every ordinary body within 9 blocks at once**. Soldiers answer 15 points more readily, have their own room (30 in the host; 3 at once, one more every 15 levels, up to 10), start as Thralls and rest 1 minute after a fall.
- **Older bosses that answer:** the Orc Warboss, Old Mossback, the Spore Mother, the Riftbound Sentinel and Ruinhorn (tag `shade_bosses`). Room for 20 bosses, one of each. Houzhan, the Mire Hydra and the other lords have staged fights and come later. Mythical beasts, sea life, dragons, rooted plants and story enemies never answer (tag `cannot_be_raised`).
- **Muster the Host** calls everyone who is marked, or sends everyone back. Sneaking opens **the host screen**: the figure of each shade, grade, health, attack, kills and state, with buttons to call, send back, mark and release.
- **The dark look** of every monster without a painted skin is made on the client from its living skin (`client/ShadeShroud`).
- Passing the authority down and taking it in PvP wait for the Crown story. The grade Sovereign Marshal is kept for the story's ending (§24d).

### 9h. The Pyrehold, a demon castle climbed storey by storey (owner "continue", 2026-12-23) **[Built 2026-12-23, seen in the game client in the cloud, waiting for the owner's playtest]**

The counterpart of the demon castle: a tower of demons with their king at the top. Names, looks and moves are ours. A and S rank gates; test with `/pz gate test pyrehold A`.

- **A climb:** every room of the main chain lies 8 blocks above the one before, joined by wide stairs. A large gate is nine storeys. Side and treasure rooms are on the level of the room they branch from.
- **The toll:** iron bars close the stair out of every room. One **Tollkeeper** per room holds them; when it falls the bars rise row by row. The way back down is never barred. If a keeper is gone in any other way, a hand on the bars opens them, so nobody can be shut out.
- **Who lives there** (all fire immune, all bleed embers): **Cindlings** (vermin in crowds, cough up embers), **Pyre Bailiffs** (a glaive with a hook that drags you in), **Pyre Cantors** (three embers at once; the roll call heals nearby demons a little and makes them faster and stronger), **Tollkeepers** (a coin press for a maul; a rush that ends in a wall leaves it sitting there).
- **Izkarath, King of the Pyre.** First half: a three-cut chain with a line of fire, **Haul In** (the hook flies down the line it was aimed along, so step off it), **Brand the Floor** (six slices of floor, three burn and then the other three), **Wing Fall** (a leap with two rings of fire), two bailiffs, **White Judgement** (lightning falls where you are heading, so change direction). At half health his wings open and he burns; **All Debts Due** drags everyone to his feet and goes off 2.3 s later over 8 blocks.
- **9 blocks** (Pyre Brick, Pyre Tile, Brand Lamp, Ember Pane, Toll Bars, Pyre Banner, Debtor's Cage, Horn Candelabra, Pyre Throne), 5 monsters, 3 parts. Generators `tools/textures/den_blocks_5.py`, `tools/mobs/den_beasts_5.py`. Circles in the style `pyre` (§38).
- He and his demons can be raised by the Umbral Monarch like all others (§9g).
- Code: `Den.climbs()`, the stair in `GateDungeonArena.stairFloor`, `lowerBars` and `postKeepers`, `den/block/TollBarsBlock`. A climb is laid out differently, so the slot is noted (`noteClimb`) from the saved record before anyone asks for its layout.

## 10. Bosses (Souls-like)

- **[Built]** Bosses and original gate monsters use a five-phase data-driven attack state machine (`combat/enemy/`: `EnemyAttack`, `EnemyAttackRegistry`, `EnemyAttackController`, `EnemyAttackPhase`, `EnemyApproachGoal`, `EnemyAttackRules`, `/pz enemy debug|attack <id>`) with clear wind-ups, facing lock at signal, active strike frames, end-pose chaining, and recovery punish windows. Players learn the patterns.
- **[Built]** Framework pack & ranged upgrades (`combat/enemy/`): data-driven **ranged projectile attacks** (`"type": "projectile"`, aim locked at `SIGNAL`, `projectzero:sling_stone` shield-blockable and parryable via `ParryableProjectile`), shared per-target **attack tokens** (`EnemyAttackTokens`, separate melee/ranged pools of 2, custom costs such as Captain 2-token swings), per-attack **knockback** on landed hits (skipped on parry), load-time **range-gap checks**, and `EnemyAttackMob` hooks (`canPickAttack`, `tickIdleBehaviour`).
- **[Built]** Phases at health thresholds that add new attacks (`RiftboundSentinelEntity`: Phase 2 transition at 50% HP with 40t invulnerable roar, `[System]` notice, poise reset, faster Phase 1 openings, and new Phase 2 moves).
- **[Built]** Stagger/poise (`PoiseService` + `EnemyAttackController` stagger interruption): enough hits or clean parries stagger the boss, cancel its active attack, and open a riposte punish.
- **[Built]** Boss arenas lock the tunnel entrance until the fight ends (`BossArenaLockService`, `RiftSealBlock`, persisted in `DungeonSavedData`), lifting on boss death or full-party wipe (with boss reset to full health, phase 1, and spawn spot).
- Use GeckoLib (or similar) for animated models when we get there; this adds a dependency, so confirm with the owner first.
- **Attack timing and feel follow `.agents/skills/game-feel/SKILL.md`.** Every attack has five phases: opening pose, signal, strike, end pose, return. For enemy attacks, signal + strike lasts at least 7 ticks. The return is the punish window. Make fights harder through timing, not damage.
- **[Planned] Distinctive vanilla combat patterns and timing:** retune the attack patterns and timing of vanilla player attacks and enemy attacks to establish Project Zero's own combat feel. Shape wind-ups, strike frames, recoveries and combinations around our readable, weighty timing. As vanilla enemy stand-ins are replaced by our original mobs, carry the intended combat patterns into those replacements.
- **No warning overlays** (owner decision, 2026-11-27). Like vanilla mobs, attacks are read from the wind-up pose and sound only. There are no glows, glints, danger symbols or ground markers. **Exception for magic** (owner, 2026-12-23): monsters that cast show magic circles, also on the floor, on the target and round the roof (§38). Weapon and body attacks keep to this rule.
- **Hit juice:**
  - Every hit gets a flash, directional sparks, a white flash and flinch on the victim, and a sound on the impact tick.
  - Every hit gets hitstop in tiers: light 1-2 ticks, heavy 3-4, finisher 5-6. The hitstop is client visual only.
  - Finishers and ultimates also get the "anime hit" extras: a longer freeze, an inverted frame, burst lines and an FOV punch-in.
- Camera shake is small (≤0.5°, ≤6 ticks), used only for heavy and boss hits, and can be turned off in config.
- **[Built] Boss weaknesses** (`combat/BossAffinity`):
  - Bosses have a kind and skills have an element. Skill damage on a boss is x1.5 when it is weak to the element and x0.6 when it resists. The attacker sees a [WEAK] or [RESIST] tag.
  - Elements: Physical, Sun, Storm, Hex, Soul.
  - Kinds and matchups:

    | Kind | Weak to | Resists |
    |---|---|---|
    | Undead | Sun, Soul | Hex |
    | Beast | Hex | |
    | Construct | Storm, Physical | Hex, Soul |
    | Abyssal | Sun | Hex |
    | Aquatic | Storm | Sun |
    | Infernal | Soul | Sun |

  - Our own bosses set `pz_boss_kind`. A boss is anything in `#projectzero:bosses`, `#c:bosses`, or a gate boss.
- **[Built] Enemy body reactions** (`client/EnemyReactions`):
  - Blood depends on the creature: red, rot, bone dust, goo, embers, stone, snow, void, ichor or leaf.
  - Blood sprays away from the hit, and death gives a bigger burst. A `gore` client option hides the red blood and rot.
  - Skill marks linger on the body: burn, storm sparks, hex aura, soul wisps. Bosses get a third of the particles for a third of the time.
  - Our own mobs should pick a blood type when we add them.
- **[Built] Player animations** (`client/anim`):
  - These are our own code; there is no animation library.
  - Skills play keyframed body poses: wind-up, strike, end pose.
  - Sword and axe swings become a diagonal slice with a faint swipe arc.
  - Sprinting adds a slight forward lean.
  - First person moves the held item to match.
  - Every movement is animated in third and first person: stride bob and twist, sprint pump and lean, idle breathing, jump, fall, landing squash, crouch, and turn lag.
  - The sword combo is forehand, backhand, overhead chop, then thrust. It resets after 16 ticks without a click.
  - **[Built] Weighty melee strike timing:** attacks begin with a short weapon-class wind-up, and the server applies the normal vanilla attack only on the strike-frame request after validating reach, line of sight, cooldown and the still-held item. Block breaking remains immediate.
  - Bare hands, short weapons, swords, tridents, axes and heavy weapons have different wind-up lengths and keyed first- and third-person poses; impact swishes and hit feedback scale with weight.
  - The slash trail traces the real blade tip.
  - Every item swings its own way: bare hands box (guard, jab, cross, hook, uppercut), and pickaxe, axe, shovel, hoe, trident, mace, fishing rod, thrown items and blocks each have their own motion. **Owner rule:** every new item or action gets a unique animation.
  - **Owner rule:** all our future mobs ship with full movement and attack animation sets (game-feel skill §8).
- **[Built] Parry** (backend on `gemini/parry-poise`; per-weapon poses & FX **[Planned]** for Claude; owner direction 2026-12-02):
  - Press block (right-click with a melee weapon or shield, or a dedicated key) just before an enemy's strike lands. The parry window is short (about 4 ticks at first, a little wider with Sense) and opens with a quick guard pose.
  - **Clean parry:** no damage, a sharp clang with sparks and a short hitstop, and the attacker is knocked off balance. Normal mobs stagger outright. Bosses take a big chunk of poise damage, and a few parries in a row break their stance and open a **riposte**, a heavy counter that does bonus damage with its own animation per weapon class.
  - **Late or early:** holding block too early or too late becomes a plain block that takes reduced damage and costs a moment of recovery, so spamming it is worse than timing it.
  - **Not everything can be parried:** grabs, sweeps, magic blasts and some boss finishers must be dodged. Players learn which from the wind-up pose and sound alone, keeping the "no warning overlays" rule.
  - Each weapon class gets its own parry and riposte animation (rule in §4b of AGENTS.md). Numbers live in a `ParryRules` class.
- **[Idea]** A dodge dash with i-frames needs the owner's approval. There is no separate stamina bar; cooldowns and mana are the commitment cost.

## 11. The System's feel (UI and messages)

- Blue translucent windows with cyan borders, all caps headers (status window is the reference). **[Built]**
- [System] chat lines, on-screen titles for level ups, quest windows that slide in. Quest windows **[Planned]**.
- **[Built] System notices** (`ui/SystemNotices`, `client/SystemNoticeOverlay`; owner idea 2026-11-27): small blue System panels that slide in at the **bottom right**, hold for a few seconds, then fade out. Several stack upward (at most 4), and the oldest leaves first. They're used for level ups, skills unlocked, quest updates, gate alerts (opened nearby, surge, rank up), item pickups worth noting (Shard Vessel tiers), and cooldown-ready pings (`≥10s` slotted skills). They use the same style as the status window, with a soft chime by type. Important ones (job change, dungeon break) still also get the center title. Chat lines become optional, behind `ui.noticeChatLines` in `projectzero-client.toml` (default `false`), so notices don't spam chat. Debug: `/pz notice <type> <text>`.
- **[Built] Minimap, top right** (first version, 2026-11-28; discovery update 2026-12-03): a round System-style, north-up terrain map with a facing player arrow, loaded terrain colors, water depth and height shading, biome tints, nearby rank-colored gates, other-player dots, objective marker, biome name/coordinates, cave-floor sampling, waypoint stones and sealed-zone rings. Undiscovered terrain is hidden. Client options control visibility, size, zoom and coordinates. Association quests and civilization discovery remain unconnected. Our own code, no map library (adding one needs the owner's OK).
  - **[Planned] Move to the top left** (owner, 2026-11-30). The top right stays free for vanilla status effects, and the coordinates/biome line sits under the map.
  - **[Planned] Detail and readability pass** (owner, 2026-11-30: "ours is too lowly detailed and hard to read"). Take ideas from popular minimap mods (per-block colours with stronger height shading and edge outlines, a clean frame, a bigger and clearer player arrow, cardinal letters on the rim, crisp coordinates and biome text, sharper water and cave rendering). Our own code and art; we take ideas only, never their code, textures or exact layout. Uses the System palette (`system-ui-style`).
  - **[Built 2026-12-26, §40e, with a longer reach and for all creatures] Sense shows approaching hostiles** (owner, 2026-11-30). Hostile mobs within a detection radius appear as red dots on the minimap; mobs moving toward the player pulse or show a short trail. The radius grows with Sense on a soft curve, for example `16 + 48 × p / (p + 100)` blocks (16 at base, about 31 at 45 points, 40 at 100, 56 near the top), clamped to what the map can show at the current zoom. Mobs outside the radius are hidden even if loaded. Numbers go in `LevelingRules`. The server decides which mobs a player senses and syncs them, so a modified client can't reveal more.
- **[Built] World map and discovery** (Codex 12, 2026-12-03): server-saved chunk discovery per player and dimension, synced in bounded snapshots and deltas; `regional_map` charts an area for flat biome-tinted/hatch coverage until visited; the System-style `M` screen renders discovered loaded terrain from incrementally sampled, disk-cached tiles and supports pan, nearest-neighbor zoom, a scale bar and double-click/player recenter. It includes marker toggles and hover labels for gates, sealed zones, attuned waypoint stones, other players and the objective. A lowest-zoom continent-view placeholder is present. Association quests, civilization tiers, stations/subway/airport/plane routes and real continent shapes/biomes remain planned.
- **[Built] Continent view hook** (Codex 12, 2026-12-03): a not-charted-yet placeholder at minimum zoom and a `ContinentMapProvider` integration point; there is no continent data yet.
- Our own code, no map library (adding one needs the owner's OK).
- **[Implemented, build and in-game check pending] Minimap rework** (Claude, 2026-12-03: `MinimapOverlay`, `client/hud/HudShapes`, `client/hud/PlayerFrameHud`, `client/hud/ClientPartyCache`; the **N** key or `ui.minimapNorthUp` switches to north-up; party rows wait for a party system to fill `ClientPartyCache`) (owner feedback 2026-12-03: "ours is clunky and it's not even an arrow, so it's confusing"; style ideas from an MMO-server reference video, made our own):
  - **The map rotates with the player's view** by default, so "up" on the minimap is always where the player is looking. A **north-up mode** stays as a client option.
  - **A clear arrow:** a bold, fixed chevron arrow in the center, always pointing up, with a bright outline so it reads on any terrain. Other players are small arrows pointing where they face, not dots.
  - **Compass bezel:** a thin ring around the map with tick marks and N, E, S, W letters that turn with the map, so north is easy to find while the map rotates.
  - **Cleaner look:** a thin, light System-blue ring, a slightly translucent map, flatter colors with less noise, and name labels only for party members, NPCs you are tracking and the quest target.
  - **Location banner:** the current town, district or biome name sits on a small angled tab beside the map and slides in when you enter a new area.
  - **Matching HUD bars:** the HP and MP bars and the party list (top left) get the same clean, slanted style: a thick HP bar with a thin MP line under it, and party members' bars stacked below in smaller size.
- **[Planned] Map overhaul** (owner direction 2026-12-02; the world map, discovery and continent hook above are the built part, the rest is still planned). Continents (section 16g) and the travel system need a real map, not only the minimap:
  - **Full-screen world map (key `M`):** System-styled, zoomable from a local area out to the whole continent. Shows discovered terrain, civilizations and their tier, stations, subway lines and the airport, waypoint stones, nearby and known gates, sealed zones, the active quest's marker, and other players in the party.
  - **Discovery:** the map fills in only where the player has been or has bought a regional map from a merchant or the Association. Civilizations show once visited or once a quest points to them.
  - **Continent view:** zoomed all the way out, the map shows the continent's outline, its biomes as broad colored regions and the plane routes to other continents. Continents the player has not reached are shown as dark shapes with a recommended level.
  - **Minimap restyle:** the minimap gets the same look, continent name and the quest arrow.
  - Our own code, no map library (adding one needs the owner's OK).
- Notification sound: a soft chime. Avoid vanilla sounds long term.
- Daily quest ("Preparation to Become Strong": push-ups, sit-ups, running) is a fun nod. **[Idea]**, only if the owner wants it.

## 12. Equipment and accessories

- **[Built]** (owner idea 2026-11-26; item art & worn gauntlet model **[Planned]** for Claude) Besides armor, mobs can drop **gauntlets, rings and accessories** (amulets, earrings, belts, charms). They have **stats**.
- **[Built] Slots:** gauntlets ×1, rings ×2, amulet ×1, earrings ×1, belt ×1, charms ×2 (8 active slots) + 1 spare locked Relic slot (`PlayerAccessories` in `projectzero:accessories`, opened via the `GEAR` button on the status window; dropped on death only when `keepInventory` is off).
- **[Built] Stats:** each piece stores rolled `AccessoryData` (data component): rarity, gate rank (`E → S`), flat points to the five stats, and at most one special line (`crit_chance`, `mana_regen`, `lifesteal`, `xp_bonus`, `damage_vs_undead`). Rolled when dropped, so two rings of the same name differ.
- **[Built] Rarity & Rank:** colored by rarity (`Common → Legendary`) and tagged with gate rank (`[C-Rank] Silver Ring`).
- **[Built] Drops:** via `AccessoryLootModifier` (`EquipmentRules`): vanilla hostile mobs 1.5% (Common/Uncommon, rank E), other mods' mobs 3%, gate monsters 8%, bosses 100%. Named boss **set pieces** are **[Planned]**.
- **[Built]** Stats from gear (and equipped Title) add to the status window as a separate `(+X)` (`SyncStatBonusesPacket`) so players see base vs. bonus.
- Gear later ties into item 15 (materials and crafting): materials can reforge or upgrade pieces.
- **[Built] Backpacks:** Leather Satchel (9 slots), Hunter's Pack (18) and Rank Pack (27) have shaped recipes and original 16×16 placeholder item icons. Equip one in its own slot beside accessories in GEAR; the equipped item is saved under `projectzero:backpack`, copied on clone, and dropped on death only when `keepInventory` is false. The player model shows a distinct satchel, bedroll pack or crystal-trimmed rank pack in third person, with 64×32 original pixel-art textures; the layer follows the animated body and sits out from chest armor.
- **[Built] Backpack contents and menu:** contents live on each backpack item in the vanilla container data component, so contents travel with the item if it is moved, traded or dropped. Press **B** to open its rows above the player inventory; shift-click moves items in both directions. The server blocks nested backpacks and slots beyond the equipped pack's capacity.
- **[Built] Backpack motion and sound:** packs bounce gently during steps, sway with turns and settle after landing. Opening an equipped backpack plays a quiet leather rustle.
- **[Built] Rank Pack recipe:** eight Beast Pelts around a C-rank Monster Crystal. The Hunter's Pack upgrades a Leather Satchel with eight leather; the satchel uses eight leather and string.
- **[Planned] Backpack item-icon art pass:** replace the original placeholder 16×16 backpack item icons in the later texture pass (`TODO(claude-art)`).

### 12b. Hunter armor, shields and weapons (owner direction 2026-12-02)

**[Planned].** The owner wants the full range of gear a hunter in this genre carries: bulky hunter armor with big shoulder pads, shields and every kind of weapon. Every design is our own; nothing is copied from Solo Leveling or any other work.

- **Armor is our own 3D gear, not vanilla armor:** each piece has its own model on the player (like the worn backpacks), so armor can be bulky and layered: big shoulder pads, raised collars, bracers, greaves, belts with pouches, cloaks and coats that sway, masks and visors.
- **[Built] Weight classes** (classification, tags, transient speed/KB-res modifiers, player poise interrupt thresholds, parry/wind-up deltas, and `StatusScreen` line built on `gemini/weapon-classes`; 3D armor models & extra slots `TODO(claude-art)`):

  | Class | Look | Feel |
  |---|---|---|
  | Light | Hunter coats, leather and cloth, light pads | Fastest movement and dodges, least protection |
  | Medium | Plates over a coat, one big shoulder pad, bracers | Balanced |
  | Heavy | Bulky full plate, huge layered shoulder pads, tower-like helms | Most protection and poise (harder to stagger), slower wind-ups and movement, heavier landing animations |

- **Slots:** helm or mask, chest, **shoulders (its own slot)**, arms, legs, boots, and a cloak or coat. Shoulders and cloak are new slots next to the vanilla four.
- **Sets:** ranked hunter sets made from monster materials and crystals (section 18) for each rank E to S, Association issue sets sold by rank (section 16c), civilization sets with their people's style (elven leafplate, martial lacquer, forge-folk plate), and named boss sets that drop in pieces from bosses (section 12). Wearing a full set gives a set bonus.
- **[Built] Shields** (four shield items, recipes, parry/block/projectile/slow rules, and shield bash built on `gemini/weapon-classes`; 3D models & poses `TODO(claude-art)`): buckler (small, fast, best parry window), round shield (balanced), kite shield, and tower shield (blocks almost everything from the front but slows you and can't parry). Shields block and parry (section 10), can shield-bash, and each has its own animations. Some boss shields have a skill.
- **[Built] Weapon classes** (classification, tags, rules, reach, guard-break & tooltips built on `gemini/weapon-classes`; per-class poses `TODO(claude-art)`): each with its own wind-up weight (`WeaponFeelRules`), combo chain, parry and riposte, and every swing animated per the "every item gets its own animation" rule.
  - Daggers and twin daggers (fast chains, backstabs, throwable)
  - Short swords and longswords
  - Greatswords and cleavers (slow, huge stagger)
  - Curved blades (draw-cut opener)
    - **Katana** (owner reference 2026-12-19, stills in the project's `references/2026-12-19-weapon-anims/`): a long, thin, gently curved single-edge blade; bright polished steel with an edge that glows in the dark; a small gold four-lobed guard, gold collar and fittings; a long grip of pale ray-skin under a diamond wrap. **The wrap is black by default, and the player can give it their own colour** (owner 2026-12-19): it is dyeable now (katana + dyes in a crafting grid, `#minecraft:dyeable`), and the forging minigame (§16b) should let the smith pick the wrap when it is built. Worn sheathed in a long dark scabbard slung diagonally across the back, tip low **[Planned]**. Held one-handed, blade level and out to the side, in the ready stance. Its draw-cut opener is a quick iaido slash straight from the scabbard.
    - **[Idea] More katana moves from the same sources:** a flying crescent of light sent from a full swing (ranged skill), a dash-through cut where the swordsman ends up behind the target before the hit lands, and the real-life finish: a blood-flick (chiburi) and slow resheath (noto) after a kill.
  - Spears, glaives and halberds (reach, thrusts and sweeps)
  - Axes and great axes
  - Hammers and maces (break guards and shields)
  - Gauntlets and knuckles (boxing chains, section 10)
  - Scythes (wide arcs)
  - Bows, longbows and crossbows; throwing knives and javelins
  - Whips and chain blades
  - Wands and staffs (section 19)
- **Combat style from the owner's dragon video** (2026-12-02; we take the style, not the assets):
  - **Weapons are worn, not hidden:** a weapon that is not in hand sits on the body where it belongs (a long blade across the back, short blades and wands at the hip, a shield on the back). Switching to it plays a draw animation, switching away plays a sheathe.
  - **Swap flourish:** drawing a weapon mid-run includes a quick spin or twirl before it settles into the guard, so changing weapons looks deliberate and cool, not like a hotbar flicker.
  - **Big energy slash arcs:** heavy and skill swings leave a wide crescent of light in the weapon's color (cyan for a crystal blade, red for a blood or hex blade) that sweeps past the player and fades over a few frames, with a few straight speed streaks. Light swings keep the thin blade-tip trail from section 10.
  - **Slash recipe in three layers** (from the owner's third reference video, 2026-12-02, a sword-effect breakdown):
    1. **Trail:** a ribbon behind the blade with a bright **white core** and the weapon's color at the edges, gone in about **0.2 s** (4 ticks). Short life is what makes it feel sharp and expensive.
    2. **Arc:** each swing's angle varies a little (overhead, rising, flat, diagonal, with a small random tilt), so the arc **never looks the same twice**, even in a repeated combo.
    3. **Ground wave:** the **last hit of a combo** sends a low shockwave out along the ground: a fading ring of the weapon's color, dust and leaves kicked up, and grass and flowers flattened and springing back as it passes. It sells the finisher as heavy and pairs with the finisher hitstop in section 10.
    These are the default for every melee weapon; heavier weapons get thicker trails and bigger ground waves.
  - **Glowing weapons:** rank and boss weapons have a glow, and some throw small sparks or embers while held and in motion (a red curved blade trailing red sparks).
  - **Special-weapon references (owner, 2026-12-19; stills in the project's `references/2026-12-19-weapon-anims/`; we take the feel, never the assets, characters or moves):**
    1. **Greatsword fire slam, built from layers:** the strike is sold by stacking separate layers that each start on their own beat: swing, fire, hit, boom, growl and embers (labelled on screen in the video; Claude could not hear its audio). Visually: a huge red-glowing greatsword dragged low in a crouched stance, a rising overhead swing, then a wide ring of burning embers and a bright orange shockwave racing across the ground, with embers that linger after. Rule for our special weapons: every heavy or skill strike gets its own **six-layer stack** (whoosh, element, impact, boom, a low creature or weapon growl, a lingering tail) in sound, and the matching visual layers (trail, element burst, impact flash, ground ring, lingering particles).
    2. **Acrobatic bow moveset:** an archer who fights in motion: a front-flip and an upside-down mid-air shot, a low lunge-and-release, a crouched slide, a backflip that ends in a ready draw, and a charged shot with glowing arrows and spinning arc rings around the archer. Bows and longbows get full-body shooting animations like these, not a still draw.
    3. **Katana void rift:** light cuts in the air, then a jagged purple void rift with crackling blue lightning tears open where they were. Reference only for now: the owner chose not to build the rift (2026-12-19).
  - **[Built] Attacking on the run** (server sprint-keep + class-scaled forward lunge & client `SPRINT_KEEP` built on `gemini/weapon-classes`; legs-still-running `RUN_SLASH` pose `TODO(claude-art)`): slashes while sprinting keep the player moving forward in a lunge instead of stopping dead, with the legs still running.
  - **Third-person chase camera:** an optional camera that trails a little behind and above the player with a soft lag, so runs, slashes and jumps look like the video. It hands over to the dragon's chase camera (section 13) when the dragon catches the player.
- **Weapon art:** System-tinged designs that glow by rank, mana-crystal inlays, monster bone and fang weapons, and boss weapons with unique shapes and one special skill each.
- Gear rolls stats like accessories (section 12). Blacksmiths repair, forge and enhance them (section 16b).

## 13. Summons and pets

- **Owner direction 2026-11-29: no vanilla mobs.** Every summon, pet, gate monster and boss will be an original mob of ours. Anything that uses a vanilla mob today (Spirit Hounds as wolves, gate monsters as zombies and skeletons, monster parts dropping from wolves and spiders) is a placeholder, replaced as our mobs land.
- **[Built] Companion roster foundation:** saved per player with `SUMMON` and `PET` kinds, level, XP, five stats, unspent points, gear slots and a live entity UUID. The Beastcaller's Pack Howl creates a Spirit Hound entry; its temporary hounds scale from the entry and earn companion XP from their own kills or when their owner finishes a target they recently hit. Companion balance lives in `CompanionRules`.
- **[Built] Spirit Hound roster hook:** the first Beastcaller Pack Howl creates a summon entry. Temporary hounds take health and damage from its level and stats, credit their kills (and recent-hit owner assists) with XP, and return to the roster when the temporary summon ends. They currently use vanilla Wolf visuals.
- **[Planned] Summons (job-based, combat):** expand beyond the Spirit Hound prototype so summoner-type jobs (Summoner, Beastcaller, Gravewarden...) can call different creatures with skills and mana. Summons should follow the player, fight, return to the roster when dismissed or killed (never lost for good), and evolve into stronger forms. This remains the road to the Monarch path (§8). Raising defeated bosses is built (§9g); raised bosses live in the Monarch's own host, not in this roster.
- **[Planned] Raised dragon** (owner idea 2026-12-02; our own creature design, not a copy of any show's dragon). The showcase summon for a Monarch-class necromancer-type job: after killing a dragon boss, the player can raise it as a permanent summon.
  - **In the reference video** the player runs along a high stone ridge with a glowing red blade, runs straight off the edge, and the dragon surges up under them, so they land on its back and the camera follows straight into flight. That run-off-the-edge-into-the-catch moment is the target.
  - **Summoning while falling:** if the player calls the dragon in the air (jumped off a cliff, knocked off a pillar, thrown off a flyer), a dark sigil tears open below them, the dragon surges up out of it with its wings folded, rolls under the player and catches them on its back, then opens its wings and pulls out of the dive. On the ground it rises out of a sigil at the player's feet instead.
  - **Animation:** the full set from the animation rule (rise, catch, takeoff, flap, glide, bank, dive, hover, land, roar, bite, tail sweep, breath attack, hurt, death), plus the summon-in and dismiss (sinking back into the sigil).
  - **Flight feel:** momentum, not hover-and-strafe. The dragon banks into turns and loses height in sharp ones, gains speed in a dive and trades it back for height when pulling up, flaps to climb (which costs its stamina), glides when the player lets go, stalls if it gets too slow and skids when it lands fast. The rider steers with the look direction and uses keys to flap, dive and use its attacks. Wind and storms push it around a little. Numbers live in a `DragonFlightRules` class.
  - **Look of the flight** (from the owner's reference video, 2026-12-02; the feel, not the assets): a chase camera behind and a little below the dragon that swings out wide on banks and drops low in dives; thin white **wind trails** streaming off the wingtips that curl through turns and dives; slow, heavy wingbeats on the climb and wings tucked in a dive; long low passes over the land at sunset. Takeoff starts from a run along the ground.
  - **Wake over water and ground** (owner idea 2026-12-02): flying low over water, the wingbeats' downdraft leaves **ripples** spreading out on the surface below, a V-shaped wake trailing behind, and a mist of spray on each downstroke; the lower and faster the dragon, the stronger it is. Over land the same wind flattens grass and flowers in a moving path and kicks up dust, leaves and snow. This is the mod's own particles and a ripple decal drawn on the water surface, so it works without a shader pack (shaders just make it prettier).
  - **Weapons and maneuvers:** breath attack in a cone, a diving claw strike that throws the rider's weapon swing into a heavy hit, a tail sweep when landing, and a roar that staggers weaker mobs. Riders can fight from its back with melee and magic.
  - **Limits:** cannot be ridden into dungeons or sealed zones whose ceilings are too low; dismissed inside civilizations unless there is a landing field.
- **[Planned] Pets (anyone, light).** Small creatures anyone can tame or hatch (eggs from gates and hidden dungeons). They follow you, give a small passive bonus (e.g. pick up XP orbs, glow in dark dungeons, warn of nearby gate monsters), and can wear one accessory. A few rare pets help a little in fights.
- **[Built] Player persistence:** companion entries are stored with the player rather than in the world, so they persist through death and dimensions.
- **[Planned] Creature art and summon effect:** use original creature designs, with a System-style blue sigil as creatures rise. The Spirit Hound currently uses vanilla Wolf visuals as a placeholder.
- **[Built] Companions screen:** jobs with `"companions": true` (currently Beastcaller) open a System-style roster from the status window. It shows each companion's level, XP, stats, abilities and four gear slots.
- **[Built] Companion stat points:** companion kills and owner assists grant XP; each level grants three points that are assigned to **random** stats. A crafted **Bond Crystal** resets spent points for redistribution through the screen.
- **[Built] Companion gear data and display:** four named slots store item stacks, show in the roster and add accessory stat bonuses. Equipping gear and rendering it on companion models remain planned.

---

## 14. Technical design rules

- **Server is the source of truth.** The client only displays what the server sends. Every action the client asks for (spend a point, use a skill, reroll) is checked on the server.
- **One entry point per system.** Other systems call `LevelingService` (and later `JobService`, `SkillService`, `TitleService`) instead of editing player data directly.
- **Data-driven content where it is cheap.** Jobs, skills, titles and gate types should end up as JSON data (datapack folders) so new content does not need Java changes. Behaviour (what a skill does) stays in Java, referenced by id.
- **Balance numbers live in one place** per system (`LevelingRules` now; a config file later).
- **Player data** is stored in the player's persistent NBT under `projectzero:stats` and copied on death. If it grows, move to a Forge capability.
- **Every instance is sealed by an unbreakable skin, a break guard and a void safety net** (`instance/`: `BoundStoneBlock` family `projectzero:bound_*`, `InstanceRules`, `InstanceSavedData`, `InstanceProtectionService`, `InstanceProtectionEvents`, `/pz instance audit`, `#projectzero:instance_breakable`, `#minecraft:wither_immune`/`dragon_immune`). Every instanced dimension (`projectzero:dungeon`, `projectzero:red_gate`, `projectzero:library`) wraps its walls, floors, ceilings, and red-world perimeters in unbreakable blocks, allows survival/adventure players to break only their own placed blocks plus `#projectzero:instance_breakable`, filters explosions/mob-griefing/fluid-escape, blocks ender pearls, chorus fruit, elytra, and flying mounts from breaching bounds or room seals, caps red-world build height above the tallest ruin, and catches any void/out-of-bounds faller back to safe interior ground.
- **[Built 2026-12-23] JEI support** (`compat/jei/`): JEI lists our items and crafting recipes, plus a page for each work station: Runeloom, Skill Workbench and Shard Vessel charging. Robes, runes, stitches, skillbooks and charged shards count as separate items by their kind. JEI is optional: nothing outside `compat/jei` may refer to it, and the mod runs without it. The stations' rules live in their own classes and are mirrored in `StationRecipes`, so change both. The Synthesizer joins when it exists.

## 15. Biomes and world ambience

**Owner direction (2026-11-27): giant biomes, replace and improve vanilla, more extreme, huge fantasy trees, fantasy and real-life biomes.**

- **[Built] Giant biomes:** the default overworld uses the Large Biomes climate layout (`data/minecraft/worldgen/noise_settings/overworld.json`), so every biome is about 4× wider. Only new chunks change.
- **[Built] Taller, more extreme terrain:** the overworld is 448 blocks tall (y -64 to 383, `data/minecraft/dimension_type/overworld.json`). Terrain height is stretched 1.35× around the lowlands (`density_function/overworld_large_biomes/depth.json`), so plains stay near sea level, mountains climb to about 330 to 380, and oceans are deeper. The top fade moved from 240-256 up to 352-368. **Use a new world**: an old world's saved chunks don't match the new height.
- **[Built] Realistic vanilla biomes** (`tools/biomes/gen.py`, run with a folder of the vanilla 1.21.1 biome JSONs): 36 vanilla biomes are overridden (`data/minecraft/worldgen/biome/`) with ground detail. That means fallen logs (with stumps, moss and mushrooms), half-buried boulders, shrubs, undergrowth, fern carpets, wildflower clusters, dry grass, moss floors, and coarse dirt, podzol, mud or rooted dirt patches, chosen per biome. For example, forests get logs, shrubs and ferns, taigas get podzol and mossy boulders, savannas get acacia shrubs and dry grass, and beaches get driftwood. Vanilla's own features are untouched.
  - **Rule (crash guard):** never add, remove or reorder vanilla features inside a biome. Our features only go before all vanilla ones (ground patches) or after them, in the fixed order in `gen.py`. A conflicting order between any two biomes crashes world creation ("Feature order cycle found"). `gen.py` checks every biome, ours included, before writing. New biomes must keep vanilla's relative order for any vanilla features they share.

Our biomes are placed with **TerraBlender** (`worldgen/ProjectZeroRegion`, weight 30 against vanilla's 10, so about three quarters of the world is our region (owner's call after trying 60%: our biomes got too hard to find)). Inside our region the vanilla climate layout is kept, and vanilla biomes are swapped for ours, so each one sits where its vanilla cousin would. **Swap common biomes, not rare ones** (owner feedback 2026-11-27: swapping only Dark Forest, Windswept and Meadow made our biomes rare patches). Forest, Swamp and Jungle are swapped inside our region; Plains stay vanilla everywhere for villages. Each biome is data (`data/projectzero/worldgen/biome/`), with ground cover from `worldgen/ModSurfaceRules`. New biomes are tagged into `#minecraft:is_overworld` (so gates and ancient gates appear there) plus their kind (`is_forest` and so on).

- **[Built] Capwood** (giant-mushroom woods, replaces Dark Forest and Swamp in our region): **mega mushrooms** 28 to 48 blocks tall (`worldgen/MegaMushroomFeature`, 1 or 2 a chunk). They have bent, flared stems and three cap kinds: a red dome, a broad brown shelf and a violet dome (new block **Violet Cap**). Each has a glowing underside of **Glowcap Gills** (new block, light 12) with gill rings hanging below. Vanilla-size giant mushrooms grow between them. The floor is mostly mycelium with podzol and coarse dirt, with moss, ferns and small mushroom clumps. No dark oaks. Purple haze.
- **[Built] Elderwood** (elven woods, replaces Forest, Birch Forest and Old Growth Birch Forest in our region): giant **elder trees** (`worldgen/ElderTreeFeature`, about one every two chunks) 26 to 40 blocks tall. Each has a pale trunk that sways slightly, buttress roots that flare out and dive into the ground, upward-reaching branches ending in leaf clouds, a leafy crown, and glowing berry vines hanging from the canopy. Between them are tall birches, moss, ferns, lilies of the valley, alliums and bluets. Teal-green foliage, turquoise water, a pale mint haze and drifting motes.
- **[Built] Sky Pillars** (after Zhangjiajie; replaces the three Windswept biomes and Jungle, Sparse Jungle and Bamboo Jungle in our region): a crowded forest of sheer stone pillars 40 to 170 blocks tall (`worldgen/StoneSpireFeature`, 1 to 3 a chunk, mostly slender with some broad ones). Banded rock (stone, andesite, tuff, calcite), weathered outlines, mossy streaks, pines and leafy shrubs growing sideways out of cracks in the cliffs, a crowded cap of wind-bent pines and shrubs, and long vines down the cliffs. Below is a lush valley of jungle trees, pines and oaks. **Valley mist** (`client/BiomeMist`): fog closes in near the valley floor so rows of pillars fade into haze, and clears as you climb above the tops. **Shape reworked 2026-12-28** (owner, on a picture: "this part is missing details look to 2d"): beds of rock 5 to 17 blocks thick, each shifted and wider or narrower than the last, so there are mossy shelves and overhangs; cracks down the face with dark backs, broken heads on broad pillars, rubble at the foot. New land only.
- **[Built] Skyfall Isles** (a rare biome of its own: replaces only Meadow in our region; villages can spawn here): a dense sky of floating islands 35 to 110 blocks up (`worldgen/FloatingIslandFeature`, 1 to 3 a chunk). Islands never hang over a neighbouring biome: the feature skips any island whose edge would cross the biome border. Each is an upside-down rocky cone with a grassy, flowered top, a skywood or two, hanging roots and glowing berry vines underneath, and sometimes a spring that pours a waterfall to the land below. The ground is lush and full of flowers.
- **[Built] World Trees** (`worldgen/WorldTreeStructure`, `WorldTreePiece`, shape in `WorldTreeShape`; one structure type, two structures, spacing 48 chunks each; owner direction 2026-12-03). Inspired by a learning-set video, deliberately made our own in shape and color (the reference is a pale white dead tree; ours are a leafy living tree and a dark petrified one). Both are drawn chunk by chunk from their seed, up to 8 chunks from the center and the build height. Preview any seed offline: `python tools/worldgen/world_tree_preview.py <seed> [--dead]`.
  - **Living World Tree** (Elderwood, the elves' tree; `/locate structure projectzero:world_tree`): 215 to 245 tall. Three thick strands of warm jungle wood twist gently into a rope over dark oak, the roots splay out mossy, and at two fifths of the height the rope opens into broad, arching limbs (three per strand, plus a dozen lone limbs lower down) under a canopy about 200 across that **fills the sky** when you stand under it (owner direction 2026-12-04; leafy all along the twigs, and twigs grown out into any gap): azalea leaves with pink blossom patches, shroomlight fruit glowing inside the leaf clouds, and glow berry vines hanging below.
  - **Dead World Tree** (Mana Wastes, killed by the dead gate there; `/locate structure projectzero:dead_world_tree`): 240 to 280 tall, petrified into grey basalt with smooth patches and amethyst veins, blackstone in the grooves. Six or seven thin strands braided tightly, pinched at the waist and splayed into buttress roots, opening into a tall, bare crown that forks six times (two great limbs per strand, ten lone limbs below, and small forking branches grown into any empty patch of sky so the crown is a dense net all the way round; owner direction 2026-12-04), with amethyst clusters growing from the twig ends.
  - **The Root Hollow [Built 2026-12-22]:** every dead tree whose ground allows it has a burrow at its foot leading down to Nithrak's hollow (§22e). The dead tree now also grows in the **Bloodmoon Steppe**: the biomes it had before start so far out that the nearest one was about 24,000 blocks from spawn on seed 1; with the Steppe it is about 14,000, close to Varghast.
  - Next: a quest tie-in for the main path.
- **World Tree city** **[Built 2026-12-31, §52a]** (owner direction 2026-12-03, idea from learning set video R030, our own design to come): the living tree stands inside **giant ring arches** with walkways running around them, and a round **capital city** at its foot, with walkways and water channels radiating out from the trunk and patterned plazas. Our version needs its own materials and motifs (elven, not white marble). This is the top-tier capital the Association and civilizations scale up toward (§16c); the elven capital (§16a) is built here.
- **[Built] Skywood** (`ModNature`, textures from `tools/textures/nature.py`): the first tree species of our own, growing on and under the Skyfall Isles. Pale silver bark with sky-blue streaks, blue-white leaves that trail down in strands. Two shapes: a branching one with hanging leaves and a tall broad one (`configured_feature/skywood`, `skywood_tall`). Blocks: Skywood Log, Planks (4 from a log, counts as planks for sticks, tables and so on), Leaves (5% sapling drop), sapling, stripped log, wood, stripped wood, slabs, stairs, fences, fence gates, doors, trapdoors, buttons and pressure plates. Axe stripping preserves log axis; all set pieces have recipes, loot, tags and dedicated held-item placement poses.
- **[Built] Species foliage:** Baobab crowns, Thornwood branch tips, and Spirit Bamboo sprays use their own leaf blocks and textures. Leaves are tagged as leaves and hoe-mineable; shears and Silk Touch harvest them, and Baobab/Thornwood leaves can drop their sapling.
- **[Built] Roots on vanilla trees** (`worldgen/RootsDecorator`, configs from `tools/biomes/trees.py`): every vanilla tree (oak, birch, spruce, pine, dark oak, jungle, acacia, cherry, swamp oak, the mega and bee variants), natural or grown from a sapling, flares at the base and sends roots out that sink into the ground. Big 2x2 trunks get longer roots. Roots only take over dirt, sand, snow and plants.
- **[Planned] More of our own woods:** thin dead-branch blocks and more species (dead and twisted, lush and abundant) to replace vanilla trees in reworked biomes.
- **[Planned] Sky creatures for the Skyfall Isles and Sky Pillars:** **fairies** (small glowing flyers that drift around island flowers, scatter when you run at them, and may lead you to hidden things) and **harpies** (winged hunters that nest on pillar tops and isle cliffs and dive at you). Each needs its full animation set (idle hover, fly, dive or attack, hurt, death) per the animation rule.
- **[Planned] Biome roadmap** (owner approved all of them, 2026-11-27). Built in rounds. Each biome has its own features and new blocks where needed, and keeps a feature order that passes `gen.py`. When our region runs out of vanilla biomes to swap, add a second TerraBlender region.
  - **[Built] Round 3, real-world lands** (biomes made by `tools/biomes/ours.py` from vanilla templates, then checked by `gen.py`; new blocks Limestone, Baobab Log and Baobab Planks):
    - **Cloud Forest** (replaces Taiga): tall 2x2 oaks and big fancy oaks draped in vines, with hanging roots trailing from the leaves, moss ground around the trunks and buttress roots, between spruces, azalea shrubs, ferns and fallen logs. Forty extra springs a chunk on the slopes make waterfalls everywhere. Constant thick fog (`client/BiomeMist`).
    - **[Built] Baobab Savanna** (replaces Savanna): baobabs (`worldgen/BaobabFeature`), fat bottle trunks 12 to 22 tall with a flat crown of crooked branches and leaf pads, among acacias, termite mounds (`TermiteMoundFeature`), golden grass and patches of red earth. Its building set includes logs and planks, stripped logs, wood and stripped wood, slabs, stairs, fences, fence gates, doors, trapdoors, buttons, pressure plates and a sapling that grows the configured Baobab tree feature; every piece has recipes, loot, tags and a dedicated held-item placement pose.
    - **Tsingy Blade Forest** (replaces Badlands and Eroded Badlands): stands of 22 to 44 razor-thin limestone needles (`TsingyFeature`, one stand a chunk) up to about 26 tall with stone points, narrow slots between them, vines in the slots, and bare limestone ground.
    - **Karst Tower Bay** (replaces Warm and Lukewarm Ocean): limestone towers (`KarstTowerFeature`) rising 18 to 58 blocks out of emerald water, with a wave-cut notch at the waterline, sometimes a sea cave straight through, jungle shrubs on a rounded green top, and long vines. Light sea haze. Warm ocean ruins and shipwrecks still appear.
  - **[Built] Round 4, extremes** (new blocks Salt Crust and Block of Raw Mana Crystal):
    - **Salt Mirror Flats** (replaces Desert and Sunflower Plains, so it isn't tied to the far-apart hot zones; plain Plains stay vanilla): salt crust ground with hexagon ridges, and sheets of still water one block deep over every level stretch (`worldgen/SaltPoolFeature`), so the flats mirror the sky. Lonely rocks. Desert pyramids can still appear.
    - **Geyser Basin** (replaces Old Growth Pine Taiga): hot springs (`GeyserFeature`, about one every two chunks) with a pale blue centre ringed in yellow, orange and rust, on white sinter ground with sulfur patches, among the old pines. About half have a vent: a bubble column over soul sand that throws you upward. Steam wisps rise off the water and vents send up tall plumes (`client/GeyserSteam`), with a light haze.
    - **Ice Cathedral** (replaces Ice Spikes): ribbed arches of blue and packed ice 10 to 24 blocks across (`IceArchFeature`) among the spikes, frozen waterfalls hanging from their crowns, and sometimes bones and a skull frozen at an arch's foot. Snow over packed ice.
    - **Crystal Tundra** (replaces Snowy Plains): snow fields broken by outcrops of glowing mana-crystal shards (`CrystalOutcropFeature`) on calcite bases, with small mana crystals growing on them. Igloos and snowy villages can still appear.
  - **[Built] Round 5, fantasy:**
    - **Mana Wastes** (replaces Windswept Savanna): land around a long-dead gate. Ground crystallised in bands of amethyst, calcite and tuff; rocks torn loose and hanging in the air with mana crystals under them; broken gate rings standing upright in rubble; crystal bursts. Purple haze, rising portal motes (`worldgen/ManaWasteFeature`).
    - **Bloodmoon Steppe** (replaces Wooded Badlands and Savanna Plateau): blood grass and thornwood trees (`ThornwoodFeature`), thorny foliage, dead and snapped trees (`DeadTreeFeature`), dead brush, under a blood-red sky with drifting red spores. Blood fibre is used for red dye and as string in lead crafting. Meant as a high-rank danger zone (stronger spawns: next step with the mob work).
    - **Spirit Bamboo Sea** (replaces Cherry Grove and Flower Forest, so it covers wide flat land and not just the cherry slopes): dense groves of giant bamboo (`GiantBambooFeature`), see the polish pass below. Bamboo shoots, the last cherry trees, drifting light motes. Home ground for a martial civilisation later.
    - **Sunken Ruins Marsh** (replaces Mangrove Swamp): half-drowned round towers with a loot chest at the bottom, toppled columns and leaning statues (`SunkenRuinFeature`) among the mangroves, mud ground, spore haze. Witch huts can still appear.
    - **Shattered Sky Plateau** (replaces Stony Peaks): one flat, high grassy table at y 168 (a few broad terraces 3 to 4 blocks apart, easing back to natural ground at the biome edge), split by narrow, zigzag chasms that drop in stepped ledges (4, 12, 24, then 40 to 76 deep) and follow world-wide noise so they run on across chunks. Big broken-off slabs (8 to 18 across, grass on top, jagged tuff underneath) float over the chasms, and natural tuff arches with moss on top span them (`ShatteredPlateauFeature`: `shattered_plateau` levels and cuts, `shattered_sky` floats). Mist thickens with depth below the table and cloud puffs drift in the chasms (`client/BiomeMist`).
  - **Not biomes, built with their systems:** the **Corrupted Zone** is the dungeon-break spread (section 7), made at runtime around a break and healing once it's cleared. The **Monarch's Graveyard** (colossal bones and broken weapons where a monarch fell) is a rare story structure for the main path (section 16).

- **[Next] Polish pass** (owner review 2026-11-27, overworld terraforming is otherwise done). **Owner direction 2026-11-27: polish every existing biome**, not only these two. Each gets denser, more varied features, its own ground detail and its own unique blocks (below). Bamboo and plateau are listed first because they were reviewed first:
  - **[Built] Spirit Bamboo Sea:** groves packed with 2x2 and 3x3 culms (3x3 ones rounded, with a full pale node ring every 4 to 6 blocks) plus a few young 1x1 ones, heights varying around a per-grove average, all leaning roughly the same way, side branches of bamboo fence ending in drooping leaf sprays, a leafy crown with a tapering tip. Narrow lanes wind through the biome along world-wide noise (continuous across chunks), paved with dirt path and flagstones, edged with moss, and lined with stone lanterns (walls, a lantern, a slab roof); moss patches and carpet underfoot. Culms keep off the lanes and off slopes. Biome enlarged by also replacing Flower Forest.
  - **[Built] Bloodmoon Steppe:** now also replaces Savanna Plateau (Wooded Badlands alone made it 10 to 18k blocks away), so it's no longer rare. Three dead-tree shapes (`DeadTreeFeature`): plain crooked ones, snapped stumps with the broken top lying beside them, and great dead trees (thick flared trunks 12 to 20 tall whose branches fork twice), all with roots crawling over the ground. Half-buried skeletons of something huge (`BoneRemainsFeature`): a spine, arching rib pairs (some broken) and a skull.
  - **[Built] Baobab Savanna:** kopjes (`KopjeFeature`), hills of huge rounded granite boulders piled up 6 to 15 tall with a balanced rock on top, grass and acacia tufts in the cracks.
  - **[Built] Salt Mirror Flats:** rows of raked salt cones standing in the mirror water like a drying harvest, and the odd big cone (`SaltMoundFeature`).
  - **[Built] Geyser Basin:** travertine terraces (`TravertineTerraceFeature`): cascades of 3 to 6 round, shallow pools stepping down the slope, white calcite rims streaked orange, each pool's water fully walled in.
  - **[Built] Crystal Tundra:** frozen ponds (`FrozenPondFeature`) on level ground: clear ice over water, mana crystal on the floor glowing up through the ice, snow patches on the ice and drifts piled along the shore.
  - **[Built] Mana Wastes:** blast craters (`ManaCraterFeature`): shallow bowls glassed over with translucent mana glass and amethyst, a thrown-out tuff lip, crystal moss patches and a mana crystal heart budding crystals; mana glass and crystal moss are unique, craftable blocks.
  - **[Built] Capwood:** fairy rings (`FairyRingFeature`): circles of small mushrooms on mycelium around a mossy middle, sometimes a half-buried shroomlight.
  - **[Built] Elderwood:** elven shrine ruins (`ElvenRuinFeature`): a ring of pale quartz and calcite columns, most broken, whole neighbours joined by curved arches, a mossy tiled floor, a fallen column drum and climbing vines.
  - **[Built] Cloud Forest:** tree ferns (`TreeFernFeature`): slim shaggy trunks 4 to 8 tall with a crown of arching, drooping fronds.
  - **[Built] Ice Cathedral:** ice shard clusters (`IceShardFeature`): 4 to 9 tapering blades of blue and packed ice bursting up and outward from one root, like a geode.
  - **[Built] Sunken Ruins Marsh:** abandoned stilt huts (`StiltHutFeature`): mangrove stilts in the mud, a rotting plank floor and walls, a holed stair roof, a lantern and a jetty.
  - **[Built] Shattered Sky Plateau** (see section above): the chasms read as a valley between pillars. Make it a flat, high table first (lift and level the ground in the biome), then cut narrower, sharper chasms with stepped ledges, fill them with low cloud and mist (`client/BiomeMist` by depth), and float more and bigger slabs, some linked by stone arches.
  - **[Built] Sky Pillars:** self-supporting banded stone arches 10 to 24 blocks across and 30 to 80 blocks high (`SkyArchFeature`), with moss and grass on top, hanging vines, a wind-bent pine and mossy boulder heaps with ferns on the valley floor.
- **[Built] Skyfall Isles:** springs sometimes end in a contained 3 to 6 block splash pool, one to two blocks deep, lined with mossy cobblestone and moss and dotted with lily pads. (The loose rock fragments that drifted between the islands were taken out on 2026-12-28: they looked like a rendering fault.) Firefly bushes and drifting fireflies add small points of light around the islands.
  - **[Built] Tsingy Blade Forest:** some needles have weathered tuff or andesite tips; sharp limestone rubble scatters between stands, with shallow still pools in level slots, edged by ferns and hanging vines.
  - **[Built] Karst Tower Bay:** low limestone islets rise 2 to 8 blocks above the water, with a small sand cove and a compact jungle tree or shrub. A separate rare feature makes sea arches rising from the water.
- **[Planned] Crater basins** (owner idea 2026-11-27): some biomes sit inside a ring of mountains, so from outside you see a wall of peaks and from the rim you look down into a bowl with the biome inside. Good fits: Spirit Bamboo Sea (a hidden valley for the martial order), Mana Wastes (the bowl the dead gate blasted out), Geyser Basin, Skyfall Isles. Built as a terrain shape per biome (raise the ground along the biome's edge, keep the inside low), read only through the biome source for anything outside the 3x3 chunks (AGENTS.md worldgen rule). One or two passes in, rim passes or a single gorge give a way in on foot.
- **[In progress] Unique blocks, plants, trees and foliage per biome** (owner direction 2026-11-27): every biome gets things that only grow or form there: at least one plant or flower, one foliage or ground cover, and where it fits one tree species and one stone or mineral. **Nothing is decoration only:** each new block has a crafting use, with a recipe, loot table, translation, creative-tab entry and relevant tags. More biomes still need their unique content.
  - **[Built] Bloodmoon Steppe:** blood grass and tall blood grass yield blood fibre; fibre crafts red dye and substitutes for string in the lead recipe. Thornwood adds a crooked tree, thorn damage foliage, and logs, planks, stripped wood, wood, slab, stairs, fence, gate, door, trapdoor and sapling with recipes and loot.
  - **[Built] Mana Wastes:** light-4 translucent mana glass forms in crater bowls and crafts into panes and lamps; crystal moss and carpet glow faintly, spread with bonemeal and provide lamp ingredients and compost. Four amethyst shards and four sand craft four mana glass mixes, which smelt into mana glass in a furnace.
  - **[Built] Salt Mirror Flats:** harvestable salt blocks and a polished-salt/salt-brick building set, salt mining from the flats, salted meat, waterlogged brine reeds for paper and woven reed baskets. Salt Mound cones use the harvestable salt block.
  - **[Built] Spirit Bamboo Sea:** harvestable pale culms and a bamboo planks/slab/stairs/fence/gate/door/trapdoor set; lotus pad and flowering lotus patches, with pink lotus crafting into pink dye; light-13 spirit lanterns replace the vanilla lane lanterns.
  - **[Built 2026-12-23] Eleven more biomes, one plant or mineral each:** Glowcap Shelf (Capwood, on giant mushroom stems), Elfbell (Elderwood), Cragroot (Sky Pillars), Dewcup (Cloud Forest), Blade Aloe (Tsingy), Tidebulb (Karst Bay, underwater), Sulfur Spikes (Geyser Basin), Rimebloom (Ice Cathedral), Snowcotton (Crystal Tundra), Marshlight (Sunken Marsh) and Windplume (Shattered Plateau). Each has a use (`nature/`, `NatureRules`).
  - **Not built:** crater basins (biomes inside a ring of mountains). They would change the terrain, and the owner's rule is that we do not.
- **[Built 2026-12-22, first version: §35e] Rope bridges with physics** (owner idea 2026-11-27; still open: a rope item strung between two posts, bridges that snap or get cut): plank-and-rope suspension bridges, like the swaying mountain bridges in China, across chasms, between Sky Pillars and in civilizations. Players can build them too: attach a rope between two anchor posts and the rope **sags** naturally (a catenary curve whose dip depends on length and slack), then lay planks along it. The bridge **sways and shakes** when you walk on it: each step sends a small bounce along the deck, running and jumping make it swing more, several players or mobs add up, and wind adds a slow sway on high crossings. Built as an entity or block-entity deck drawn by our own renderer (planks offset by the simulated rope), with the walking surface following the drawn deck so you never fall through. Rope and plank stats (length limit, how far it sags, how much it bounces) go in a `*Rules` class. Ideas for later: a bridge can snap if overloaded or cut, and bosses can fight on one.
- **[Planned] Underground biomes** (owner direction 2026-11-27). Placed as TerraBlender cave biomes (the same way as vanilla Lush Caves and Dripstone Caves), from the new deep layer at y -64 up to about y 0, plus a few placed by structure where they need to be huge. Each is a region to explore and the home or ruin of a people (section 16):
  - **Glowroot Hollows:** huge caverns lit by hanging glowing roots from the surface trees above, moss lakes, the elven underground (below Elderwood).
  - **Mycelial Deep:** cave-sized mushrooms, spore fog, the deep cousin of Capwood, home of a fungus folk.
  - **Crystal Veins:** caverns lined with mana crystal growing out of the walls, the main source of mana ore. Gate rifts open more often here.
  - **Magma Forges:** lava rivers and basalt halls, ruins of a dwarf-like forge people with great anvils and rail lines.
  - **Drowned Halls:** flooded cave cities under the Sunken Ruins Marsh, air pockets, sunken treasure.
  - **Bone Hollows:** colossal fossil ribs and skulls in the rock, the root of the Monarch's Graveyard story.
  - **The Abyss:** a rare bottomless shaft into a dark level with its own monsters, end-game only.
  Each needs its own blocks, ambient particles and sounds, and mobs with full animation sets.
- **[Built] Fireflies** (owner request 2026-11-27: dark biomes like Bloodmoon Steppe and dense woods needed night vision): a firefly bush block (`firefly_bush`) that gives soft light (level 6, shears/Silk Touch drop) and sends glowing fireflies (`FIREFLY` particle, `ambience.fireflies`) drifting and blinking around it at night (and at any time in dark biomes), scattered via Forge biome modifier through forests, swamps, Spirit Bamboo Sea, Bloodmoon Steppe, Sunken Ruins Marsh, Capwood, Elderwood, Cloud Forest and Skyfall Isles. Capwood receives denser bush clusters beneath its dark mushroom canopy. Swarms over water at dusk (`12000..14000`). Its script-drawn cutout texture and rounded multi-plane bush model are built.
- **[Built] Falling leaves** (`client/FallingLeaves`, `ManaParticle` LEAF): any leaf block with air under it sheds leaves, in every biome, so dense forests shed more than a lone tree. Each leaf takes the color the game draws that leaf block with, so it follows the biome's foliage tint, and cherry or azalea keep their own color. Leaves sway, tumble, rest on the ground for a moment, then fade. Rain shakes more loose. Client option `ambience.fallingLeaves`, and it respects the Particles video setting.
- **[Built] Leaves pulled into gates:** about half the leaves that drift within 9 blocks of an open rift get caught. They curve in with a little swirl, spin faster and shrink away into the core.

### 15b. Landmarks, coasts and the land itself (owner reference set 2026-12-18)

*Nine more, from the 2026-12-26 references, are in §42; how far apart they stand, and the Tethered Stacks, in §47.*

The owner sent six clips and a photo for terraforming and building: an alpine valley with autumn meadows and a ruined pass wall, a tower-house on a snowy rock in a frozen lake, a rainy old-town street, a giant terraced round pit with columned walls, Terraforged/Tectonic-style terrain (rolling forests, rivers, lakes, towering peaks, tall rock islands at sea) and a Mediterranean hillside port city with domes. Inspiration only (§21): each build below changes palette, shape and its signature details.

- **[Built, not compiled] Landmark system** (`worldgen/landmark/`: `LandmarkStructure`, `LandmarkPiece`, `LandmarkTemplate`; templates from `tools/worldgen/landmarks.py` into `data/projectzero/landmarks/`). One structure type for hand-designed one-off builds. The structure JSON picks the template, the base (`median`, or `max` so piers reach down into dips), the most height difference it accepts under the footprint, and how far the ground is eased toward the build. The piece clears what grew above the footprint, places solid blocks then attached ones, carries pier columns down to the real ground and eases the ground around it, so a build sits in the land. Keeps out of the spawn town and 10 chunks from Frontier Towns; random rotation; chests take vanilla loot tables.
- **[Built, not compiled] The Tiered Hollow** (`/locate structure projectzero:tiered_hollow`; temperate plains, forests, meadows, savanna, Elderwood, Capwood, Spirit Bamboo): a 201 by 168 oval sunken garden 74 deep (scaled up 2026-12-19 and again 2026-12-22 to the clip's scale: the walls stand about as tall as eight trees). It cuts into the higher side of a slope (up to 30 blocks of bank), may touch a lake shore at its rim, and keeps clear of World Trees and villages. A pilastered tuff shaft wall with round-headed niches, string courses, vines and glow lichen; a spring falling from the north rim into a stepped stone flume down to the pool; fourteen planted ring terraces (5 wide, 3 high steps under a 31-high wall) with retaining walls, footpaths and a few lamps; two opposed stairways down; a still pool at the bottom with stepping stones and a sealed gate stone (blackstone plinth, chiseled deepslate, a glowing froglight eye, crying obsidian) and a chest. From the terraced pit clip; ours is an oval of darker stone with arched niches, a waterfall flume, two stairways, lamps and the gate stone.
- **[Built, not compiled] Rimewatch** (`projectzero:rimewatch`; snowy taiga, snowy plains, grove, slopes, taiga, Crystal Tundra, Cloud Forest): a 26-high rock crag in a small tarn, ringed by a deepslate curtain wall with two round bastions (soul lanterns), a ruined stretch with rubble in the water, a gate with a causeway mended by a timber gap, a spiral stair up the rock and a round deepslate beacon tower on top (ladder inside, a chest, a timber gallery on brackets, a soul fire under a green copper cone). From the snowy tower clip; ours is dark stone instead of pale and a beacon tower instead of a house on the rock.
- **[Built, not compiled] The Broken Span** (`projectzero:broken_span`; meadows, windswept hills, taiga, grove, plains, plateaus, Sky Pillars, Skyfall Isles, Cloud Forest, Bloodmoon Steppe): an 85-long curved two-tier arcade wall with a walkway, crenels, a gatehouse with a half-raised portcullis, ladders, a spruce hoarding and pyramid roof, and a chest. One end has fallen into rubble. It sits at the highest ground under it, so its piers drop into any dip it crosses, like a wall across a pass. From the alpine pass clip; ours is grey stone brick and andesite with spruce hoardings and a fallen end.
- **[Reworked 2026-12-28: the shore decides what stands off it, §47] Sea stacks** (`worldgen/SeaStackFeature`, `projectzero:sea_stack` via `forge/biome_modifier/sea_stacks.json`; ocean, cold ocean, deep oceans where shallow enough, stony shore): a tall angular stack of banded dark rock (deepslate, stone, andesite, tuff, calcite) in stepped ledges, a sea-cut notch, a grass cap with ferns and a wind-bent spruce, plus up to three small stacks. Different from the Karst Bay's round limestone towers.
- **[Built] Terrain shaping and city looks** (`data/projectzero/worldgen/{noise,density_function}/`, `overworld_large_biomes/depth.json`, `ModSurfaceRules`, `InlandLakeFeature`, `TreeLinePlacementFilter`, and `worldgen/civ/`): long-wavelength rolling lowland hills (scaled up 2026-12-19 to the reference clips: up to ~45 blocks tall, ~500 blocks apart; wider, deeper river valleys and lake basins; alpine ranges over a wider zone and ~120 blocks higher), wider sloped river valleys with meandering river-lakes plus clustered `InlandLakeFeature` basins (with rocky banks, linking creeks, and `TownZones` exclusion), undulating horizontal cliff rock strata (stone, andesite, tuff, thin calcite) across vanilla and Project Zero biomes, taller alpine peaks with an alpine rock/snow cap and `y 200..230` tree line; and for Tier 3–4 towns terraced hillside retaining walls and stair lanes, coastal/lakeside harbour quarters (stone quay promenade, timber piers, chain dock crane, stacked cargo, fish market stall), weathered-copper or dark-slate domed civic halls (`CIVIC_HALL`), 5–6 storey 13x11 shopfront tenements (`TENEMENT`), 27x27 civic halls with up to radius-10 domes with corner turrets, and kerbed cobbled avenues with gutter lines, steady lamp posts, stone entry arches and grounded plaza props (`TODO(claude-art)` for final models/façades). Tiers 1–2 untouched.

### 15c. Sky, clouds and atmosphere (owner, 2026-12-19, from two reference clips; inspired by, not copied)

**[Built, not seen in game] 2026-12-19** (`client/sky/`). The overworld's vanilla box clouds are replaced with layered soft clouds, and the air gets haze, light and weather moods. Everything follows the time of day and the weather. Owner add-on: clouds go from thick to thin and come in several layers.

- **Layers, low to high:** a **cloud sea** (flat stacked sheets, top about y 168) fills the valleys some mornings (about 45% of days, dawn to mid-morning) and after rain, so the alpine peaks (y 310-365) stand out of it; **cumulus** (base about y 236) that are thin flat wisps in some regions and tall heaps in others, with a flat darker belly under each cell; a grey **rain deck** that closes the sky in rain and storms; **altocumulus** flakes (about y 340), more on unsettled days; and **cirrus** streaks (about y 430) along the wind that catch the dawn and dusk colour.
- **Weather:** rain lowers the cumulus base by about 28 blocks, raises the cover to near overcast and turns the light grey; thunder darkens everything and lets towers grow about 210 blocks tall. The wind veers slowly over days and blows harder in rain and storms; higher layers drift faster.
- **Time of day:** the cloud light runs noon white, gold, ember at the horizon, violet twilight, then moonlight. Undersides go blue-grey by day, violet at golden hour and ink at night. Thin edges glow when you look toward the sun or moon.
- **Atmosphere:** aerial haze starts at about 62% of the view distance at noon and pulls in to about 34% at golden hour, 20% in rain and 10% in storms, and the haze takes the low sun's colour when you look toward it. A sun halo swells near the horizon, and soft light shafts fan out of a low sun, stronger behind broken cloud. Flying into a cloud whites the view out to about 22 blocks.
- **Rules:** overworld only (gate caves, the Library and other dimensions that borrow the overworld look keep vanilla clouds). The vanilla Clouds option still picks FANCY, FAST (fewer, simpler puffs) or OFF. Client config `ambience.realisticClouds` and `ambience.atmosphere` turn each part off. Both stay off with a shader-pack mod (Iris, Oculus). Biome mist and conjured weather still win where their fog is thicker.
- **Volumetric pass (Russell's playtest, 2026-12-19: the sprite clouds and the square sun "feel like 2D images following me"):** the clouds are now ray-marched through real 3D space by a shader (`shaders/core/sky_volume`, `client/sky/SkyVolume`) at the cloud stage, at half resolution with a soft blit. Each cloud is lit through its depth by the sun or moon (silver edges toward the light, grey bellies), terrain goes into and in front of clouds (depth buffer), far clouds melt into the fog. The sun is a round soft disc (our `minecraft:textures/environment/sun.png`), its glow lives in the sky and hides behind clouds, the flat spoke rays are gone, and light shafts come from the cloud shadow along the air. Sunlit ground takes a warm tint at golden hour and a cool one at night (lightmap, torches unchanged). Client `ambience.volumetricClouds` (default on) falls back to the sprite clouds. This is a world-render shader for the sky, not a screen effect; the magic-only screen shader rule (§19) is about screen FX.
- **The moon [Built 2026-12-24]** (owner: "we also remodeled the sun but not the moon"; then, of a smooth first version, "wasnt the sun still blocky?"): a pixel disc with the sun's size, pixel grain and stepped edge, a few flat tones for seas and craters, lit from the side in all eight phases, with faint earthshine on the dark part (`minecraft:textures/environment/moon_phases.png`, made by `tools/textures/moon.py`). A cool glow round it lives in the sky pass like the sun's: clouds hide it, and it follows the phase, from none at new moon to full. Red gate worlds show the same moon.
- **The third continent [Built 2026-12-26]:** the cloud sea is always there, top at y 214, and all higher layers are lifted to clear its peaks.
- **No more layers [Built 2026-12-27]** (owner: "the clouds are buggy too i can see its layers"). The layout noise is stored as floats (in bytes, a tall cloud came out in terraces about 8 blocks high). Heaps are carved with a block of real 3D noise in three sizes (`client/sky/CloudBillows`) instead of being an outline pulled upward, their bases and tops sit at different heights, and march steps grow with distance (about 2%) instead of being a fixed count, which left 200 blocks between looks at the horizon. The 4 x 4 dither is cancelled by the blit's 4 x 4 mean. Far clouds melt into the sky however clear the air is. `BASE_SWAY` and `bounds` in the shader must match `SkyVolume.wholeDensityAt`.
- **Clouds react [Built 2026-12-26]** to fire, blasts, frost, flyers and lightning: §44.
- **Later:** a stronger cloud sea for the Cloud Sea Peaks (§28), light shafts in dark forest gorges, and seasons (winter fog and snow, spring rain).

## 16. Progression and the main path

**[Planned]** (owner direction 2026-11-27): the mod should have a direction, not just random adventure. Civilizations, biomes, NPCs and quests give the player a road to follow. Gates and dungeons are the danger along that road.

- **Civilizations:** a few distinct peoples, each with its own home biome, building style, culture and NPCs. They range from small frontier camps to **advanced civilizations** (large cities with guilds, ranked hunters and rare services). Original designs only.
- **NPCs:** quest givers, traders, trainers and guild staff. **High-ranked NPCs** (top hunters, guild masters, elders) appear only in advanced civilizations. They are the gatekeepers of the late game.
  - **[Built] Reusable NPC dialogue system (`npc/dialogue/`, `DialogueScreen`):** any NPC implementing `DialogueSpeaker` opens a server-authoritative bottom dialogue box with name plate, typewriter text, and up to 6 side-stacked choices (`TALK`, `ACTION`, `TRADE`, `LEAVE`) with keyboard/mouse navigation, facing the player and auto-closing past 6 blocks (`TODO(claude-art)` for final box/icon/sound polish).
- **Quests:** a main questline that leads the player from camp to city, and side quests per civilization. Quests use the System's quest windows (section 11). Rewards include XP, gear, reputation and access to new areas or services.
- **Main path outline (draft):**
  1. Awaken, level up and change job at level 10 (built).
  2. Find the first settlement and get registered as a hunter. Gates near settlements become the main source of work.
  3. Earn rank and reputation, which opens the road to the advanced civilizations.
  4. At level 100, a high-ranked NPC there gives the ceiling-break quest. Report back to them to break the level ceiling (section 2).
  5. Past the ceiling: S-rank gates, dungeon breaks that threaten cities, and the Monarch path (section 8) for the few who reach it.
- **Civilizations above and below** (owner direction 2026-11-27): each surface people has a home biome (the martial order in the Spirit Bamboo Sea, the elves in Elderwood around the World Tree, salt traders on the Salt Mirror Flats, sky folk on the Skyfall Isles), and some live underground (forge folk in the Magma Forges, fungus folk in the Mycelial Deep, the drowned city in the Drowned Halls).
- **Travel between civilizations** (owner direction 2026-11-27, first draft; superseded in part by the transport rules below): biomes are huge, so walking can't be the only way.
  - Earlier ideas kept as **[Idea]**: lift shafts from surface towns down to the underground cities, riverboats, sky ships or tamed flyers between the isles and the plateau, and **portal keys** (a key item, earned through quests or bought from a city's guild, that opens a fixed portal to a city). Some underground regions may only be reachable by a key at first.

### 16a. Civilization tiers and your start (owner direction 2026-11-27; Settlements v2 2026-12-11)

- **Civilization tiers as data (`data/projectzero/civilizations/<tier>.json`, `CivilizationTier`, `CivilizationTierRegistry`) — [Built] Tier 1; [Partly built] Tiers 2–4 (2026-12-13: `CivilizationSliceFeature` + `CivilizationSiteIndex` added to build outer chunks > 8 chunks from the start chunk in natural worldgen; compiled & dedicated-server boot verified, awaiting in-game `/locate` flight check before marking `[Built]`):**

  | Tier | Name | Size across | Buildings | Population | Spacing | Status |
  |---|---|---|---|---|---|---|
  | 1 | **Frontier Town** (the start) | 160–220 blocks | 35–50 | 25–40 | 96 chunks | **[Built]** |
  | 2 | **Market Town** | 250–350 blocks | 70–100 | 50–80 | 160 chunks | **[Partly built]** |
  | 3 | **City** | 400–600 blocks | 150–210 | 100–150 | 240 chunks | **[Partly built]** |
  | 4 | **Kingdom Capital** | 700–900 blocks | 260–360 | 180–260 | 400 chunks | **[Partly built]** |

  - Tiers 2–4 generate via `CivilizationStructure` (`market_town`, `city`, `kingdom_capital` structures & structure sets) and `/pz town plan|build <1..4>`, adding stone outer walls (stopping cleanly at cliffs/water), gate towers, craft squares, inner walls / high towns, guild halls (`TODO(guilds)`), temples, river port quays & warehouses, a Tier 4 Keep, scaling `AssociationTier` halls (`MARKET_HALL`, `CITY_HALL`, `GRAND_HEADQUARTERS`), and reserved transport placeholder lots with signs (`TRAIN_HALT`, `TRAIN_STATION`, `SUBWAY_ENTRANCE`, and Tier 4 outside-wall `AIRPORT` with 160×48 → 120×40 → logged drop fallback; `TODO(transport)`). Steep lots are rotated/shifted/dropped before building and `BuildingKit.prepareLotFoundation` caps exposed stone foundations at ~3 blocks via real downhill walk-out lower storeys or sloped soil berms (`SettlementGrading.MAX_DELTA` stays 9); `SettlementVegetationGuard` clears whole natural trees whenever trunk or canopy reaches into a settlement footprint.

- **The player is poor, the town is not (owner rule, 2026-12-11):** Starting in a rundown shed must never make the whole town look like a slum. A Tier 1 Frontier Town is a thriving, well-kept market town on a trade road (stone market square, Hunter's Association Frontier Office, grand two-storey Inn & Tavern with stable wing, craft lane with smithy/bakery/carpenter/tannery/granary, prosperous cottages and two-storey timber-framed houses with gardens, shrine on a local rise, watchtowers, terraced farms, orchards, pens, and a riverside watermill). Only the **three shabby starter sheds** tucked at the outskirts beside the cart yard and Ysolde Varn's cottage are rundown — where newcomers and drifters sleep until they earn their footing.
- **Terrain-blending rules (owner rule, 2026-12-11):** Settlements grow out of the land — never stamped onto a flattened circular pad:
  1. **Plan first, build piece-by-piece:** `SettlementPlanner` samples terrain heights and water across the full footprint via `ChunkGenerator` (zero chunk loading), caches the plan, and emits one `SettlementStructurePieces.TerrainPiece` plus one lightweight `BuildingPiece` per lot so chunk generation stays fast.
  2. **Organic slope-limited roads & bridges:** A winding main trade road curves around steep terrain (continuing past the outskirts and fading into dirt/grass), crosses water on timber/stone bridges, and branches into narrower curving lanes — no grid. **Realistic bridges (owner direction 2026-12-12):** every water crossing is one straight bridge from bank to bank (`SettlementPlan.BridgeSpan`), easing between the two bank heights with a gentle arch. Main roads get a stone bridge (brick deck with weathered bricks, wall parapets, chiselled posts with lanterns, full-width piers with stepped corbels); lanes get a timber trestle (log curbs, fence railings, log posts, cross beams and legs down to the riverbed); a house cut off by a stream gets a one-wide footbridge. Both ends are buttressed into the ground. **Every bridge is walked without jumping (owner playtest 2026-12-22):** no deck row is more than half a block above the last (`BridgeSpan.deckHalf`), and the street ramps onto the deck in half steps too (`SettlementPlan.bridgeLandings`); only a bank steeper than that keeps whole-block steps.
  2b. **Every door has a way in (owner direction 2026-12-12):** after the lots are placed, each building gets a one-block footpath from its door to the nearest road, lane or square, routed around other houses, farms and hedges on gentle ground. No house is placed on or within 3 blocks of a bridge, on any road, or within 2 blocks of the water's edge (the mill excepted); when no good site is found nearby the search widens before anything is forced.
  2c. **The station has a street into town (owner playtest 2026-12-25) [Built]:** three blocks wide (five in Tier 3-4), straight out of the entrance through the station's banks, then round the lot, the tracks, the houses and water by the gentlest way to a street joined to the square. It climbs at most half a block per step and the land beside it is eased to it (`SettlementPlanner.layStationStreet`, `SettlementPlan.stationStreet`). With no dry way it falls back to the footpath of 2b.
  2d. **No open lava in a town [Built]:** vanilla's lava lakes stay out of town areas (`TownSafeLakeFeature`), and a live-built town fills any pool already on its site (`LavaPools`).
  2e. **The cart yard's cargo wagon (owner, 2026-12-25) [Built]:** round spoked wheels (small in front), a bed with sideboards and stakes, a pair of shafts resting on the ground, barrels, hay and grain sacks inside, a hitching rail beside it. Whole-pixel boxes only, so it stays blocky. Five blocks players can craft too (`tools/textures/wagon.py`).
  3. **Individual lot heights, graded ground, no trees in town (owner clarification 2026-12-11: "conform to the landscape, not let the trees overwrite the village"):** Each building sits at its own median ground height on a stepped stone foundation. `SettlementGrading` then eases the natural ground in a 5-block ring around every building from the floor height at the wall to the natural height at the ring's edge, cutting soil away uphill and banking it up downhill, so the land slopes into the house instead of the house being punched into a cut face or standing on bare piers (roads, the square, farms and other tiles are left alone; cliffs over 9 blocks and water edges are skipped). Trees must never grow into the town: `SettlementVegetationGuard` removes natural trees, leaves, vines, bee nests and huge mushrooms from every planned tile (+1 block) and every lot (with its overhang margin). Live builds run it before building; worldgen towns run it per chunk through `SettlementTreeCleanup` once a new chunk is full (trees are placed after structures in worldgen, so they must be removed afterwards). The town's own trees are known from the plan (orchard grid, planted trees, hedges), so every other tree counts as wild, including our own worldgen elder trees, and is only ever removed whole: crowns hanging over the town are followed back to their trunk, cut-off tops left floating are cleared, trees reaching into an unloaded chunk wait for a later pass, and each worldgen chunk clears trees from neighbouring chunks before its roads and houses are laid over them. Trees outside the town footprint stay. **Planted trees (owner direction 2026-12-12):** in place of the wild trees, the townsfolk plant their own: one species per town that is never the biome's own tree (cherry, flowering azalea, silver birch or linden), in stone planters around the market square, in rows along the road verges, and in some back yards. Gardens and hedges break up naturally at the edges, and rough terrain shrinks the footprint or routes around cliffs/water rather than forcing a stamp.
  4. **Biome palettes & modular building kit:** `BiomeCivPalette` (`plains_meadow`, `forest_edge`, `savanna`, `taiga`) and `worldgen/civ/building/` (`BuildingKit`, `BuildingRecipes`, 19 building types, `TODO(claude-art)`) vary sizes, storeys, jetties, gable/hip roofs, chimneys, dormers, shutters, window boxes, porches, and furnished interiors so no two houses look identical.
  5. **Real homes & daily life:** Every NPC (25–40 in Tier 1 across 12 `TownJob` roles including Baker, Carpenter, Tanner, Stablehand, Guard, Priest, plus Association staff & Night Clerk) gets their own individual bed in a real home, a district workplace, and distributed leisure perches for `npc/moments/`.
- **Spawn [Built]:** `TownService` searches up to 1500 blocks for a gentle Tier 1 site (preferring a river/lake edge, avoiding swamps and mountains), builds the Tier 1 spawn town, sets world spawn inside the player's shabby starter shed (round-robin fewest occupants, dawn twilight on fresh worlds, shed waypoint stone auto-attuned; legacy v1 saves continue working cleanly). Debug: `/pz town plan [tier]`, `/pz town build [tier] [name]`, `/pz town list|tp|shed`.
- **Awakening Stones [Built for Frontier Towns]:** every civilization has an Awakening Stone formation at its Market Square heart (scaling `SMALL → LARGE → COLOSSAL` by tier, section 6). That's where you reawaken.
- What a civilization has depends on its type and tier. Arenas, auctions and apartments are examples, not a fixed list per tier.

- **Elves** (owner direction 2026-11-27; **[Built 2026-12-31]**, §52a, §52b): the elven capital **revolves around the World Tree** in Elderwood (section 15). It is built on and into the tree: halls in the trunk, platforms on the great branches, spiral stairs and rope bridges (section 15) between them, and the Awakening Stone at its roots. Elves live in **tree houses**: smaller elven towns are built up in the giant elder trees, not on the ground.

### 16b. NPCs (owner direction 2026-11-27)

- **NPC animations [Built]** (`npc/anim/`, `npc/moments/`, `client/anim/npc/`, `data/projectzero/npc_moments/*.json`, `PROTOCOL_VERSION` 51): all Project Zero humanoid NPCs (townsfolk, Ysolde Varn, Association staff, tavernkeep, story hunters, NPC guild members, Hanging Mist Sect members, Ashen Hand rogues) share the jointed player rig (`Joints.PLAYER` / `PLAYER_SLIM` with elbows and knees via `NpcHumanoidModel` + `NpcHumanoidRenderer`), server-synced `NpcAnimId` + start tick, 6-tick client pose blending (`NpcPoses`), additive breathing/weight-shift/player-glance layer, role walk styles (brisk staff, slow elders, Ysolde's cane limp & post-cure straighter walk, fleeing run), mood-hinted dialogue talk gestures (`DialogueMood`), per-job work loops (hoe/kneel, well haul, crate lift, hammer, stall arrange, reception write/stamp, appraiser weigh, tavern wipe/pour), sitting/eating/toasting/laughing, bed sleeping & dawn wake-stretch, Friendly+ greetings, world/danger reactions (flinch, cower/flee, thunder, gate-break light), migrated Sect forms/kata/sweeping/sparring, combat poses, and 30 data-driven **Life Moments** across 14 world `PerchType`s with 6 seeded temperaments (`lively`, `calm`, `shy`, `grumpy`, `dreamy`, `restless`), per-loop variation/flourishes, mid-moment world reactions, and `/pz npc anim` / `/pz npc moment` review commands (`TODO(claude-art)` for pose & robe sway polish).
- NPCs have **roles**, each with its own functions. Higher tiers have better versions (more stock, better work, rarer services).
  - **Blacksmith:** repairs your weapon for a fee, forges a new weapon from weapons you hand in, or enhances your weapon with materials you bring.
  - **Artisan:** crafts tools, furniture and accessories from materials.
  - **Merchant:** buys and sells goods.
  - **Realtor:** sells land plots in the civilization; in advanced civilizations also apartments.
  - **Builder:** sells building schematics and sends worker NPCs (16e).
  - **Guard:** keeps order, checks tickets at stations.
  - **Hunter's Association staff:** registration, licenses, quests, buying monster materials (16c).
  - **[Built 2026-12-23] Town jobs that do something** (`worldgen/town/TownServices`, `TownServiceRules`): the smith mends the item in your hand, the shrine keeper blesses you once a day, the healer treats wounds, the carter and the clerk tell you the way to the next town, and eleven trades sell from a stock that refills each day. New jobs: alchemist, healer, town clerk, scholar, fishmonger.
  - More later (innkeeper, trainer...).
- **Civilization-locked NPCs:** some roles exist only in certain peoples' cities. Elves in Elderwood can **enchant**; **priests** give **blessings** (timed buffs). Each people gets at least one role nobody else has, so every civilization is worth a visit.
- **Crafting stations:** besides the vanilla table, there are craftable stations for special items, for example a **Synthesizer** that fuses materials into new ones (monster parts plus mana crystals into an alloy, say). Some stations are only sold or used in certain civilizations. The skill workbench (section 4) is one of these.

### 16c. Hunter's Association (owner direction 2026-11-27)

- Every civilization has a **Hunter's Association** building. Register **inside the building** to get a **hunter license**. The license carries your hunter rank.
- **[Built — Frontier Office; higher tiers planned] A real building, not a crafting bench** (owner direction 2026-12-03). The Association is a whole multi-room building staffed by NPCs, one of the biggest in every civilization, and it grows with the tier (a frontier office in a low-tier town, a grand guild hall in an advanced city). The owner played the Frontier Office (2026-12-03): it is right for the lowest tier, and the higher tiers should be **far bigger**, scaling up toward the World Tree capital (§15). Inside:
  - **[Built] Reception counter** with a **receptionist NPC** for registration, license and rank checks. (`AssociationDeskBlock` is now this reception-only counter piece placed inside the building; its crafting recipe has been removed.)
  - **[Built] Bounty board:** a joined cork wall (`edge_*` frame rails) with free-pinned, slightly tilted paper notices (`BountyBoardBlockEntity` + `BountyBoardRenderer`, 3 per panel on daily refill, up to 5 with returned slips, random spots/tilts/pins within overlap limits). Each notice is a bounty: a hunt, a gate clear, a delivery (escorts planned). Sneak-click to read it; right-click to pull it off as a **bounty slip** item; right-click the board holding a slip to pin it back at that exact spot (active stamped slips require a 5s second click to confirm abandoning). Holding a slip in first person shows it like a vanilla map (`BountySlipHandRenderer` + `BountySlipView`: two-handed pitch-tilting view or one-handed side view, with target picture, rank, reward, and live progress; third-person raised-arm hold pose). Better boards in higher-tier Associations remain planned.
  - **[Built] Making it official:** a bounty slip is not a quest yet. Bring it to the **quest clerk** NPC at the counter and hand it over. The clerk checks your license rank (too-high bounties are refused with a line of dialogue), stamps the slip, and only then does the quest start: it appears in the System quest window and the minimap marker points to it (§11). The stamped slip stays in your inventory as the quest's record. To finish, return to any clerk with the proof (or the slip, for kill bounties tracked by the System) to collect the reward. Tossing or losing a stamped slip (after a 30s grace window) abandons the quest.
  - **[Built, party sharing planned]** Only one player can take a given notice. In multiplayer, the board shows a gap where a notice was taken; party sharing of stamped bounties remains planned.
  - **[Built] Appraisal and trading counter** with an **appraiser NPC** (`TradeScreen`, BUY and SELL tabs) who buys monster parts and crystals (§18) with hunter-rank bonuses and sells data-driven daily-stocked frontier supplies (`data/projectzero/association_shop/frontier_supplies.json`, per-player daily stock under `projectzero:shop_stock`, rank-locked offers).
  - **[Built] Ranking board** showing the top 10 hunters on the server (`AssociationRankingData`), and a **lounge** where three hunter NPCs sit and drop non-repeating rumors and variant-voiced combat/gate advice through the dialogue system.
  - **The building grows with each civilization's tier** (owner direction 2026-12-03). Every civilization you travel to has a bigger, better-equipped Association than the last, so reaching a new city is also a reason to visit its Association:
    - **[Built] Frontier office (lowest tier):** reception counter, bounty boards and quest clerk, appraiser, ranking board, small lounge (`AssociationBuilder`, `AssociationCharterItem`, `/pz association build [facing]`; placeholder palette `TODO(claude-art)`).
    - **Hunter stores:** shops inside the building selling hunter gear, potions, tools and Association-issue sets by rank (section 12), with stock and quality rising with the tier.
    - **Butchery:** a room where a butcher NPC breaks down whole monster carcasses and big animal kills into parts (more and better parts than a field kill), for a fee or a share.
    - **Material exchange:** a counter for buying and selling animal and monster materials (hides, bones, meat, crystals), not only selling to the appraiser. Prices and what's in stock depend on the tier and the region's monsters.
    - **Training rooms:** practice dummies, a sparring ring and a trainer NPC who teaches skills and drills, with harder rooms in higher tiers.
    - **Higher tiers also add:** a briefing room for gate raids, a records hall, and the **Association master**'s office upstairs (a high-ranked NPC from §16, the late-game quest giver).
    - **[Built]** The builder code (`AssociationTier`, `AssociationBuilder`) keeps one layout per tier, so each civilization tier can place its own version and new rooms can be added without rewriting the rest.
  - **[Planned]** NPCs keep working hours, walk around, and react to your rank (§16b).
- **[Built]** Registration happens inside the Association at the receptionist NPC or reception counter (`AssociationDeskBlock`) for a component-backed hunter license; missing licenses can be reissued for a fee.
- **[Built]** Hunter rank follows player level (E through S). Rank is shown after registration and raises the monster-material sell rate up to 1.25×. Transport discounts, NPC discounts and other rank-locked services remain planned.
- **[Built]** Eight starter quests across E to C cover hunts, gate clears and deliveries. Notices populate the wall bounty boards each Minecraft day; one quest can be active; progress and registration persist on the player. Completing a quest and claiming its reward at the quest clerk are separate steps (completed legacy desk-started quests also turn in at a clerk). Escort quests and subway routing remain planned.
- **[Built]** Stamping a bounty slip syncs objective text to the minimap and world map; a nearby loaded gate of a sufficient rank gets a map target for gate-clear quests.
- **Monster-material selling & frontier supplies [Built]:** the appraiser NPC opens `TradeScreen` (BUY + SELL tabs), buying items with a positive `MaterialRules.sellValue` at hunter-rank-bonused prices and selling daily-stocked `frontier_supplies` (bread, cooked beef, torches, arrows, splash potion of healing, iron ingots, leather satchel, and D-rank waypoint stone). Dedicated higher-tier hunter stores, material exchange buying, and mana-crystal purchasing remain planned.

### 16d. Economy (owner direction 2026-11-27)

- **[Built] Currency foundation:** the neutral `currency` id currently displays as **Marks** in one language entry. The server-owned wallet is a saved and synced `long`; `/pz money get|give|take|set` supports administration, and the status screen and change notices show the balance. The final currency name remains to be decided.
- **[Built] Income foundation:** the Association pays for sellable monster parts, meat and monster crystals using `MaterialRules` values and a rank bonus. Shop, ticket, land and auction payments remain planned.
- **Magic stores:** shops that sell magical items with rolled stats, like gear drops (section 12). Stock and quality grow with the civilization's tier.
- **Auctions** in bigger cities: buy rare items, put your own up for sale.
- **Arenas** in some civilizations: fights for money and rank. Conceptual for now; depends on the civilization type.

### 16e. Land, housing and builders (owner direction 2026-11-27)

- **Realtors** sell land plots inside a civilization, and **apartments** in advanced ones. You own and build on your plot.
- **Builders** sell **schematics**. Placing one on your plot shows the building as a **hologram** you can move and rotate until it doesn't overlap anything. Then you provide the listed materials, and **worker NPCs** come and build it block by block.
- Every house gets a waypoint stone.

### 16f. Transport (owner direction 2026-11-27)

| Way | Where it goes | How it runs | Unlock |
|---|---|---|---|
| **Train** `[Built]` | From one civilization to the next tier up or down | Waits for every ticket holder to board, or scheduled every 2 in-game hours (06:00–22:00) | Lowest tier has only the train, and it's costly; Association license check (T1→2 E, T2→3 D, T3→4 C, down E) |
| **Subway** | Local areas inside a continent (other districts and towns away from your main line of cities) | Continuous: runs on a schedule and never waits | Bigger civilizations |
| **Plane** | Another continent | Like the train: waits for every ticket holder | Reach the highest civilization in your area; the city there has the airport |
| **Waypoint stone** | Any stone you've used before | Instant | Craft one, or use the ones in houses |

- **Riding the train:** `[Built]` pay at the station (`Ticket Master`, Marks via `WalletService` with Hunter rank discount, Association license check), the `Station Guard` lets you through the iron gate, you board the parked block-built carriage (8 seats halt / 16 seats station) and take a seat (`TrainSeatEntity`). When every online player who bought a ticket for that departure is seated (or at the 2-hour schedule mark 06:00–22:00, whichever comes first), a 10s System countdown runs and the train leaves for the next-tier civilization along its real line (see "One train all the way" below): sit and look out of the window, get up and walk the train, or pull the bell cord to skip.
- **Without a ticket** `[Built 2026-12-31]` (owner: *"people who try to pass immigration or the stations without purchasing tickets can be stopped with npc interactions and animations like for train stations a whistle and its an animation of the guard walking towards you"*). One scene for every place with a gate (`transport/TicketStop`; the place itself is a `Checkpoint`): the staff member shouts, blows the whistle, opens the gate, walks up and asks. You can buy a ticket on the spot, say you lost it, run, or apologise and walk out with them a step behind. Runners get a two second head start, are chased with more whistling, and are fined 50 Marks if they then buy nothing. From the second time on (while the server runs) a ticket bought this way costs half as much again. Whoever stays put for 15 seconds is put outside behind a short dark screen. With no guard on duty a notice asks you to leave. Prices, fine and times are Claude's choice.
  - Lines per place are `dialogue.projectzero.stop.{train,train_modern,border}.*`. Shouts are large on the screen, spoken lines stand above the hotbar and in chat.
  - Gestures are mapped in one place, `transport/StaffGestures`, for now to the talk poses.
- **Train fronts and driver's cabs:** `[Built]` (owner, 2026-12-25, on a picture of the bare steam cab: "maybe we can rework the front of the train to mimick real life and other trains too like for modern ones in japan with many buttons etc like horns and all"). *City train:* a black glass face with one wide windscreen, LED lamps, line letter, destination and train number, coupler; inside, a full-width desk with a speed screen, one T-shaped handle for power and brake, horn button and pedal, emergency stop, train monitor, radio, door pictures and breakers, switches and a mirror over the glass, a door switch on each side wall, the driver's chair on the left. *Steam trains:* a round smokebox door with number plate, headlamp and side lamps, red beam with buffers; a cab with a doorway at platform height on both sides, two blocks of floor, and the boiler's end with fire door, regulator, reverser wheel, brake, gauges, water glasses, valves and a whistle cord. The tank engine now has two pairs of driving wheels and a truck under the cab. **The use key works them** (sounds, moving handles, the fire behind its door); nothing in a cab drives the train. On a moving city train a passenger can step through the cab door and ride beside the driver. Every train sounds its horn or whistle as it leaves a platform. Driving a train yourself is not built and needs the owner's word. Blocks `emu_front_*`, `loco_front`, `emu_cab`, `loco_cab`, `driver_seat`; art `tools/textures/train_cabs.py`, sounds `tools/sounds/train_horns.py`.
- **Station looks** `[Built]` (owner 2026-12-14): lower tiers look like old film-era stations, advanced tiers like today's Japanese stations, all as block-for-block templates from `tools/worldgen/stations.py` (`StationTemplate`). **Tier 1 halt:** timber depot with one ticket window, wooden platform, a small tank engine and one coach. **Tier 2 station:** brick terminal with a clock tower, a booking hall with two barred ticket windows (two Ticket Masters), an iron-and-glass platform canopy, and a steam locomotive, tender and two coaches. **Tiers 3-4:** glass concourse, ticket machines (right-click to buy) and a staffed ticket office, automatic fare gates, platform screen panels, overhead wires, and a two-car electric train in our own white-and-cyan livery. **The gate guard:** walk up to the gate and the Station Guard asks for your ticket for this town, or opens it if you have one; anyone who slips onto the platform without one (jumping a fare gate, climbing in from the track) is walked back to the gate. **Caught without a ticket (owner 2026-12-19):** like being stopped at a passport desk: slip onto the platform or try to sit in a train without a ticket and you are held where you stand, the guard walks up and talks with you over four lines (shown as subtitles and in chat; a repeat offender gets a sharper line), then you are set back on the ticket side of the gate facing away from the platform, with a notice to buy a ticket. Arriving passengers may walk out freely for three minutes. Staff wear period uniforms in the old stations and navy uniforms with white gloves in the modern ones. **Trains, inside and out (owner 2026-12-14, round 2):** the rolling stock is built from its own blocks (`tools/textures/train_parts.py`): old coaches are teak-panelled saloons with framed windows, vestibule doors at both ends, glazed partitions, two facing bays per side with plush seats over a table by the window, brass luggage racks and lamps; steam engines run on big spoked 2x2 driving wheels and bogies. Modern cars have white body panels with the cyan line stripe, dark tinted windows, moquette bench seats along the windows, double sliding doors (open on the platform side), LED strip lights and overhead racks. **The line runs on:** the planner first tries a long lot (halt +16, stations +20 at each end) where the track continues past lineside fences and a signal into a tunnel mouth cut into a grassy hill at each end; the compact lot is the fallback. **Ticket window:** each line is drawn as a ticket with a stub, and the line search scans outward for the nearest town with a station instead of giving up on the first candidate. **The ride:** see "One train all the way" below (it replaced the ride through the `projectzero:rail_journey` dimension; that dimension now only serves flights). **Track:** the far side of the line is open (gravel cess and a grassy step), so the train stands on its rails in view instead of in a slot. **Tier 1's second line (owner playtest 2026-12-19):** Tier 1 has no tier below it, so its halt's "down" line runs to the nearest other Tier 1 town; with the market town line that gives every halt two lines from the first day. Lines search 800 chunks, since most placement cells are sea or rough ground. **Spacing (owner: towns thousands of blocks apart; doubled 2026-12-20, "I can travel 3000 blocks easily"):** placement cells of 192/320/480/800 chunks for Tiers 1-4 (about 3k/5k/7.7k/12.8k blocks), each tier excluded within 16 chunks of the tier below. Towns are meant to be reached by train, not walked to. A Tier 2-4 town settles on the nearest good land up to 768/1,024/1,280 blocks from its cell's start point (a third of the cell separation, so neighbours stay apart), so most cells hold a town instead of losing it to sea, salt flats or a hillside. Lines reach 13k/20k/32k blocks to the next tier up and the ticket window searches 2,000 chunks. **Walls:** a Tier 2 market town's station stands outside its old walls by a wall gate, as old towns had them; Tiers 3-4 put it inside. **Subways:** come with the Tier 3 City (the next ticket up): subway entrances are already planned lots there and in Tier 4; making them work (in-city hops between entrances on the same ride system, underground) is the next transport step. **Modernity:** the owner wants the next tier up (Tier 3 City) to read clearly more modern than Tier 2 (modern station already; buildings, streets, lighting to follow).
- **[Built] The ride runs through real land** (Russell, 2026-12-19): the moving block-picture scenery in the journey looked fake; the ride is now a real train on the town's overland rail line through the generated land, out of one town's portal and into the next. Skipping and towns with no line: see "One train all the way" below. Stations stay clear of town walls and their exits never face a wall; the Tier 2 station has a 7-deep side platform, a 10-deep island and solid stepped handrails on its footbridge stairs.
- **Subways are the quick way to far biomes** (owner direction 2026-12-02): biomes are huge and each continent has its own set, so the subway network reaches stations near the continent's main biomes. Association quests that send you to a far-off biome point you to the nearest line and station (and the minimap marker leads there), so you ride most of the way and walk the last stretch instead of crossing several biomes on foot.
- **Subways** look like Japanese subways: tiled stations, ticket gates, platform screen doors, **escalators**, maps on the walls.
- **Planes** work like the train with an airport instead of a station: ticket, gate, seat, then the flight (skippable).
- **[Planned] Secret: taking over the plane** (owner idea 2026-12-02). Players who ride the flight instead of skipping it can, with the right steps, get into the cockpit and take the controls. Fly far **too high**, past the height limit, and the plane breaks through into a hidden heaven-like realm. **Jump out of the plane mid-flight** and the fall does not end at the ground: the player falls through into a hidden hell-like realm (section 16h; owner 2026-12-19, replaces the earlier "dive too low"). Neither is announced anywhere: no tutorial, no quest, no System hint until the player arrives.
  - **Airport clues:** NPCs at the airport drop pieces of the secret if players talk to them, more than once or with enough reputation: a retired pilot who talks about "the light above the clouds", a mechanic who mentions the cockpit lock, a cleaner who found strange feathers or ash in the luggage hold, a nervous traveler who swears a flight never landed. No single NPC tells the whole thing.
  - **Steps (draft):** find the cockpit key or way in, get past or talk down the crew, then hold the plane past a height or depth limit for long enough. The plane takes visible damage and the System warns the player before the crossing.
  - **Multiplayer:** every passenger on that flight goes with the plane. Open question: whether they get a vote or a warning first.
- Hunter rank gives transport discounts (16c).
- **Waypoint stones [Built]:** craftable and placeable rune markers (stone bricks surrounding a mana crystal shard), stored per dimension with an owner and a name. First right-click attunes a marker to the player; using an attuned marker opens a System-style list of known locations with dimension and distance. Sneak + right-click lets the owner rename their marker. Travel is server-validated, requires a known nearby departure marker, checks that the destination still exists, searches for a safe standing position, plays effects at both ends, and has a 30-second cooldown. The top-right minimap shows known markers as cyan diamonds and rim arrows. Stones cannot be placed in the dungeon or Library; cross-dimension travel is limited to natural, skylit, non-ceiling dimensions and never enters or leaves those domains. House placement remains part of civilization generation.

**Bridges, tunnels and viaducts (owner direction 2026-12-24) [Built]:** "alter the way the track looks on water going through mountains", and "a platform for some areas above ground level so it has a view and its not reachable by mobs".
- **The plan comes first** (`worldgen/rail/RailPlan`): each line reads the lie of the land once (`GroundHeights` only, never chunks), then settles one gentle grade over it and splits it into bank, cutting, tunnel, bridge and town portal. It climbs with a long hill and bores through a short one.
- **Bridge kinds** by what they cross and who built them: stone arches (country lines, taller ones in two tiers), timber trestles (short, country), steel trusses (river spans), suspension bridges (wide water, rarely a deep gorge), concrete viaducts (Tier 3 lines and the second continent). Piers go down to the bed. The stone, timber and sand are those of the land around (`RailStyle`).
- **Tunnels** have a stone portal with wing walls, ribs or pit props, lamps, and open galleries where the hillside is thin.
- **Raised for the view:** about every 900 blocks a gentle stretch of about 340 is lifted 10 blocks onto a viaduct.
- **Out of reach of mobs:** steel **cattle guards** at both ends of every bridge (walkers will not cross them, trains and players do), parapets, lamps, and nothing spawns naturally on a line in the open (`RailEvents.onSpawn`). Flyers and climbers can still get up.
- New blocks: `cattle_guard`, `steel_brace` (`tools/textures/railway_blocks.py`), both craftable.
- `/pz train works` lists every bridge and tunnel on the line out of the town you are in; click one to go there.
- **Our own track (owner direction 2026-12-24, on zigzag vanilla rails: "unless we generate new tracks for our trains ourselves and add like the levers they will use to switch tracks alongside the lights to indicate which side the train will go") [Built]:** `transport/track/`. `track` is a straight piece that can slope gently; `track_bend` holds the exact shape of a curve or switch in its block entity, so rails run smooth over any number of blocks. Vanilla rails are no longer used on lines or at new stations, so vanilla minecarts do not run on them.
- **Switches:** where a station's platforms leave the line and where two lines meet. Beside each stands a lever with a round light (`switch_stand`): green is straight on, amber is the side track. A signal (`track_signal`) in front shows an arrow for the way the train will go. The blades really move.
- **Who sets them:** trains set them for themselves. A player may pull a lever (owner: "yes"); the next train follows it. At a station with a free platform on that track, a train comes in off the line to it, and an empty train standing there is let out first. At a junction, a train that can still reach another town that way goes there, and its passengers are told. The lever is locked while a train is near, and a train that has to go another way gives the player's setting back afterwards. Only one train uses the track outside a station at a time.
- **Stations sit on their lines:** the planner places the line's station before anything else and moves the start of the line towards the town until the lot is dry; roads, walls and trees give way. No sea stacks within 22 blocks of a line.
- **Lines run into each other (owner 2026-12-25: "we can connect multiple lines because we have merging lines now") [Built]:** a town's line ends in the line of the next bigger town, at a junction, never at a portal of its own. A capital (and a city with no capital in reach) has a short line that ends at striped buffers, and the others run into that. So every station stands on a track.
- **Round towns and buildings (owner 2026-12-25: "so the tracks dont overwrite buildings and structures") [Built]:** `RailRoute` finds the way in straight legs and quarter curves, round every town, with a stop only at the ones it is for. Villages and other surface structures are passed below where there is no way round. Lines cross at different heights, or not at all.
- **More wild than track (owner 2026-12-25: "add underground train passes so not the whole wild is covered in tracks") [Built]:** in open country a line dips 12 blocks under the grass. It stays up by towns, over water, on the raised stretches with a view, and in a valley every so often, so it is dark for about a minute at most. Subway platforms lie 13 below the street and only inside cities, and train tunnels never pass below a town, so the two cannot meet and the subway stayed as it is.
- **Stopover halts (owner 2026-12-25: "there could also be stopover stations or like passby other cities not really stop etc") [Built]:** about every 2,600 blocks a line has a small halt where the land is level: a platform, steps, a shelter with benches and a name board, lamps, and a bell at each end. A line that passes near a town has its halt there, named after it ("Bamboo Ford Road"). Country trains call at all of them, faster ones once on a long run and otherwise whistle through. The train stands 22 seconds with its doors open: walk out, look round, and walk back in before the whistle, or stay behind. Ringing a halt's bell calls a train to the town on its sign; licence, rank and fare are the same as at a station. `RailHalt`, `HaltService`.
- **Underwater railways (owner 2026-12-26: "we can also implement: underwater railways") [Built]:** about four in five waters that are wide (110 blocks and more) and deep enough for a view are crossed below. `RailPlan` settles these dives first and keeps everything else clear of them. The line goes down 14 to 26 blocks, through a tunnel under the shore or between the walls of an open ramp, and runs through an arched tube of clear glass (`deep_glass`, "Deepwater Glass") between weathered copper hoops (steel in cities), 10 blocks or more below the surface, on the bed or on piers. Lanterns hang inside, lights in the hoops' feet shine on the water outside, and coral, sea pickles or prismarine lie along the way. Where the bed rises round it the glass gives way to masonry and it is a tunnel again. Very wide water is crossed by turns: a tube, up through a small green island of its own, over a bridge, down again. A line that joins another under water goes under too, or shares its island. Nothing leaks: every open side is shut, and while a line is laid through land that is there already, panes hold the sea back until the next chunk has its turn.
- **The railway up close (owner 2026-12-26: "we should make it more detailed") [Built]:** arch bridges have stepped piers on a plinth, a ring of cut stones with a keystone round every arch, a cornice on brackets, lamps in bays over the piers, moss and ivy in patches. Tunnels have a plinth, a footway, ribs and refuge niches, and mouths with pilasters and lamps. Cuttings have ribbed walls with a coping. Suspension towers, concrete viaducts and trusses have courses, caps and beams of their own. Beside the open line stand telegraph poles with glass bells, distance stones, stacks of sleepers and platelayers' huts. Each kind of country keeps its own stone and wood (`RailStyle`).
- **Trees by the line come down whole**, crown, vines and all (`TreeFeller`), so nothing hangs in the air over the track. A moving train pushes whoever stands in its way aside.
- `/pz train survey <reach>` checks every line round you and writes what is wrong with any of them to the log.
- Track is fixed when its chunk is made: this needs a new world. In an old one, new track will not meet the old.

**Live trains and connected lines (owner direction 2026-12-19) [Built]:** every town is linked by rail to the nearest town one tier up (overland line between portals at the town edges: embankments, cuttings, viaducts, tunnels). Stations have several platforms: Tier 1 halt (1 stopping + 1 express through), Tier 2 station (up/down + through), Tier 3 Tokyo-style station (4 tracks, 2 islands, screen doors, footbridge; our own design and colours), Tier 4 grand station (6 tracks). Trains visibly arrive, stand with doors open, and leave; a new train pulls in a little after one leaves; express trains run through. Trains appear and vanish behind the black back walls of the tunnels, never in view. A standing train is real blocks (walk through it, sit down); a moving train is one time-driven entity, and riders stay seated while it moves.

**One train all the way (owner 2026-12-24: "they use shift to get off their seats but if they want to skip the train ride they press a line on the wall that triggers a bell and all passengers will skip", "make the train leave after all passengers are off", "just choose which platform is free at random") [Built]:** there is no cutscene. The train you board is the train that pulls in at the other town.
- **Shift** gets you off your seat on the moving train, and you walk it: aisle, vestibules, from coach to coach where they are joined. Walls, seats, tables, doors and seated passengers are solid, you cannot fall out or step off between stations, and right-clicking a free seat sits you down again. Rain and the third-person camera stay in their place (outside, inside).
- **Each coach moves as one stiff thing.** It rests on the rails at two bogies, leans into slopes and turns through curves whole, with everything in it, and sways a little as it runs. Only the couplings and gangways between coaches give.
- **The cord:** a red cord hangs along the wall of every passenger car (`train_cord`). Right-click rings a bell for everyone, names who pulled it, and the whole train skips ahead together: the screen goes dark for a moment and the train is running in to the destination. Riders keep their seat or the spot where they stand (after the dark moment at a town's edge everyone is back in their own seat).
- **Arriving:** the train waits at a signal outside until a platform is free, takes one of the free ones **at random**, and stands there as real blocks. It leaves about six seconds after the last player is off (or after five minutes). A train longer than the platform's usual one is centred on its coaches and stops short of the tunnel walls. Trains of any kind may call at any station, and a train never comes in on a taken track, so a new one cannot run into the one standing there.
- **Long lines:** under 10,000 blocks the whole way is ridden (18 blocks a second, about a minute per 1,000 blocks). Longer routes run 4,000 blocks at each end with "Many miles later" between. Where a route changes from one line to another there is a short dark "Changing lines".
- **Old stations and towns with no line between them:** a short dark "Through the tunnel", then the same kind of train comes out of the tunnel at the destination. Stations whose platforms are not on the line itself have the same moment at the town's edge.
- Logging out on the way sets you down on the destination platform.

**People on the trains (owner 2026-12-23: "we dont have npc in the cart or a train conductor") [Built, 2026-12-24]:** every live train has passengers, a conductor and an engine crew, on the platform, on the ride and passing through.
- **Passengers** sit about half the seats: they look out of the window, read, eat, doze, or two neighbours talk. Country folk ride the steam trains, commuters the city trains. The first seats of every train stay free, so a ticket always has its seat (3 in the country train, 4 in the express, 8 in a city train); a seat with somebody in it says so.
- **The conductor** (navy uniform with brass; a modern one in the city) waits in the vestibule at the platform and walks the aisle on the ride: stops at every player, asks for the ticket, punches it, names the stop and the seat, wishes a good journey, looks in on a few others and starts again. Coaches that are not joined have one each.
- **The engine crew:** a driver at the regulator and a stoker with a shovel on the steam engines, a seated driver in the city trains. They are out of reach, for looks and a word.
- **You can talk** to anyone on a standing train; they get up for nobody and nothing can hurt them.
- The same people come out of the tunnel, stand at the platform, ride along and arrive, because one seed names them all (`TrainCrew`). Where trains change kind on the way (country train out, express in), the people change with the train.

### 16g. Continents (owner direction 2026-11-27)

> Since 2026-12-22 each continent has its own theme and the modern look belongs to the second continent: see §36.

- The world has several **continents**. **Each continent is its own dimension** (owner and coordinator agreed 2026-11-27) with its own terrain, sky and **biome set**: today's biomes are split between continents, and each continent gets new biomes over time. The normal overworld is the first continent (TerraBlender only places biomes there); every other continent is its own dimension with its own data-driven biome layout.
- You **choose which continent you spawn on**.
- Planes are the only regular way between continents. Trains and subways stay inside one.
- **3 to 5 mythical (world) bosses per continent** (owner 2026-12-12; the first continent has five, §22e; arenas and seal rules in §16i), hidden: in ruins, in underground dungeons, under a civilization, under a shrine and so on. They are the hardest fights on each continent, Souls-style (section 10).
- **Continents are parts of one world** (owner 2026-12-19). Story-wise they are regions of the same planet, across the sea from each other. They are split into dimensions only because that is easier to build and run. **Some biomes are locked to one continent:** they generate there and nowhere else, so each continent has land you can only see by flying there.
- **[Planned] Continents are progression, not shortcuts** (owner direction 2026-12-02). Travelling to a harder continent must not let a player beat its bosses early and skip to the end. Each continent has its own **attributes**, so it has to be prepared for and earned:
  - **Tier and level band:** each continent has a tier with a recommended level range (for example the first one 1-40, the next 30-70 and so on). Its gates, monsters and mythical bosses scale to that band, never down to the player.
  - **A hostile trait:** each continent has one environmental trait an unprepared player feels at once: mana pressure that drains MP and slows regeneration, scorching heat, killing cold, storms that strike metal armor, thin air on high ground, or a curse that weakens healing. Gear, consumables, a blessing or a skill made on an earlier continent counters it.
  - **Element and kind:** each continent's monsters and bosses lean toward one or two of the boss kinds and elements in section 10, so the player needs the right skills and weapons, which come from earlier continents.
  - **Seals:** beating a continent's mythical bosses earns its **seal**. The next continent's airport only sells a ticket to a player whose hunter license carries the previous seal (or who is in a party with one, for co-op). Each seal also gives a permanent bonus against the next continent's trait.
  - **Mythical bosses are locked to their continent's progress:** a boss cannot be staggered or damaged past a set health threshold until the player holds that continent's earlier seals or has cleared its required quests, so a player who sneaks in under-leveled cannot cheese it.
  - Exact traits, bands and the number of continents are open questions for the owner.

### 16j. Each tier unlocks something new, and the world grows modern (owner direction 2026-12-14) [Planned; Tier 2-4 looks built 2026-12-19]

> Since 2026-12-22 each continent has its own theme and the modern look belongs to the second continent: see §36.

The owner: every tier should feel like unlocking the next part of the game, with new features, new NPCs and their own buildings, and the look should move from the old world to the modern one as you climb. Reaching a town of a new tier is a milestone: the System announces it ("Civilization reached: Market Town") with what just opened, the Hunter's Road guide book opens that tier's chapter, and the player's **highest tier reached** is saved. Some unlocks also need a license rank or standing, so the tier opens the door and the player still earns the way in.

| | Tier 1 Frontier Town | Tier 2 Market Town | Tier 3 City | Tier 4 Kingdom Capital |
|---|---|---|---|---|
| **Era / look** | Frontier timber and thatch, oil lanterns, dirt and cobble lanes | Stone walls and towers, cobbled avenues, half-timber and brick, iron lamp posts, the first clock tower | The turn to modern: paved boulevards with kerbs and pavements, electric street lights, brick and concrete blocks of 4-6 storeys, shop fronts with big glass windows, awnings and signs, tram or subway entrances | Modern capital around an old royal heart: glass and steel towers, plazas, neon and screens at night, a modern terminus and an airport, the royal keep on its hill |
| **Travel** | Country halt, tank engine | Old station, steam train | Modern station, **subway** across the city | Terminus, subway hub, **airport** (next continent, with the seal) |
| **New features** | Awakening, Association Frontier Office (E licence, bounties), tavern, repairs, waypoint stones | **Guilds** (join or found), **alchemy** (potions), temple **blessings**, weapon **forging** from parts, first **Synthesizer**, D/C licence exams | **Auction house** (player market), **arena** (ranked duels), **real estate** (land and apartments, realtor), **builder** schematics, **magic store** and enchanting, B/A licence exams, raid parties | **Fiefdoms and titles** from the crown, national raids, the **S-rank exam**, mana research institute, flights |
| **New NPCs** | Farmers, smith, baker, carpenter, tanner, stablehand, guards, priest, Association staff | Alchemist, priest of the temple, guild masters, travelling merchants, ticket master and station guard | Auctioneer, realtor, builder, arena master, enchanter, police officers instead of guards, office workers, subway staff | Royal court and herald, pilots and airport staff, researchers, high clergy, the Grand HQ's S-rank officers |
| **Signature buildings** | Halt, watermill, watchtower, Frontier Office | Clock-tower station, guild hall, temple, craft square, walls and gatehouses | Subway stations, auction house, arena, City Hall, department store, apartment blocks, clinic | Royal keep, airport, Grand HQ tower, grand cathedral, research institute, skyline towers |

- **Modernity rule:** each tier keeps something of the one below (a Tier 3 city still has an old quarter), and adds its own era on top, so the climb reads as history moving forward, not a costume change.
- **Work split:** Claude draws the buildings, skins and blocks per tier (templates like the stations, `tools/worldgen/`); the unlock system (tier reached, announcement, gated services) and each feature's code go to Gemini prompts, one tier at a time, starting with Tier 3 (subway, modern look) since that is the next ticket up.

- **[Built] Tier 3 mid-century city look** (2026-12-19, Russell chose "mid-century city" over "today's modern city"): a 40-block street grid on the world axes inside the city (`SettlementPlanner` 3b, streets stop at water and steep ground), a frontage pass that lines both sides of every grid street with buildings (4d4), asphalt carriageways with a dashed centre line, raised paving along the kerb, asphalt slab ramps on slopes, and electric street lights (painted steel pole, arm and lit shade over the street). New buildings in `civ/building/ModernBuildings`: apartment blocks (5-6 storeys, brick or board-formed concrete, balconies, roof water tank), office blocks (6-8 storeys, concrete fins and blue-grey glass, lit roof sign), department store (4 tall floors, glass ground floor, red sign band), shop rows (three shop fronts under striped awnings, flats above) and a clinic (white, green cross). Every one has a real stair flight per storey and ceiling lights. Farms, stables, watchtowers, tannery, carpenter, granary and cottages are gone from Tier 3; a small old quarter (tenements, townhouses, shop-houses, inns) stays. Glass towers and neon stay for Tier 4. **Planned:** the subway (§16f).
- **City blocks** (`registry/ModCity`, art `tools/textures/city_blocks.py`): asphalt (+slab), asphalt centre line, asphalt crossing, paving slabs (+slab), cast concrete, lamp pole, street light, subway tile, subway line tile. Owner rule (Russell, 2026-12-19): blocks behave like vanilla ones, close to real life: hardness and blast resistance by material (asphalt 1.2 softer than stone, paving like stone bricks, concrete like vanilla concrete, tiles like terracotta), pickaxe to drop, sounds, recipes (asphalt from gravel and coal, concrete from sand, gravel and water).
- **Reference rule** (Russell, 2026-12-19): reference clips are inspiration. Changing the details is enough for nothing to be a copy; colours may stay close to the reference.

- **[Built] Tier 2 and Tier 4 looks, Tier 3 landmarks** (2026-12-19, Russell): Tier 2 market towns get a clock tower on the square, half-timber and brick row houses, an alchemist and iron lamp posts. Tier 3 gets City Hall, the auction house and the arena. Tier 4 is a glass and steel capital round its old royal heart: a downtown of 14-30 storey towers on the street grid, the Association Grand HQ (up to 40 storeys) on the square, the grand cathedral, the mana research institute and the airport (terminal, control tower, hangar, a parked airliner, runway). New blocks (`registry/ModSkyline`): curtain-wall glass and pane, brushed steel, steel beam, LED screen, neon tubes in five colours, runway marking, terrazzo. The services inside them (auction, arena duels, flights) are still to be built.

### 16h. Hidden realms (owner idea 2026-12-02)

- **[Planned]** Two secret dimensions reached only from a plane in flight (section 16f): **hijack it and climb past the height limit** to reach the Upper Reach, or **jump out mid-flight** to fall into the Under Reach, working names **the Upper Reach** (heaven-like) and **the Under Reach** (hell-like). Names, look and story are our own and are open for the owner.
- **The Upper Reach:** a bright realm above the clouds. White stone and gold-veined cloud islands, light-falls instead of waterfalls, great ruined halls, and guardians that are beautiful and unforgiving. Its threat is judgment: monsters punish players who fight dishonorably (attacking from behind, fleeing).
- **The Under Reach:** a burning realm below the sea floor. Black rock, rivers of slow fire, chained ruins, ash storms, and things that hunt by sound. Its threat is attrition: heat, burns and no natural healing.
- **The two towers** (owner 2026-12-19). Each realm has one great **conquerable tower**, and **every floor is another world** to conquer (its own land, sky, monsters and floor boss, built like Thornkeep's sealed floors, §21c, but each floor a whole small world). The two are polar opposites: the Upper Reach's tower climbs up into the light, the Under Reach's tower sinks down into the dark. **Both must be conquered** to finish the hidden realms; neither alone is enough.
- **Civilizations outside the towers** (owner 2026-12-19). Around each tower live the realm's people: **angels** in the Upper Reach and **devils** in the Under Reach (working names; our own designs, not religious figures copied from any work). They have towns, traders, quest givers and their own customs, and players can talk to them and earn standing (§22i faction standing). Their shops and quests give **special items** found nowhere else (angel and devil gear, blessings and pacts, tower keys and floor hints).
- **Angels and devils are rival factions** (owner 2026-12-19: faction based). Each is a faction in `data/projectzero/factions/` (working ids `upper_reach_angels`, `under_reach_devils`) with a new **`rivals`** field: standing gained with one costs part of it with the other (proposal: half; a number in the faction JSON). Hurting one people raises standing with the other a little. So a player leans one way, and the deepest rewards go to whoever commits: each people's top band (Exalted) gives its best gear, pact or blessing, which the rival people then refuse to deal with.
  - **The towers stay open to everyone.** Standing only changes shops, quests, prices, hints, safe passage through their towns and whether their people help or hinder you on tower floors. A player at war with one people can still conquer its tower, just without help and with its people hunting them in that realm.
  - **A middle road** is possible but slow: neutral with both keeps the common goods of each, never the top rewards.
  - Built on the existing standing system (bands Hostile to Exalted, gifts, `band_unlocks`); the `rivals` field and the cross-faction change are the new code (Gemini).
- Both are end-game: monsters above the highest continent's band, their own blocks, mobs with full animation sets, and at least one mythical boss each. Each has its own way back to the world, which the player must find inside.
- Rewards there are things nothing else in the mod gives (unique gear sets, rare skills, Monarch-tier materials).

- **Open questions for the owner:** how many civilizations to start with, whether they can be hostile or at war, and whether reputation can be lost. New ones (2026-11-27): the currency's name; how many continents to start with; whether a train leaves after a time limit if a ticket holder never boards (multiplayer); whether land can be lost or taxed.

### 16i. The progression road, structured (owner direction 2026-12-12)

**[Planned] unless marked.** Owner, 2026-12-12: "this is the way the story goes progression." This section puts the owner's points in one order and ties them to the sections that already hold the details. Guilds, combat, mob drops and crafting are a separate talk and are left out on purpose.

**The road in one line:** awaken in a Tier 1 town → ride the train up through Tier 2 and Tier 3 → reach the continent's Tier 4 capital → beat the continent's world bosses for its seal → fly out of the capital's airport to the next, harder continent → repeat → the hidden realms and the ending (§16h, §24d).

#### 1. Continents: each one hard in its own way

Builds on §16g (band, hostile trait, element and kind, seals) and §20 (continent select).
- **Strengths and weaknesses:** every continent has a **strength** (what its land and monsters punish: a hostile trait plus the elements and damage kinds its monsters resist) and a **weakness** (what they are vulnerable to). The weakness is always something the player can only get on an earlier continent: a skill, an oil, a blessing, a gear set or the earlier seal's bonus. So the current loadout still *works* on a new continent, but it is hard until the player adapts. Nothing scales down to the player.
- **Level bands (proposal, owner to approve):** bands overlap a little so the step up is felt but not a wall. They line up with the story acts (§24b):

  | Continent | Band | Gate ranks mostly | Story |
  |---|---|---|---|
  | 1 (the overworld) | 1–50 | E–B | Acts I–III (Act III already ends at level 50, B rank) |
  | 2 | 45–80 | B–A | Act IV, the Swarm Isle |
  | 3 | 75–100 | A–S | ceiling-break quest at 100 (§2, §16 step 4) |
  | 4+ and hidden realms | 100+ | S, Paragon | Act V and the ending |

- **Conflict to settle:** §9's rank table runs E through S (levels 1–90+) on one world, and today every gate rank can roll on the overworld. With bands, each continent's gate roll is shifted into its band (§23b point 5 already plans this), so continent 1 rarely shows A/S gates. Story gates keep their own fixed ranks.

#### 2. Getting around: licenses, trains, subways, airports

Builds on §16c (hunter license), §16f (transport table) and §16a (tiers). Today only waypoint stones are built; `WorldMapMarkers` has a hook for routes.
- **The hunter license is the travel pass.** Every ticket is checked against it at the station gate by a guard (§16b):

  | Ride | Where | License needs (proposal) |
  |---|---|---|
  | Train | to the next tier up on the same continent | Tier 1→2: registered (E). Tier 2→3: D rank. Tier 3→4: C rank |
  | Subway | stations near the continent's main biomes, inside Tier 2+ cities | registered; bigger cities have more lines |
  | Plane | another continent | the **current continent's seal** stamped on the license (§16g), or a party member who has it |
  | Waypoint stone | stones you've used | none, but **never across continents** (see conflict below) |

- **Only the biggest civilization has an airport.** One Tier 4 capital per continent, and that capital is the only airport. So reaching the capital is a real milestone, not a detour.
- **Continent size (owner 2026-12-14; doubled 2026-12-20 with the town spacing):** about 20,000 blocks across, holding 1 Tier 4 capital (the airport), 3 Tier 3 cities, about 8 Tier 2 market towns and about 25 Tier 1 frontier towns. Fits the town spacing (Tier 1-4 cells of 192/320/480/800 chunks); §16g continent generation builds to this.
- **Stations are lots in the town plan:** Tier 1 gets a small train halt at the edge on the trade road, Tier 2 a train station, Tier 3 a central station plus subway entrances, Tier 4 a grand station, subway hub and the airport outside the walls. The tier generators reserve these lots now and the transport build fills them later.
- **Conflict to settle:** §16f's waypoint stones may travel across natural skylit dimensions, and every continent is its own dimension (§16g). Left as is, a waypoint stone would skip the airport and the seal. Rule: waypoint stones only link stones on the **same continent**.
- **Open question (from §16g):** can a player who chose a harder start (§20) fly *back* to an easier continent without its seal? Proposal: yes, return flights need no seal, only the ticket.

#### 3. The plane ride and its secrets

Builds on §16f (the cockpit takeover into the Upper or Under Reach, airport NPC clues). The owner wants secret mechanics on the plane; the cockpit stays the big one. Smaller ones, all unannounced and **[Idea]**:
- **A sky gate outside the window:** on rare flights a gate opens in the clouds beside the plane. Anyone who jumps out with a way to land (or a wyvern, §23f) can clear it; the plane does not wait.
- **The luggage hold:** a stowaway NPC hiding there starts a side quest on landing if you keep quiet about them.
- **Night flights:** some routes fly through the next continent's hostile trait (a storm wall, cold, mana pressure) and show it as a preview through the windows before landing.

#### 4. World bosses: 3 to 5 per continent, in bigger arenas

Builds on §16g, §22e (the first continent's five mythical beasts) and §23a (open arenas, built).
- **Count:** **3 to 5 world bosses per continent** (owner, 2026-12-12). This changes §16g's flat "5". The first continent keeps its five (Varghast, Trimaw, Nithrak, the Coil Beneath the Bay, Glasswing). Later continents pick 3, 4 or 5 to fit their size. The seal needs all of a continent's world bosses.
- **The owner's examples are already on the list:** the giant chained wolf is **Varghast, the Unchained Wolf** (Chainpit crater) and the world-serpent-style boss is **the Coil Beneath the Bay** (Karst Tower Bay). Both keep their original names.
- **Bigger arenas, some open:** biome lords use 30–60 block open arenas (§23a). World bosses get **80–150 block** arenas, and the fights that suit it are open: Varghast's crater widens as its chains break, the Coil's fight spans several karst towers and the sea between, Glasswing can take to the air over the tundra. Enclosed lairs stay for bosses that live underground (Nithrak's Root Hollow, Trimaw's vent cavern). The open-arena leash and reset rules from §23a apply, with a larger radius.
- World bosses are still separate from biome lords (§22d, one per biome) and from dungeon bosses (inside gates, owner rule 2026-12-05).

#### 5. Gates: random spawning and the gate types

Builds on §9 and §23b. Owner, 2026-12-12: gates spawn randomly in the world. Read as a yes to §23b's direction (natural spawning on by default, per player, more when travelling, capped and spaced, rank shifted by danger and continent band). The exact numbers in §23b are still proposals.
- **The types** (all in §9): normal gates by **rank** (E–S colour) and **size** (small, medium, large); **sea gates** over water; **ancient gates** as old ruins; **red gates** (B+ and look normal until they seal, Red gate rules v2); **hidden sections** behind the door in a boss cavern; **sealed zones** where a high gate swallows land; **dungeon breaks** when a gate is left too long; and **story gates** with fixed ranks.

#### 6. Owning land: realtors, fiefdoms and builders

Builds on §16e (realtors, builder schematics, hologram placement, worker NPCs) and §16b (NPC roles).
- **Plots** inside a town come from the town's **realtor**. Tier 3+ realtors also sell apartments (§16e).
- **Fiefdoms (new):** a large tract of land **outside** a city's walls, sold or granted by a **steward** NPC in a Tier 3 city or Tier 4 capital. Price and license rank rise with size. A fief is yours to settle: builders and workers come out to it, and over time a few NPC settlers can move in. Sealed zones and corruption never touch claimed plots or fiefs (§9).
- **Builders** sell schematics and send workers, in towns and on fiefs.
- **Open questions:** do fiefs pay or owe tax; can a fief be lost (unpaid tax, a dungeon break left uncleared on it, PvP); how big can a fief get; can a fief grow into its own Tier 1 town.

#### 7. City generation and trees

Builds on §16a rule 3. **[Built] for Tier 1:** `SettlementVegetationGuard` / `SettlementTreeCleanup` clear natural trees from every planned tile and lot so trees never overwrite the town; the town's own orchards and hedges stay, trees outside the footprint stay. Owner, 2026-12-12: remove the trees the village would have a hard time integrating.
- **Tiers 2–4 use the same guard.** Their walls, roads, squares, station lots and the airport field are planned tiles too, so trees there are cleared.
- **Possible refinement (owner to say):** today the guard clears *every* natural tree in the footprint. The owner's wording could also mean "keep the trees that fit": a lone small tree standing in a garden, the square's edge or open ground between lots could stay as a shade tree, while big and giant trees (mega oaks, giant bamboo, elder trees) and anything touching a lot, road or wall are always removed. Until the owner says so, the built rule (clear all) stands.

#### Build order for this road

1. Tier 2–4 towns with station, subway and airport lots reserved (in the current red-gate Gemini prompt, task 4).
2. Natural gate spawning on, per §23b (needs the owner's yes on the numbers).
3. **[Built]** Trains and the license check (Tier 1→4 on continent 1; skip-ride built, riding it out `[Planned]` `TODO(train-ride)`).
4. Subways inside Tier 2+ towns.
5. Realtors, plots, builders and schematics (§16e), then fiefdoms.
6. World boss arenas resized and opened; seal on the license.
7. Continent 2 as a dimension, the airport, the plane ride and its secrets; waypoint stones limited to one continent.
8. More continents, then the hidden realms and Act V.

## 17. Art direction (owner direction 2026-11-27)

### 17a. Every block is its own thing (owner rule, 2026-11-30)

- **One block, one identity.** Every block and item has a texture drawn for it alone. You should be able to tell what a block is, and which biome it came from, from a single face at a few blocks' distance.
- **Nothing of a different nature shares a texture.** A recolor of another block's drawing is not a new texture. Skywood planks and Baobab planks are different woods, so they need different board widths, grain, knots and seams, not the same pattern in a new palette. The same goes for logs, log ends, doors, trapdoors, saplings, leaves, stones, ores, crystals and items such as backpacks.
- **What may share a drawing:** only tiers or ranks of the *same* thing (the E to S gate portals, shard tiers, copper, silver and gold rings) and the parts of one block (a door's top and bottom, a basket's rim and inside). Say so in `tools/textures/check_unique.py` when you add such a family.
- **Let the material lead.** Decide what the thing is made of and how it grew or was built, then draw that: bamboo is segmented culms with nodes, baobab is fibrous and swollen, thornwood is twisted and barbed, skywood is pale and wind-polished. A shared helper is fine for the mechanics (tiling, shading, palettes); the shapes on the face must be the block's own.
- **Custom shapes are welcome.** When a full cube does not fit the feel (lanterns, lamps, baskets, plants, crystals, waystones, furniture, ruins), give the block its own non-cube model, as art pass 4 did. Keep collision and outlines matching the model.
- **Blocks follow vanilla rules and real life** (owner 2026-12-19). Every block we add must work with vanilla's logic like a vanilla block of the same material would: hardness and blast resistance close to the real material (marble near stone, soft tuff and sandstone lower, basalt and deepslate higher, glass and ice shatter), the right **tool tag** (`mineable/pickaxe`, `axe`, `shovel`, `hoe`) and **tool tier** (`needs_stone_tool`, `needs_iron_tool`, `needs_diamond_tool`) so it mines at the right speed and drops what it should, the right sound type, map colour and instrument, flammability and fire spread for wood, plants and cloth, gravity for loose material (sand, gravel, ash), slipperiness for ice, piston behaviour, light, and redstone conductivity where it makes sense. A block that sets `requiresCorrectToolForDrops` must be in a tool tag, or it drops nothing. Only story and arena blocks (seals, gate portals, the Awakening Stone, murals) may be unbreakable.
  - **Fixed 2026-12-19:** `ancient_gate_stone` (needed a tool but was in no tool tag, so it dropped nothing; now pickaxe, stone tier), `mana_crystal` and `sect_post` (pickaxe), and the wooden boards, desks, signs, guild chest, Runeloom, skill workbench and camp post (axe). Still to audit: the Awakening crystals and clusters, wyvern and drake eggs, train windows and seats, and flammability on all our wood and plant blocks.
  - **Audited 2026-12-23** with `/pz blocks audit`, which writes every block's hardness, blast resistance, tool, mining times, drops, recipes and fire values to `projectzero-blocks.csv` in the game folder, and lists crafting recipes that shadow each other. Run it after adding blocks or recipes; it must report no problems and no clashes. Fire values are in `registry/ModFlammability`. **Den blocks do not burn, on purpose**, so a fight cannot burn a dungeon away. Markers and Association boards (sect post, camp post, bounty and ranking boards, hydra brazier and capstone) drop nothing on purpose.
- **Check before committing:** `python tools/textures/check_unique.py` lists every group of textures that share a drawing across different natures. It must report no clashes before an art pass is called done.
- **Open violations (2026-11-30):** the latest art pass gave each wood its own planks, bark, log ends, placed doors, saplings and leaves, but a few pieces still share one drawing with only the colors changed: the Baobab and Skywood trapdoors, the stripped Baobab and Skywood logs, the stripped log ends of Baobab, Skywood and Thornwood, all four wooden door items, and the Hunter's Pack and Leather Satchel item icons. Redraw these per material.

### 17b. Cinematic look and progress

- **[In progress] Cinematic texture refresh:** move block textures toward richer shading and color ramps, more depth and contrast, sharper silhouettes, and lighting that sets a mood (warm sunsets, cold caves, gate glow). Keep standard textures 16x16 and readable at a distance; no copied resource packs. Shared pixel-art rules, helpers, generators and contact sheets now live in `.agents/skills/pixel-art-style/SKILL.md` and `tools/textures/`.
- Order: new blocks first (so they set the style), then our existing blocks, then the items.
- **[In progress] Block-texture refresh:** refreshed the Skywood, Baobab, Thornwood and Spirit Bamboo sets; biome stone, crystal, moss, plant and salt textures; animated rank portals, Awakening Crystal, Void Sea, and the Ancient rune/seal/sigil textures. Corrected blockstate/model bindings and missing textures, gave salt, crystal moss and Awakening materials distinct visual language, added species-specific doors, saplings, wood grain and foliage, split Violet Cap top/side/underside art, and reduced Crystal Tundra outcrops to connected faceted clusters. Generated contact and tiling sheets; compilation and asset checks pass. Live in-game review remains pending, and remaining item textures are a later pass.
- **[In progress] Fantasy block reshapes (Codex art pass 4):** scripted 16x16 art and shaped models for the spirit lantern, mana lamp, open reed basket, lotus pads and bloom, brine reeds, thornwood thorns, firefly bush, mana crystal cluster, and waypoint stone. Fixed overlapping parts, double-plant halves, texture UVs and rune depth; lamp, basket, and waypoint outlines/collision follow their models. Mana Glass panes now have a separate translucent edge texture and inventory sprite. Salt Crust, Polished Salt, raw Mana Crystal and Thornwood end-grain/bark use distinct material art. The gate renderer has a filled planar dark face, scattered small 3D void blocks and raised colored lips; backpack atlas visibility, awakening cluster rendering and source-water retention around reeds were repaired. Live client review remains pending.

### 17c. Who makes the art (owner direction 2026-12-02)

- Other AI tools may draw first versions of textures, models and effects. Claude **polishes** them: checks them against §17a and the pixel-art style skill, fixes UVs, seams, palettes and silhouettes, makes them match the rest of the mod, and wires them into the game. Nothing goes in unreviewed.

### 17d. Scale: big, but David and Goliath (owner rule 2026-12-19)

Owner, 2026-12-19: our mod likes its scaling **big**, but **David and Goliath, not an ant and a mountain**: *"our character won't look like an ant ... as long as the bosses don't reach the sky and we're literally not as small as an ant."* A boss should loom over the player and feel heavy, while the player still reads as a real opponent standing in front of it, not a speck. The player is about 1.8 blocks tall; most bosses are **2 to 6 times** that, and only the very top tier goes past 10 times.

**Size follows power, and hill-sized is allowed** (owner 2026-12-19: *"don't kill the possibilities of bosses the size of a hill; we'll determine that with power scaling, like in Solo Leveling"*). The ladder below is the **default**, not a cap. A boss may go far past its tier, up to hill-sized (30–100+ blocks), when its place in the power scale earns it: the higher its rank (E → S → Paragon), the later its act, and the more it is meant to be a threat to a whole region, the bigger it may be. Weak things are never huge just to look cool; a hill-sized creature is a statement that it sits near the top of the world's power. Each such boss is sized case by case when it is designed, with the owner. Hill-sized fights use the open-arena rules, multipart hitboxes and weak points the player climbs to or reaches (legs, joints, a head that comes down to strike), so a tiny player can still fight it.

**Sizing is relational** (owner 2026-12-19). Sizes are set against two things, never as loose numbers:
1. **The player.** Every size is also read as "times the player" (player = 1.8 blocks): a 5.4-block boss is 3×, a 14-block beast is about 8×. Keep that ratio in mind when picking a size, and check it in game with a player standing next to the model.
2. **Each other and the real thing.** A creature is sized against its real-world kind and its neighbours on the ladder: a lord is clearly bigger than the monsters it leads, a mythical beast is clearly bigger than its biome's lord, and a beast based on an animal is that animal enlarged (Varghast is a wolf several times a real wolf's size, unless power scaling makes him more). Two bosses of the same tier stay in proportion to each other.

**The ladder (defaults).** Small monsters stay small so the big ones read as big; each step is a clear jump. The right column is the same height in player heights.

| Tier | Height (blocks, standing or at the shoulder) | Long bodies (serpents, wyrms) | Times the player |
|---|---|---|---|
| Regular monsters | 0.9–3.5 (goblins, slimes and macaques stay small for contrast) | — | 0.5–2× |
| Pack leaders and elites | 3–4.5 | — | 1.7–2.5× |
| Dungeon bosses (inside gates) | E–D 4–6, C–B 5–7, A–S 6–9 | up to 20 | 2–5× |
| Red gate world and hidden-dungeon bosses | 5–10 by rank | up to 25 | 3–5.5× |
| Biome lords (§22d) | D 4–6, C 5–8, B 6–9, A 8–12 | up to 30 | 2–6.5× |
| World bosses, mythical beasts | 9–16 | 40–80 | 5–9× |
| Mythic giants (§25) | as built: 9 and 19.5 | — | 5× and 11× |
| Ancient dragons (§24g) | 14–18, wingspan 40–50 | — | 8–10× |
| Hidden-realm bosses and the Sundered Crowns | 8–14 | up to 40 | 4.5–8× |
| The Dragon Crown (final boss) | ~22, wingspan ~60 | — | ~12× |
| Hidden guardians (§28c) | 10–14, or up to 35 long | — | 5.5–8× |

**Size targets for every named boss** (built ones show today's height; most already fit and stay as they are):

| Boss | Where | Target size (blocks) |
|---|---|---|
| Riftbound Sentinel | dungeon boss | 5.67 (keep) |
| The Kneeling Warden | Act II hidden dungeon | ~5.5 (keep) |
| The Last Magistrate | Act III red gate | ~4 → 6 |
| Thornkeep floor bosses (Briarhold and others) | Thornkeep | ~4–5 (keep) |
| The Crown's lieutenant | top of Thornkeep | 7 |
| Dawnantler | Elderwood lord (D) | 4 at the shoulder, antlers to 7 |
| Old Mossback | Cloud Forest lord (C) | 7.0 (keep) |
| The Spore Mother | Capwood lord (C) | 5.5 (keep), cap 9 across |
| Goldhide | Savanna lord (C) | 4 at the shoulder |
| Needlequeen | Tsingy lord (C) | 4.5, tail to 8 |
| Saltgaze | Salt Flats lord (C) | 3.5 tall, 14 long |
| Ninelamp | Bamboo Sea lord (B) | 5 at the shoulder, tails fan 14 |
| The Mire Hydra | Marsh lord (B) | heads rise 8, body 10 across |
| Houzhan, the Cloudstep Ape | Sky Pillars lord (B) | 6.2 (keep), staff to 16 at full length |
| Stormroc | Skyfall Isles lord (B) | 6, wingspan 22 |
| The Orc Warboss | Bloodmoon camp boss (B) | 4.8 (keep) |
| The Rime Jarl | Ice Cathedral lord (A) | 11 |
| Vyre, the Wyvern Matriarch | Shattered Sky lord (A) | 8, wingspan 28 |
| Varghast, the Unchained Wolf | mythical beast | 10 at the shoulder |
| Trimaw | mythical beast | 9 at the shoulder |
| Nithrak, the Root-Gnawer | mythical beast | 60 long, 6 thick |
| The Coil Beneath the Bay | mythical beast | 80 long, 5 thick |
| Glasswing, the Crystal Dragon | mythical beast | 12 tall, wingspan 36 |
| Quarry-Gaze, the Monolith Giant | mythic giant (§25) | 9.0 (keep) |
| Skyridge Colossus | mythic giant (§25) | 19.5 (keep) |
| The Brood Queen | Act IV, Swarm Isle | 10, 22 long |
| The Tidewing | Act IV | 8, wingspan 26 |
| Ancient dragons | one per continent | 14–18, wingspan 40–50 |
| Sundered Crowns and their generals | Act V | Crowns 8–14, generals 6–9 |
| Ourvane, the Dragon Crown | final boss | ~22, wingspan ~60 |
| §28's bosses and guardians | see §28b | see the §28b size table |
| §33's sea creatures, hydra and mythic beasts | see §33 | see the §33f size table |

**What size needs (rules for builders):**
- **Hitboxes:** anything over about 8 blocks tall or 12 long uses **multipart hitboxes** (body, head, limbs, tail as part entities, like the vanilla dragon), so the player can hit a leg or stand under a belly and be missed by a swing that passes overhead. You are hit by what visibly touches you.
- **Everything scales with the body:** attack ranges (the JSONs in `enemy_attacks/`), step height, turn speed, knockback, footstep and impact sounds (lower and heavier), ground shake and dust on steps, shadow radius, nameplate and boss bar distance, and the render culling box.
- **Room to fight: every boss structure is sized from its boss** (owner 2026-12-19). Measured from the boss's height H, longest attack reach R and wingspan W:
  - **Ceiling:** at least 2.5×H; 4×H for bosses that leap, rear up or fly indoors (Houzhan's 6.2 → Mistfall Cave's 24 high already passes).
  - **Floor:** radius at least the larger of 5×H and 3×R, so the player can back out of every attack and circle behind; never below the tier's arena size (lord arenas 30–60 blocks, §23a; world bosses 80–150, §16i).
  - **Flyers:** open sky, or a hall at least 4×W across if indoors.
  - **Doors and tunnels the boss moves through:** at least 1.25×H high and 1.5× its width. Doors only the player uses can stay small (the boss can't follow; the arena seal handles that).
  - **Pillars and cover** are spaced wider than the boss's body, so it never gets stuck between them, and its path to the player is never blocked by decoration.
  - **No clipping:** the boss's spawn spot and its phase moves (leaps, cloud rides, phase-3 relocations) must have full hitbox clearance. Each lair template is checked with the boss standing in it (`/pz lair test <lord>` and a clearance check at spawn, like `checkLargeMobSpawnRules`) before it is called done.
- **The player should be able to see the whole creature and still reach it.**
- **Readable at size:** bigger bosses have slower, bigger wind-ups and longer punish windows, still with no overlays (§10).
- Size numbers live in each mob's rules class (`*_SCALE`, `*_HEIGHT`), like `GiantRules` and `ApeRules` today.

### 17e. Items and weapons in full detail (owner rule 2026-12-23)

- **[Built]** Every item and weapon has a detailed 3D model in the hand, on the ground and in item frames, not a flat picture. Detail comes from many small cubes and real materials (bone, fur, metal, gem), never from smooth or round shapes: the owner found a finely rounded whip "too 3d for minecraft".
- Round bands built from tilted pieces look "too 3d to be minecraft" (owner 2026-12-24, ring and crown). Rings and crowns use whole-pixel cubes with nothing tilted.
- The inventory keeps the drawn 16x16 icon where the item has one, so slots stay readable.
- New items get a function in `tools/textures/items_3d.py`; weapons go in `blades_3d.py`, shields in `shields.py`, staffs in `monk_staffs.py`.

### 17f. Every mob and boss in full detail (owner rule 2026-12-24)

- **[Built]** The owner picked the most detailed of three wolves ("C always") and then said: "it shouldve been full detail for all mobs and bosses". The model to match is Varghast after his new face (§39a). It applies to every existing and future mob.
- **What a body needs:** eyes that are seen from the front, in sockets, under brows; a stepped muzzle with lips, nostrils and rows of teeth, or a face with nose, mouth and cheekbones; overlapping fur, feathers, scales or plates in place of flat box sides; toes with claws, hooves or boots; hands with separate fingers; elbows, knees and hocks bent at rest; weapons, belts and cloth in several parts. Hitboxes and size stay as they are (§17d).
- **[Built]** **Joints.** Limbs bend as they move: a leg folds while it is carried forward and its sole stays flat on the ground, insects and lizards lift and reach with their legs, elbows close in a wind-up and open in the blow, a stab comes up level. `tools/mobs/joints.py` finds the joints of a new body by itself.
- **[Built]** **Loose parts and habits.** Coats, kilts, chains, keys, plumes, snakes and feelers sway with the walk and jolt with a blow. A mob left alone looks round, cocks its head, scrapes the ground, shakes itself, rolls its shoulders, looks its weapon over or yawns, each at its own time.
- New mobs use the helpers in `tools/mobs/anatomy.py`. Check them with `tools/mobs/sheet.py` and then in the real client.

### 17g. Creatures move and behave like living things (owner direction 2026-12-26)

- **[Built]** The owner on a clip of a dinosaur mod: "how it moves and behaves feel natural and realistic even down to the minute details like blinking and breathing and even the preparation for the attack". Read as: bring that to the creatures we have, not add a dinosaur. It applies to every existing and future mob.
- **Eyes:** real eyelids (`blink0..N`, made by `tools/mobs/anatomy.py`). Blinks come at uneven times, sometimes two in a row. Shut asleep and in death, squeezed shut when hurt, narrowed on prey, and never blinking while a blow is coming. Snakes, eels, undead and masks have no lids.
- **Breath:** slow in big bodies, fast in small ones, heavy after running, fighting or at low health, visible in cold biomes. Held through a wind-up and let out with the blow.
- **Head and weight:** the head eases into a turn and settles; birds snap and hold. Bodies rock on a start or stop, lean into turns, sink on landing, and four-legged ones stand along a slope.
- **Before a blow:** eyes narrow, muscles tremble, heavy feet dig up dirt. Attack timings and damage are unchanged; still no warning overlays.
- **Hunting:** a mob that first sees someone more than 5 blocks away stops and stares for 0.7 to 1.2 s (`EnemyAttackRules.NOTICE_*`), unless it was hit. Two in five beasts then stalk closer in short, slow bouts before they rush. Between attacks mobs circle in bouts and hold still in between. Beasts without prey stop to sniff.
- **Animals (`WaveAnimal`):** graze, sniff, groom, lie down by day, stretch and yawn when they get up, drink at water, walk back to their herd, pass an alarm on, and come to look at someone standing still. A lying body rests on its belly with its legs folded under it.
- **For a new mob:** use the part names of the generators and call `CreatureLife.animate` last in `setupAnim` (`CreatureLife.eyes` for bosses drawn piece by piece); use `CreatureLife.breath` for anything that moves with the breath.
- **Not built:** knees and elbows for orcs, Duskborn and the older beasts; lids for people drawn with player skins.

## 18. Monster materials and drops (owner direction 2026-11-27)

- **No vanilla mobs (owner, 2026-11-29):** parts dropping from vanilla wolves, spiders and so on are placeholders until our own mobs exist; then the drop table moves to them.
- **[Built]** Vanilla beasts drop `beast_fang`, `beast_claw`, `beast_pelt`, and `raw_beast_meat`; spider types drop `chitin_plate` and `venom_gland`; skeleton types drop `bone_shard`; zombie types drop `rotten_sinew`. Beast meat cooks into `cooked_beast_meat` by smelting, smoking, or campfire cooking.
- **[Built]** All nine parts and the six crystals (`monster_crystal_e`, `_d`, `_c`, `_b`, `_a`, `_s`) have a sell value in `MaterialRules`, display a translated source and `Value` tooltip, and can be sold at the Association desk for Marks.
- **[Built]** Player kills roll material drops from an entity table in `MaterialRules`. Base part chances are 20 to 40%; Looting adds up to 15 percentage points. Ranked mobs gain one extra part roll and 4 percentage points of chance per rank above E.
- **[Built]** Gate monsters drop the crystal matching their rank: 20% at E, rising by 8 percentage points per rank to 60% at S. Bosses always drop one matching crystal. A and S crystals have an enchantment glint.
- **[Planned]** Extend the table as original Project Zero mobs arrive. Crafting uses for parts and crystals will be designed with those mobs and stations (roadmap Phase 2 and 4).

### 18a. Monster-forged weapons (roadmap 16) **[Built 2026-12-22]**

A monster that fights like one weapon class drops the part for that weapon, and the weapon fights the way the monster did. Claude chose this reading of the one-line roadmap item: it uses the monsters that exist instead of adding new ones.

| Weapon | Class | Made from | Rank | Damage* | Trait |
|---|---|---|---|---|---|
| **Gnawtooth** | Dagger | Crystal Gnawer teeth | E | 4.5 | every 4th hit in a row on one enemy ×1.6 |
| **Tuskbreaker** | Hammer | Tusked Rampager tusks | D | 10.5 | the running attack ×1.35 and +10 poise damage |
| **Lineholder** | Spear | Hobgoblin Spearman spearheads | C | 7 | ×1.2 when the enemy is 3 blocks away or more |
| **Oathkeeper** | Longsword | Vowless Sworn blade shards | C | 7 | ×1.5 on an unhurt enemy |
| **Rimefang** | Rapier | Rime Husk shards | C | 6 | every 3rd hit in a row chills (three chills freeze) |
| **Ravager's Cleaver** | Great axe | Orc tusks and the Warboss's cleaver shard | B | 11.5 | below half health, up to ×1.4 at the brink of death |
| **Mirereap** | Scythe | Mire Hydra fangs and a regrowth gland | B | 9.5 | heals 8% of the damage, at most 3 health a second |
| **Duskveil** | Katana | Dusk Blade edges | A | 8 | the first hit within 1.5 s after a dodge ×1.5 |

*Attack damage before move, strength and trait. The plain iron weapon of each class has the same numbers with 2 where these have 2.5 (E, D), 3 (C), 3.5 (B) or 4 (A).

- **Recipe:** three of the part around the plain iron weapon of the class, a second part of the same family, and a monster crystal of the rank. The same part repairs it.
- **Drops:** the three new parts (Hobgoblin Spearhead, Sworn Blade Shard, Dusk Edge) drop at 40% before rank bonuses. Hobgoblin Spearmen dropped nothing before. A part's tooltip says what it forges.
- **Code:** `combat/forged/` (`ForgedWeapon`, `ForgedWeaponRules` for every number, `ForgedWeaponTraits`), called from `MeleeDamage`. Models in `tools/textures/blades_3d.py`.
- **[Planned]** Weapons from the world bosses' trophies (Varghast's fang, Trimaw's collar, Nithrak's scales, Glasswing's fin), which have no use yet.

## 19. Magic combat (owner direction 2026-12-02)

**[Planned].** Magic should feel as weighty as melee: a wind-up you commit to, a visible build of power, and an impact you feel. Timing follows `.agents/skills/game-feel/SKILL.md` (opening pose, signal, strike, end pose, return).

- **Shoulder camera for wind-ups:** when a magic skill with a wind-up starts, the camera eases from first person (or normal third person) to an over-the-shoulder view with a small aim reticle, so the player can aim the cast and see their own casting pose. It eases back when the cast ends or is cancelled. Instant spells don't switch. Client option to turn it off.
- **Magic circles:** casting draws a glowing circle of runes in front of or under the caster, in the skill's element color (Sun, Storm, Hex, Soul, section 10). It grows and adds rotating rings through the wind-up, bigger for stronger skills, and bursts when the spell fires. Circles are on the caster only, never ground markers at the target, which keeps the "no warning overlays" rule in section 10. Enemy casters do show circles as their wind-up tell (owner approved, 2026-12-06).
- **Hit effects:** every magic hit gets its own impact by element (sun flare and scorch, storm arcs that jump to a nearby mob, hex smoke that clings, soul wisps that pull out of the target), on top of the hit juice in section 10 and the skill marks in `client/EnemyReactions`.
- **Wands and staffs:**

  | | Wand | Staff |
  |---|---|---|
  | Cost | Cheap, sold in low-tier towns and dropped from E-D gates | Expensive, from magic stores in higher tiers, B+ gate loot and crafting |
  | Hands | One hand (off-hand free) | Two hands |
  | Cast | Faster wind-up, small circles | Slower wind-up, bigger circles with more rings |
  | Power | Low; does not scale much past the early game | Intermediate staffs (around level 30-70, C-B rank) and high staffs (70+, A-S rank) add large spell power, mana and Intelligence scaling |
  | Level need | None | Intermediate and high staffs need the player's level to equip |

  Both roll stats like accessories (section 12). Each wand and staff gets its own casting animation per the "every item gets its own animation" rule.
- **Cinematic skills:** the strongest magic skills (ultimates and some Monarch skills) play a short cinematic: the camera pulls out to show the whole spell (up to 60-80 blocks for the widest), with **no slow motion** (owner, 2026-12-06), the circle fills the sky or ground, and the impact leaves temporary scars on the terrain (craters, scorch, frozen ground) that heal afterwards, recorded and restored like corruption spread (section 9). Each one is short (2 to 4 seconds), the player keeps control at the end, and a client option shortens it to the impact only.

- **Big spells and the magic art exception (owner, 2026-12-06):** spells should feel large and flashy, at the scale and feel of big anime-style magic mods the owner showed us. Our designs are our own (inspired, never copied from those mods). For **magic only**, the owner allows:
  - **High-res line-art circles:** nested circles (outer rune ring, element figure, orbiting sub-circles, inner ring, centre sign) at 256 px, and 512 px for staff charges, sky circles and sigils, generated procedurally by `tools/textures/magic_circles_hd.py`.
  - **Screen shaders:** our own post pass for a bloom burst, a shockwave ripple and a release flash, plus manga-burst impact frames (our own drawn frames, about 28% opacity). Only on full charges and ultimates. Client toggles `magic.screenShaders` and `magic.impactFrames`; shaders stay off with Iris/Oculus.
  - Everything else stays pixel art: particles, items, blocks, mobs, UI.
  - Scale knobs are in `MagicRules`: visuals ×2, circles ×2 and non-ultimate areas ×1.5 (damage unchanged). A full charge has a pressure stage (the circle tightens and shakes, mana rushes in, the view pinches) and a cast pose lock.

- **[Built] MagicTerrain, spell block destruction (owner, 2026-12-06: "like in Mahou Tsukai"):** big spells really break blocks. Craters, bored tunnels and erasure lines grow block by block from the centre over a few ticks. Some surface blocks are flung out as falling blocks that land as rubble, and more tumble as client-only debris. Crater rims take on the element (scorch, frost, rot, soul soil...). `magic/BlockBlast`.
  - **Permanent by default** (recommended answer while the owner decides). Gamerule `projectzero:magicTerrainHeal true` makes the ground heal after 60-120 s instead.
  - **Switches:** `projectzero:magicTerrain` (master) and `projectzero:magicTerrain.<spell>` (per spell), all on.
  - **Never touched:** villages, anything within 40 blocks of Association or mage tower staff, protected and sealed zones, spawn protection, block entities, fluids, very hard blocks (obsidian and up), and Project Zero's own blocks.
  - **Limits:** nothing drops, so blasting is never a mining tool. Gate dungeons and our other dimensions always heal. Caps per cast and per tick.
- **[Built, batch 1] Grand spells, inspired by the owner's reference mods (scale and feel only; our own mechanics, names and art; no names or signature items from other works):** Condensed Mana (beam with blasts along it), Spiral Drill (boulder drill that bores and craters), Collapse Star (light-column marker up to 180 blocks, black hole, detonation), Terrakinesis (rip up blocks, orbit, hurl), Pull and Push (vortex orb, blast shot; Push into a ready Pull fires Erasure, a line of deleted terrain), Blade Rain, Thousand-Blade Gate (ripples behind you fire conjured weapons), Pyre Arrow (fire dome), Zero Point (arcane ultimate detonation) and Great Lattice (huge flat ward wall or floor that bounces mobs and you and deletes hostile projectiles). `magic/GrandSpells`.
- **[Built, batch 2] Domain of Blades:** a conjuration ultimate. The caster and nearby foes are taken into a red-sky arena dimension. Planted weapons rise and fire in volleys, and everyone still alive returns afterward. `magic/BladeDomain`.
- **[Built, batch 2] Legendary items, our own designs** (`magic/legendary/`):
  - Lakelight: holy sword with a light crescent and a surge beam. **[Planned]** It will be won from a mana-lake quest.
  - Thornwake: cursed blade whose wounds hurt the target while it moves fast.
  - Volley Crown: a floating crossbow firing line.
  - Stormspire: chain lightning, plus a lightning beam.
  - Mirrorwall: shield that throws a shockwave and reflects projectiles.
  - Dawnlance: spear that calls sky pillars.
  - Pactbreaker: dagger that strips buffs, wards and taming bonds.
- **[Built, batch 3] 38 spells**, our own mechanics and names (`BoundarySpells`, `PathSpells`, `SecretArts`, with shared `ArcanaKit` and `ArcanaEvents`):
  - **Boundaries:** Warding Bell, Siphon Ring, Veil Wall, Heavy Ground, Turnabout Ring, Earthen Keep, Hushed Gate.
  - **Projection:** Reinforce, Mana Forging, Armory Bow, Blink Blades, The Drowned Blade.
  - **Displacement:** Skyward Step, Circle Gates, Swap Circle, Arrow Step, Evasive Blink, Astral Walk, Far Sight, Exchange, Pathweaver.
  - **Exchange:** Mana Exchange, Adaptive Ward, Transmute, Borrowed Hours, Binding Pact.
  - **Mystic arts:** Titan's Fist, Gravity Toss, Polygon Seal, Pain Link.
  - **Eyes:** Foresight, Ashen Gaze, Soul Ledger, Undoing Eyes.
  - **Secret arts:** Hex Shot, Grave Fall, Reversal, Fate Bender.
  - The numbers live in `MagicRules` and each spell's `params`.
  - **[Planned]** Each spell gets its own circle art; today they use their element's circle.
- **[Built, batch 4] Spells at the scale of the second reference mod (God Wand)**, our own designs (`WorldbreakerSpells`). Most of that mod's set was already covered here: Spiral Drill, Stone Cannon, Collapse Star, Pull/Push/Erasure, Zero Point, Pyre Arrow, Blade Rain and Pathweaver. New:
  - **Starheart Nova** (Sun ultimate): the ground rises around a forming sun, then everything detonates. Foes with at most 40 max health are erased.
  - **Watcher's Gate** (Arcane ultimate): a sky circle fires lances wherever you look for 15 s. Sneak to close it.
  - **Stone Crown** (Geomancy): blocks ripped from the ground orbit you for 60 s. Recast to volley them. Sneak to cage a foe in monoliths, or sneak while looking down to gather more. Cast in the air to meteor-dive. In the air the blocks become wings you glide on; sprint to drive forward.
  - **Skywalk** (Spatial): a road of light forms under your feet in mid-air. Sneak to drop through.
  - **Hanging Armory** (Conjuration ultimate): 48 swords hang in the sky and fall in waves on your gaze. Sneak drops the rest as a finisher.
  - **Next batches:** a blade-arena ultimate and legendary items, then the boundaries, displacement, exchange, eyes and secret groups (coordinator list, 2026-12-06).
- **[Built, in-game check pending] World-scale magic (owner, 2026-12-07: "everything on the mod God Wand on our existing spells too with virtually unlimited range with the sheer scale and destruction and animated sequences it has"):**
  - **One terrain tier system for every spell** (`ElementBlast`, sizes at level 200 on a staff; level shrinks them to 35% at level 1, wands ×0.65): click bolts radius 4, mid spells 14, full-charge casts 40, ultimates 110. Beams and hold attacks cut 170-block trenches. Craters take the element: Sun glass and fire, Frost ice and frozen water, Storm fulgurite and a lightning strike, Geomancy rim spikes, Hex and Soul dark erasure (no debris), Blight rot. Weather rituals call calamity strikes.
  - **Swelling beams** (`SwellBeam`): held beams (Searing Beam, Soul Siphon, Lakelight and Stormspire held after their surge) start ~3 wide, grow ×1.026 a tick after 35 ticks up to radius 35, and bore to full range. Full-charge Piercing Ray, Prism Lance, Erasure and Spiral Drill leave their beam on your gaze for 8 s.
  - **Range:** aimed spells reach the server's `maxRange` (256, up to 512); far chunks are held loaded while a crater is carved.
  - **Ultimate sequence** (`UltimateSequence`): the caster is held in a raised-arms pose through the wind-up while five sky rings assemble and a drone climbs; chunks of the real ground rise and hover, then fling out as debris with a shockwave when the crater lands. Barrage ultimates fire 5× their old counts at level 200 (cap `maxBarrage` 1200); about 48 shots of a barrage carve craters.
  - **Staff of Condensed Ruin** (`condensed_ruin_staff`, summoned by the Mystic-arts spell Condensed Ruin): Grand Detonation (hold to charge under a storm, release for an ultimate crater, falling rubble), Scatter Barrage (bursts every 3 ticks), Ruin Beam (swells to radius 35, damage ×1.5 a second on one target). Mode colours and server options in `[condensedRuin]`.
  - **Dread sounds** (`DreadSounds`, `sounds.json`): our sound events over vanilla sounds pitched far down, layered per tier (charge drone and heartbeat, wind-up roar and shriek, boom and thunder, long rumble heard ~380 blocks) and per element, with fake-reverb echoes.
  - **God Wand art** by HyIsNoob, used with the author's permission (see `CREDITS.md`): impact frames and golden falling blades (Blade Rain, Hanging Armory). Client option `godWandArt` switches back to ours.
  - **Blue / Red / Purple Erasure** (`ErasureSequence`, owner 2026-12-07: "the red and blue circles combine into a purple sphere of destruction ... 64 blocks tall and wide"): Push into a ready Pull. A red sphere (Push) charges left of the caster and a blue one (Pull) right, with spinning rings and white-violet lightning between; the camera pulls out and the caster is held. They drift together, merge in a flash and shockwave into an unstable purple sphere, which then sails out at 2.5 blocks a tick to the server's `maxRange`. Radius 32 at level 200 (scaled by level, wands ×0.65). It erases a clean spherical tunnel (no drops, water drained), hits hard every 5 ticks and erases creatures with 100 max health or less (never players); loose items, falling blocks and arrows vanish; purple haze trails it. At the end a purple pillar of erasure runs from the sky down to 96 blocks below and the land round it is blasted out. Pull's orb and vortex draw as a blue sphere and Push's shot as a red one.
  - **God Wand's showcase destruction** (owner 2026-12-07: "the destruction shown in those screenshots to the appropriate spells"), drawn with God Wand's Blue/Red/Purple shader ported to 1.21.1 with permission (`VoidFx`, `VoidFxRenderer`):
    - **Collapse Star** deploys a **singularity** (`Singularity`): the ground round it rips loose nearest first and the blocks spiral into the core, leaving a hollow sphere (radius 24 at level 200); pink threads reach to the debris; creatures are dragged in. Cast again (or wait 10 s) and it implodes, then blasts an ultimate crater and flings everything it gathered. Stone Crown's Monolith Cage drops a small one on the caged foe that collapses when the lances drive in.
    - **Zero Point** opens a black **sky rift** with a pink rim; a thin beam marks the target, then the rift devours a column under it and the ground of the whole ultimate area is sucked up into it.
    - **Spiral Drill** (full cast) becomes a **sky drill**: a giant spinning cone comes down out of sky rings and bores a rifled spiral shaft 64 deep, throwing debris round in a spiral, then blasts the bottom.
    - **Stone Cannon** (charged): the boulder lands as a **meteor strike**, crater 6.5-18.5 by charge ×2 for our tiers (37 at full, level 200).
    - **Thousand-Blade Gate and Hanging Armory**: golden blades come out of golden ripples, and up to 12 carving blades per stream gouge **fissures** where they land (up to 160 long at level 200).
    - **Watcher's Gate**: an angelic halo of light rings and rays round the sky circle; each lance craters where you aim (radius ~6), and when the gate closes the finale blasts a wide area (radius 56).
    - **Starheart Nova**: a purple pillar of erasure through the heart of the detonation.
  - **Safety:** every protection stays (villages, staff NPCs, sealed zones, spawn, block entities, fluids, hard blocks, our blocks), per-spell gamerules, a load-aware block budget (`blastBlocksPerTick` 2500, halves under 25 TPS), `maxCraterRadius` 120, `maxDebris` 1800, client `spellParticles` LOW/MEDIUM/HIGH.

### 19a. Pure magic combat plan (owner approved 2026-12-06) **[Planned]**

The full design lives in `.agents/plans/MAGIC-COMBAT-PLAN.md`; it is the source of truth for spells, numbers and build order. Summary:

- **Four verbs:** Strike (catalyst left-click: Mana Bolt chain, hold for Piercing Ray), Ward (right-click hex-panel Lattice Ward, Perfect Ward on the parry timing), Shape (Z/X/C/V spells and the spell wheel), Read (Mana Sense and Mana Veil).
- **Catalysts:** a new `CATALYST` weapon class. Wands (one hand, off-hand free) and staffs (two hands) both quick-cast (tap) and full-cast (hold through charge tiers); wands work at smaller scale (spell size ×0.65, charge ceiling ×1.25 vs ×1.6, ultimate radius ×0.75). Tomes and orbs as off-hands. Creative test wands per element (op/creative only) with Normal / Free / Free+no-cooldown modes, a test level 1-200 and a wand/staff scale toggle.
- **Cast state machine** (Opening, Signal, Release, End pose, Return) on the server, cast types snap / charged / channel / sigil / stance / ritual, cast poise and Backlash interrupts, queueing.
- **Spell wheel:** hold R with a catalyst for a GTA-style 8-segment wheel by role. **No time slowdown** (owner, 2026-12-06): the player moves at 50% while it is open.
- **Defense:** Lattice Ward panels (weak to physical: Slash/Pierce ×1.5, Blunt ×2), Perfect Ward reflects projectiles, Ward Break stagger, Counterseal against enemy casts, Mirror Ward, Sanctuary Dome, Mana Skin, Repulse, Blink.
- **About 70 spells in 11 schools** (Arcane, Warding, Sun, Frost, Storm, Hex, Soul, Blight, Geomancy, Spatial, Conjuration, Utility), elemental reactions (Shatter, Steam, Combust, Hollow, Conduct, Rupture) and environment bonuses.
- **Ultimates are wide and grow with level:** at least 7-8 blocks radius; Skyfall (meteor shower) radius 12 at level 75, 22 at level 100, 32 max, with more meteors.
- **Weather-shaping:** element specialists (Circle IV pick) conjure local weather zones at Circle V (Conjure Tempest, Whiteout, Heatwave, Miasma, Eclipse, Spirit Tide), radius 48-96 blocks; the vanilla weather is never changed (a Circle VII real-weather gamerule exists, default off).
- **Progression:** Mage Circles I-VII (halo rings on every circle you cast), Circle Trials at the mage faction, mana attunement, Spell Analysis, mastery; mage armor sets (§10h of the plan).
- **Decisions taken (plan §16, recommended answers):** enemy casters show circles as their wind-up tell; new Arcanist job; new Arcane damage tag; ward on right-click with Perfect Ward on the parry timing; Glide only (no full flight); mage faction after faction standing; real-weather gamerule default off; switching specialty costs an Awakening Shard; terrain-lifting spells restore their blocks.
- **Build order:** roadmap items M1-M13 (plus M10b, M12b), replacing roadmap item 27.

## 20. Creating a world: the continent select (owner direction 2026-12-02)

**[Planned].** Starting a new Project Zero world should feel like the System choosing where you awaken, not the vanilla options screen. Our own design.

- **When:** a System-styled screen after the player presses Create New World (the vanilla screen stays reachable for advanced settings). On a server, each new player sees the continent part of it on first join.
- **Reference** (owner's video, 2026-12-02): another mod's start, where a voice in a starry void asks the player a few short questions, grants traits with bold banners, then shows choice cards with a model and stats before "To the world". We take the **structure** (a dark void, a few short lines from an unseen voice, a reveal moment, cards to pick, a send-off) and make it ours: the voice is the System, the void is the same starry dark as the Library domain and the Reawakening vision, banners and cards use the blue System window style, and the choice is a continent, not a race.
- **Our flow (draft):** the screen fades to the starry void. System lines appear one at a time ("Player detected.", "Registering.", "Choose where you will awaken."). The continents rise as glowing shapes on a slowly turning globe. Picking one opens its card (below). Confirm, a blue System banner reads the player's registration, and the void collapses into the world.
- **Continent choice:** a slowly turning globe or map of the continents (section 16g) in the System style. Selecting one shows its name, tier, level band, its hostile trait, its main biomes with small preview images and the civilizations living there. Continents above the first tier are marked as harder starts. This is where "you choose which continent you spawn on" from section 16g happens.
- **World options:** the mod's gamerules as plain toggles with one line each: natural gate spawning, gate aging, dungeon breaks, break corruption, sealed zones, gore. Plus a seed field and the world name.
- **The start:** confirming plays a short System sequence (dark screen, a blue window, "Player registered") and the player wakes up in the shabby shed in the lowest-tier town of their chosen continent (section 16a).

## 21. Inspirations and what we take from them (owner direction 2026-12-03)

**[Planned]** unless noted. These are idea sources, not things to copy (AGENTS.md §3). Every name, class, mob and item below is ours.

### 21a. Solo Leveling (the base)

Already all over this doc: the System and its windows, gates and ranks, dungeon breaks, jobs and the Monarch path, the hard start (§2), the Mirror Dungeon (§9), raised summons (§13).

### 21b. From *Overgeared*: the crafter's road

- **A crafting job that is a real path to power:** a rare job (working name **Forgewright**) that levels mostly by crafting, not killing. It can forge gear far above what NPC blacksmiths sell, and it has its own combat skills built around its creations (calling forged blades to fly at a target, swapping gear mid-fight, temporary weapons made from mana).
- **Crafted items can be unique:** every craft rolls a grade (Normal, Fine, Masterwork, Epic, Legendary). A Legendary craft is one of a kind: the crafter **names it**, it gets a lore line, its own look, and at least one built-in skill. The server announces it in a [System] notice. Crafting quality improves with the crafter's level, the materials (monster parts and crystals, §18) and a short **forging minigame** (hammer timing on a glowing ingot, with its own animation).
- **Hidden jobs from hidden conditions:** some jobs never come from the Library cards or rerolls. They unlock only by doing something strange enough: crafting 1,000 items, finishing a lost questline, or clearing a Mirror Dungeon a certain way. The System tells nobody how. Ties into §5 and §9.
- **Items that grow with you:** a few legendary weapons level up alongside their owner, unlocking new skills and changing look at set levels, so a player can keep a favourite weapon all game.
- **Legacy of a legendary smith:** an old smith's lost workshop and notes are scattered through red gate ruins (§9); finding them all teaches recipes nobody else has.
- **World firsts:** the first player on a server to clear a rank, kill a mythical boss or craft a Legendary gets a server-wide [System] notice and a unique title (§7).
- **NPC affinity:** NPCs remember how you treat them. High affinity unlocks better prices, secret quests and, for smiths and elves, techniques they teach no one else (§16b).

### 21c. From *Sword Art Online*: sword skills and floor bosses

- **Sword skills with a pre-motion stance:** many weapon skills start from a **stance** (a held pose the player takes with the weapon, shown with a faint glow on the blade in the skill's color). When the stance is right, the System takes over and plays the skill's motion at full speed and power: a three-hit rising combo, a lunging thrust, a spinning sweep. Afterwards comes a short **post-skill freeze** where the player can't act, which is the cost and the enemy's punish window. Fits the five-phase timing in the game-feel skill.
- **Skill chaining:** experienced players can cancel the end of one skill into another with a different hand or weapon, at a mana cost, for long combos. Hard to learn, rewarding to master (fits the hard start in §2).
- **Switch (party combat):** one player staggers or parries the enemy (§10) and calls **Switch** (a key), and a teammate steps in for a free opening while the first player recovers. A successful switch gives the incoming player a short damage bonus.
- **[Built] Floor-style towers (Thornkeep):** some continents have a great **tower** whose floors are each a sealed level with its own biome/theme (`data/projectzero/towers/*.json`, `towers/theme/`), physical alternating stairwells behind permanent `rift_seal` Floor Seals (no teleports between floors), and a **floor boss** at the top (`FloorBossController` + `BossArenaLockService` sealed Raid Doors). Clearing a floor opens the next for everyone on the server (`TowerSavedData`) and posts a [System] notice (`"Thornkeep, floor N: cleared by <party>."`); cleared floors reset after 2 minutes empty for re-fights while Floor Seals stay open. Floor bosses have health bars split into several bars, change styles/tempo when one empties, and are guarded by lesser guardians that respawn in waves. **Thornkeep** (`projectzero:thornkeep`, 5 floors, C–B rank, crowned by 3-bar boss **Briarhold, the Tower's Heart**; `/pz tower build|floor|reset`) is the first built tower. Its look (Claude, 2026-12-21, `towers/ThornkeepShell`): a buttressed dark-slate keep with two round slate-roofed stair towers, a machicolated crown and two old vines on the east and west faces; the cyan rift seal shows only on Floor Seals (`TODO(claude-art)` remains for the interior floor themes and Briarhold polish).
- **Weapon maintenance:** weapons lose sharpness with use and hit a little softer until a smith (or the Forgewright) sharpens them; breaking one is rare but possible on a boss's armor.
- **Unique dual-wield skill:** a hidden skill that lets the player wield two one-handed weapons with their own combo chains and stances, unlocked by a hidden condition (one of the hidden jobs or a milestone).
- **Mob feel:** packs with roles (a leader that buffs or calls others, flankers, a shield bearer), and beasts with clear attack patterns that teach new players to read wind-ups. Boss arenas with a lord and its guards.

### 21d. How they fit together

| System | Mostly from | Where in this doc |
|---|---|---|
| Levels, ranks, gates, jobs, Monarchs | Solo Leveling | §2, §5, §8, §9 |
| Crafting job, legendary crafts, hidden jobs, growing items | Overgeared | §21b, §12, §16b |
| Sword skills, stances, switch, towers and floor bosses | Sword Art Online | §21c, §10, §4 |

### 21e. Notes from the learning set, frame by frame (2026-12-03)

The owner added six more reference videos and asked for a frame-by-frame study (about 1.5 frames a second, every scene). Below is everything worth taking, sorted by system. These are **targets for feel and quality**; every model, texture, name and screen we make is our own (AGENTS.md §3). Sources: two RPG modpack trailers (T1, T2), an armor and weapon showcase (W), a spell showcase (S), an MMO-style server (M) and "Ruin inspiration" (R).

**Melee effects and hit feel** (adds to §10 and §12b)
- **Crescent slash arcs** in white, red or cyan that sweep past the body and fade fast, with a thin bright edge (T1). Matches our three-layer slash.
- **Giant energy blade wave:** a finisher throws a huge pixel-edged red crescent forward along the ground, bigger than the player (T1).
- **Ground slam crater:** a heavy weapon smashes the floor, nearby floor blocks jump up and settle back tilted (visual only, restored after), a dust ring rolls out and debris chunks fly (T1). Use for greatsword and hammer finishers and boss slams.
- **Spinning vortex skill:** a red spiral of streaks wraps the player while they spin-attack, filling the screen (T1).
- **Lightning sparks on hit:** jagged yellow-white sparks and small square shards burst from the target on heavy hits (T1, W).
- **Conjured spectral weapon:** a translucent cyan weapon (an anchor shape in the video) appears in the air and slams down with the player's swing (T1). Fits a summoner or Forgewright skill (§21b).
- **Dash with motion blur:** a short forward dash smears the frame and leaves a white wind arc behind (T1). Use for Dash (§4) and Shadow Step.
- **Wind feathers:** raising a blade throws soft white streaks upward like wind off the edge (T1).
- **Damage flash:** hit enemies flash red for a few frames (W, M), on top of our white flash.

**Magic and spell scale** (adds to §19)
- **Stacked magic circles:** a mage stands in an orange rune circle on the ground while a second, tilted circle hangs in front of them (T1). Big casts show two or three circles at different angles.
- **Spreading ground runes:** a huge pink rune pattern rolls outward across the grass from the caster in rings (T1).
- **Orbiting orbs:** colored orbs (blue, red) circle a caster before firing, and a boss hangs inside a glowing purple sphere with rings around it (T2). A summoning pose with six blue orbs in a ring around a hovering, soul-flamed caster (T2).
- **Sky-scale spells** (S): a glowing halo ring opens in the clouds; a serpent made of lightning winds down from it; a strike leaves a white shockwave ring on the ground. A golden burst of light with star sparkles. **Wings of flame** sweep across a field and leave a wall of fire along their path. A **pillar of light** drives down from the sky. The caster raises both arms, golden rings appear at the feet, then a tall lattice of white rune circles wraps them top to bottom. A long purple lightning beam with dark smoke crosses the whole view.
- **Fire walk:** a caster moving over water leaves a molten yellow trail with fires bursting along it (T2).
- **Poison pillar:** a tall green column erupts from the ground (T2).
- **Teleport effect:** a flash to white, a brief colour-inverted frame with streak lines and a white ring around the player, then they appear elsewhere (T2). Good for waypoint travel and boss blinks.

**Weapons and armor** (adds to §12b)
- **Big, shaped first-person weapons:** crossbows, cannons and blades are chunky 3D models that fill the lower right of the screen, with recoil and muzzle bursts (W). The held item's name appears above the hotbar when switched (W).
- **Oversized armor:** full plate with blocky, stacked pauldrons and gauntlets, a long hunter coat with a wide-brim hat, a crown with gems on plate (W); dark knights with layered capes; mage robes with tall hats (T1, T2).
- **Main hand plus off-hand catalyst:** a scythe in one hand and an open glowing spellbook in the other (M). Our mages can hold a weapon with a tome or orb in the off-hand.
- **Greatsword and buster-blade shapes,** spears that fire green energy waves, staffs with spiked crystal heads that glow (T1, T2).
- **Cosmetic wings and back pieces** shown on the character in the inventory (M). Optional cosmetic slot later.

**Mobs and bosses** (adds to §10 and §13)
- **Boss entrance from a storm:** in a blizzard, wind spirals of snow, the ruin behind a dark knight crumbles into flying blocks, and the boss is revealed (T1). Bosses get an entrance.
- **Bone-winged boss** in a colosseum with a red floor, spiky bone wings that open, cyan soul fire at its hands (T2).
- **Dark mage bosses:** one hovering inside a purple orb with orbiting fire and ice orbs, one in a long cape on a foggy black plain (T2).
- **Dragons with real variety:** one with pale crystal-blue membrane wings, one with orange-scaled wings, a grey-scaled one with a long snout carrying a rider over a town (T1, T2). Our dragons should differ this much in silhouette and wing material.
- **Armoured mounts** at a gallop with motion blur (T2).
- **World bosses in town:** giant spiders and beasts wandering a plaza, with name plates and health bars (M).
- **Name plates:** a name and an HP number (like 39 / 40) above a hit enemy, fading after a few seconds (T1).
- **Corrupted forest** with dead trees and pink fog where shadow figures stand (T2): a look for a dungeon world.

**UI and HUD** (adds to §11)
- **Party HP bars** stacked top left, slanted, with a thin blue MP line (M).
- **Round rotating minimap** with a compass ring, top right (M) — see the minimap rework above.
- **Quest tracker** in a translucent panel under the minimap (M).
- **Skill bar:** round skill icons above the hotbar with cooldown seconds written on them (M).
- **Inventory screen:** character model in the middle, equipment and accessory slots in columns on the left, item grid on the right, tooltip frames coloured by rarity (purple, green, blue, red) with stat lines (M). Our GEAR and inventory screens should follow this layout in the System style.
- **Loot markers:** a rare drop shows a big floating gem marker over it and a banner with the item's name and a rarity badge when picked up (M).
- **Clean menus:** guild, profile and shop windows are flat, translucent, with a tab list on the left and one accent colour (M). Our System windows keep their blue style but should be this clean.
- **Mob info panel:** looking at a creature shows its name, health and type in a small panel (T1).
- **Title reveal:** the trailers slam a crest logo into the camera with motion blur (T1, T2). Our title screen and big System announcements can use a crest-slam.

**World, lighting and terrain** (adds to §15 and §9)
- **Weather with presence:** blizzards with wind-driven snow spirals, sandstorms with drifting dust and a huge dust cloud on the horizon, heavy rain over dark beaches (T1, T2).
- **Colossal natural stone arches** you walk under (T2), like our Sky Pillars arches.
- **Castle towns and harbours** with tall ships, ramparts, spires (T1, T2) for advanced civilizations.
- **Festival plaza:** a marble plaza with a colonnade, fountains and a sky of confetti (M), an idea for a city event.
- **Sea ruins** (R): see §9 red gate worlds.
- **Dead world tree** (video R030, added 2026-12-03): a pale, leafless tree hundreds of blocks tall with a braided multi-strand trunk and a huge forking crown, ringed by giant colonnaded ring arches, with a round colosseum city, radiating water channels and white walkways around it. Statues built from loose, particle-like blocks. Taken as an idea only (owner: make it our own, don't copy): our World Trees (§15) borrow the scale and the braided trunk but are a leafy living tree and a dark petrified dead one; the city is planned there with its own look.

What this changes in the build order: nothing new is started by these notes. They raise the bar for the art and effect passes (§17), magic (§19), weapons and armor (§12b) and the HUD (§11).

## 22. Biome lords, mythical beasts, monsters and affinities (owner idea 2026-12-04)

**[Planned]**, all of it. Owner's words: *"biome themed bosses, like for the sky pillars a monkey king and the monkey king's cave, the bridges we talked about around those pillars, a monk or sect from fantasy novels with NPCs, maybe earn a learnable skill from interacting with them; corrupted Fenrir, Cerberus, dragons and wyverns; mythological, Norse and fantasy-novel creatures; for non-boss aggressive creatures dark elves, goblins, orcs, hobgoblins, slimes, then our own like mutated plants and treants; attributes matter too for certain mobs."*

Pillars served: **bosses are fights** (every lord and beast is a Souls-style fight built on the enemy attack framework in `.agents/prompts/gemini-first-boss.md`) and **growth is earned** (lairs, sect ranks and affinities reward preparation). The player should feel **curiosity** when they first see a lair, **dread** before a mythical beast, and **mastery** when the right element or weapon turns a wall into a fight.

**Originality rule (AGENTS.md §3).** Public myths (Chinese, Norse, Greek, Japanese folklore) are free to use as *ideas*. Every creature below gets **our own name, look, palette and moves**. Nothing comes from a game, show or novel: no names, designs or move sets from any existing Monkey King game, wolf god, three-headed dog, dragon or elf franchise. We also avoid franchise words: our tree giants are **Rootwalkers** (not "Ents" or "treants") and our dark elves are the **Duskborn** (not any franchise's dark elf race). When a design is drawn, say what was changed from the myth.

### 22a. How it fits what we already have

- **Every fight uses the enemy attack framework** (`combat/enemy/`, five phases, JSON attacks, parry and poise hooks, arena seal, boss reset) that the Riftbound Sentinel prompt builds. Nothing in this section starts until that framework is on `main`. Timings follow the `game-feel` skill (signal + strike at least 7 ticks; the return is the punish window). **No warning overlays:** tells are pose and sound only.
- **Ranks and scaling** reuse `GateRank` and `MobScaling`: a lord or monster has a fixed rank (E to S), so its health, damage and XP use that rank's multiplier, and its level sits in that rank's band (§9). When continents arrive (§16g), each creature moves to its continent and rescales to that continent's band.
- **Three tiers of enemy:**
  1. **Monsters:** regular hostile mobs that spawn in their biomes, in camps and warrens, and inside gates whose world theme fits (§9).
  2. **Biome lords:** one boss per biome, living in a **lair** structure in that biome. Findable by exploring, posted as Association bounties (§16c) once the player's license rank matches.
  3. **Mythical beasts:** the hidden **3 to 5 mythical bosses per continent** (§16g, §16i). Always S-rank for their continent, hidden in deep places, and the hardest fights in the game.
- **Dungeon bosses and world bosses are separate (owner 2026-12-05).** *Dungeon bosses* (the Riftbound Sentinel and later ones) live only inside gates and dungeons and come back with every new gate. *Biome lords* and *mythical beasts* (the continent bosses) **never spawn in a gate**: they live in the overworld in their own worldgen structures (Mistfall Cave, the Chainpit, the Root Hollow...), are fixed to that place, and are found by exploring. They share the enemy attack framework and the arena seal/reset, but not the gate code (`GateDungeonArena.createGateBoss` never picks one, and a dungeon break never releases one).
- **Mob art overhaul (owner 2026-12-05, Claude's job).** The first framework mobs look wrong: their scale is off and their skins are flat 2D colour with no depth, on a stretched or shrunk human body. Every Project Zero mob needs its **own 3D model** built for its real anatomy (a hunched goblin with long arms and big ears, a hobgoblin with a heavy jaw and armour plates, the Sentinel as an armoured construct with crystal growths and a greatblade, the Scavenger as a lean four-limbed crawler), with layered parts (armour plates, horns, spikes, cloth, crystals) that stand off the body, and **shaded skins** (highlights, shadows, texture detail, at least 64x64 per part, more for bosses). No mob may be a scaled vanilla `HumanoidModel`. Scale follows the creature: goblins about 0.9-1.1 blocks tall, hobgoblins about 2.1, the Sentinel about 3.2. Still vanilla `ModelPart`s (no GeckoLib unless the owner allows it, §22g).
- **Everything is animated** (AGENTS.md §4b): every mob below ships with idle, walk, run, every attack, hurt, stagger and death poses, plus a blood type (§10).
- **Drops** follow §18: every creature gets its own monster parts for weapons and armor (§15 of the roadmap), and lords and beasts drop a unique trophy.

### 22b. Affinities: attributes that matter (**[Built]**: `affinity/`: `DamageTag`, `MobKind`, `AffinityProfile`, `AffinityRules`, `AffinityRegistry`, `AffinityService`, `AilmentService`, `WeaponOilItem`, `HuntersNotes`, `HuntersNotesScreen`, `/pz notes`)

Today only bosses have a kind, and only skill damage checks it (`combat/BossAffinity`, §10). The owner wants attributes to matter on regular mobs too. The plan:

1. **Every Project Zero mob gets an affinity**, not only bosses. Each mob JSON names a **kind** (gives default weaknesses) and may add its own `weak` and `resist` lists that override the kind.
2. **Two new elements** next to Physical, Sun, Storm, Hex and Soul: **Frost** (cold, chill, freeze) and **Blight** (poison, rot, spores). Ice and plant creatures need them.
3. **Physical splits into three damage types**, read from the weapon class that already exists (`WeaponClass`): **Slash** (swords, axes, sickles), **Pierce** (spears, rapiers, daggers, arrows) and **Blunt** (hammers, maces, gauntlets, shield bash). A Physical skill uses its weapon's type.
4. **New kinds** next to Undead, Beast, Construct, Abyssal, Aquatic and Infernal:

   | New kind | Weak to | Resists | Examples |
   |---|---|---|---|
   | Plant | Sun, Frost, Slash | Blight, Pierce, Storm | mutated plants, Rootwalkers, the Spore Mother |
   | Ooze | Blunt (only the core), its element's opposite | Slash, Pierce | slimes |
   | Draconic | set per dragon breed | Blight, Pierce | wyverns, dragons, the Root-Gnawer |
   | Spirit | Soul, Hex | Physical (all three types) | the Lantern Fox, mist wraiths |
   | Humanoid | nothing by default | nothing by default | goblins, orcs, Duskborn: each sets its own |

   Existing kinds gain damage types too: **Undead** weak to Blunt, **Construct** weak to Blunt and resists Slash, **Beast** weak to Pierce.
5. **Multipliers stay as built:** weak ×1.5, resist ×0.6 (`AffinityRules.WEAK`, `RESIST`). A creature may be marked **immune** (×0.25) to one thing only when the fight is built around it (the Goldhide Lion's skin against Slash and Pierce). Melee now checks damage type as well as skills checking element. Weak and resist stack additively and clamp between ×0.25 and ×2.0.

   `finalDamage = baseDamage * clamp(1 + Σ(bonus per matching weakness) − Σ(cut per matching resistance), 0.25, 2.0)`, with bonus 0.5 and cut 0.4 by default. Example: a frost greatsword (Blunt + Frost) on a Spore Mother (weak Frost, resists Pierce): 1 + 0.5 = ×1.5. A spear (Pierce) on the same boss: 1 − 0.4 = ×0.6.
6. **Element ailments** when an elemental hit lands (both ways: mobs inflict them on players too). Numbers in `AffinityRules`.

   | Element | Ailment | What it does |
   |---|---|---|
   | Sun | Burn | damage over time; stops a Hydra head regrowing |
   | Frost | Chill → Freeze | slows; enough Chill freezes for 1 s (a stagger on mobs) |
   | Storm | Shock | interrupts a cast or wind-up on small mobs; jumps to one nearby mob |
   | Hex | Curse | less healing and poise regen |
   | Soul | Drain | steals mana; spirits take the full hit |
   | Blight | Poison | stacking damage over time; plants and Duskborn shrug it off |

7. **Getting elements without being a mage:** weapon **oils and coatings** from the alchemist or herbalist (a few minutes of Sun, Frost or Blight on any melee weapon), elemental weapons forged from monster parts (§18), and accessories with a rolled element (§12).
8. **Learning a creature's affinity:** the existing [WEAK] and [RESIST] tags show on a hit. On top, the Association keeps **Hunter's Notes**, a bestiary in a System window: a creature's page fills in after the player kills a few of it, or at once if the Appraiser studies its parts for a fee. Nothing is drawn over the creature itself (no warning overlays).

### 22c. Sky Pillars: the Ape King, his cave, the bridges and the sect

This is the flagship and the first biome lord to build, because it ties together a lair, a sect, the bridges and a learnable skill.

**The Pillar Way (the bridges).** The rope bridges with physics are already planned (§15). In the Sky Pillars they become a network between pillar tops:
- **Rope plank bridges** between pillar tops 12 to 40 blocks apart: they sag and sway as §15 describes. **Chain bridges** (iron chains with stone planks) near the sect, sturdier and quieter. **Stone spans:** the natural arches we already generate (`SkyArchFeature`) plus carved ledge paths cut into the cliff faces. **Broken bridges:** a snapped rope hanging down a cliff (climbable), so some gaps must be jumped or found another way round.
- **Built as a structure, not a feature** (worldgen rule in AGENTS.md: features only see 3×3 chunks; a bridge between two pillars often crosses that), the same way the World Tree is a structure. First version: static block bridges drawn with a sag. Second version: swap the decks for the physics bridge entity once §15's bridge is built.
- **Life on the bridges:** Mist Macaques shake them, harpies (§15) dive at players crossing, wind gusts sway the high ones. Falling is the danger, so the sect's Falling Leaf skill (below) matters here.

**The Hanging Mist Sect** (inspired by the martial sects of cultivation novels; our own name and order). A monastery spread over five or six neighbouring pillar tops, joined by chain and rope bridges:
- **Places:** the **Thousand Steps**, a stair spiralling up the tallest pillar from the misty valley (the way in); the **Gate Pavilion** at its top; the **Main Hall** (sect master); the **training yard** pillar; the **scripture pavilion**; an **herb terrace**; and a **waterfall ledge** for meditation. Roofs in our own style: grey-green tile, pale calcite walls and pillar-stone foundations, not a copy of any real temple.
- **NPCs** (**[Built]**, `sect/`: `SectMemberEntity`, `SectRole`, `SectPostBlock`, `SectPostBlockEntity`, `SectSchedule`, `SectDialogue`, `SectShop`, `SectPillItem`, `/pz sect camp|rank|reset`): the **Gatekeeper**, the **Sect Master**, four **Elders** (Steps, Palm, Stillness, Staff), a **Senior Disciple**, **Outer Disciples**, an **Herbalist** (sells Clear Breath, Steady Root, Light Body pills via `TradeScreen` / `sect_herbs`), and the **Scripture Keeper**. Daily routine (dawn training, day chores, dusk meditation, night watch) and 12-block post leash.
- **Sect ranks** (**[Built]**, `SectRank`, `SectData`, `SectService`, `NpcAffinity`, `SyncSectPacket`, `ClientSectCache`, `StatusScreen` line, rank titles `sect_outer`..`sect_chosen`): Visitor → Outer Disciple → Inner Disciple → Core Disciple → Elder's Chosen (locked until Ape King). Standing + NPC affinity (§21b, warning then 1-day cold shoulder on hostile attempts) + daily chores.
- **Trials** (**[Built]**: `SectTrial`, `SectTrialService`, `MistWraithEntity`):
  1. **[Built]** *The Thousand Steps* (`thousand_steps`): `steps_foot` to Gatekeeper before dusk without fall damage -> Outer Disciple.
  2. *Water across the bridge:* carry full buckets across a swaying rope bridge without spilling (uses the bridge physics).
  3. **[Built]** *Sparring* (`sparring`): C-rank Senior Disciple duel in 8-block ring using `combat/enemy/` (`staff_jab`, jumpable `low_sweep`, `twin_strike` chain), non-lethal yield at 15% HP, player must stay above 30% HP -> Inner Disciple.
  4. *The stolen relics:* hunt Mist Macaques that robbed the sect and return the relics.
  5. **[Built]** *Stillness* (`stillness`): sit on `stillness_seat` dusk-to-dawn, parry/riposte C-rank `MistWraithEntity` without standing up or taking >50% HP -> Core Disciple. Also **[Built]** repeatable *The Elder's Lesson* (`elders_lesson`, 5 technique uses for standing).
  6. *The Ape King* (below).
- **Learnable skills (techniques)** (**[Built]** 6 of 7 + locked `mist_mirror` placeholder; `SkillSource.SECT` survives job rerolls, `SectSkillBehaviors`, `SectRules`, `data/projectzero/skills/`). Active ones use the normal skill slots and mana; numbers live in `SectRules`.

  | Rank | Skill | Elder | What it does |
  |---|---|---|---|
  | Outer | **Cloud Step** | Steps | Step once in mid-air off a puff of mist (a second jump). Short cooldown. |
  | Outer | **Falling Leaf** | Steps | Hold sneak in the air to drift down slowly; no fall damage while drifting. |
  | Inner | **Still Water Breath** | Stillness | Stand still and breathe: fast mana regen; a hit breaks it. |
  | Inner | **Iron Palm** | Palm | A bare-hand or gauntlet strike with heavy poise damage; links into the boxing chain (§10). |
  | Core | **Rooted Stance** | Palm | 5 s of no knockback and double poise, at walking speed. |
  | Core | **Ninefold Staff** | Staff | A polearm combo that ends with the staff lengthening for a long sweep. |
  | Elder's Chosen | **Mist Mirror** | Sect Master | Leave a mist double that draws aggro, then bursts into blinding fog. Learned only after the Ape King falls. |

**The Ape King: Houzhan, the Cloudstep Ape** (**[Built]**: `mobs/ape/`: `HouzhanEntity`, `MistDoubleEntity`, `MistMacaqueEntity`, `PillarstoneStaffItem`, `ApeRules`, `HouzhanRenderer`, `HouzhanPoses`, `MistMacaqueRenderer`, `MistMacaquePoses`, `MistDoubleRenderer`, `data/projectzero/enemy_attacks/houzhan/*`, `data/projectzero/affinities/houzhan.json`; biome lord, **B-rank**, kind Beast; weak to Hex and Blunt, resists Storm). Inspired by the Monkey King of Chinese myth (stone-born, a staff that changes length, cloud riding, copies of himself). Our version:
- **Look:** a tall, lean ape with long grey-white fur streaked moss-green, plates of banded pillar rock (stone, tuff, calcite bands like our pillars) grown into his shoulders and forearms, a plain **calcite stone circlet** (not gold), amber eyes, and valley mist trailing from his tail. His staff is **segmented pillar stone bound with vines** that slides longer and shorter. No gold armor, no red cape, no feather plumes: those belong to other versions.
- **Story:** born from the rock of the tallest pillar, he watched the sect train for centuries, learned their arts and stole their founding scripture. The sect cannot beat him. That is the hook for trial 6.
- **Lair: Mistfall Cave.** A cave hollowed halfway up the broadest pillar, behind a curtain of falling mist and water, reached only over the Pillar Way. Inside: a throne of stacked pillar stones, mist-plum trees (glowing fruit, a healing food), his troop of Mist Macaques, the scripture on a ledge, and murals of the sect's founding. The cave mouth seals with a mist wall when the fight starts (arena lock, like the Sentinel's rift seal).
- **Phase 1 (staff):** *Long Sweep* (not parryable, jump it); *Vaulting Drop* (plants the staff, vaults up and drops from above, parryable); *Reaching Thrust* (the staff lengthens to about 8 blocks, parryable, closes gaps); *Stone Plum Toss* (thrown hard fruit, can be shield-blocked).
- **Phase 2 (below 50%):** *Mist Doubles* (he splits into three; the two copies burst into blinding fog when hit; the real one's footsteps can be heard, no overlay); *Cloud Ride* (circles the cave on a mist cloud and dives); *Pillar Slam* (the staff grows huge and slams, not parryable, ground wave, big punish window after).
- **Signature moves (body & arena, §22i, [Built]):**
  - *Ledge Relay → Plunging Staff* (Phase 1: 3 wall hops; Phase 2: 4–5 hops; inside Mistfall Cave only — outside the cave he uses *Vaulting Drop* instead): he leaps between high cave-wall and pillar-side rock anchors, clinging briefly at each spot with heavy positional rock-grip sound, falling stone dust/debris, and a brief scuff decal (tracked by ear and dust, no marker or glow). On the last anchor he winds up overhead with a stone-grating tip glint, locks the player's spot at signal, and dives straight down in a non-parryable ground slam with a shockwave ring and a long floor-stuck punish window. Ranged or spell hits dealing enough poise while he clings knock him off the wall into a stagger.
  - *Staff Wheel* (Phase 1+): he plants the staff upright and swings his whole body one and a half turns around it feet-first like a wheel around an axle — first a jumpable, non-parryable low 360° kick sweep, then a parryable high kick on the way out before landing on the far side and pulling the staff free.
  - *Tip Perch* (Phase 2): he plants the staff, lengthens it straight up to ~8 blocks, and balances crouched on the tip tracking the player before striking down with either a parryable heel drop or tipping the lengthened staff over like a felled tree in a long non-parryable line (jump or sidestep). Striking the staff's foot with a blunt weapon or heavy attack shakes him off into a stagger.
- **Stretch phase (below 20%):** he bursts out of the cave mouth onto the Pillar Way and the fight finishes on the bridges and the neighbouring pillar top; he can cut a rope bridge. Build the bridge cut once the physics bridge exists; until then, static bridges carry the stretch phase in OPEN arena mode (§23a).
- **Fight staging (Mistfall Cave & arena spectacle, [Built]):** Mistfall Cave generates as a wide worldgen structure (~40 blocks across, 24 high) carved into a broad Sky Pillar behind a falling water-and-mist curtain, with banded leap pillars inside, a stacked pillar-stone throne on a rear dais, mist-plum trees, and a static Pillar Way bridge reaching a neighbouring pillar top. Houzhan begins seated motionless on his throne with his staff across his knees while Mist Macaques watch from the ledges. Crossing the cave threshold triggers a 2.5-second non-locking entrance beat (the player keeps full control and neither side can take damage): his amber eyes kindle, the macaques scatter screeching up the rock walls, he stands, rolls his shoulders, plants his staff, and his System-styled boss bar and title ("Houzhan, the Cloudstep Ape") enter as the cave mouth seals behind a mist wall. At 50% HP he leaps onto an arena pillar and slams his staff down with ~2 seconds of clear invulnerability: overhead stone bands crack and shower harmless falling rubble inside the cave, knee-height valley mist floods the floor, the cave darkens, and Mist Doubles open Phase 2. Pillar Slams leave shockwave dust rings and fading cracked-stone floor decals; wall leaps and drops kick up stone dust and audible impacts. At 20% HP he shatters the mist wall at the cave mouth and shifts the encounter out onto the Pillar Way and neighbouring pillar top under `BossArenaLockService` OPEN mode (centre, radius, leash and 10-second reset; physics bridge cut marked `TODO`). On defeat he staggers to one knee as his staff shrinks back to rest and drops, the floor mist sweeps out of the cave, and daylight returns through the mouth before his trophies and parts drop. On wipe or retreat, HP, phase, throne stance, floor cracks, mist, and macaques reset cleanly.
- **Drops:** the **Pillarstone Staff** (a polearm whose heavy attack lengthens it), the **Stone Circlet** (a unique accessory), the sect's **scripture**, an Awakening Shard and his own parts (Cloudstep fur, pillarstone plates).
- **The scripture choice (owner to decide):** returning it to the sect makes the player Elder's Chosen and teaches Mist Mirror. Keeping it could teach a wilder skill of the Ape King's own, but the sect turns cold. One path or both is an open question.
- **Mist Macaques** (monster, D-rank, Beast): small grey monkeys in troops on the pillars. They snatch one item from the hotbar (never armor or the held weapon) and flee across the bridges and cliffs; kill or corner one to get it back. They shake bridges when the player is on them.

### 22d. Biome lords

One lord per biome, each in its own lair. Ranks place them along the path: early lords near the lowest-tier towns, A-rank lords in the dangerous biomes. All names are working names and ours.

| Biome | Lord (inspired by) | Rank | Kind, weak / resists | Lair | Signature moves |
|---|---|---|---|---|---|
| Elderwood | **Dawnantler**, the elder stag (the stags of the Norse world tree) | D | Beast; weak Hex / resists Sun | a glade of elven ruins (`ElvenRuinFeature`) | antler charge, root-snare stomp, a call that wakes Rootwalkers |
| Cloud Forest | **Old Mossback**, the eldest Rootwalker | C | Plant; weak Sun, Slash / resists Storm, Pierce | a waterfall hollow under giant oaks | root eruption lines, boulder throw, waterfall-wall shove |
| Capwood | **The Spore Mother**, a mutated fungus | C | Plant; weak Sun, Frost / resists Blight, Pierce | a rotting cavern under a fallen mega mushroom | spore clouds (Poison), tendril grabs, buds that hatch Snapjaws |
| Baobab Savanna | **Goldhide**, the lion whose hide turns blades (the Nemean lion) | C | Beast; **immune** to Slash and Pierce, weak Blunt and Hex | a den inside a kopje (`KopjeFeature`) | pounce, mane-roar stagger, rolling maul. A blunt weapon or magic is the answer. |
| Tsingy Blade Forest | **Needlequeen**, a manticore | C | Beast; weak Blunt / resists Pierce | a slot canyon nest | spine volleys from the tail, wall-running between needles |
| Salt Mirror Flats | **Saltgaze**, a basilisk | C | Beast; weak Storm / resists Frost | a half-sunk salt temple | its gaze crusts the player in salt (slow, then stuck) while they look at it. Watch it in the mirror water instead. |
| Spirit Bamboo Sea | **Ninelamp**, the lantern fox (nine-tailed fox folklore) | B | Spirit; weak Soul, Hex / resists Physical | a fox shrine ringed by spirit lanterns | each tail is a spirit lantern: put out tails with Soul hits to shorten her moves, fox-fire volleys, illusion lanes |
| Sunken Ruins Marsh | **The Mire Hydra** (the Lernaean hydra) | B | Aquatic; weak Storm / resists Blight. A cut head regrows unless burned (Sun). | a drowned temple | multi-head bites, bog spit, regrowth. Each head has its own health. |
| Sky Pillars | **Houzhan, the Cloudstep Ape** (§22c) | B | Beast; weak Hex, Blunt / resists Storm | Mistfall Cave | §22c |
| Skyfall Isles | **Stormroc**, a giant thunderbird | B | Beast; weak Frost / resists Storm | a nest on the highest island | dive strikes, wing gusts that push players toward the edge, lightning feathers |
| Ice Cathedral | **The Rime Jarl**, a frost giant (Norse jötnar) | A | Humanoid; weak Sun, Blunt / resists Frost | a frozen hall under the greatest ice arch | ice-club combos, frozen ground (Freeze), calls Rime Husks |
| Shattered Sky Plateau | **Vyre, the Wyvern Matriarch** | A | Draconic; weak Frost / resists Blight, Pierce | a nest on the biggest floating slab | venom tail (Poison), grab-and-drop, her brood of young wyverns |
| Bloodmoon Steppe | **The Orc Warboss** (camp boss) and, deeper, Varghast (§22e) | B | Humanoid; weak Hex / resists Blunt | the largest orc war camp | war-cry buffs his orcs, cleaver chain, warg charge |

Biomes not listed (Geyser Basin, Mana Wastes, Karst Tower Bay, Crystal Tundra) hold the mythical beasts instead. Vanilla biomes get no lord.

**Lair rules (shared, [Built] core framework: `lairs/`: `LairRules`, `LairLord`, `LairHeartBlock`, `LairHeartBlockEntity`, `LairSealMarkerBlock`, `LairSavedData`, `LairEvents`, `/pz lair test <lord>`):**
- A lair is a worldgen structure, one per region of its biome (spacing about 64 chunks), with a guarded approach, the arena and a lore mural that hints at the lord's story.
- The arena seals when the lord takes aggro, and the lord **resets** (full health, phase 1) if every player in it dies or leaves, like the Sentinel.
- After a kill the lord comes back after 3 in-game days for other hunters. **First kill per player** gives the unique trophy (weapon, accessory or skill) and a [System] notice; later kills give parts, crystals and shards.
- The lair shows on the world map once discovered (§11), and the Association posts the lord as a bounty when the player's license rank reaches the lord's rank.

### 22e. Mythical beasts (the first continent's five)

The hardest fights, hidden as §16g says. Each is S-rank for its continent, has three phases, and drops a mythical trophy and a piece of the continent's **seal**.

1. **Varghast, the Unchained Wolf** (inspired by Fenrir). **Bloodmoon Steppe**, the **Chainpit**: a crater ringed by giant broken chains anchored into the bones of something huge (`BoneRemainsFeature`). A colossal wolf, corrupted by an old dungeon break: black-red fur with thornwood spikes growing through it, chain cuffs still on its legs, one eye burning moon-white. Kind Abyssal; weak Sun / resists Hex. **Phase 1:** chained to three anchors, so its reach is limited and players can learn its bites and swipes from outside the chain's reach. **Phase 2:** a chain snaps and it charges across the pit. **Phase 3:** free; it howls the sky blood-red, and its packs of Bloodmoon Wargs join.
2. **Trimaw, Warden of the Scalding Gate** (inspired by Cerberus). **Geyser Basin**, a steaming vent cavern below the biggest hot spring, where the heat comes from something below. A three-headed hound with sinter-white crust over rust-orange hide (the basin's colours). Each head has **its own element, health and weakness**: the Flame head (Sun, weak to Frost), the Steam head (Storm, weak to Blight), the Sulfur head (Blight, weak to Sun). Killing a head silences its attacks and enrages the body. Kind Infernal. This is the fight that teaches affinities.
   - **[Built 2026-12-22]** `mobs/trimaw/`, `client/mob/Trimaw*`, `worldgen/ScaldingGate*` (`/locate structure projectzero:scalding_gate`). Boss health is the sum of the three heads (a third each, own boss bar); damage never spills from one head to the next. Hits: ×1.75 with the feared element, ×0.3 with its own, the crusted body passes on ×0.45, and an elemental hit anywhere reaches the head that fears it. The System says each lesson once per fight.
   - **Attacks:** a bite per head, the one-two-three snap (needs all three), flame breath that sweeps right to left (roll through it), geysers marked under each player, sulfur clouds, paw slam (jump it), tail club behind, pounce. One head dead: vent burst and a second slam. Two dead: the blind charge, which costs it poise if you lure it into the wall. A biting head stays on the ground through its recovery: that is the opening.
   - **The Scalding Gate:** a drained spring ringed in white, yellow, orange and rust, a ramp down its throat (walkable without jumping), a blackstone gate with three lights, and a cavern 90 across and 29 high. It spawns no other monsters. Drops the Threefold Collar. No seal piece or separate trophy yet (nor for Varghast).
3. **Nithrak, the Root-Gnawer** (inspired by Nidhogg, the serpent at the world tree's roots). **Mana Wastes**, the **Root Hollow** under the Dead World Tree (fills the planned hollow heart chamber, §15). A wingless wyrm whose scales have turned to basalt and amethyst like the dead tree it chewed to death. The Duskborn (§22f) worship it. Kind Draconic; weak Storm, Blunt / resists Hex, Soul. It burrows through the roots and erupts under players.
   - **[Built 2026-12-22]** `mobs/nithrak/`, `client/mob/Nithrak*`, model from `tools/mobs/nithrak.py`, `worldgen/RootHollowPiece` (under `/locate structure projectzero:dead_world_tree`). The head swims through solid rock and the 24-link body follows the exact path it took. Blows on the armoured body count for less than blows on the head.
   - **The lesson: make it bite the wrong root.** Six great roots of polished basalt stand in the hollow. If its lunge ends in one, its tusks stick for five and a half seconds and the head takes ×1.7. The System explains this the first time it happens in a fight.
   - **Attacks:** eruption (the floor shakes where it follows you, then stops: move), lunge, breach (leaps out and falls full length), crushing coil, shard spit. Phase 2 (two thirds): it winds round the hanging taproot and gnaws the roof down on marked spots. Phase 3 (one third): a chain of eruptions, one after another. It dies tail first, crumbling to stone.
   - **The Root Hollow:** a burrow with soul lanterns curling down under the roots (walkable without jumping), a round hollow 88 across, amethyst beds, the gnawed taproot hanging over the middle. Drops Stonebound Scales. No seal piece yet.
4. **The Coil Beneath the Bay** (inspired by the Norse world serpent). **Karst Tower Bay**: a sea serpent whose body loops through the sea caves of the karst towers. The fight is on the tower tops and in the caves as it surfaces. Kind Aquatic; weak Storm / resists Sun. Its loops can crush a tower's sea cave shut.
5. **Glasswing, the Crystal Dragon.** **Crystal Tundra**, a frozen crystal cavern. Our own dragon: wings of **overlapping mana-crystal fins** instead of membranes (so it does not copy the pale crystal-membrane dragon in the learning set, §21e), a long low body, breath of crystal shards. Kind Draconic; weak Blunt (it shatters) / resists Pierce, Frost. It is the first dragon a Monarch can **raise** (§13).
   - **[Built 2026-12-22]** `mobs/glasswing/`, `client/mob/Glasswing*`, model from `tools/mobs/glasswing.py`, `worldgen/GlassHollow*` (`/locate structure projectzero:glass_hollow`). 13 tall, 39 across. It fights on foot (bite, wing slash, tail sweep, a breath of shards that crystal stops) and from the air (dive, shard rain; from phase 2 a strafing run along a line drawn on the ice; from phase 3 the **White Glare**, which hits everyone it can see). Each wing breaks after 11% of its health in damage, faster to blunt weapons; a broken wing grounds and dazes it, longest when it is shot out of the air, and grows back in 35 seconds. The **Glass Hollow**: a crown of leaning crystal round a hole in the snow, an ice stair down, and a vault with seven crystal pillars for cover. Not built: raising it (§13).

Later continents and the hidden realms get their own dragons, each with a different silhouette and wing material (§21e): an ember drake in the Under Reach (§16h), a storm dragon of the Upper Reach, and so on.

### 22f. Monsters (non-boss)

Packs use roles (§21c): a leader that calls or buffs, flankers, a shield bearer. Ranks below are where each family usually appears; bigger and rarer variants sit one rank higher.

| Family | Ranks | Where | Kind, weak / resists | Roles and behaviour |
|---|---|---|---|---|
| **Goblins** | E-D | warrens in caves under the Baobab Savanna and Tsingy, E-D gates | Humanoid; weak Blunt / none | Cutter (knife rush), Slinger (stones), Hexer (curses), Totem-bearer (buffs nearby goblins until the totem is smashed). They steal from chests in camps and flee when their leader dies. |
| **Hobgoblins** | C | fortified warrens, C gates | Humanoid; weak Blunt / resists Slash | disciplined soldiers: a **shield wall** that blocks from the front (flank it or break it with a hammer's guard-break), spear line, Hobgoblin Captain with a horn |
| **Orcs** | B | war camps in the Bloodmoon Steppe, B gates | Humanoid; weak Hex / resists Blunt | Brute (unparryable shoulder charge), Ravager (stronger at low health), Bonecaller (shaman, raises bone shields), Warg Rider; the Warboss leads the biggest camp (§22d) |
| **Duskborn** (our dark elves) | A | under the Mana Wastes and around the Dead World Tree, A gates | Humanoid; weak Sun / resists Hex, Blight | elves of the dead World Tree, turned when it died. Ash-grey skin, amber eyes, armor of petrified bark and amethyst. Dusk Blade (vanishes and reappears behind you, leaving a shadow), Dusk Archer, Hexweaver, Dusk Warden. They avoid bright light, so lanterns and Sun skills matter. |
| **Slimes** (ours: each has a visible **core**) | E-B | by biome | Ooze; Blunt only hurts when it hits the core / Slash and Pierce split it | **Mana Slime** (Mana Wastes, Crystal Grotto; splits on Physical, Storm pops it), **Brine Slime** (Salt Flats; resists Frost, leaves slippery salt), **Sulfur Slime** (Geyser Basin; bursts when burned), **Bog Slime** (Marsh; sticky, slows), **Rime Slime** (Ice Cathedral; weak Sun) |
| **Mutated plants** | D-B | Capwood, Cloud Forest, Bloodmoon Steppe, around dungeon breaks | Plant; weak Sun, Frost / resists Blight | **Snapjaw** (looks like a bush, bites when you pass), **Spitbloom** (a turret flower spitting poison seeds), **Thornwalker** (a thornwood that pulls up its roots and walks), **Rift-vine** (grows out of corrupted ground near breaks, §9) |
| **Rootwalkers** (our tree giants) | C-B | Cloud Forest, Elderwood | Plant; weak Sun, Slash / resists Pierce, Storm | stand still as trees. They wake when someone cuts trees nearby or at night, and fight slowly and hard. Elves treat them as guardians. |
| **Gate beasts** (roster round 1) **[Built]** | E-D | gates by theme; Mana Wastes, Crystal Tundra, Elderwood, Capwood, Cloud Forest, Bloodmoon Steppe, Baobab Savanna, Sunken Marsh | Beast | **Crystal Gnawer** (E; dog-sized rodent with amethyst incisors, swarms of 5-8, chews crystal clusters to heal, the swarm scatters after two die), **Lantern Crawler** (E; armored centipede, the lit lead segments shrug off frontal hits, flanks and tail take extra damage, climbs walls and drops on you), **Silkfang Brood** (D; pale spiders that hang on threads and drop when you pass), **Loom Matron** (D mini-boss; web-snare nets, fang strike, rearing leg sweep, spins silk nests that hatch brood until they are burned or torn down), **Tusked Rampager** (D; cart-sized moss-backed boar with a rift crack, telegraphed straight-line charge, dazed after ramming a wall), **Gravemoth** (D; dust cloud blinds while you stand in it, drawn to lamps and to hunters holding a light) |
| **Scalekin, Vowless Knights, round 2 undead** (roster round 2) **[Built]** | C | Sunken Marsh (Scalekin), Ice Cathedral (Rime Husk), Salt Flats (Salt-walker); gates by theme | Humanoid / Undead | **Scalekin Warrior** (squat swamp lizard, stone club; braces behind a salt shell that turns frontal non-Blunt hits, a Blunt blow cracks it and staggers it), **Scalekin Spitter** (hangs back and spits stinging brine for Slowness and Weakness, tail lash up close), **Scalekin Brood-priest** (lays eggs mid-fight that hatch small young warriors unless smashed; its eggs die with it), **Vowless Sworn / Lancer / Banneret** (empty plate held together by a cold blue flame that Sun and Blunt burn out; salute before the first blow, fight one champion at a time while the rest hold a line, a struck knight joins in; the Lancer runs a straight couched charge, the Banneret rallies the line with Resistance and Strength), **Rime Husk** (freezing claws and frost breath; fire or Sun thaws its shell for no armor; regrows in the cold; shatters in an ice burst when it dies), **Salt-walker** (a salt crust soaks hits, Blunt cracks it twice as fast, water and rain dissolve it; bare it is fast but takes 1.5x; its blows leave a salt thirst). |
| **Wyverns** | A | Shattered Sky Plateau, Skyfall Isles | Draconic; weak Frost / resists Blight | dive, grab and drop, venom tail. Young ones in packs around the Matriarch. |
| **Our own others** | various | — | — | **Mist Macaques** (§22c), **harpies** and **fairies** (§15), **Bloodmoon Wargs** (Beast, the wolf packs of the steppe), **Rime Husks** (Undead frozen dead, Ice Cathedral and Frozen Tomb gates), **Salt-walkers** (Undead crusted in salt, Salt Flats), **mist wraiths** (Spirit, Sky Pillars at night), and the gate originals **Rift Scavenger** and **Riftbound Sentinel** (gate prompt). |

**In the gates [Built for E-C, roster round 1]:** each dungeon world theme (§9) draws from the families that fit it: Fungal Hollow from mutated plants and Bog Slimes, Frozen Tomb from Rime Husks and Rime Slimes, Crystal Grotto from Mana Slimes, Bone Ossuary from goblins and undead, Ember Depths from Sulfur Slimes and orcs, Mossy Crypt from Rootwalkers and Snapjaws. The vanilla stand-ins leave as our mobs arrive (§18). Built (`GateDungeonArena.mobsFor(rank, world)`): E-C pools have no vanilla mobs left (round 2: Frozen Tomb has Rime Husks, Bone Ossuary Vowless Knights and Salt-walkers, Fungal Hollow and Ember Depths a Scalekin band, Sunken Ruins Salt-walkers, and C gates Scalekin and Vowless Sworn; A gates' Stray is now the Rime Husk); Crystal Grotto adds Mana Slimes, Gnawers and Crawlers; Sunken Ruins Brine Slimes and Crawlers; Fungal Hollow plants, Bog Slimes and Gravemoths; Ember Depths Sulfur Slimes, orcs and Rampagers; Bone Ossuary and Mossy Crypt Silkfang lairs with a Loom Matron at D-C; Sculk Abyss Crawlers and Gravemoths. A/S pools are unchanged until round 4.

### 22g. Build order and which prompt each becomes

Big builds go to Codex or Gemini as prompts; Claude draws the art and animations at the `TODO(claude-art)` markers and checks the work. Nothing here is a prompt yet.

1. **Enemy attack framework, Riftbound Sentinel, Rift Scavenger:** built from `gemini-first-boss.md` (on `main` 2026-12-05). Everything else needs it.
2. **Affinity 2.0** (§22b, code only, Codex): mob kinds from JSON, Frost and Blight, Slash/Pierce/Blunt from `WeaponClass`, ailments, the formula and `AffinityRules`, Hunter's Notes data. Can run in parallel with step 1.
3. **Goblins and hobgoblins** (Gemini, code only, prompt `gemini-goblins-hobgoblins.md`): the first pack-role monsters, plus ranged attacks, attack tokens and knockback in the framework; warrens later.
4. **Pillar Way and the sect's buildings, Mistfall Cave** (Claude, worldgen structures): static bridges first.
5. **Hanging Mist Sect NPCs, ranks, trials and techniques** (Gemini): uses `npc/dialogue/`.
6. **Houzhan, the Cloudstep Ape** (Gemini, code) + **Mist Macaques**.
7. **Rope bridge physics** (§15, Codex): then upgrade the Pillar Way decks and add the Ape King's bridge phase.
8. Then in rounds: slimes and mutated plants; Rootwalkers and Old Mossback; orcs, wargs and the Warboss; the other lords; Duskborn and the Root-Gnawer; wyverns and the Matriarch; the remaining mythical beasts.

**Open questions for the owner:**
- Is the Sky Pillars biome right for the Ape King (the Shattered Sky Plateau is the other choice)? This plan says Sky Pillars, and gives the plateau to the Wyvern Matriarch.
- Names: are the working names good (Houzhan, Hanging Mist Sect, Varghast, Trimaw, Nithrak, Glasswing, Duskborn, Rootwalkers)?
- The scripture: return it, keep it, or let the player choose?
- Add Frost and Blight as new elements, and split Physical into Slash, Pierce and Blunt?
- Huge creatures (dragons, the serpent, Varghast) are hard to animate well on plain vanilla model parts. GeckoLib would help but is a new dependency (§10 asks the owner first). Try without it first, or allow it for the big ones?

### 22i. Owner additions (2026-12-05): NPC life, faction standing, grandmaster paths, boss movesets

**[Planned]**, all of it.

- **Staffs and brooms** (**[Built]** 2026-12-07: `training_staff`, `iron_shod_staff`, `broom` in `#projectzero:weapon_class/staff` with the Pillarstone Staff; 3D models from `tools/textures/monk_staffs.py`; sect NPCs carry them by role and task). Monks should not hold tridents. Add a **staff** weapon family (wooden training staff, iron-shod staff, the Pillarstone Staff from Houzhan) in the polearm class, and a **broom** as a sect chore tool and a weak improvised weapon. Sect NPCs carry staffs and brooms instead of tridents.
- **NPCs live by the clock, not by anchor posts** (**[Built] for the sect** 2026-12-07: `SectSchedule` / `SectPlaces`; **[Built] for towns** 2026-12-11: shared `npc/schedule/` system with `ScheduleRules`, `ScheduleBlock`, `NpcActivity`, `NpcPlaces` saved on NPC & `TownSavedData`, `NpcSchedule`, `ScheduledNpc`, `NpcScheduleGoal`, `/pz npc schedule <entity>`; Frontier Town civilian jobs `FARMER`/`WELL_KEEPER`/`CARTER`/`SMITH_HELPER`/`SHOPKEEP`/`TAVERNKEEP` with house beds & workplaces; Frontier Tavern building with bar/tables/hearth/upstairs rooms, Tavernkeep `TradeScreen` food & drink shop `tavern_menu.json`, and live-world-state `TavernGossipService`; Association day-staff hours + off-duty tavern leisure + Night Clerk for registration/bounty hand-in only; Ysolde Varn schedule with porch by day, dawn yard drills in Act III, tavern 1 evening in 3, bed at night). Every NPC gets a **home** (their quarters), a **workplace** and **leisure places**, and moves between them by time of day without leashes. Other factions (elves, dwarves) remain planned.
- **[Built] Faction standing** (`standing/`, `data/projectzero/factions/*.json`, `PROTOCOL_VERSION` 48; wraps `NpcAffinity` so old saves load cleanly). Standing (favorability) is kept per **faction** (`hanging_mist`, `association`, `frontier_towns`, plus placeholder `elves` and `dwarves`), not only per NPC. Quests/bounties, story steps, chores, gifts, trades and helping in fights raise it; attacking members, stealing from faction containers, or failing trials lowers it. Seven bands (**Hostile, Wary, Neutral, Friendly, Honored, Revered, Exalted**) drive System band-crossing notices, faction shop buy/sell price scaling, `StandingRequirement` gates on higher bounties/lessons/offers, a System-styled **STANDING** page in `StatusScreen` (`TODO(claude-art)` for icons), `StandingRules.GRANDMASTER_BAND = EXALTED` hook, and `/pz standing <faction> get|set|add`.
- **Grandmaster paths (very hard on purpose)** (**[Built] for the sect** 2026-12-11: extensible `grandmaster/` data-driven `GrandmasterPath` / `GrandmasterPathRegistry` with `hanging_mist` implemented plus data hooks for `elves` Spirit Affinity and `dwarves`; `PROTOCOL_VERSION` 50; requires Exalted `hanging_mist` standing, all sect trials, Houzhan defeat, and one path per character with full stat reset + 14-day cooldown on switch; 4 steps with 3-day `STEP_COOLDOWN_DAYS`: *The Hundred Mornings*, *The Unfallen Step* Pillar Way crossing vs Mist Macaques, *The Master's Question* 3-question test `mist_questions.json`, and *The Duel* 3-bar non-lethal 15% yield Sect Master fight using all 7 sect techniques with no consumables/mounts/summons; unlocks 6th stat **Martial Sum** growing slowly with unarmed/staff hits, parries & poise breaks under daily cap, shown on `StatusScreen` only for holders `TODO(claude-art)`, title `mist_grandmaster` "Grandmaster of the Hanging Mist", `/pz grandmaster status|start|step|stat`). At the top of a faction's standing and after its hardest quest line, a player can earn that faction's **grandmaster status** and a **unique stat** no job gives:
  - Hanging Mist monks: **Martial Sum** (a stat that boosts unarmed and staff damage, poise damage and sect technique strength).
  - Elves: **Spirit Affinity** (stronger Soul and nature magic, spirits and Rootwalkers treat you as kin). **[Built 2026-12-31]**, §52e.
  - Dwarves: **Anvil Heart** (heavy weapons and endurance). Both **[Built 2026-12-31]**, §52e. Other races later.
  It must be **very hard**: maximum standing, every trial of that faction, a unique final trial (for the monks, beating the Sect Master in a duel after Houzhan), long cooldowns between steps, and only **one** grandmaster path per character (or a costly switch). The stat grows slowly with use and has no shortcut item.
- **Every boss has its own moveset that uses its body and its arena.** No boss is just a big mob with a sword. Example for Houzhan: he **leaps from wall to wall** around Mistfall Cave several times in a row (the player tracks him by sound and the rock dust where he lands) and ends with a **plunging staff slam** from the last wall; he also plants his staff and spins around it, and balances on the staff's tip to strike down. Inspiration may come from Souls games and action games with a monkey king (the owner named one), but **only the feel**: no move, name, animation or design is copied, and each move is described here in our own terms before it is built.

### 22h. Short summary

- **Biome bosses with lairs:** every biome of ours gets a lord in its own lair. The first and flagship is **Houzhan, the Cloudstep Ape** (our Monkey King) in **Mistfall Cave** in the Sky Pillars.
- **Bridges:** the **Pillar Way** links the pillar tops with rope, chain and stone bridges; it becomes the swaying physics bridge once that is built.
- **Monk sect:** the **Hanging Mist Sect** lives on the pillars. Its NPCs teach **seven learnable skills** (Cloud Step, Falling Leaf, Iron Palm and more) as you rise through its ranks by trials, the last one after beating the Ape King.
- **Mythical beasts:** our versions of **Fenrir** (Varghast), **Cerberus** (Trimaw), **Nidhogg** (Nithrak), the **world serpent**, and a **crystal dragon** (Glasswing). Wyverns are monsters with a Matriarch boss.
- **Monsters:** goblins, hobgoblins, orcs, our dark elves (**Duskborn**), slimes with cores, mutated plants, tree giants (**Rootwalkers**), wyverns and our own extras.
- **Attributes matter:** every mob gets a kind, two new elements (**Frost**, **Blight**), weapon damage types (**Slash, Pierce, Blunt**) and ailments, so the right weapon or element makes a hard fight fair.
- **Next step:** the enemy attack framework (Sentinel prompt) first, then Affinity 2.0 and the Ape King's pillars.

## 23. Owner additions (2026-12-07): open arenas, gate spawning, melee overhaul, guilds, creature detail, wyverns

**[Planned]**, all of it. The owner also added a large new learning set (graphics, physics, leaves, scale, animations, weapons, interactions). As in §21e, it is inspiration only: we take the feel and the quality bar, never a model, texture, name or move.

### 23a. Open boss arenas (**[Built]**: `BossArenaLockService.OpenArena` + `LairHeartBlockEntity` open mode)

- A boss fight does not need walls. Biome lords and mythical beasts (§22) may fight in **open arenas**: a meadow, a pillar top, a frozen lake, a crater. The Sentinel's tunnel seal stays for gate dungeons.
- **How an open arena works:** the lair structure marks a centre and a radius (30 to 60 blocks by boss). When the boss takes aggro, the fight is "on" for every player inside the radius. A boss never chases past the edge: if all players leave the radius, die or stay outside for 10 s, the boss walks back to its centre and **resets** (full health, phase 1), like the Sentinel. No dome, no wall and no warning overlay. The edge is shown by the place itself (cliff edges, a stone ring, torn ground).
- The boss uses the open ground: Houzhan leaps between the pillar tops and bridges, Stormroc's gusts push players toward the cliff, Varghast's chains limit its reach in its pit.
- Code: extend `BossArenaLockService` with an `OPEN` mode (radius + leash + reset) next to today's sealed mode; the lair heart picks the mode.

### 23b. Gate spawning while travelling (**[Built]** 2026-12-13 in `GateRules`, `GateService`, `GateTravelTracker`, `GateCommands`; compiled & dedicated-server boot verified, in-game check pending)

- **[Built] On by default:** `projectzero:gateSpawning` defaults to `true` on new worlds (existing worlds keep their saved value).
- **[Built] Per player and by travel:** each online overworld player rolls once per minute (`GateTravelTracker` counts chunks newly entered in the current session): `10%` base + `2%` per `16` new chunks entered that minute, capped at `30%`, spawning 20–44 blocks away with existing `fitLandPortal` / sea-gate checks.
- **[Built] Cap and spacing:** max `3` open gates within `256` blocks of the player, and no new gate within `96` blocks of another open gate (counts normal, sea, ancient — including loaded unlinked worldgen ancient gates — and active red gates).
- **[Built] Gates close on their own:** an unentered E or D gate closes quietly after `3` in-game days (`72,000` ticks of gate age, slowed by red-gate time dilation; gates someone has entered never close by this rule; higher ranks keep aging into dungeon breaks).
- **[Built] Rank by danger & town protection:** `bloodmoon_steppe`, `mana_wastes`, `ice_cathedral`, and `shattered_plateau` shift the rank roll up `+1` step (E→D..A→S, S stays S); inside a Tier 1 town's planned radius + `64` blocks shifts down `-1` step. Gates never spawn on a town lot, road, footpath, bridge, wall, or square. Continent level-band shift (§16g) marked `TODO(continents)`.
- **[Built] Knobs & command:** all numbers live in `GateRules`, and `/pz gate rates` (op) prints the player's current chance, new chunks this minute, nearby open gates, active shift, and shifted rank/size odds. Size odds (`55/33/12`), 10% ancient share, sealed-zone B/A/S rolls, and B+ red gate rolls remain unchanged.

### 23c. Melee and PvP overhaul: whole-body, weapon-true, Souls-style (**[Built — backend systems 2026-12-13]**; whole-body poses **[Planned]** for Claude)

The player side has weighty wind-ups, parry, poise, weapon classes and armor weight (§10, §12b). Part 1 (`PROTOCOL_VERSION` 54, §26a) replaced vanilla `Player#attack` with shape-based server-decided melee (`combat/hit/`, `combat/MeleeDamage`, `combat/moves/`, `combat/stamina/`, `combat/dodge/`, `combat/pvp/`), while full-body per-move poses remain `[Planned]` for Claude (`TODO(claude-art)`).

- **Whole-body motion:** every swing starts from the legs and hips. Feet plant or step, hips turn, shoulders follow, and the arms come last. Heavy swings lean the torso into the strike and recover with a step. Light weapons are wrist and elbow; heavy weapons are the whole body. This applies in first and third person (AGENTS.md §4b).
- **Weapons follow real rules:**
  - **Mass and momentum:** heavier weapons take longer to start, carry through the target, and take longer to stop. A missed heavy swing over-rotates (a longer recovery). A light weapon can change direction mid-combo; a heavy one cannot.
  - **Reach and spacing:** spears and polearms win at range and lose inside it. Daggers win when close. Each class has a sweet spot where it hits hardest, and the weapon's tip or edge must be the part that lands.
  - **Edge, point and flat:** a slash needs the edge moving into the target, a thrust needs the point, a blunt weapon hits with its head. These map to Slash/Pierce/Blunt (§22b).
  - **Two hands vs one hand:** two-handed weapons can't hold a shield and get the most poise damage. One-handed weapons can parry faster.
  - **Armor matters:** blunt beats heavy armor, slash is weak against plate, pierce finds gaps (§12b armor weight).
- **Giant swords (owner reference: the way an anti-magic knight swings a huge blade in a manga, and a greatsword fighter in an action RPG).** We take the *feel* only, never a character, outfit or move name. The blade is heavier than the body that swings it: it rests on the shoulder or drags behind, swings are wide arcs that pull the wielder's whole body round with them (a full spin on the third hit), the wielder plants a foot and uses the sword's weight to stop, and a charged overhead brings the blade down from behind the back into a ground crater (§21e ground slam). Between swings the sword can be used as a shield (a flat-blade block that is slow to raise but stops almost anything).
- **Souls-style rules for everyone:** wind-up, active frames and recovery on every attack, poise and stagger, parry and riposte, no attack spam (cooldown and recovery are the cost), and back attacks and fall attacks get bonus damage. Hit-stun is short so a combo can't lock a player forever.
- **PvP specifics:** players parry and riposte each other with the same windows as against mobs. A player's poise breaks into a stagger like a mob's. Vanilla's 0.5 s invulnerability after a hit is replaced by per-attack hit rules (each swing hits each target once). Duels can be requested (a [System] duel window, arenas in cities, §16d), and open-world PvP is a server option.
- **Owner approved 2026-12-13 (see §26a):** Souls fighting usually has a **stamina bar** and a **dodge roll with i-frames**. Both are still on hold (§10). This overhaul is the natural place to add them.
- Code: player-side work lands in `combat/` (`WeaponClassRules`, `MeleeAttackEvents`, `ParryService`, `PoiseService`) and the poses in `client/anim` (`PlayerPoses`). The enemy side already uses `combat/enemy/`.

### 23d. Guilds **[Built]** (inspired by the hunter guilds of Solo Leveling; our own names and rules; built 2026-12-11 in `guilds/`, `PROTOCOL_VERSION` 49)

- **Founding:** a player of C rank or higher with `Friendly` standing with the Hunter's Association founds a guild at the Association receptionist (`FoundGuildScreen` or `/pz guild create <tag> <name>`) for a Marks fee (`GuildRules.FOUNDING_FEE = 2000` Marks — **placeholder awaiting the owner's number**; charter `500` and extra chest `100` are also placeholders). Picks a server-wide unique name (3–24 chars), a 2–4 letter `[TAG]` shown before member names in chat, tab list, and nameplates, and an emblem taken from a held banner (stored as banner pattern/stack data).
- **Members and ranks:** `Guild Master`, `Vice-Master`, `Officer`, `Member`, and `Recruit`, with per-rank permissions (`invite`, `kick`, `promote`, `use_bank`, `withdraw_bank`, `claim_gates`) editable live by the master (in the `GUILD` UI or `/pz guild perm`). One guild per player; leaving, kicking, disbanding, and passing mastership supported.
- **Guild hall, chest, bank & perks:** a **Guild Hall Charter** (`projectzero:guild_hall_charter`, bought from the receptionist) marks a chunk-sized claim via isolated `GuildHallClaims` (rejecting Frontier Towns, Association sites, and other guild claims; cleanly separated so it can move to §16e land plots later) and grants a **Guild Chest** (`projectzero:guild_chest`, shared permission-checked 3–6 row vault). Guild Marks bank with deposit/withdraw. Guild level grows from gate clears, floor bosses, and Association bounties; data-driven perks in `data/projectzero/guild_perks.json` (+2% XP, +5% bounty Marks, extra vault rows, automatic Guild Hall Waypoint Stone at level 5).
- **Gate claims & chat:** Officers+ claim a nearby gate (`/pz guild claim`, Shift+right-click gate, or `GUILD` page); claimed gates show on members' minimap and world map for 2 in-game days, and other guilds see `"Claimed by [TAG]"` (social only, no hard lock). Guild chat via `/g <message>` and toggleable prefix mode (`/pz guild chat`, `!` escapes to global).
- **Rankings & UI:** the Ranking Board (`RankingScreen`) has a **GUILDS** tab sorting top guilds by clears, highest gate rank cleared, and guild level. `StatusScreen` includes a System-style **GUILD** page (members, editable rank permissions, bank, level/XP, perks, claims, banner emblem frame `TODO(claude-art)`). Commands: `/pz guild create|invite|accept|decline|kick|promote|perm|bank|leave|disband|claim|chat|info` and `/pz guild admin ...` (op).
- **NPC guilds as data (`data/projectzero/npc_guilds/*.json`):** name, tag, master NPC, home city, rank, temperament (`honest`, `ruthless`, `rogue`). Ships 3: **The Lantern Wardens** (`[LW]`, honest, B rank), **Ironvow Company** (`[IV]`, ruthless, A rank), and **The Ashen Hand** (`[AH]`, rogue, C rank). Their members appear in Association lounges (`NpcGuildMemberEntity`) wearing guild tags and using the dialogue system. Physical NPC guild halls and single-player NPC guild management remain planned alongside cities (§16b).

### 23e. Creature detail: more parts, more motion, air physics

- "More faces" means **more geometry**: a mob model built from many small parts (a skull with brow ridges, jaw, teeth and horns; scales and plates as raised parts; separate fingers and claws; wing bones with membrane panels between them), not a few big boxes. Still blocky and pixel-textured in our style (§17), but rich enough that a creature reads well up close.
- **Secondary motion:** tails, necks, wing membranes, manes, ears and fins follow the body with a lag (a simple spring chain per part), so turning, landing and stopping make them swing and settle.
- **Air physics for flyers:** wing beats push air (dust, leaves and water ripples below, §13), flyers bank into turns, flare their wings to land, fold them to dive, and glide on held wings. The membranes ripple in wind and in fast flight.
- **Flight standard (Russell, 2026-12-19):** every dragon, wyvern and drake, and any we add, flies by the shared rules in `mobs/flight/` (`FlightFeel`, `WindField`, `AeroState`, `Downdraft`). Turns ease in and out and feel mushy when slow; the path carries momentum through turns and pull-outs; banked turns cost speed; wind drifts and bumps the flyer, more at height and in storms. Braking (S or Shift) while upside down, on a knife edge or in a steep dive first half-rolls the body onto its belly the short way round and pulls out to the horizon, wings spread, then flares. The model reads the air: the beat winds up and down with effort and runs faster when working hard, wings sweep back in a dive and cup forward to brake, the rising wing of a roll pushes harder, tips bend in a hard pull, the tail rudders against turns and drops as a brake, legs reach down to land. Riders hop up the flank onto the saddle and hop down off it.
- The owner pointed to a dragon mod they like for this level of detail and air feel. We aim for that quality bar with our own creatures and code.
- This merges with the mob art overhaul (roadmap 39). It is on hold until the owner finishes uploading the learning set.

### 23f. Wyverns: real anatomy, taming, riding and gear

- **[Built, art pass 2026-12-07] Model:** `client/mob/YoungWyvernModel`, generated with its texture by `tools/mobs/wyvern.py` (77 parts: three-part neck, layered skull with brow ridges, teeth, jaw, three-segment swept horns and frills, back and tail plates, four-finger wings with ragged oxblood membranes, digitigrade legs with talons, six-segment tail with a forked venom barb). Charcoal scales with a blue-green sheen, bronze belly, ivory claws and horns, glowing ember eyes (`young_wyvern_eyes.png`). On the ground the wings fold into front legs that walk on the thumb claws; in the air they open and beat shoulder-first with a membrane ripple; the tail and neck swing after turns (spring in `YoungWyvernEntity`, knobs in `WyvernRules`).
- **Anatomy:** a wyvern has **two legs and two wings, and the wings are its arms.** Like a bat or a pterosaur, it walks on its hind feet and on the **clawed wrist of each folded wing** (a thumb claw at the wing's front joint). On the ground it moves on all four, wings folded and knuckled down. It reaches, grabs and climbs with those wing claws. Fix the current Young Wyvern model and poses (`YoungWyvernTrialModel`, `client/mob/WyvernPoses`) to match.
- **More detail** per §23e: a layered skull with horns and jaw, spine plates, a tail with a venom barb, wing bones with membrane panels, and spring-chain tail and neck.
- **[Built 2026-12-07] Taming (young only)** (`mobs/wyvern/YoungWyvernEntity`, `WyvernRules`, `WyvernCommands`):
  - Only **young wyverns** can be tamed (`OwnableEntity`, synced/saved owner UUID, trust, calm timer, sitting). Wild adults (`isWildAdult()`) can **never** be tamed and reject food and saddles. An adult can only be ridden if the player tamed it as a young wyvern and **raised** it.
  - Bring a wild young wyvern at or below a third of its max health without killing it -> it enters **calm** for 20 s (stops attacking, folds wings, lies low). Feeding raw beast meat (raw beef, mutton, porkchop, rabbit, `projectzero:raw_beast_meat`) while calm adds trust; 4–6 feedings (random) tame it with hearts and a `[System]` notice. Hitting a calm wyvern resets trust and breaks calm. Nearby wild wyverns within 24 blocks aggro onto the player taming it. Tamed wyverns follow, sit on sneak + empty hand, defend their owner, never despawn, and never drop parts (`MaterialLootModifier`). Test command: `/pz wyvern tame`, `/pz wyvern info`.
- **[Built 2026-12-07] Growth** (`mobs/wyvern/WyvernGrowthStage`, `YoungWyvernEntity`, `WyvernRules`, `WyvernCommands`):
  - A tamed young wyvern grows (`YOUNG -> JUVENILE -> ADULT`) over **3 in-game days** (`72,000` ticks) while fed (`fedTicks > 0`; feeding raw beast meat extends fed time and boosts growth; unfed pauses growth). Each stage raises health (+45 / +105), attack (+3.5 / +7.5), armor (+2 / +4), and hitbox size via `refreshDimensions()` + `public float growthScale()` (`1.00F` / `1.50F` / `2.30F` since 2026-12-07; the renderer scales the model by it and the hitbox is capped at 4.2 x 4.0 blocks). Young and juvenile ride on the ground with short glides only; **adults fly**. Test command: `/pz wyvern grow <young|juvenile|adult>`.
- **[Built 2026-12-07] Saddle and riding** (`mobs/wyvern/WyvernSaddleItem`, `WyvernInventoryMenu`, `WyvernRidingRules`, `WyvernMountEvents`, `YoungWyvernEntity`, `network/WyvernControlPacket`, `WyvernAttackPacket`, `client/mount/{WyvernInventoryScreen,ClientWyvernInput,WyvernStaminaOverlay,WyvernCameraHooks}`):
  - **Wyvern saddle** (shaped recipe: wyvern hide + leather + iron) equips with use, removes with shears, drops on death, and displays in `WyvernInventoryScreen` (1 saddle slot + locked future armor slot TODO; `E` while mounted or sneak + item on foot).
  - Owner-only saddled riding with client-side controlling passenger physics + server validation: 4-legged ground walk/run, jump takeoff (adult) or hop-glide (young/juvenile), momentum flight (cruise 1.0, dive cap 2.2, glide sink 0.04, flap lift 0.12, smoothed pitch lag, dive gains speed / climb spends speed, speed-scaled yaw turn limit & bank, sneak = brake/flare and land with `WyvernMountEvents` dismount guard, high-speed wall crash hurt & stop).
  - Mount **flight stamina** (400 ticks = 20 s continuous flapping since 2026-12-07, was 6 s; drains on flap, regenerates gliding/grounded; glide-only at zero) shown on placeholder `WyvernStaminaOverlay` (`TODO(claude-art)`).
  - Rider attacks via `EnemyAttackController`: left-click = `wyvern_bite` in front (or `tail_whip` sweeping rear 180° when an enemy is behind), key `R` (`ModKeyBindings.MOUNT_FIREBALL`) = `wyvern_fireball` along rider aim on cooldown. Neutral `WyvernCameraHooks.fov(speed)` / `roll(bank)` ready for Claude's chase camera, FOV/roll, wind streaks, and water-skim splash.
- **[Built 2026-12-07] Drops and gear** (`ModMaterials`, `MaterialRules`, `ModArmorMaterials.WYVERNHIDE`, `WyvernhideArmorItem`, `WyvernGearEvents`, `WyvernBoneWeaponItem`):
  - Wild wyverns drop **wyvern hide**, **wyvern bone**, and **wyvern scale** (§18); tamed wyverns never drop parts.
  - **Wyvernhide armor set** (light-to-medium weight: helmet/boots `#projectzero:armor_weight/light`, chest/legs `#projectzero:armor_weight/medium`; full-set bonus: half fall damage +3 safe fall blocks, and up to 3 s sneak-glide when falling).
  - **Wyvern Bone Spear** (`#projectzero:weapon_class/spear`) and **Wyvern Bone Greatsword** (`#projectzero:weapon_class/greatsword`), shaped recipes, unique placeholder icons/armor layers (`TODO(claude-art)`).

- **[Built, riding polish 2026-12-07, owner playtest feedback]** (Claude):
  - **Seat:** the rider sits on a real saddle on the back (saddle model with seat, cantle, pommel, flaps, stirrups and girth, shown when saddled; two back plates hide under it). The seat point turns with the wyvern (it used to stay offset to the south) and sits on top of the saddle at every growth stage.
  - **Dismount:** Shift dismounts whenever the wyvern is on or just above the ground or water. It only brakes instead while really in the air, plus a short grace after a braked landing.
  - **Standing still:** a slow wyvern a hair above the ground counts as standing, so it no longer drifts forward. A young glide only keeps going while you hold forward. Adults **hover** when you hold back in the air (jump flaps upward, otherwise a slow sink, A/D drift).
  - **Water:** a ridden wyvern floats with its back above the surface, adults can take off from water with a splash, and flying fast and low over water throws spray.
  - **Free flight, look to steer (owner, 2026-12-07, after comparing with a reference flight video):** the mouse turns the rider's view freely (it can go over the top), and the wyvern turns toward where you look with momentum, so it settles on a heading and holds it, banking up to 70° into turns and keeping its back toward your view's "up" (keep looking up and back and it flies a loop). A/D roll the view and the wyvern together. Nothing levels on its own (owner, 2026-12-07: "keep it up like a jet in GTA V"): the view pitch and roll stay exactly where you leave them. Over the top of a loop the camera passes straight through with no flip. Walking off a ledge or down a few blocks is just a fall on its legs; the wings open only on Space or a real drop. Bigger wyverns step up taller ledges (adult almost 3 blocks). Lift grows with speed: at cruise it holds height in level flight; W keeps it beating gently at cruise speed, Space flaps hard. Knobs in `WyvernRidingRules` (`AIM_*`, `STEER_*`, `LIFT_PER_SPEED2`). Effects: speed lines on screen in fast flight, wingtip vapour trails in fast flight and hard turns, wisps through the cloud layer, spray and a wake when skimming water, a big splash when it hits the water fast, and water dripping off it afterwards.
  - **Camera:** F5 picks first or third person; the view you ride in is remembered and the view you had on foot comes back when you dismount. Third person is a chase camera that pulls back with size and speed, looks over the wyvern's back and never clips into walls; the **scroll wheel** moves it closer or further. Flight widens the FOV with speed.
  - **Attacks:** bite, fireball, tail whip and wing rake now ease into a wind-up and snap into the strike. Holding left click keeps biting (`rider_bite`). Holding R pours a flame stream out of the nose (a bolt every 3 ticks) until the wyvern's **FIRE** reserve runs dry (about 3 s on a full bar, shown under MP); empty, it can't breathe again until 35% is back, and it refills in about 5 s once the stream stops (owner 2026-12-12, `WyvernRidingRules` FIRE_*). The wild wyvern still uses the single `wyvern_fireball`.
  - **Swimming:** wings row half open, hind legs kick, tail sculls, head held up.
  - **Size:** juvenile x1.5, adult x2.3 (about 16 blocks of wingspan); adults also grow a nose horn, crown horns, cheek spikes, shoulder and hip spikes and tail blades.
  - **HUD:** adult flight stamina is a thin amber WING line under the MP bar in the player frame; young wyverns show a small "glide only" note while gliding; the gear screen's "Saddle" and "Armor (Soon)" labels no longer overlap.

### 23g. Build order and prompts

1. **Seal bug fixes** (done by Claude 2026-12-07): see HANDOFF.
2. **Gate spawning rework** (§23b), after the owner approves the numbers: small Codex task.
3. **Open arenas** (§23a): with the next biome lord built, Codex or Gemini.
4. **Melee and PvP overhaul** (§23c): rules and timings to Codex or Gemini (code), then Claude for the whole-body poses and the giant-sword set. Waits on the owner's stamina and dodge decision.
5. **Guilds** (§23d): Gemini (systems, saving, UI), Claude for the hall and banners.
6. **Wyverns** (§23f): taming, growth and riding to Gemini; anatomy, model detail and armor art to Claude with the mob art overhaul after the learning set is in.

**Open questions for the owner:**
- Approve the gate spawning numbers in §23b (and turning it on by default)?
- Add a stamina bar and a dodge roll as part of the Souls melee overhaul?
- Guild founding rank and fee: C rank and how many Marks?
- Can a grown wyvern carry a second rider?

### 23h. Notes from the second learning set, frame by frame (2026-12-07)

The owner added 17 more reference videos (`Downloads\project-zero\learning set\`, dated Dec 7). Each was sampled to a contact sheet of up to 30 frames and read scene by scene. As with §21e these are **targets for feel and quality only**. We never copy another mod's or show's models, names, colors or screens (AGENTS.md §3); each item below says what we take and how ours differs.

**Flight and riding** (feeds §23f and the riding prompt)
- **Chase camera behind and slightly above the mount** (dragon-riding clips, a wyvern-flight HUD clip). The wings fill the bottom third of the screen, the horizon tilts with the bank, and the camera lags a little behind turns so the body swings into view. Ours: the camera pulls back with speed (field of view widens up to about +15) and rolls a little with the bank.
- **Momentum, not hovering.** Riders dive to gain speed, then pull up and glide for long stretches with the wings held still; flapping happens on climbs and take-off. Wings sweep back in a dive and spread wide in a glide. Our model already does the sweep, glide and flare; the riding code must feed real speed and climb into it.
- **Speed cues:** thin white wind streaks past the camera in a dive, motion blur on the ground, a spray trail when skimming water, and a cloth banner or cape behind the rider snapping in the wind. Ours: wind-streak particles above a speed threshold and a water-skim splash; no banner copy (our saddle gets short leather straps that flutter instead).
- **Low flight through terrain:** weaving between pillars and ruins at speed is the fun part. The Sky Pillars (§22c) are the natural place for this.
- **Wing silhouettes** in the clips are black with red or jagged tips. Ours stays charcoal with oxblood membranes and a ragged trailing edge (already built), so the shape reads as ours.
- **Folding wings with vertex skinning** (a Blender breakdown): a paper-thin wing folds along hinged panels. Our hinged membrane panels follow the same idea within Minecraft's box models.

**Giant creatures and scale**
- **A giant white wolf beside a tiny robed figure** (concept clip): scale is sold by the dust cloud each paw raises, the slow heavy steps, the head lowering to look at the small figure and the fur moving in the wind. For our corrupted Fenrir (§22e): grey-black fur with ember cracks instead of white, dust burst and small screen shake on each step, a slow head-lower "inspect" idle when a player is close.
- **A giant cloud serpent** made of blue water-like scales swimming through a cloud sea, with a rider on a small dragon flying beside it, and a vortex in the clouds (two concept clips). Ours: a biome-lord idea for later, a sky serpent with its own palette, flagged for the owner, not planned yet.
- **Tree-dragon concept art:** a dragon whose body is a living tree. Fits our treant line (§22f) as a possible elder.

**Combat effects** (adds to §10, §12b, §23c)
- **Arena fight in a purple ruined coliseum:** big crescent slashes, a dark-matter shock dome, a long light beam, gold spark bursts on crits, and arrows over enemy heads showing incoming attacks. Ours: telegraph arrows already exist as our attack warnings; take the shock dome for boss phase changes, in our own colors.
- **Glowing colored speed trails** behind fast-moving fighters and spark bursts on clashes (sunset mountain fight). Ours: short trails only on dash skills.
- **Tornado effect breakdown:** a good tornado is layered: small and large spinning base layers, bright highlights, a soft halo, a darker contrast layer, sweeps at the base, a light, sparks, a half-cylinder that hides the inside, and ground rocks. Use this recipe for a wind skill and the Ape King's storm attack (§22c), in pale jade and white so it reads as ours.
- **Ice and crystal skills** (an anime-themed mod showcase): ice spires, crystal walls, a snowflake shield, crimson flame wings. Take only the idea of big readable shapes for elemental skills; no designs from that show.
- **Weapon skill sets** (an RPG trailer): separate sword, dagger and greatsword skill lists, health bars with damage numbers over mobs, a hobgoblin and a wolf-like warg. Ours: matches our §21c sword skills and §23c weapon classes. Our hobgoblins already exist; a warg is worth adding as a goblin mount.

**Mobs, gear and worlds** (for the mob art overhaul)
- **Japanese armor and weapon mod showcase:** layered samurai armor with crests, a straw-hat wanderer, a many-tailed fox spirit, katanas and a chain weapon on a wall rack. Fits the Hanging Mist Sect's region (§22c) only as a mood: our monks keep staffs and brooms (§22i), robes in our own colors.
- **Dungeon mod showcase:** a scythe reaper and a crowned skeleton boss with purple fire, catacombs, an ice cave with icicles and crystals, a giant rat. Ours: icicle ceilings and crystal floors for an ice-gate theme.
- **Random-power and guild promo clips:** nothing to take besides confirming guild halls as a hub (§23d).

**Second pass by category (owner asked 2026-12-07: graphics, physics, leaves, scaling, animations, weapons, interactions)**
- **Leaves and foliage:** honestly thin in this set. Still frames can't show leaf sway, and most clips use a shader pack whose waving foliage is a shader feature, not a mod. What is visible: ground covered by dense tall cross-plants (a red fern sea) so terrain reads soft from the air; conifer forests with red-tipped crowns; cherry and wisteria trees with petals littering the grass; a tree that decays into falling leaf particles. Ours: a "leaf fall" particle per leaf species (already have species leaves, §17), petals under blossom trees, and a denser tall-grass layer for open biomes. **Leaf physics (branches swaying, leaves blown by wind or a passing wyvern) needs a video that shows it in motion; none of these do.**
- **Physics:** terrain that reacts to power. A spear dash tears a trench through the ground with blocks flying up as chunky pixels and a glowing molten floor left behind; a skill opens a crater pit; a hit makes a dust puff with square debris. Heavy steps raise dust (giant wolf). Water sprays when skimming. Ours: visual-only block debris and a temporary scorched trench decal that restores, no real terrain loss outside our arenas.
- **Scaling:** the giant creatures always stand next to a tiny human for size: the wolf fills the frame with a person at its paw, the tree-dragon and armored dragon dwarf a lone traveller with a lantern, the riding wyvern's wingspan is about 8 to 10 players. Ours: grown wyverns about 3 blocks long with a 7 to 8 block wingspan; biome lords 2 to 4 times player height; mythical beasts larger still. Always give them a small thing nearby to compare (trees, ruins, NPCs).
- **Graphics:** heavy aerial haze so distant land fades to the sky color, warm low sun with long shadows, volumetric clouds the riders fly through, and creatures dark against bright skies so their silhouettes read. Ours can't ship a shader, but we can lean on silhouette (dark wyvern, pale sky lords) and on fog in our own biomes.
- **Animations:** wing sweep-back in dives, still wings in glides, rider body leaning into turns, a red flag-like tail fin streaming behind one dragon (we won't use a tail fin; ours has the barbed tail), wolf head lowering slowly, hair and robe moving in wind. Ours: rider lean is on Claude's riding list; cloth and hair sway is a later idea for sect robes.
- **Weapons:** wall racks of katanas, a chain-sickle, a long ornate spear with a red and silver blade, a scythe, greatswords with glowing edges. Ours: the spear's long reach and the greatsword feel go into §23c weapon classes; designs stay our own.
- **Interactions:** a grip power lifts an enemy, even a boss, off the ground; decay turns an enemy to crumbling blocks; a rider stands on a flying boat beside a sky serpent; a person approaches a giant wolf that lowers its head instead of attacking. Ours: a "calm beast" moment fits the young wyvern taming (it lies low and lets you approach) and a sect trial where a beast tests you without fighting.

**What gets built from this, and by whom**
- Riding camera, wind streaks, water skim, strap flutter and rider poses: Claude, after Gemini lands the riding systems (`prompts/gemini-wyvern-riding.md`).
- Tornado recipe and shock dome: Claude, with the next skill VFX pass.
- Fenrir footstep dust and head-lower idle: with the Fenrir build.
- Warg as a goblin mount, sky serpent and tree-dragon: owner to decide; not on the roadmap yet.

## 24. What's next: the main story (owner direction 2026-12-09)

**[Planned]** Owner, 2026-12-09: start weaving the whole Solo Leveling story arc into the mod, fitted to what we already have. **Our own ideas win** wherever the two clash. The source is inspiration only (AGENTS.md §3): every name, character, creature and plot detail below is ours. We borrow the *shape* of the story (weakest hunter rises, a hidden test behind the System, gates as a war's front line, the hunter becoming a king), never its people, places, lines or exact events.

### 24a. The lore in one paragraph (ours)

Long ago two powers fought over every world. The **Sundered Crowns** are nine ancient rulers of the realms behind the gates; each gate is a crack one of them pries open, and their armies are the monsters inside. The **Veilkeepers** sealed the Crowns away and became the light of the Upper Reach (§16h). The war killed the **Dead World Tree** (§15) and left the red gate worlds (§9) as the ruins of peoples who lost. One Veilkeeper, **the Weaver**, broke ranks and built **the System** as a test: it awakens ordinary people, makes them grow, and watches for one strong enough to stand against the Crowns, or to claim a crown for themselves. The Awakening Stones (§6) are splinters of the System's first core, which is why rerolling happens there. The living World Tree's elves (§16a) remember the war and guard what is left of the seals; the Under Reach (§16h) is where the defeated Crowns' power pooled.

### 24b. The story in five acts, on top of what exists

Each act lines up with a hunter rank band (§9) and the main path (§16), so the story is the road the player already walks. Built systems are reused; new pieces are marked.

| Act | Band | Our beat (inspired by) | Built on | New pieces |
|---|---|---|---|---|
| **I. The Weakest Hunter** | E, 1-15 | Waking in the shabby shed, weaker than everyone, and the System choosing you (the weakest-hunter opening) | continent select (§20), hard start (§2), shed spawn (§16a), Association registration (§16c) | System voice lines on first steps; a mentor NPC in town |
| **II. The Hidden Test** | E-D, 10-30 | The first Hidden Dungeon is a story beat: an NPC hunter party walks in with you, most die, the System speaks for the first time as a judge (the double-dungeon turn) | Hidden Dungeons (§9), Library job change (§5), Association quests | a scripted first Hidden Dungeon, **the Kneeling Court**; an NPC party with names and fates |
| **III. Rise Through the Ranks** | D-B, 30-70 | Job advancement trial; the first red gate that traps an NPC raid; a tower climbed for one rare cure (the job-change trial, the ice red gate, the demon tower) | job trials (§5), red gate worlds (§9), floor towers (§21c), guilds (§23d), biome lords (§22d) | **Thornkeep**, a story tower whose top floor holds the **Stillwater Draught**, the cure for the mentor's mana sickness; NPC guild rivalry quests |
| **IV. The Swarm Isle** | A, 70-100 | An S-rank break the NPC guilds failed to stop has swallowed an island; a joint raid of every guild (the island raid) | dungeon breaks + corruption (§9), sealed zones (§9), sea gates (§9), NPC guilds (§23d) | **the Reefborn Brood**: coral-shelled insect swarm, a Brood Queen, and the **Tidewing**, a mutant that can be raised (Monarch path) or slain |
| **V. The War of Crowns** | S, 100+ | Breaking the level ceiling, meeting the elite hunters, learning the System's purpose, the Crowns' generals walking through gates, the final choice (national-level hunters, monarchs vs rulers, the shadow king) | ceiling-break quest (§2, §16), mythical beasts (§22e) and continent seals (§16g), hidden realms (§16h), Monarch path (§8, §13) | **Paragon** rank above S; Crown generals as world events; the ending choice (24c) |

### 24c. Story pieces, mapped to our systems

- **The System as a character** (§11): it speaks more as the story goes on. Act I: dry notices. Act II: it judges. Act V: it admits it was built, and by whom. Same blue windows; only the wording and a rare golden "Weaver" window change.
- **Daily Rite** (owner decision 2026-12-09: **Monarch classes only**, while still low level; our take on the daily training quest): a player who holds a Monarch class gets a daily System quest with three routes to pick from (combat, gathering, travel) until they reach **level 50** (owner approved 2026-12-09; tune by playtest). Finishing it gives stat points and a streak bonus. Skipping it takes the player to the **Reckoning Ground** at the next dawn, a short survival in an endless desert. It is the System hurrying a weak Monarch to grow before rivals find them. Off in creative. **[Built 2026-12-23, seen in the game client in the cloud, waiting for the owner's playtest]** (`rite/`, every number in `RiteRules`):
  - **The rite:** handed out at every Minecraft dawn. All three routes count at once and any one is enough: **fight** 12 + level/5 foes (shades' and pets' kills count), **gather** 40 + level/2 ores, logs, ripe crops or mana crystals (blocks a player set down do not count), **walk** 1500 + 10 per level blocks on foot. A rite handed out after midday does not count against anybody.
  - **Reward:** 2 stat points, plus one for every 3 days in a row, up to 5.
  - **On screen:** a small window under the health bar with three bars. It shows when something counts, at dawn and in the last two minutes before dawn, and folds away otherwise.
  - **Skipping it** ends the streak and owes a **Reckoning** (owner 2026-12-24: "wasnt the penalty zone in a dessert terrain"): 30 seconds of warning, then the System takes the player to an **endless desert in a world of its own** (`projectzero:reckoning`: dunes, a dusty sky with a low white sun, sand on the wind, half-buried bones and pillars of counted stone) for 90 seconds. **Tallybacks** come up at 0, 30 and 60 seconds (3, 4, then 2 and a great one), scaled to the player's level; one that falls 30 blocks behind digs itself up again nearby. Everybody has a place of their own there, 4096 blocks from the next. It waits while the player is in a dungeon, a sealed zone or a vehicle.
  - **The way out:** an arch of tally stone stands behind the player from the first second. Walking through it is leaving: later rites grow. Whoever dies there finds what they carried where they were taken. Logging out, creative and a server restart all bring the player back to where they were taken, and a Reckoning cut short that way starts over.
  - **It ends for good** (owner 2026-12-24: "stop at some point like in solo leveling it doesnt appear anymore"): at level 50 the System says farewell, and neither the rite nor the desert ever comes back, not even if the level drops or the job changes.
  - **Endings:** stand it out and the count is even; kill everything for 1 stat point; walk out through the arch and it ends, but rites are half again as large until one is done (twice at most); die and it ends without a debt. Logging out closes it and it opens again at the next login. Being away over a dawn costs the streak only.
  - It changes no block of the player's own world and holds nobody.
  - **The Tallyback:** a giant centipede with the System's count scratched into every plate. Pincers, a tail whipped over its back, and **Undertow**: it dives and comes up where you stood, so keep moving. It cannot be raised and drops nothing.
  - Testing: `/pz monarch take`, a level below 50 (`/pz level 20`), survival, then `/pz rite new|finish|reckon|info`.
- **The mentor and the sick NPC:** the player's personal stake (the family motive). A town NPC who looked after the player falls into mana sickness in Act II; the Stillwater Draught from Thornkeep wakes them in Act III, and they become a trainer (§16b). Keeps the "protect someone" theme without copying the family.
- **Betrayal in gates** (the hunters who abandon the hero): Association bounties sometimes come from a rogue guild that wants a bait hunter. Clues in the dialogue; surviving it opens a **rogue hunter** bounty line and a reputation choice (§22i faction standing).
- **The raised army** (the shadow army): stays the Monarch path only (§8, §13), so it is rare and earned. Raised enemies get grades of our own: **Thrall, Vanguard, Champion, Warlord, Sovereign Marshal**, shown in the companion roster (§13). **[Built 2026-12-23, first four grades, §9g]**; shown on the host screen. Bosses and biome lords can be raised; mythical beasts cannot (they belong to the continent's seal).
- **One holder per Monarch class** (owner decision 2026-12-09): every Monarch class exists **once per server**, like an authority, not a job. While someone holds it, nobody else can roll or be re-awakened into it (Hidden Dungeon trials and Library cards skip held Monarch classes). It changes hands only when it is:
  - **passed down:** the holder names an heir through a System window; the heir must meet the class's level and trial needs;
  - **lost:** the holder rerolls their job, or stays offline for **30 real days** (owner approved 2026-12-09), and the class goes back to the pool;
  - **taken or killed by another Monarch:** a Monarch who kills a Monarch in PvP (or wins a formal challenge) takes the fallen one's authority. The killer **keeps both**: their own class stays their job and the victim's becomes a second authority with its domain powers (owner approved 2026-12-09). They can pass either one down later.
  - A server-wide [System] notice announces every change of hands. Story flags (24d) follow the authority, so a new holder inherits the "take a crown" ending.
- **Raised dragon and flying mount** (the flying mount): already ours. Wyverns (§23f) are the everyday flyers; the raised dragon (§13) is the Monarch's showcase.
- **Elite hunters** (the national-level hunters): five to seven named NPC Paragons in the advanced cities, each the master of an NPC guild (§23d). They are rivals in Act III, allies in Act V, and some can die in Crown events (world-first notices, §21b).
- **Continent bosses tie in:** each continent's five mythical beasts (§22e) were Crown war-beasts left behind and sealed. Beating them earns the seal (§16g) that the Act V story needs. Continent bosses stay outside dungeons; dungeon bosses stay inside gates.
- **Sects, elves, the Association:** the Hanging Mist Sect (§22c) trained hunters before the System and distrusts it (a side questline that asks whether to rely on the System). The elves keep the Veilkeeper lore. The Association master (§16c) knows more than they say about the Weaver.
- **Magic:** no change to the magic system (§19, another team member's work). Story only adds where its legendaries come from: relics of fallen Veilkeepers found in red gate ruins.
- **The Wardwright Dominion (owner approved 2026-12-21, §32f):** the people who tried before the System. After the Crown war, a human empire answered the first gates with stone instead of people: the **Warden Legions**, golems carved by the thousand, and **the Unfinished Spire**, a tower meant to climb to the Upper Reach (§16h) and seal the gates from above. "We will never need protection again." A Crown opened a gate beneath the Spire; the wardens froze where they stood and the Dominion fell. The Weaver watched it fail, which is why the System awakens people rather than building weapons. In play: Act III's red gate pool gains **the Legion Field** (rows of dormant wardens that wake in waves); mesa and canyon dungeons get Dominion cliff-temple fronts; in Act V the Spire is climbed as one road to the Upper Reach, and its summit holds the Dominion's last record of the Crown that broke it.
- **Jobs and rerolls stay ours:** random job, Awakening Stone rerolls and the Shard Vessel stay. The story gives them meaning (stones are System splinters) but does not lock any job to the story. Any job can finish Acts I-IV; only the ending differs for Monarchs.

### 24d. The ending: a choice, not a reset

The source ends by undoing time. A sandbox cannot do that, so ours is a choice in the Upper Reach at the end of Act V:
- **Seal the Crowns** (any job): the hunter becomes a Veilkeeper's heir; gates keep opening (the sandbox goes on) but Crown events stop and the server gets an epilogue title.
- **Take a crown** (Monarch classes only): the hunter claims a fallen Crown's domain. Crown events turn into the player's own raid calls, and the raised army gains its top grade.
- Either way the world stays playable. In multiplayer each player chooses for themselves; server-wide events fire once per server (world firsts, §21b).

### 24e. Compromises (our ideas win)

- **Job at level 10, not 40;** random jobs and rerolls stay (§5, §6). The story's "only one player can grow" becomes "the System awakens everyone, but few finish its test".
- **Raising enemies stays rare** (Monarch only), because companions and summoner jobs already cover pets for everyone (§13).
- **No single chosen one in multiplayer:** each player runs their own story flags; world events are shared. The exception is Monarch authority: one holder per Monarch class (24c).
- **No time reset;** the choice ending above replaces it.
- **Our creatures, not the source's:** no ant island (the Reefborn Brood is coral and sea-insect; giant ants live in the Amber Nest gate instead, §9d). The owner asked on 2026-12-23 for counterparts of the ice elves and the red knight; they are ordinary gates of our own (§9g), not part of the story. The Kneeling Court keeps the Hidden Dungeon rules already in §9.
- **Continent and biome bosses stay out of dungeons** (owner rule 2026-12-05), even when the source would put them inside.
- **Story never blocks sandbox play:** every act can be skipped; gates, lords and quests work without it. Story quests are a layer on the System quest window (§11) and the Association (§16c).

### 24f. Build order and prompts

1. **[Built] Story quest framework** (Gemini, code; 2026-12-10): JSON-driven acts (`data/projectzero/story/acts/*.json`, `StoryRegistry`), per-player persistent `PlayerStory` (`projectzero:story`) with act/step progress and `StoryService.hasFlag`/`setFlag` API, pluggable `StoryObjectiveHandler` registry (`TALK_TO`, `REACH`, `HUNT`, `CLEAR_GATE`, `REACH_LEVEL`, `HAVE_FLAG`, `ITEM`), second HUD/map objective track + Story Window (`StoryScreen`, key `L` & `STORY` button on `StatusScreen`), `NoticeType.STORY` + rare golden Weaver variant (`StoryVoiceQueue`), server-authoritative `DialogueSpeaker.storyId()` NPC hooks (`StoryDialogueHook`), `projectzero:mainStory` gamerule, `/pz story` commands, and temporary `act0_test.json` calibration act (`TODO(claude-art)` for UI icons/ornaments).
2. **[Built] Act I content ("The Weakest Hunter")** (Gemini code, Claude text; 2026-12-10): `act1_weakest_hunter.json` (order 1, E rank, level 1, auto-starts on first join when `projectzero:mainStory` is on; `act0_test.json` kept manual-only), Mentor NPC **Ysolde Varn** (`story/npc/MentorEntity`, `storyId` `"mentor"`, porch by day / indoors at night, unkillable by players, post-act advice/gossip with Act II mana-sickness cough seed + `mentor_cough_seen` flag), `COMPLETE_BOUNTY` handler (`CompleteBountyObjectiveHandler`), game-driven flags (`hunter_registered`, `job_assigned`, `first_gate_cleared`), quiet E-rank gate fallback spawn 40–80 blocks from town, retroactive step completion for existing/progressed players, and the **Last to Wake** (`last_to_wake`) title (+1 to every stat) + 200 XP + 100 Marks. The Daily Rite and Reckoning Ground (reuses sealed zones) come with the Monarch path (`TODO(claude-art)` for Ysolde skin; `TODO(claude-text)` for Ysolde idle/complaint polish).
3. **[Built] Act II ("The Hidden Test") & The Kneeling Court** (Gemini code, Claude text; 2026-12-10): `act2_hidden_test.json` (order 2, E–D, level 10, auto-starts after Act I), scripted personal D-rank gate 60–100 blocks east of town (`EnterGateObjectiveHandler`) leading into the sunken grey-marble **Kneeling Court** (`Turned Faces → Still Water → Low Arch → Trial Room` with **The Kneeling Warden**), four named raid-party NPCs (`StoryHunterEntity`: Corwin Hale, Tamsin Reed, Garrick Doyle, Wren Talley) with savable fates (`saved_tamsin`, `saved_garrick`), Corwin leaving & Wren staying at the trial choice, post-court Association lounge survivor cameos, Ysolde's indoor mana-sickness progression (`mentor_sick`), shed-door Thornkeep rumor (`thornkeep_rumor`), `ENTER_GATE` / `ENTER_HIDDEN` / `HIDDEN_TRIAL` objective handlers, and conditional `court_survivor` ("Weighed and Standing": +2 Strength, +2 Agility) title if judged (`TODO(claude-art)` for Kneeling Court architecture, Warden/statue models, and party skins; `TODO(claude-text)` for minor party banter/survivor lines).
4. **[Built] Act III ("The Rise") — Complete** (Gemini code, Claude text; 2026-12-11): `act3_rise.json` (`open_ended: false`, order 3, D–B, level 30, requires `thornkeep_rumor`; `TODO(act4)` left where Act IV will auto-start).
   - **Part 1 ("The Stillwater Draught"):** `projectzero:stillwater_draught` (usable only on Ysolde, drop-locked during `the_cure`), `TOWER_FLOOR` objective handler + retroactive Thornkeep/Briarhold checks, **Ysolde Varn**'s post-cure daily combat drill trainer role (temporary +1 stat buff + XP), and `thorn_climber` title.
   - **Part 2 ("The Red Gate", §24b/§24c):** 5 steps (`the_recruiter`, `the_red_gate`, `the_wardens`, `the_magistrate`, `the_report`) with Vesk Marrow (`ashen_recruiter`) in the Association lounge, personal scripted C-rank red gate (`story_red_gate_act3`) 150–250 blocks south of spawn town into The Drowned Colonnade (seals behind player on entry), trapped Lantern Wardens camp (4 Wardens + Corwin Hale + conditional Tamsin Reed / Garrick Doyle via `saved_tamsin` / `saved_garrick`), new `REACH` `marker:<id>` support, **The Last Magistrate** High Hall fight, factions `lantern_wardens` & `ashen_hand` (Ashen Hand set to Hostile, `ashen_hand_exposed`), 3000 XP + 600 Marks + `bait_that_bit` ("Bait That Bit": +2 Agility, +2 Sense, +10% damage to rogue hunters), and unlocked Association rogue-hunter bounty *"Ashen Hand cutthroats"* hunting hostile `projectzero:ashen_rogue` cutthroats.
   - **Part 3 ("The Proving" & Act III Ending, §5/§24b):** `the_proving` (`JobAdvancedObjectiveHandler`, satisfied by Proving Gate, hidden dungeon, or already-earned advancement), `rank_b` (`REACH_LEVEL 50`), and `act_end` (`TALK_TO mentor` — Ysolde's B-rank farewell, `6000 XP`, `1000 Marks`, title `risen` ["Risen": +2 to every stat], flag `act3_done`, seamless resume for players paused on `act3_rise_paused`).
5. **The Swarm Isle and the Reefborn Brood** (after the next mob art pass; Claude does the creatures' 3D models).
6. **Paragons, Crown events and the ending** (late; after continents and hidden realms).

**Open questions for the owner:**
- ~~Daily Rite?~~ Answered 2026-12-09: only for Monarch holders while low level. Cutoff: level 50.
- ~~Monarch classes unique per server?~~ Answered 2026-12-09: yes, one holder each; changes hands by passing down, loss, or being taken or killed by another Monarch. Offline limit 30 real days; a Monarch who takes another's authority keeps both.
- ~~How many Crowns?~~ Nine (owner approved 2026-12-09).
- ~~Names?~~ Kept: Sundered Crowns, Veilkeepers, the Weaver, Paragon rank (owner approved 2026-12-09).

---

### 24g. Ancient dragons and the final bosses (owner idea 2026-12-14) **[Planned]**

Owner: "maybe we can also have ancient dragons as bosses too and the final bosses are of course the ones from solo leveling ending of the story". In our story the source's rulers at the end are the **Sundered Crowns** (24a), so they are the final bosses; the ancient dragons are their oldest war-beasts.

- **Ancient dragons** (a tier above the §26d wyverns and drakes; our own designs, original names): huge four-legged, two-winged dragons, boss only, never tameable. Each lives in an open lair arena on the overworld (a caldera, a glacier shelf, a storm peak), not inside a gate. **One per continent** (owner 2026-12-14), as an optional world boss beside the 3-5 continent bosses (progression road, §16i). Killing one with a Monarch class unlocks the **raised dragon** (§13), so the showcase summon finally has a source.
- **Final bosses: all nine Crowns** (owner 2026-12-14: "all nine crowns go with recommended based on the official story"). Following the source's shape, with our own names and fights:
  - **Act III, foreshadow:** a lesser Crown's lieutenant holds the top of Thornkeep (the tower climbed for the cure), the way the source's tower ends with a ruler's servant. It hints that the Crowns are waking.
  - **Act V, the War of Crowns:** the Crowns break through in three waves of three. Each wave opens with its generals as world events, then each Crown is fought in its own hidden realm (§16h). The early Crowns are the beast, frost and plague kinds; the middle ones are stronger rulers; the last wave holds the strongest.
  - **The last boss is the Dragon Crown** (our counterpart to the source's dragon king, working name **Ourvane, the Wyrm Crown**). It arrives at the head of the ancient dragons as a server-wide event; beating it opens the ending choice (24d).
  - The Crowns are NPC rulers, separate from the players' Monarch classes (24c), so a player holding a Monarch class never removes a Crown fight.
- **Still open:** the Dragon Crown's final name, and the names and themes of the other eight Crowns (written when Act V's prompt is due).

## 25. Mythic giants (original designs, 2026-12-09) **[Built]**

Ancient stone-born colossi that walk the open plateaus, quarries, and high ridges of the first continent. Public myths (one-eyed giants, primordial mountain titans) serve only as seeds; silhouettes, palettes, materials, names, and movesets are completely original to Project Zero. Following §22a, both giants are **overworld open-arena bosses** (§23a, `BossArenaLockService` OPEN mode) and **never spawn inside gate dungeons or dungeon breaks**. Neither may grief terrain outside an arena.

### 25a. Quarry-Gaze, the Monolith Giant (`projectzero:monolith_giant`)

- **Role & rank:** A-rank overworld quarry/field boss (`#projectzero:bosses`, `LairLord`), fighting in an OPEN arena (radius 44 blocks, leash + 10 s reset).
- **Kind & affinities:** `construct` (weak to `blunt`, `storm`; resists `slash`, `pierce`; blood type `STONE`).
- **Habitat:** Open stone basins and quarry ridges of the **Tsingy Blade Forest** and **Sky Pillars** valleys (never inside dungeons).
- **Size:** ~9.0 blocks tall, ~3.6 blocks wide (base 3D model scaled by `GiantRules.MONOLITH_SCALE`).
- **Look (what changed from classic cyclops):** No fleshy giant human or organic eye. Instead, a hunched, asymmetric colossus of weathered banded pillar stone (dark slate, grey tuff, pale calcite strata) draped in damp quarry moss and iron binding straps. Its brow is a hollow split stone frame housing a **cracked amethyst-and-amber mana geode lantern** that pulses brightly during wind-ups and stagger. Its right shoulder bears an overhanging slate ridge, and its massive right hand drags a **chained quarry menhir** (a rough hexagonal standing stone lashed with iron rings).
- **Moveset (body & arena, zero terrain griefing):**
  - *Menhir Sweep* (`menhir_sweep`): unparryable wide 160° drag across the ground kicking up stone dust.
  - *Menhir Crush* (`menhir_crush`): parryable heavy overhead slam with a long punish window and dust shockwave.
  - *Boulder Hurl* (`boulder_hurl`): tears loose and hurls a `RootBoulderEntity` projectile at mid-to-long range.
  - *Seismic Stomp* (`seismic_stomp`): unparryable 360° stomp sending an expanding shockwave ring of stone dust around its feet.
- **Geode-Eye Weak Point:** Striking its cracked geode lantern (shots/hits above 65% of its height, or **any** hit while it kneels during a poise stagger) deals **×1.75 weak-point damage** with a crystal chime and amber spark burst.
- **Drops:** Awakening Shard, Mana Crystal Shards, rolled A-rank accessory (`TODO(claude-art)`: dedicated `geode_eye_core` monster part & trophy art).

### 25b. Skyridge Colossus (`projectzero:skyridge_colossus`)

- **Role & rank:** S-rank mythical-tier titan encounter (`#projectzero:bosses`, `LairLord`), fighting in a wide OPEN arena (radius 64 blocks, leash + 10 s reset).
- **Kind & affinities:** `construct` (weak to `storm`, `blunt`; resists `slash`, `pierce`, `frost`; blood type `STONE`).
- **Habitat:** Vast high plateaus of the **Shattered Sky Plateau** and **Crystal Tundra** (never inside dungeons).
- **Size:** ~19.5 blocks tall, ~7.0 blocks wide (`GiantRules.COLOSSUS_SCALE`).
- **Look (what changed from classic mountain titans):** Not a scaled-up human golem. An ancient, broad-shouldered ridge-backed mountain colossus built from deep basalt, weathered granite, pale limestone shelves, and alpine moss terraces across its hunched back. Instead of a human face, an overhanging cliff brow shields **three vertical rune-carved ice-cyan lantern slits** set into a split stone crown. Pillar-trunk legs brace on stepped knee buttresses, and colossal slab-hands carry glowing fracture sigils across the knuckles.
- **Multipart Hitboxes (`PartEntity`):** Six live sub-hitboxes tracked every tick in `SkyridgeColossusEntity` (`TitanPartEntity`):
  - `left_foot` & `right_foot`: normal damage (×1.0) with bonus poise build-up to stagger the titan.
  - `torso`: armoured central stone core (×0.85 damage).
  - `left_hand` & `right_hand`: drop to ground height during `titan_hand_slam`'s long recovery window and take **×1.6 weak-point damage**.
  - `crown_sigil`: overhanging rune crest taking **×2.0 weak-point damage** (reachable by ranged/magic attacks, or lowered when staggered).
  - `TODO(titan-climbing)`: dynamic limb climbing up the pinned forearm during `titan_hand_slam` recovery.
- **Footstep Shockwaves:** Every deliberate stride on solid ground emits a ground-shaking shockwave ring of stone dust, a deep bass boom, and a close-range tremor knockback around its feet (zero block destruction).
- **Moveset (monumental, slow, readable):**
  - *Titan Hand Slam* (`titan_hand_slam`): unparryable colossal palm slam leaving its right slab-hand pinned on the ground for 36 ticks as a reachable ×1.6 weak point.
  - *Ridge Sweep* (`ridge_sweep`): sweeping 170° low forearm arc across the front.
  - *Tremor Stomp* (`tremor_stomp`): colossal 360° stomp sending double concentric dust shockwaves.
- **Drops:** Awakening Shard, Mana Crystal Shards, rolled S-rank accessory (`TODO(claude-art)`: dedicated `titan_keystone` mythical trophy & model polish).

## 26. Owner list (2026-12-13): Souls combat for real, guild joining, NPC minds, wyvern and dragon kinds, bigger arenas (26a part 1, 26b, 26c, 26e **[Built]**; 26d & art passes **[Planned]**)

The owner's playtest list of 2026-12-13, plus a new batch of learning-set videos. As always (§21e, §23), the videos are inspiration only: we take the feel and the quality bar, never a model, texture, name or move.

**What the new videos taught (2026-12-13):**
- *A sword hit that feels heavy* is a stack, built up in layers: the swing pose, then the **hit reaction** of the victim (it rocks back), a **white hit flash**, a short **screen shake**, a moment of **hitstop** (both fighters freeze for a few frames), then **slash trail and sparks**. Each layer alone is small; together the hit lands. We already have most layers for skills (`skills/HitJuice`); melee gets the same stack.
- *A 3D weapon mod* shows held weapons as real 3D models (katanas, scimitars, a massive greatsword dragged at the hip), with glow and particles on the special ones. This is Claude's art work (§26a, Claude's side).
- *A Minecraft combat showcase* shows whole-body attacks: lunges with dust at the feet, a spin slash leaving a wide golden arc on the ground, a jump slash, crowd fights against many mobs. The slash arcs are big, flat, readable shapes.
- *Two dragon mods* show: a temperament chart on each dragon (aggression, bravery, nerves and so on) and needs (food, stamina, sleep); very different silhouettes per kind (bony white, spiky black, red-and-gold, green); flight over towns; and a **climbing system** where a dragon walks up cave walls and across the ceiling.
- *A long serpent dragon* (an eastern-style sky serpent) coils through the air around a glowing sigil. Long, segmented, no legs or tiny legs.
- *Magic VFX breakdowns* (a shield dome with a hex flash where it's hit, a beam built from core beam + caster rune circle + helix ribbons + sparks + impact flare) belong with the magic system (§19), another team member's work. Noted, not planned here.

### 26a. Souls combat that replaces vanilla

Builds on §10, §12b and §23c (whole-body, weapon-true, Souls-style; still **[Planned]**). The owner, 2026-12-13: "combat isn't overhauled yet, we still use vanilla, not our own like the inspirations and a Souls-like mod"; "reach is also a problem"; "full body usage with animation, like how a heavy-sword fighter in an action RPG or an anti-magic knight in a manga swings a huge blade".

**What is vanilla today** (found 2026-12-13): the wind-up is ours (`MeleeAttackPacket`, `MeleeAttackClient`), but the hit itself is `player.attack(target)`: vanilla damage, vanilla knockback, vanilla 0.5 s invulnerability, vanilla sweep. The target is **one entity under the crosshair**, picked on the client with a **fixed 3.75 reach** while the server adds the weapon's reach bonus, so long weapons whiff on the client and small or fast mobs are missed if the crosshair slips during the wind-up. A hit on the attacker during the wind-up cancels the swing. These are the reach complaints.

**The plan (Gemini builds the systems, Claude makes the poses, weapons and armor):**
1. **Weapon hit shapes, not a crosshair ray.** Each attack sweeps a shape in front of the player during its active frames: a flat **arc** for slashes (width and angle per weapon class), a **line** for thrusts, a **ring** for spins and a **disc** for ground slams. Everything the shape touches is hit, once per swing. Reach is measured to the edge of the target's hitbox, the same number on client and server, from one table in `WeaponClassRules`. A light lock-on (the swing turns up to ~25° toward the nearest enemy in the arc as it starts) keeps small and fast mobs hittable.
2. **Our own damage.** The hit no longer calls vanilla `attack`. It applies our damage (weapon damage × stat scaling × combo step × affinities §22b), our knockback (by weapon weight vs target poise), and poise damage, then calls the game-feel stack. Vanilla sweep and the attack-strength meter are off for melee weapons. Vanilla's 0.5 s invulnerability is replaced by "each swing hits each target once".
3. **Move sets per weapon class, as data.** `data/projectzero/movesets/<class>.json`: each attack has wind-up / active / recovery ticks, a hit shape, damage and poise multipliers, stamina cost, a forward step (root motion), which attacks it can chain into and when (cancel windows), and the pose id Claude will draw. Inputs: **light** (click), **heavy** (hold), **charged heavy** (hold long), **running attack** (attack while sprinting), **jumping attack** (attack while falling, plunging if high), **guard** (right-click with shield or two-hander), **parry** (existing), **riposte** (existing).
4. **The heavy blade set** (greatsword, great axe, hammer, scythe): the weapon's weight drives the body. The blade rests on the shoulder or drags behind when idle; swings are wide arcs that pull the wielder round (the third light attack is a full spin); a missed heavy swing over-rotates (longer recovery); the charged heavy brings the blade from behind the back into a ground slam with a shockwave disc; the flat of the blade blocks (slow to raise, stops almost anything, costs a lot of stamina). Our own moves, no one's names.
5. **Stamina and dodge roll** (owner approved 2026-12-13): a green stamina line under the MP line. Light attack 12, heavy 22, charged 30, roll 18, guarded hit = damage × weapon guard cost, sprint 2/s. Regen 30/s after 0.6 s idle, slower while guarding. At zero: no attacks, rolls or sprint until it's back to 20%, and a guard break if blocking. AGI adds max stamina and regen; armor weight (§12b) adds cost. The **roll** (double-tap a direction or a key) moves ~3.5 blocks with **i-frames** for 8 ticks (fewer in heavy armor: light 8, medium 6, heavy 4 plus a shorter, slower roll). Backstep when no direction.
6. **Hit feel** (the layers from the video): hitstop (both attacker and victim freeze 2–6 ticks by weapon weight), victim white flash, short camera shake for the attacker on heavy hits, victim hit reaction (a small rock-back pose, Claude's art) and directional sparks; all through `HitJuice` and its client options.
7. **Players and mobs follow the same rules.** PvP uses the same hit shapes, poise, parry and stamina. Mobs' attacks already use `combat/enemy/`; they now also respect the player's roll i-frames.

**Claude's side (art, after the systems land):** the whole-body poses for every move set entry (legs and hips first, arms last), the giant-sword carry and drag, 3D held weapon models with depth like real weapons (owner, 2026-12-13: "our weapons aren't 3D or detailed like in real life or the inspiration videos"), 3D armor layered on the jointed player model (owner: "armor should also be 3D"), and the leftover texture on the hands when armor is worn (owner: "we have that issue with our hands again").

#### 26a status: what Gemini built (2026-12-13, `gemini-souls-combat-1.md`)

- **[Built]** **Hit shapes & per-class reach** (`combat/hit/`: `HitShape`, `HitShapes`, `SwingTracker`; `combat/WeaponClassRules`, `combat/WeaponClassEvents`, `network/MeleeAttackPacket`, `client/anim/MeleeAttackClient`): `ARC`, `LINE`, `RING`, `DISC` bounding-box sweeps at exact per-class reach (+1.5 creative; hard-coded `3.75` removed on both sides), air swings with server strike-tick hit resolution, once-per-swing deduplication, 40° cone / up-to-25° body-only soft lock-on, chest-to-AABB full-block line of sight, and pet/companion/ally/PvP filtering.
- **[Built]** **Custom melee damage** (`combat/MeleeDamage`, `combat/PoiseEvents`): replaces `Player#attack` with `ATTACK_DAMAGE` × move × combo × back-attack (×1.3 within 60°) × charge/plunge (×1.5) + vanilla enchantment damage & post-attack durability/Fire Aspect hooks, Affinity 2.0 scaling (`AffinityService`), `invulnerableTime` bypass-and-restore, weight-based knockback minus target poise resistance, move poise damage, 0.1 swing exhaustion, vanilla jump crits off, `getAttackStrengthScale >= 0.9` removed, and vanilla attack indicator hidden for melee weapons.
- **[Built]** **Data-driven move sets & heavy-blade rules** (`combat/moves/`: `MoveInput`, `MoveDef`, `MoveSet`, `MoveSetLoader`, `MoveRunner`; `network/SyncMoveSetsPacket`; `data/projectzero/movesets/*.json`; `client/anim/HeavyCarry`; `combat/ParryService`, `combat/ParryRules`, `combat/GuardState`): 16 JSON move sets (Light chain, Heavy hold 6t+, Charged Heavy hold 20t+, Running, Jumping, Plunge >3 block fall `DISC`), 8-tick input buffering after `cancel_from`, 20-tick combo reset, super armor, heavy-blade 60° diagonal arcs + `RING` finisher + 6-tick whiff over-rotation + charged `DISC` shockwave + 8-tick flat-blade guard + `HeavyCarry.RESTING`/`DRAGGING`.
- **[Built]** **Stamina & dodge roll** (`combat/stamina/`: `StaminaRules`, `PlayerStamina`, `StaminaService`, `StaminaEvents`; `combat/dodge/`: `DodgeRules`, `DodgeService`, `DodgePacket`, `DodgeEvents`; `client/ClientStaminaCache`, `client/ClientDodgeHandler`, `client/hud/PlayerFrameHud`, `client/ModKeyBindings.DODGE`, `config/ClientConfig.DOUBLE_TAP_DODGE`, `network/SyncStaminaPacket`): max `100 + AGI above base` (cap 200), armor-weight cost scaling (1.0/1.15/1.3), 30/s regen after 0.6 s (half guarding, 0 sprinting), 20% exhausted recovery gate, guard-break stagger at 0 stamina, slanted green HUD line hidden after 3 s full, and server-authoritative i-frame roll/backstep (light 3.5b/8t, medium 3.0b/6t, heavy 2.5b/4t+4t rec; backstep 1.5b/4t).
- **[Built]** **Layered melee hit feel** (`skills/HitJuice.meleeImpact`, `combat/hit/HitstopService`, `client/ClientSkillVisuals.Kind.HITSTOP`): hitstop pose freeze & victim freeze (`LIGHT` 2t / `HEAVY` 4t / `FINISHER` 6t), white flash, directional sparks, camera shake on heavy/finisher, and block sound/sparks without flash on guarded hits.
- **[Built]** **PvP, duels & unified rules** (`config/ServerConfig.PVP_MODE`, `combat/pvp/`: `PvpService`, `PvpEvents`, `DuelCommands`; `network/OpenDuelRequestPacket`, `DuelResponsePacket`; `client/DuelRequestScreen`, `client/ScreenClientHooks`; `combat/PoiseService`, `combat/PoiseRules`, `combat/enemy/EnemyAttackController`): `pvpMode` (`OFF`/`DUELS`/`OPEN`), `/pz duel <player>` with System accept/decline window ending at 1 HP, player poise & stagger with 30-tick consecutive hitstun cap → 10-tick poise immunity, PvP parry/riposte, and enemy strike active frames respecting dodge i-frames.
- **[Planned]** **Whole-body melee & dodge poses** (Claude art pass): draw dedicated first- and third-person poses for the 15 new `PlayerAnim` ids (`DODGE_ROLL`, `BACKSTEP`, `HEAVY_SLASH_1`, `HEAVY_SLASH_2`, `HEAVY_SPIN`, `HEAVY_CHARGE`, `HEAVY_SLAM`, `FLAT_BLADE_GUARD`, `LIGHT_THRUST`, `JUMP_ATTACK`, `PLUNGE_ATTACK`, `WHIP_LASH`, `SCYTHE_REAP`, `DAGGER_FLURRY`, `SPEAR_SWEEP`), heavy-blade `HeavyCarry` idle/sprint poses, charged-heavy visual cue, and victim flinch animation.

#### Move Set Reference Table (for Claude's pose pass)

| Weapon Class | Reach | Light Chain | Light Stamina | Heavy (`shape`) | Heavy Stamina | Charged Heavy (`shape`) | Charged Stamina |
|---|---:|---:|---:|---|---:|---|---:|
| `fist` | 2.6 | 4 (ARC 90–105°) | 8–10 | Straight (`LINE`) | 16 | Power Palm (`LINE`) | 24 |
| `dagger` | 2.8 | 4 (ARC / LINE) | 9–11 | Lunge Stab (`LINE`) | 17 | Piercing Thrust (`LINE`) | 25 |
| `gauntlet` | 2.8 | 4 (ARC 95–110°) | 10–12 | Heavy Cross (`LINE`) | 18 | Ground Fist (`DISC` r2.4) | 26 |
| `short_sword` | 3.2 | 3 (ARC / ARC / LINE) | 10–12 | Wide Cut (`ARC` 120°) | 19 | Deep Thrust (`LINE`) | 27 |
| `curved_blade` | 3.3 | 3 (ARC 125–145°) | 11–13 | Draw Cleave (`ARC` 150°) | 20 | Crescent Sweep (`ARC` 170°) | 28 |
| `longsword` | 3.5 | 3 (ARC / ARC / LINE) | 12–14 | Broad Slash (`ARC` 135°) | 22 | Lunging Thrust (`LINE`) | 30 |
| `axe` | 3.4 | 2 (ARC 115–125°) | 14–15 | Overhead Chop (`ARC` 115°) | 23 | Crushing Slam (`DISC` r2.8) | 30 |
| `hammer` | 3.5 | 3 (ARC 60° / ARC -60° / `RING`) | 16–20 | Ground Crush (`DISC` r2.8) | 25 | Overhead Slam (`DISC` r3.5) | 33 |
| `great_axe` | 4.0 | 3 (ARC 60° / ARC -60° / `RING`) | 16–20 | Heavy Cleave (`ARC` 135°) | 26 | Overhead Slam (`DISC` r3.5) | 34 |
| `greatsword` | 4.2 | 3 (ARC 60° / ARC -60° / `RING`) | 15–19 | Heavy Cleave (`ARC` 140°) | 25 | Overhead Slam (`DISC` r3.5) | 32 |
| `staff` | 4.0 | 3 (ARC / ARC / LINE) | 12–14.5 | Extended Thrust (`LINE`) | 22 | Whirling Sweep (`RING`) | 28 |
| `scythe` | 4.4 | 3 (ARC 60° / ARC -60° / `RING`) | 14–18 | Wide Reap (`ARC` 180°) | 23 | Overhead Slam (`DISC` r3.5) | 31 |
| `spear` | 4.6 | 3 (LINE / LINE / ARC 140°) | 12–15 | Power Thrust (`LINE`) | 22 | Impale (`LINE` ×1.15) | 30 |
| `whip` | 5.0 | 3 (LINE / ARC / LINE) | 11–13.5 | Wide Lash (`ARC` 155°) | 20 | Coiled Ring (`RING`) | 28 |
| `wand` | 3.0 | 2 (ARC 90–100°; non-catalyst) | 10–10.5 | Jab (`LINE`) | 18 | Force Push (`LINE`) | 25 |
| `tool` | 3.0 | 2 (ARC 100–105°) | 11–12 | Heavy Swing (`ARC` 105°) | 20 | Slam (`DISC` r2.4) | 26 |

#### 26a hands: who boxes, and gauntlets beside a weapon (**[Built]** 2026-12-23)

Owner 2026-12-23: the boxing animation is only for fists and gauntlets, anything else in the hand looks different; gauntlets worn with a sword could be a combination, since one hand is free, "but what if its a two handed sword".

| In the hands | Light combo |
|---|---|
| Nothing, or gauntlets only | Boxing: jab, cross, hook, uppercut. Holding the button draws the fists to the ribs. |
| An item that is no weapon (food, ingots, paper) | `improvised` class: swat, back-swat, and an overhead bonk for heavies. As weak as a bare fist. |
| One-handed weapon + worn gauntlets, off hand empty | The weapon's cuts with a cross and a hook from the free gauntlet in between (`gauntlet_cross`, `gauntlet_hook`). |
| Katana, spear, staff + gauntlets | Both hands stay on the grip; the third hit is a pommel or butt strike (`gauntlet_pommel`). |
| Greatsword, great axe, hammer, scythe + gauntlets | The blade drags behind while the shoulder and the folded gauntlet forearm ram in (`gauntlet_shoulder`: super armor, long step). |
| Any weapon + gauntlets + something in the off hand | The weapon's own combo. The hand is not free. |

- Data: `gauntlet_chain` in the moveset, plus moves with `"gauntlet": true`. Heavies, running, jumping and plunge attacks stay the weapon's. Whips, tools and wands have no chain.
- A gauntlet strike hits with the gauntlet's reach and as blunt damage. It uses the wielder's strength, but no weapon enchantments or blade oil, and it does not wear the weapon.
- Fixed on the way: every hit in survival wore the weapon by one point, which was read as swapping weapons, so it cut the move short and restarted the combo at the first swing. Weapon combos now run through all their hits and keep their recovery.

#### 26a double daggers (**[Built]** 2026-12-23)

Owner 2026-12-23: "i want double dagger animations". A dagger in each hand fights as its own class, `TWIN_DAGGERS`; nothing to unlock. (The hidden dual-wield skill of §21c, for any two one-handed weapons, stays a separate idea.)

| Input | Move | Which blade |
|---|---|---|
| Light 1, 2 | A cut from the right, a cut from the left | Main hand, then off hand |
| Light 3, 4 | Both blades shut like scissors; both points driven into the gut | Both |
| Heavy, charged | A low whirl with a blade out on each side; a leap that lands with both daggers | Both |
| Running | Arms crossed, then flung open in passing | Both |

- Moves carry `"hand": "off"` or `"both"`. An off-hand cut uses that dagger's own damage, enchantments, oil and forged trait, and wears it. A two-blade move hits once, with the main dagger's edge, and wears both.
- Both blades are drawn, cocked and trailed in first and third person.

#### 26a mastery: weapons that grow new moves (**[Built]** 2026-12-23, `combat/mastery/`)

Owner 2026-12-23: "different animations depending on the mastery of the weapon". The ranks, names and numbers are Claude's choice.

- **Novice, Adept, Master**, kept per kind of weapon. Double daggers share the dagger's rank, gauntlets share the fists'. Tools, wands and loose items have none.
- Practice is the length in ticks of each swing that lands on a monster, or on a creature that is after you: Adept at 2,500, Master at 15,000, so slow and fast weapons take the same time (about 2 and 12 minutes of landed swings). Dummies, players and peaceful animals teach nothing.
- **What a rank gives is moves, not stats.** Novice is the combo everyone already had. Adept and Master each add a finisher to its end. They hit harder and take longer in the same measure, so damage over time stays level.
- Kept through death. Shown on the weapon's tooltip, with a System notice on each rank. `/pz mastery [<weapon> <practice>]` for testing.

| Weapons | Adept | Master |
|---|---|---|
| Fists, gauntlets | Spinning backfist | Stamp and double palm |
| Dagger | Snatch and rake | Duck, turn, rising cut |
| Double daggers | Three stabs, hand over hand | Springing double spiral |
| Short sword, longsword, curved blade | Blade wheels over the shoulder and falls | Rising full turn off the ground |
| Katana | Swallow cut: down, then up the same line | Sheathe, one breath, cut in passing |
| Rapier | High, low, heart | Salute and one full lunge |
| Spear, staff | The haft swept through a full circle | Three blurred thrusts |
| Whip | Low sidearm lash | Whole body behind one overhead crack |
| Axe, mace | Hooked up from the knee | Full turn into an overhead chop |
| Greatsword, great axe, hammer, scythe | Torn up out of the ground | Leap, and the whole weight comes down |

**The whip is its own model (owner 2026-12-23, [Built]):** *"i think we need to change the whip if were just using the leash entity stuff and not our own model."* It never used the lead, but it was a flat strip that looked like one. The first model was round and finely plaited; owner, same day: *"it looks too 3d for minecraft"*. Now: a handle of plain square blocks with leather wraps and brass ends (`tools/textures/whip_3d.py`), and a thong of square bars, one per link, that steps thinner to a red cracker (`client/anim/WhipRope`). The throw rolls out from the hand to the crosshair, cracks, and drops ahead of you. In the inventory, on the ground and in frames it is wound in loops.

- Data: `mastery_moves` in each moveset, one per rank above Novice. Poses: `tools/anim/mastery_poses.py`, which writes `client/anim/MasteryPoses.java`.

#### 26a stances, feint, slip and weapon arts (**[Built]** 2026-12-23)

Owner 2026-12-23: "maybe implement better combat mod and epic fight mod for fighting animations and mastery unlocks". Neither mod is added: no Forge 1.21.1 build of either was in their listings (NeoForge and Fabric for Better Combat, NeoForge for Epic Fight; both had Forge builds for 1.20.1), both would fight our own attack handling and player model, and Better Combat and Epic Fight's animations are All Rights Reserved. Only the ideas are ours to use: no code or animation of either was opened. What was picked, the names and the numbers are Claude's choice.

- **Stances (everyone, third person).** Every kind of weapon has a relaxed carry and a guard. The guard stays about six seconds after a swing or a hit, and while locked on. Heavy weapons lie over the shoulder, and trail behind when you sprint. Attacks leave from the stance and come back to it. Poses: `tools/anim/stance_poses.py`, which writes `client/anim/StancePoses.java`.
- **Adept: Feint.** Raise your guard during a wind-up and the swing is pulled: half its stamina back, and the combo goes on. Not for plunges or arts.
- **Adept: Slip.** Dodging through a hit gives the dodge's stamina back and 40 on the art gauge.
- **Master: weapon art.** Landed swings fill a gold gauge under HP and MP (400 ticks of swings, about 25 katana cuts; dummies count). When it is full, a full charged attack becomes the art. `/pz mastery art` fills it for testing.
- **Mastery page.** Status window, WEAPON MASTERY under the player: every weapon, its rank and progress, and what each rank unlocks.

| Weapons | Art | Hits |
|---|---|---|
| Fists, gauntlets | Hailstorm Fists | 5 |
| Dagger | Four Shadows | 4 |
| Double daggers | Crow Storm | 4 |
| Short sword, longsword, curved blade | Three Moons | 3 |
| Katana | Still Water, one cut in passing | 1 |
| Rapier | Needle Rain | 5 |
| Spear, staff | Heaven's Wheel | 3 |
| Whip | Thunderhead | 1 and a shock ring |
| Axe, mace | Mountain Breaker | 3 and a shock ring |
| Greatsword, great axe, hammer, scythe | World Turner | 3 and a shock ring |

- Data: `"art"` and `hit_ticks` in each moveset.

#### 26a weight: the pauses inside heavy attacks (**[Built]** 2026-12-22, `client/anim/PoseTiming`)

Owner 2026-12-22: take inspiration from Epic Fight's animations, and from real life, where there are pauses between huge heavy moves; also use the small details in every learning-set video. The poses stayed; what changed is *when* each part of the body reaches them. Inspired by, not copied: no Epic Fight code or animation was used, and the numbers come from stepping through our own clips.

| Beat | What the body does | Light (dagger) | Heavy (greatsword slam) |
|---|---|---|---|
| Gather | quick pull back, first thing to move is the hips | ~1 tick | ~5 ticks |
| Pause at the top | keeps sinking deeper, never frozen | ~0.5 tick | ~6 ticks |
| Dip and strike | a little further back, then faster and faster into the hit | ~1.5 ticks | ~3 ticks |
| Stuck | the blade stays where it landed, knees give, small rebound | ~1 tick | ~8 ticks |
| Heave | legs and hips stand up first, the weapon comes last | ~5 ticks | ~9 ticks |

- The beats are laid over each move's real wind-up/active/recovery ticks, so the drawn strike lands on the ticks that hit. Heft (0 to 1) comes from the wind-up length, so heavy armour's slower wind-up reads as heavier too.
- Chained moves start from where the last one left the body. Spins turn on the hit ticks and heavy ones swing about 14 degrees too far, then come back. Plunges hang in the dive until the ground arrives.
- After a run of heavy swings the player breathes deeper and faster for a few seconds.
- Damage, reach, wind-up, active and recovery ticks did not change.

**Small movements seen in the learning set that belong to other work (`[Planned]`):**

| Where | Detail |
|---|---|
| Big cats, wolves, wargs, large quadrupeds | The paw hangs in the air before it lands; dust on each footfall; the head sinks slowly and stares before a charge; ruff and belly arrive late |
| Wyverns and dragons flying | Wings held spread through a long glide; they fold at the wrist on the way up and snap open; tips lag; the head bobs against the wingbeat; wing tuck into the take-off dive, then spread |
| Dragons on the ground | Spines and frill rise with anger; eyes follow the weapon in your hand; sniffs and lowers its head to eat |
| Long bodies (serpents, tails, whiskers) | Each link follows the one before with some stiffness and damping (`SpringChain`, §32) |
| Riding | Wings fold in dives, tail fans out when slowing, the rider banks |
| Bosses | Bursts in, dust, then stands dead still before the first charge; a long hold before a beam; the pose changes at a phase change |
| Bows | The stance sinks and widens while drawn; the whole body kicks back on release |
| Magic | Gather, a frozen beat, then release; one hand steadies the other on big spells |
| Capes and cloth | Keep moving for half a second after the body has stopped |

### 26b. Guilds: join one, not only found one (**[Built]** 2026-12-14, `PROTOCOL_VERSION` 55)

Guilds are built (§23d), but the only way in was an invite, and founding needs C rank. The owner, 2026-12-13: "you can make your own guild or join a guild other players made."

- **[Built] Guild directory** (`client/GuildDirectoryScreen`, `client/StatusScreen` GUILD page, `network/OpenGuildDirectoryPacket`, `SyncGuildPacket`, `GuildSavedData.sortedForDirectory`, `AssociationStaffEntity` Receptionist `"Guilds"` -> `"Guild Directory"`): lists every player guild and NPC guild (tag, name, master, level, members, highest gate cleared, recruiting status, min rank, motto up to 60 chars), sorted by level then members.
- **[Built] Recruiting status per guild** (`guilds/GuildData.RecruitingStatus`, `GuildPermission.MANAGE_RECRUITING`, `GuildService`, `GuildCommands`): `Open` (anyone meeting `minRank` joins immediately as Recruit), `Apply` (default; application shown in GUILD page APPS tab for ranks with `invite`, expires after 3 in-game days, one pending application per player), `Closed` (invite only). Commands: `/pz guild list|apply|applications|accept-app|refuse-app|recruiting|motto`.
- **[Built] NPC guilds take members too** (`GuildSavedData.ensureNpcGuilds`, `NpcGuildDefinition`, `GuildService`, `GuildEvents`): the three NPC guilds (`Lantern Wardens`, `Ironvow Company`, `Ashen Hand`) accept players meeting `rank - 2` (min E) and Neutral+ standing for Ashen Hand after a 1 in-game-hour review, granting their tag, canned NPC guild chat (`TODO(claude-text)`), `guild_perks.json` perks, and XP-driven Recruit → Member → Officer promotions (`GuildRules.NPC_RANK_MEMBER_XP` / `NPC_RANK_OFFICER_XP`) without management/bank-withdrawal permissions. Leaving any guild enforces a 1 in-game-day cooldown (`projectzero:guild_left_at`).
- Founding rules (C rank, Friendly standing, fee placeholder 2000 Marks) stay until the owner changes them.

### 26c. NPC minds (and the NPC bugs first) (**[Built]** 2026-12-14; Claude bug fixes in `dc45b4e`, stride timing + mind systems built; work-loop art polish **[Planned]**)

The owner's playtest, 2026-12-13: NPCs clump and run together in a wall, especially NPCs with jobs; some spawn inside walls; all of them run, no walking; NPCs aren't at their posts in buildings when they should be; a blacksmith should hammer a weapon during work hours; "we sort of want NPCs to have a mind of their own".

**Bugs first (Claude `dc45b4e` + Gemini stride timing):**
- **[Built]** Clumping, wall-spawning, sticky `RUN_FLEE`, work stations, and smith hammering fixed by Claude (`dc45b4e`: `NpcFooting`, `NpcScheduleGoal`, `NpcAnimController`, `NpcMomentGoal`, `SettlementBuilder`).
- **[Built]** Distance-matched NPC walk stride timing (`client/anim/npc/NpcHumanoidModel`): stride phase now integrates actual horizontal blocks moved (`deltaLimb * 0.25`) with zero-slip leg swing angles (`4 * L * sin(theta) == strideLen`, normal `1.45` b/cycle vs old `2.36` b/cycle at `0.6662F`) so legs match ~1.3 b/s walking without sliding.

**The mind (`npc/mind/`):**
- **[Built] Personality** (`npc/mind/Personality`, `AnimatedNpc.temperament`): five UUID-seeded saved traits in `[-1, +1]` (`warmth`, `nerve`, `drive`, `curiosity`, `temper`; guards & smiths `nerve >= 0.3`); `NpcTemperament` is derived from them so old saves and Life Moments keep working.
- **[Built] Needs** (`npc/mind/Needs`, `NpcMind.effectiveScheduleBlock`, `NpcScheduleGoal`): `hunger`, `rest`, `company` (0–100) decay by game time and refill during meals, sleep, and socialising; needs bend schedule boundaries up to 1 in-game hour (shifted by `drive`).
- **[Built] Memory** (`npc/mind/NpcMemory`, `DialogueService`, `TavernGossipService`, `EconomyRules`, `TradeActionPacket`, `StandingDialogueHook`): up to 8 memories per NPC faded after 7 in-game days (`PLAYER_HELPED`, `PLAYER_HURT`, `PLAYER_STARED`, `GATE_NEAR`, `GATE_BREAK`, `NEIGHBOUR_LOST`), driving greeting `DialogueMood` + cold greeting prefix (`TODO(claude-text)`), shop prices capped at ±10% (`EconomyRules.adjustBuyPriceForNpc`/`adjustSellPriceForNpc`), and tavern gossip.
- **[Built] Reactions & cheap decisions** (`npc/mind/MindGoal`, `NpcMind`, `MindRules`): thinks every 40–80 ticks (UUID-staggered) only within 64 blocks of a player; timid (`nerve < 0`) flee monsters/gate breaks indoors while brave guards/smiths stand ground; staring reactions (3 s look/step/avoid, 5 s memory); warm passing NPC nods (`30%`); workplace visitor facing; `/pz npc mind [hunger|rest|company <0..100>]`.
- **[Built] Visible work loops** (`NpcScheduleGoal`): 8–20 s rotating work steps with existing `NpcAnimId`s and vanilla sounds/particles — smith extends Claude's `hammerAtAnvil` with quench (cauldron/barrel) and rack (`TODO(claude-art)` for quench pose); farmer hoe/kneel; clerk/receptionist write/stamp; tavernkeep wipe/pour; shopkeep arrange; appraiser weigh (`TODO(claude-art)` for other jobs).

### 26d. Wyvern and dragon kinds (**[Built]** 2026-12-14: `mobs/drake/` `AbstractWyrmEntity`, `WyrmKind`, `WyrmRules`, `WyrmCommands`, `WyrmEvents`, `GloomhollowWyvernEntity`, `ReedmireWyvernEntity`, `RimecrestWyvernEntity`, `CragbackDrakeEntity`, `CinderhornDrakeEntity`, `StormthreadSerpentEntity`, `SerpentSegmentEntity`; `mobs/drake/climb/` `SurfaceFrame`, `ClimbPathNodeEvaluator`, `ClimbNavigation`, `ClimbMoveControl`; `client/mob/WyrmPlaceholderRenderer`; Claude's 3D models, textures and animation **[Built]** 2026-12-14: `tools/mobs/wyrms.py`, `WyrmRigs`, `WyrmModel`, `WyrmRenderer`, `StormthreadSerpentRenderer`)

The owner, 2026-12-13: make different types of wyverns and dragons; each should look unique, drawing from many depictions (films, cartoons, anime, manga) but our own; for the new wyverns, arch the folded wings out from the body when walking so it looks like it reaches ahead with them; climbing like the dragon mod's, for cave wyverns and the climbing dragons. Builds on §23e and §23f. The current wyvern (charcoal and ember, Shattered Plateau, tameable when young, rideable when raised) stays exactly as it is, **including its walk** (owner, 2026-12-13: its walk stays unique to it); every future wyvern kind walks with its wing-arms arched out and reaching ahead. Dragons were planned for after wyverns (owner, 2026-12-12); wyverns are done.

**Body plans:** a *wyvern* has two legs and two wings that are its arms (§23f). A *drake* (our dragon) has **four legs and two separate wings**, a heavier body and a longer neck. A *sky serpent* is long, legless or tiny-legged, and flies by swimming through the air.

| Kind | Body | Where | How it fights and moves | Look (for Claude's art) |
|---|---|---|---|---|
| Ember Wyvern (existing `young_wyvern`) | wyvern | Shattered Plateau | unchanged | unchanged |
| **Gloomhollow Wyvern** | wyvern, lean | deep caves under any biome, Mistfall Cave | **climbs walls and ceilings**, roosts upside down, drops on prey from above, blinding shriek (darkness for 3 s), never flies far in the open | pale grey-violet hide, tiny eyes, big ears and nose leaves, wings arched high when walking |
| **Reedmire Wyvern** | wyvern, low and long | Sunken Marsh | swims, waits half under water, spits a venom glob that slows, short low glides | moss-green and brown mottling, frilled jaw, webbed wing claws |
| **Rimecrest Wyvern** | wyvern, light | Crystal Tundra, Ice Cathedral | rides updrafts, dives from height, breath of ice shards that slow | white and steel-blue, crystal spikes on the crest and tail |
| **Cragback Drake** | drake | Sky Pillars, Shattered Plateau cliffs, Tsingy | **climbs cliffs** and pillars like a lizard, perches on peaks, pounces down, rock-throw tail swipe, flies short hops between cliffs | slate and ochre plates like layered rock, short thick wings |
| **Cinderhorn Drake** | drake, big | Bloodmoon Steppe, Geyser Basin | ground charge, fire breath cone, wing buffet, flies in wide circles | black-red with glowing seams, swept-back horn crown |
| **Stormthread Serpent** | sky serpent | Cloud Forest, Skyfall Isles | coils in the air, lightning arcs between its body segments, never lands | pearl-white and teal, long whiskers, ribbon fins |

**Stormthread Serpent, longer and more serpent-like (owner 2026-12-20, [Built]):** *"make the serpent longer and closer looking to actual model."* The body is now 32 short overlapping links (was 12 long boxes) with a real serpent's profile: a wedge head clearly wider than the slim neck behind it, the thickest girth about a fifth of the way down, then a long even taper to a whip-thin tail that ends in a ribbon fan. About 25 blocks at size 1 and **about 50 blocks as an adult** (was 30): a big wild A-rank creature, between a biome lord (up to 30) and a world boss (40-80) on the §17d ladder. Hitboxes follow the same taper (`WyrmRules.serpentTaper`), and a side-to-side ripple runs from neck to tail on top of the path the head flies, so the body slithers even in a straight line. Ribbon tufts on every third link.

- **Ranks:** wild ones are B to A rank overworld elites (not world bosses, not dungeon bosses). Rare: at most one per area, never near towns.
- **Climbing** is a shared movement mode: the creature turns to stick to a wall or ceiling, keeps its belly to the surface, and walks across it; it drops off to attack or flee. Cave Wyverns and Cragback Drakes climb; later the other kinds may too.
- **Taming, growth, riding and habits ([Built] 2026-12-14):**
  - **Saddle and riding (`mobs/drake/WyrmRiding`, `AbstractWyrmEntity`, `WyvernControlPacket`, `WyvernAttackPacket`, `ClientWyvernInput`, `WyvernCameraHooks`, `WyvernRiderPose`, `PlayerFrameHud`, `WyvernMountEvents`):** tamed **juvenile** and **adult** wyverns and drakes accept the existing `WyvernSaddleItem` (shears remove it; drops on death; synced `saddled` NBT). Adults walk on the ground with WASD, take off into mouse-steered free flight with barrel roll, hover brake, flare landing, amber flight-stamina bar under MP, scroll-zoom chase camera, and hold-to-attack using each kind's own primary melee & ranged/breath enemy attacks; juveniles ride on the ground only; hatchlings and young are not rideable; climbing kinds detach and do not climb while ridden; Stormthread Serpents are not rideable in this pass. Seat height and rider offsets scale with `getScale()`.
  - **Growth over time (`AbstractWyrmEntity`, `WyrmRules`):** feeding a tamed wyrm its kind's favourite food (`glow_berries` Gloomhollow, fish Reedmire, raw `rabbit` Rimecrest, raw `mutton` Cragback, raw `beef` Cinderhorn, `phantom_membrane` Stormthread Serpent) heals it and counts 1 fed day; 2 fed in-game days advance one `Growth` stage (`HATCHLING → YOUNG → JUVENILE → ADULT`, sizes controlled by `WyrmRules.adultSize * growth.scale`).
  - **Eggs, nests and trust taming (`WyrmEggBlock`, `WyrmEggBlockEntity`, `WyrmTrust`):** six placeable egg blocks (`projectzero:<kind>_egg`, placeholder vanilla `dragon_egg` block / `egg` icon `TODO(claude-art)`) hatch into a tamed hatchling bonded to the nearest player after 3 in-game days (`72000` ticks) in each kind's required condition (Cinderhorn: fire/lava/magma; Rimecrest: snow/ice; Reedmire: water/rain; Gloomhollow: light ≤ 4; Cragback: stone below y=40; Serpent: open sky above y=120). Naturally spawned wild adults have a 1-in-3 chance to place a cheap 1–2 egg nest within 8 blocks (and 50% of nests spawn a nearby wild `YOUNG`) and guard the nest within 6 blocks (neutral otherwise until provoked). Wild `YOUNG`/`JUVENILE` wyrms have a synced `0–100` trust meter: calm unarmed approach within 6 blocks (+1/s), favourite food (+15, 20 s cooldown), hitting/sprinting/holding a weapon (−25 + flee/snap), lowering their head at 100 (`TRUST_BOW`) for a final empty-hand touch to finish taming; wild adults are never tamed in survival.
  - **Habits (`mobs/drake/habits/`: `WyrmHabit`, `WyrmHabitGoal`, `WyrmHabitEvents`):** HTTYD-inspired idle and reactive animal habits on a 30–90 s cooldown (weighted per kind, never repeating twice in a row, `wildOk` respected for wild wyrms) with synced `habit` ordinal, `habitTick`, and look target (`habitLookEntityId` / `habitLookPos`) for Claude's poses (`TODO(claude-art)`): shared `CURIOUS_SNIFF`, `SHINY_GRAB`, `SUN_BASK`, `PREEN`, `NEST_CIRCLE`, `WARM_THE_BED` (Cinderhorn), `CHASE_LIGHT`, `PURR` (sneak + empty-hand touch), `PLAY_BOW` (owner returns after 5 min away), `STARTLE` (nearby explosion/lightning/bell), `TRUST_BOW`; and per-kind quirks `SHADE_SHUFFLE` (Gloomhollow), `FISHING` (Reedmire), `SNOW_ROLL` (Rimecrest), `BACK_SCRATCH` (Cragback), `EMBER_SIT` (Cinderhorn), and `STORM_DANCE` (Stormthread Serpent).
- **Gemini registers** each kind (entity, attributes, hitbox, AI, spawns, drops) and leaves `TODO(claude-art)`; **Claude** builds each model (`tools/mobs/`), with the arched walking wings for the new wyverns and the four-leg-plus-wing rig for drakes.

### 26e. Bigger arenas (**[Built]** 2026-12-14: `lairs/ArenaRules`, `GateDungeonArena`, `BossArenaLockService`, `LairRules`, `LairHeartBlockEntity`, `LairEvents`, `GiantRules`, `MonolithGiantEntity`, `SkyridgeColossusEntity`; world bosses **[Planned]**)

The owner remembered asking for bigger world boss arenas (§16i part 4: world bosses get 80–150 block arenas, biome lords 30–60).

- **[Built] Arena classes in one table** (`lairs/ArenaRules`): `DUNGEON_BOSS_CAVERN` (diameters small 32, medium 40, large 48, never < 6× boss height, ceiling ≥ 2.5× boss height; wired into `GateDungeonArena`), `BIOME_LORD` (open, 30–60, default 32 wired into `LairRules.DEFAULT_ARENA_RADIUS` & `/pz lair test` widened to 70%+ floor; Houzhan open stretch stays 48), `MYTHIC_GIANT` (open, Monolith 80, Skyridge Colossus 100 wired into `GiantRules`), `WORLD_BOSS` (open, 80–150, default 120, `TODO(world-bosses)`).
- **[Built] Big open arena fixes** (`gates/BossArenaLockService`, `MonolithGiantEntity`, `SkyridgeColossusEntity`, `LairHeartBlockEntity`): boss bar shows to every player in `level.players()` inside `arena.radius` and hides on leaving; active fights hold non-persistent circular-grid `OPEN_ARENA_TICKET` chunk tickets released on end/reset/unregister; leash and 10 s reset grace use the class radius.
- **[Planned]** World bosses themselves (Varghast, the Coil Beneath the Bay and the rest); their arena shapes come with them (`TODO(world-bosses)`).

### 26g. Rainmane, the Sky River (**[Built]** 2026-12-22, Claude: `mobs/rainmane/`, `anim/BodyTrail`, `client/mob/RainmaneRenderer` + generated `RainmaneRig`, `tools/mobs/rainmane.py`, `enemy_attacks/rainmane/`)

*Owner 2026-12-22, about a Chinese dragon rigging clip: "id say keep the chinese dragon with claws too."* A long eastern dragon with no wings and four clawed legs, five gold claws to a foot. **The name, the rank and the home are Claude's suggestion, the owner decides.**

- **Look:** about 64 blocks long (world boss row of §17d). Jade scales with gold lips, a vermilion mane, back fin and tail plume, ivory-gold antlers, long gold whiskers, and a glowing pearl under the chin. It is not the Stormthread Serpent (§26d), which is legless, pearl-white, wild A-rank and tameable.
- **Movement:** only the head flies, nose first, along a heading that can turn just so fast. The body is laid on the path the head flew (`BodyTrail`), with a wave running neck to tail. Hair, whiskers, legs and plume trail on springs (`SpringChain`). Legs sweep back in flight and reach forward to grab.
- **Fight:** kind Aquatic, weak to Storm. No warning overlays: body and sound only. Every move ends in a low, slow glide with the head in sword reach (head hits ×1.25, ×1.6 while staggered).
  - *Bite dive*, *claw rake* (a low pass, both pairs of claws), *river breath* (a sweeping water beam).
  - *Tail lash:* the body arches up and over from the shoulders and brings the tail down on the target.
  - *Coil:* it rings the target, the ring closes, then it shoots straight up out of the middle and throws whoever is inside. Leave through the gap before it closes, or roll through the scales.
  - *Phase 2 at half health:* it climbs and calls the storm, rain falls wherever it flies, wind-ups are 5 ticks shorter, and *cloudburst* drops rain in marked columns.
- **Death:** it comes apart into rain from the tail forward. Drops the **Sky River Pearl**.
- **Try it:** spawn egg, `/summon projectzero:rainmane`, or `/pz lair test projectzero:rainmane`.
- **Home [Built 2026-12-26]:** the Sky River Court on the third continent (§36e): a round lake court ringed by twelve pillars. It wakes when a player comes within 32 blocks of the middle, and comes back three days after it was beaten.
- **[Planned]** its own sounds, a use for the pearl.

### 26f. Prompts and order

1. `prompts/gemini-souls-combat-1.md`: §26a systems (hit shapes and reach, our damage, move-set data, heavy blade rules, stamina and roll (approved), hit feel, PvP).
2. `prompts/gemini-npc-minds-guilds-arenas.md`: check Claude's §26c bug fixes, then minds, §26b guild joining, §26e arena sizes.
3. `prompts/gemini-wyvern-dragon-kinds.md`: §26d kinds, the climbing movement, spawns and drops. No art.
4. Claude after each: poses and the hit reaction (1), smith and work loop poses (2), all creature models (3), then 3D weapons, 3D armor and the hand fix.

**Open questions for the owner:** which new kinds become mounts; the guild founding fee.

---

## 27. The Hunter's Road: the playthrough guide book (owner idea 2026-12-14) **[Built]** (art & chapter data by Claude; code by Gemini; screen/text polish & chapters IV–VI **[Planned]**)

Owner, 2026-12-14: "a custom book as a guide for the playthrough where people can see their advancements and maybe after completing one gain a reward." Our take: **The Hunter's Road** (`projectzero:hunters_road`), a field guide the Association hands to new hunters. The System writes into it too: an entry fills with cyan ink when you complete it, and you press its seal to claim the reward. It is the road of §16i and the acts of §24b in one place, so a player always knows what comes next.

### 27a. How it works

- **The book is a key, not the save.** Progress and claims live on the player (`projectzero:guide`), copied on death and respawn. Every player gets the book on first join (in the shed spawn too). A lost copy is reissued by any Association receptionist, free, or with `/pz guide`.
- **Right-click opens a two-page book** (art: `textures/gui/guide/book.png`, mock: `previews/2026-12-14/guide_book_mock.png`). Left page: the chapter (numeral, icon, name, rank band, `done / total`, entry list with a state icon each). Right page: the chosen entry (title, flavour text, HOW, progress bar, reward slots, **CLAIM** seal). Cloth ribbon tabs on the right edge switch chapters; arrows at the bottom corners page through long lists. Page-turn sound; the game does not pause.
- **Entry states:** locked (padlock, `???`), open (hollow diamond), ready (glowing cyan diamond + sparkle, reward unclaimed), recorded (filled diamond with a check, and a cyan "recorded" stamp over the right page).
- **No spoilers:** a chapter's entries show only once the chapter unlocks. Secret entries stay `???` until done. Planned chapters (IV-VI) show their name under a wax seal ("The ink has not dried.") so the player sees the road ahead without its contents.
- **Claiming is manual** (press the seal) so a full inventory never eats a reward; anything that doesn't fit drops at the player's feet. The book item glints while a reward is waiting. Completing every entry in a chapter unlocks its **chapter seal** reward.
- **Retroactive:** on login and when the book opens, every criterion is checked, so existing saves fill in at once.
- **Story off:** with `projectzero:mainStory` false, story-only entries are hidden and don't count toward the chapter seal.
- Chapter and entry data is JSON (`data/projectzero/guide/chapters/*.json`, written by Claude), text in `en_us.json` under `guide.projectzero.*`. New content adds entries without code; a planned entry becomes live by changing its `PLANNED` criterion.

### 27b. Chapters (from §24b and §16i)

| # | Chapter | Opens | Entries |
|---|---|---|---|
| I | The Weakest Hunter (E, 1-15) | always | The Shed, Paper Proof, First Job, Through the Gate, Splinter of the System, Know Your Prey, Fifty Down, Ten Steps Up |
| II | The Hidden Test (E-D, 10-30) | Act I done or level 10 | A Cough in the Night, Strangers With Swords, The Door Behind the Boss, Weighed, No One Left Behind (secret), Ten Doors, Something Bigger, A Tower in the Thorns, Thirty Steps Up |
| III | Rise Through the Ranks (D-B, 30-50) | Act II done or level 30 | Thornkeep, Stillwater, Red Sky, Bait That Bit (secret), The Proving, B Rank, Under a Banner, Next Stop, Lord of the Land, Sky Bond, Mist Disciple |
| IV | The Continent's Seal (B-A, 45-80) | sealed (planned) | the capital by train, the five world beasts, the seal, flying out |
| V | The Swarm Isle (A, 70-100) | sealed (planned) | the break, the joint raid, the Brood Queen, the Tidewing |
| VI | The War of Crowns (S+, 100+) | sealed (planned) | past the ceiling, Paragon, an ancient dragon, the nine Crowns, the choice |
| R | Field Records | always | 100 and 1,000 kills, 10 bosses, 50 gates, 10 and 25 Notes pages, first reroll, 25 parries |

### 27c. Rewards (owner approved 2026-12-14)

Rules: the guide **never gives XP** (levels stay earned in fights and story) and story entries pay less than the story step already does. Entries give Marks and useful consumables from things we already have; each chapter seal gives **+1 free stat point** and one bigger item.

| Chapter | Entry rewards | Chapter seal |
|---|---|---|
| I | 4 bread; 50 / 75 / 100 Marks; Regional Map + 50; Awakening Shard; Sun Oil; 3 cooked beast meat | +1 stat point, Hunter's Pack, 150 Marks |
| II | 50 Marks ×3; 2 Mana Crystal Shards; Clear Breath Pill; Steady Root Pill + 150; 3 shards + 100; Frost Oil; 200 Marks | +1 stat point, 2 Awakening Shards, 250 Marks |
| III | 150 / 300 / 400 / 150 / 100 Marks; Light Body Pill; Blight Oil + 100; Awakening Shard + 200; 5 shards + 250; Wyvern Saddle; 2 Clear Breath Pills | +1 stat point, Hunter Charm, 500 Marks |
| R | 50-300 Marks; 2 Sun Oil; Awakening Shard | 300 Marks |
| IV-VI | set when those chapters are built | |

### 27d. Build order

1. **[Built] Claude:** art (`tools/textures/hunters_road_book.py`: item icon, 3D hand model, GUI sheet, chapter icons), chapter JSONs, all page text.
2. **[Built] Gemini, code only (2026-12-14, `PROTOCOL_VERSION` 56):** `guide/` (`GuideChapter`, `GuideEntry`, `GuideCriterion`, `GuideReward`, `GuideRegistry`, `PlayerGuide`, `GuideService`, `GuideEvents`, `GuideCommands`, `HuntersRoadItem`), `network/` (`SyncGuidePacket`, `ClaimGuideRewardPacket`), `client/guide/` (`ClientGuideCache`, `GuideBookArt`, `GuideBookScreen`), Receptionist reissue option, and the three counter hooks (`train_rides`, `wyverns_tamed`, `parries`).
3. **Claude after:** screen polish against the mock, text pass, then fill chapters IV-VI as their content lands.

### 27e. The training yard: the game's tutorial (owner idea 2026-12-20) **[Built 2026-12-21; headless-tested, not yet seen in a game client]**

Owner: "training grounds like dummies on sticks where you can test out your weapons ... a trainer there which gives you your first beginner kit", "sort of like the tutorial of the game", "it will teach mechanics like lock on, blocking, dodging".

- **Where:** a fenced 13x13 yard of beaten earth beside the spawn town's starter sheds (`training/TrainingYardBuilder`, placed when the spawn town is built, or on the next login for older worlds; open natural ground 10-56 blocks from the sheds, never on a road or garden; hill towns get steeper ground graded four blocks out). Lantern posts, a gate facing the sheds, a sign, a target on a hay bale, barrels, a bench.
- **Straw dummies** (`projectzero:training_dummy`, three at the back): never break; the action bar shows the hit, the damage over the last 5 s and per second, so weapons can be compared. **Sparring posts** (same entity, two in the middle): while a survival player stands in front, the arm creaks back (14 ticks), sweeps a padded club through the front (2 hearts, never below 3 HP) and drifts home. Model and animations from `tools/mobs/training_dummy.py`.
- **Daghan Rook, the Yard Master** (`projectzero:yard_master`): gives the beginner kit once (iron shortsword, buckler, leather chestplate and boots, 6 bread, 8 torches), then teaches the first lesson left with the player's own key bindings, explains why it matters, shows the move himself, and lets experienced players skip. Can't be hurt by players.
- **Lessons** (guide counters `training_*`, chapter I entries `yard_*`): First Steel (the kit), Straw Doesn't Bleed (3 hits), Eyes on the Target (lock on to a dummy, `TrainingLockOnPacket`, `PROTOCOL_VERSION` 58), Take It on the Blade (guard a swing), Turn It Aside (parry it), Under the Club (roll through it). Small rewards (2 bread, 25 Marks each); never XP.
- Debug: `/pz training yard` (build one in front of you), `/pz training dummy [sparring]`.

---

## 28. Shrines, sealed blades, hidden guardians and new bosses (owner reference set 2026-12-19) **[Planned]**

Owner, 2026-12-19: *"heres some boss, effects, structures, hidden summons or item stuck on stone type of thing, etc inspiration up to you where you want to implement it if in the story, world bosses, which continent, as long as its spread out."*

The owner sent ten short clips (Blender scene breakdowns and two game builds). Claude looked at eight stills per clip; the audio was not checked. As always (AGENTS.md §3) we take the **idea and the mood**, never a creator's model, layout or character. Every name below is ours, and each entry says what we changed.

### 28a. What the clips show and where each goes

| # | Clip (what it shows) | Becomes | Where | Type |
|---|---|---|---|---|
| 1 | A forest spring with a giant stone creature asleep in it, only its head and a rune-cut shell above the water; a carved stone hand on the bank | **The Moss-Shell Sleeper** | Continent 1, Cloud Forest | hidden guardian (28c) |
| 2a | A ruined library hall: grand stair, torn banners, pages falling through light shafts | **The Spilled Stacks** | any continent, a hidden-dungeon variant | hidden dungeon (28e) |
| 2b | Ivy-choked giant pillars in a meadow, a hooded figure, and a whale drifting overhead in teal underwater-like light | **The Lanternwhale** and the Drowned Grove | Continent 2 | hidden guardian (28c) |
| 2c, 9c | A domed tower floating in a starry void; a hanging, inverted spire with golden rings | **The Loom** | Upper Reach, Act V | story place (28f) |
| 3a | An overgrown stair climbing to two giant glowing stone hands | **The Upturned Palms** | Continent 1, Elderwood | landmark + blessing (28d) |
| 3b | A moon gate over a lily pond, the crescent moon framed in it, hanging wisteria and stone lanterns | **The Moon Gate pond**, Ninelamp's way in | Continent 1, Spirit Bamboo Sea | lair entrance (28d) |
| 3c, 4 | A seraph-like figure in chains with a great clock ring behind it and swords standing out of the ring like hands; a pillared nave with a cosmic crack behind a statue | **The Bound Veilkeeper** in the Hall of Hours | Upper Reach, top of its tower | mythical boss (28b) |
| 5 | A tall timber-and-stone tower house on a crag, chained to the cliff, balconies and a garden ledge | **Cragperch towers** (hermit homes) | every continent, 3 each | structure (28d) |
| 6 | A colossal white tiger rising out of a cloud sea at the end of a long white marble bridge; a lone walker in red meets it and it lowers its head | **Hoarfang, the Cloud-Strider**, and the White Causeway | Continent 3 | hidden guardian (28c) |
| 7 | A many-winged haloed figure over a gothic spired city; a greatsword stuck point-down in a cathedral stair; giant hands closing on the hilt | **The Unclaimed Blade** and **Aurieth, Keeper of the Blade** | Continent 2, the Spirewreck | sword in stone + world boss (28b) |
| 8 | A horned, lute-playing noblewoman with a glowing ribcage and long green hair in a dark palace, skull carvings in the rails | **Yaresh, the Dirge Crown** | Act V, bottom of the Under Reach's tower | one of the nine Crowns (28b) |
| 9a | A great spiral tower (ramps wound round it) seen through a gothic arch | **The Ascending Stair** | Continent 3 | floor tower (28d) |
| 9b | A cave where robed statues haul on chains that hold a glowing sword down | **The Chained Edge** | Continent 1, under the Monarch's Graveyard | sealed blade (28d) |
| 9d | A colossal toppled statue head in a flooded colonnade | the **Fallen Magistrate's Head** | the Drowned Colonnade red gate world (built) | addition |
| 10 | A mechanical winged figure with a ring-halo head hanging upside-down on cables under an inverted megastructure, over a dense dead city | **The Underside** red gate world and **the Suspended Saint** | red gate world (S rank) | red gate boss (28b) |

**Spread check:** Continent 1 gets one guardian, two blessings/entrances, one sealed blade and its towers; Continent 2 gets one guardian and one world boss with a sword in stone; Continent 3 gets one guardian and the great tower; the Upper Reach gets one boss and the ending place; Act V gets a Crown; red gate worlds get a new world and an addition to the built one; hidden dungeons get a new variant. No continent holds more than one guardian, and no biome gets two new things.

**Continents are regions of one world, with some biomes locked to each** (owner 2026-12-19, §16g). So the Continent 2 and 3 places above are tied to **two new continent-locked biomes**: the **Drowned Grove** (ivy-choked ancient pillars in a mana mist that bends light like water; only on Continent 2, which also holds the Swarm Isle, Act IV) and the **Cloud Sea Peaks** (white peaks standing out of a permanent sea of cloud; only on Continent 3, band 75–100). The Spirewreck stands on a Continent 2 headland. The biome split for each continent is still the owner's to set; these two are proposals for it.

### 28b. The bosses

**Scale: big, David and Goliath** (owner 2026-12-19; the mod-wide ladder is §17d). Every boss and guardian here sits on that ladder: it looms over the player but never makes them look like an ant. The clips exaggerate (a tiger that fills the sky); ours are smaller than that. Arenas and lairs are sized to fit. Sizes are targets for the models; numbers go in each boss's rules class.

| Creature | Size (blocks) |
|---|---|
| Aurieth | ~10 tall, wingspan ~28; her stone hands ~6 long each; the Unclaimed Blade ~7 long while she holds it (player-sized once claimed) |
| The Bound Veilkeeper | ~12 tall; the clock ring ~26 across, each ring sword ~7 long |
| Yaresh, the Dirge Crown | ~9 tall, lute ~7 long; hair and smoke trail to ~18 |
| The Suspended Saint | ~10 tall, wingspan ~24; hangs 20–40 above the street in phases 1–2 |
| The Index (Spilled Stacks warden) | ~6 tall, a swarm of books that spreads to ~14 across |
| The Moss-Shell Sleeper | shell ~16 long and ~7 high, head ~4 across |
| The Lanternwhale | ~30 long (calf ~9) |
| Hoarfang | ~11 at the shoulder, ~30 long with the tail; his head is about as wide as the causeway |
| When called as a guardian | the same size, but it appears for its move and leaves, so it never has to fit a room |

**Room to fight** (owner 2026-12-19; rules in §17d): each arena is sized from its boss.

| Arena | Boss size | Space |
|---|---|---|
| The Spirewreck stair and plaza | Aurieth ~10, wingspan ~28 | open sky; stair 30 wide, plaza ~100 across; spires 20+ apart for her phase 3 |
| The Hall of Hours | Veilkeeper ~12, ring ~26 | nave ~70 long, ~45 wide, ~50 high (the ring must turn without touching the vault) |
| The Silent Palace throne gallery | Yaresh ~9 | ~60 × 50, ~30 high; galleries 12 wide |
| The Underside boss district | Saint ~10, wingspan ~24, hangs 20–40 up | street canyon 40+ wide, open to the hanging city, cable field ~80 across |
| The Spilled Stacks hall | the Index ~6, swarm ~14 | ~45 × 35, ~24 high |
| The Sleeper's Spring | Sleeper shell ~16 | pool ~32 × 24, banks 8 wide all round |
| The Drowned Grove (whale's path) | Lanternwhale ~30 long | clearings 60+ across, pillars 14+ apart, nothing below 25 overhead where it swims |
| The White Causeway | Hoarfang ~11, ~30 long | causeway 10 wide; he stays in the open cloud sea beside it, with the shrine platform 30 across |

All use the enemy attack framework (`combat/enemy/`, five phases, JSON attacks, parry and poise), the arena rules (§23a, §26e) and the no-overlay rule: tells are pose and sound only. Every one ships with full animation sets (AGENTS.md §4b) and a blood type.

**Aurieth, Keeper of the Unclaimed Blade** (Continent 2 world boss, one of its 3–5; kind Spirit; weak Hex, Blunt / resists Sun, Slash). *From clip 7; changed:* the clip's figure is a nude winged woman; ours is a robed, faceless Veilkeeper with six wings of **beaten-gold blades** instead of feathers and a broken halo of light, and the "hands" are her own summoned stone hands, not a giant's.
- **The Spirewreck:** a ruined gothic cathedral town on a headland, spires snapped and leaning, a wide stair up to the cathedral doors, and the **Unclaimed Blade** stuck point-down in the top step. The stair is the arena (open, about 100 blocks with the plaza).
- **Pulling the blade** starts the fight: the player grips it (hold use 3 s), the stones crack, and Aurieth descends. Anyone can try; nobody can pull it until she falls.
- **Phase 1 (the stair):** blade-wing sweeps (jump the low one, parry the high one), a drop from above that cracks the steps, light lances thrown in threes.
- **Phase 2 (the hands):** two huge stone hands rise out of the stair, grab the Unclaimed Blade and swing it (not parryable; read the shoulders of the hands). Breaking a hand's fingers (Blunt) staggers her.
- **Phase 3 (the spires):** she rises above the town, the spires become her perches; she dives between them and drops burning bells.
- **Effects:** gold dust falling through light shafts, wing blades that shed sparks, the stair cracking into floating plates in phase 3.
- **Reward:** the Unclaimed Blade becomes the player's (a legendary greatsword; one of the "relics of fallen Veilkeepers" §24c), her wing-blade parts and a piece of Continent 2's seal. Later players fight her again for parts; the blade is first-kill only.

**The Bound Veilkeeper, the Seventh Hour** (Upper Reach mythical boss; kind Spirit; weak Soul / resists Hex, Pierce). *From clips 3c and 4; changed:* we keep the chains and the ring of swords; ours is a tall armoured judge with a cracked mask, the ring is a stone and brass **clock of twelve swords** that turns behind it, and it has no tentacles.
- **Lore:** the Veilkeeper chained by its own kind for helping the Weaver build the System (§24a). It judges the player before it will speak.
- **The Hall of Hours:** the top floor of the Upper Reach's tower (§16h), a long pillared nave, a statue at the far end, and behind it a crack into the starry dark (clip 3c). Chains run from the boss to anchors in the pillars.
- **The clock is the tell:** each sword sits at an hour. The ring turns, and the sword that reaches the top falls as the next attack, with a bell chime that rises in pitch with the hour. Players learn to read the ring and the chime; nothing is drawn over it.
- **Phases by quarter:** 3 o'clock (chains whip and drag), 6 (the swords fire in clock order), 9 (it breaks two chains and walks), 12 (all swords fall in a spiral; one safe lane that turns with the ring).
- **Judgment (Upper Reach rule §16h):** a player who runs from it is dragged back by a chain; a player who attacks it from behind takes a mirror cut.
- **Reward:** a Soul-element relic and its chain (a whip-chain weapon), and the first true words from the Weaver (story flag for Act V).

**Yaresh, the Dirge Crown** (one of the nine Sundered Crowns, Act V, second wave; kind Infernal; weak Soul / resists Sun, Storm). *From clip 8; changed:* ours plays a bone-and-lacquer long-necked lute of our own design, her horns sweep back like a crown, her hair is ash-grey smoke, not green, and the glow comes from a **caged ember heart**.
- **Realm: the Silent Palace**, the deepest floor of the Under Reach's tower (§16h), where the Crowns' power pooled (§24a): a black palace of lacquered wood and carved bone, long galleries of balustrades, banners, lanterns that sway to her music.
- **The music is the fight.** Every attack is played as a phrase: the opening notes are the wind-up, the beat is the strike. Different phrases are different attacks, so a player learns her songs. Her heart pulses on the beat. This is the purest "sound tell" fight in the mod.
- **Hunts by sound** (Under Reach rule): sprinting and armour clatter draw her notes to you; sneaking quiets them.
- **Phases:** a slow dirge (wide note waves), a fast dance (she moves and plays), and the last song (the palace lights die; only her heart and the beat show where she is).
- **Before her:** her general walks out of a gate as a world event in Act V (§24g).

**The Suspended Saint** (boss of the new red gate world **The Underside**, S rank; kind Construct; weak Storm, Blunt / resists Hex, Soul). *From clip 10; changed:* ours is a cable-hung machine-angel of wire and brass with a ring-lamp for a head, built by a fallen people who made machines to pray for them.
- **The world:** a dead, dense city of grey towers. Above it, a second city hangs upside down from the sky, joined by thousands of cables. Fog, searchlights, no sun. The fallen people (the **Lattice-folk**, working name) left cable-hung husks as monsters.
- **The fight:** it hangs from the hanging city by cables and drops, swings and climbs. Its ring-head sweeps a light beam that burns (Sun) what it touches; cutting its cables (each has health) brings it lower and finally to the ground for phase 3.
- **Effects:** sparks running down cables, slow falling ash, the beam lighting fog.

### 28c. Hidden guardians: summons found, not learned

A new companion kind next to `SUMMON` and `PET` (§13): **`GUARDIAN`**. A guardian is a great creature sleeping somewhere in the world. It is never fought or raised; the player earns it by passing its test of conduct.
- **Who: summoner jobs only** (owner 2026-12-19, to keep it unique): Summoner, Beastcaller, Gravewarden and the other summoner-type jobs, with their advanced and Monarch forms (§5, §13). Anyone can take a guardian's test, but a non-summoner who passes only gets the token (the shell scale, the cloud fang...); the guardian answers the call once its holder becomes a summoner (for example after an Awakening Stone reroll, §6). One guardian bound at a time; binding a new one releases the old one back to its home.
- **One holder per server** (owner 2026-12-19, like Monarch authority, §24c). Each guardian answers one player on the whole server. While it is held, its test still runs for others, but at the end the guardian refuses them ("already bound") and nobody else can earn its token. It changes hands only when it is **passed down** (the holder names an heir through a System window; the heir must be a summoner who has passed its test), or **lost**: the holder binds another guardian, rerolls out of a summoner job, or stays offline for **30 real days**; then it goes back to its home and its test opens again. A token held by a non-summoner does not hold the guardian. A server-wide [System] notice announces every bind and every change of hands. In single player this changes nothing.
- **Calling:** a big mana cost, a long cooldown (about 5 minutes) and a short appearance (about 20–30 s): it is an ultimate, not a pet. Numbers in a `GuardianRules` class.
- **Not in dungeons:** guardians cannot be called inside gates, hidden dungeons or arenas of world bosses.
- **One per continent** (proposal): continent 1, 2 and 3 each hide one; later continents and the hidden realms can add more.

1. **The Moss-Shell Sleeper** (Continent 1, Cloud Forest; inspired by the black tortoise of the four directions in Chinese myth). *From clip 1; changed:* ours is a tortoise with a shell of mossy basalt plates and a ridge of tiny trees, and the rune on its shell is the System's own sigil. **Place: the Sleeper's Spring**, a clear pool under giant oaks with a broken stone hand on the bank, stepping stones and old offerings. **Test:** blight has crept into the spring (Capwood spores); clear the three blight blooms around it (small fights), then sit on the bank (sneak) from dusk to dawn without attacking anything that comes. It opens its eyes and gives a **shell scale**. **When called:** it rises out of the ground, draws every enemy's aggro for its time and covers nearby allies with a stone dome against projectiles, then sinks with a slam.
2. **The Lanternwhale** (Continent 2, the **Drowned Grove**). *From clip 2b; changed:* a pale, slow whale with glowing lantern-spots along its flanks, swimming in the air through a grove of ivy-choked ancient pillars where light falls as if under water (a mana mist). **Test:** follow its song through the pillars to its calf, held in chains by rogue hunters of the Ashen Hand (§24f Act III), free the calf and get out. **When called:** it passes overhead; its light cleanses ailments and heals over time. Outside fights it can also carry the player's party across sea and lowland as a slow ferry (no use in dungeons).
3. **Hoarfang, the Cloud-Strider** (Continent 3, the **White Causeway**; inspired by the white tiger of the west in Chinese myth). *From clip 6; changed:* ours has a mane of storm cloud and stripes like dark rock seams, and it is huge but not a copy of the clip's tiger. **Place:** a white marble causeway about 300 blocks long with carved rails, running from a cliff out over the cloud sea to a small shrine platform. **Test of nerve:** walk to the end with nothing in your hands, without sprinting, armour off; Hoarfang rises from the clouds, circles and lunges at you. Do not run, do not strike. If you stand, it lowers its head and gives a **cloud fang**. Fail and the causeway throws you off (Falling Leaf helps). **When called:** it pounces across the battlefield in a line of wind claws and roars (stagger to small mobs).

All three show up nowhere on the map until found, and the Association never posts them. Murals in the red gate ruins and hints from the Cragperch hermits (28d) point to them.

### 28d. Structures and sealed items

- **The Chained Edge** (Continent 1, a cave under the Monarch's Graveyard, §15). *From clip 9b; changed:* five weathered robed statues of our own design stand in a ring, each hauling a chain that holds a glowing black-and-gold blade down in a pool. **Each chain falls when one of the continent's five mythical beasts dies** (§22e) for that player. With all five gone, the blade is free: **the Graveborn Edge**, a weapon that grows with its kills (§21b items that grow). A Monarch class holder gets an extra effect from it (raised companions hit harder near them). Effects: dust drifting in a single beam of light, the pool reflecting the glow, chains humming when a beast dies elsewhere.
- **The Upturned Palms** (Continent 1, Elderwood, near the elven ruins). *From clip 3a; changed:* a long overgrown stair through elven ruins ending at two colossal carved hands cupping a sun-orb. Touching the orb plays a short lore vision of the Veilkeeper war (§24a) and grants a lasting **Sun blessing** (a small Sun bonus to weapon hits), which helps against Varghast (weak to Sun). Effects: motes and light shafts through the canopy, lanterns on the stair.
- **The Moon Gate pond** (Continent 1, Spirit Bamboo Sea). *From clip 3b; changed:* our own round moon gate in grey-green tile and pale wood, not a copy of a real shrine gate. It becomes the way into **Ninelamp's** fox shrine (§22d): on clear nights, when the moon's reflection sits inside the gate, walking into the reflection takes the player to the shrine. Effects: wisteria and bamboo drift, lily pads that bob, lantern glow on the water.
- **Cragperch towers** (every continent, about 3 each, on crags, cliff edges and windswept hills). *From clip 5; changed:* our own tall tower houses: stone footing, two or three jettied timber floors, a steep tile roof with a chimney, a garden ledge, chains anchoring it to the rock. Each is home to a **hermit NPC** (a retired hunter, an herbalist, an old cartographer) who sells one rare thing, teaches one small skill or gives hints toward that continent's guardian and sealed items. Built as landmark templates (`tools/worldgen/landmarks.py`, §15b).
- **The Ascending Stair** (Continent 3's floor tower, like Thornkeep §21c). *From clip 9a; changed:* a huge round tower with a ramp wound around its outside, arcades on every ring, seen first through a broken gothic gate. Each ring is a floor; the top floor opens onto the cloud sea and holds a Crown's general (Act V foreshadow).

### 28e. Dungeons and red gate worlds

- **The Spilled Stacks** (a new hidden-dungeon variant, §9, behind the great stone door in a boss cavern, any continent, B rank and up). *From clip 2a; changed:* a ruined library hall of our own layout. Its rule: **pages fall like snow, and any page that touches you writes a curse** (the Hex ailment) unless you walk only through the light shafts. The warden is **the Index**, a body of flying books that reshapes between attacks. Effects: torn banners, falling books as falling blocks, dust in light.
- **The Fallen Magistrate's Head** (the built Drowned Colonnade, §9). *From clip 9d:* a colossal toppled stone head of the Aurelline's last ruler, half sunk in the lagoon under an arch, with a chest hidden in its broken neck. A small addition to the built world.
- **The Underside** (a new red gate world, S rank). See the Suspended Saint (28b).

### 28f. The Loom (Act V)

*From clips 2c and 9c:* where the Weaver built the System. A tower hanging upside down in the starry void (the same void as the Library domain and the continent select, §5, §20), wrapped in turning golden rings, which opens only after **both** hidden-realm towers are conquered (§16h). The ending choice (§24d) is made here. Its look is ours: the rings carry the System's blue window lines and turn like a loom's beams.

### 28g. Build order and who does it

1. **Claude, design and art:** landmark templates for the Cragperch towers, the Sleeper's Spring, the Upturned Palms, the Moon Gate pond and the Chained Edge cave (`tools/worldgen/landmarks.py`); models and skins for the three guardians.
2. **Gemini, code:** the `GUARDIAN` companion kind and `GuardianRules`; the three guardian tests (story-free side quests through the existing quest window); the Chained Edge's per-player chain state tied to mythical beast kills; the Moon Gate's night-and-moon entry rule; the Sun blessing.
3. **With continents (roadmap 25):** the Spirewreck and Aurieth, the Drowned Grove and the Lanternwhale, the White Causeway and Hoarfang, the Ascending Stair.
4. **With red gate worlds and hidden dungeons:** the Spilled Stacks variant, the Fallen Magistrate's Head, then the Underside.
5. **With the hidden realms and Act V:** the two towers and the angel and devil civilizations (§16h), the Bound Veilkeeper at the top of one, Yaresh at the bottom of the other, then the Loom.
6. **Every new block in this section** follows the vanilla-and-real-life rule (§17a): marble, basalt, tuff, lacquered wood, bone, brass, chain and cloud stone each get their real material's hardness, tool, sound and fire behaviour.

**Open questions for the owner:**
- The two continent-locked biomes proposed here (the Drowned Grove on Continent 2, the Cloud Sea Peaks on Continent 3).
- ~~Guardians: any job or only summoners? One per player or one per server?~~ Answered 2026-12-19: summoner jobs only, one holder per server.
- Should the Unclaimed Blade be one copy per server (the first player to beat Aurieth) or one per player (proposed)?
- Yaresh as one of the nine Crowns: yes or keep her as a Crown's general?

## 29. Eight more clips: hit weight, the spear, seasons, a labyrinth and lonely places (owner reference set 2026-12-19, second batch) **[Planned]**

Owner, 2026-12-19: *"heres some more learning set and inspiration to give you ideas on other implementations check all aspects applicable."*

Eight clips: a Blender scene breakdown, an "axe hit feel" tutorial, a first-person ride along a sky boardwalk, an anime spear moveset reel, a cinematic edit of an empty overgrown world, a room with a window onto blossom and mountains, a labyrinth boss fight in another mod, and a town changing season. Claude read 12 to 20 stills per clip (contact sheets, a few frames zoomed). **The audio was not heard**; the only words read are on-screen text and burned-in subtitles. As always (AGENTS.md §3) we take the idea and the feel, never a model, layout, name or screen, and each entry says what we change.

Several threads already own some of this ground, so items marked **→ route** are notes for them, not new builds here: dragon flight, clouds and atmosphere, tiered cities and continents, stations and transport, building polish, and bosses/shrines (§28).

### 29a. What the clips show and where each goes

| # | Clip (what it shows) | Becomes | Where | Owner |
|---|---|---|---|---|
| 1a | A red-grass hill bristling with swords stuck point-down, under a burning vortex sky with stairs and gates floating in it | **The Field of Left Blades** | Bloodmoon Steppe landmark | this section (29d) |
| 1b | A giant carved stone hand with a gold ring round its wrist, in a forest pool, rows of square stones before it | already covered by **the Upturned Palms** (§28d); add the wrist ring and the pool | Continent 1 | → route §28 |
| 1c | A dragon skull with a blade in it, lit by light shafts in a dark gorge | **Dragon graves** for §24g's ancient dragons | dragon lands | → route §24g |
| 1d | A dark megastructure hangar with cables, a small figure on a gantry and a winged ship firing up | Tier 4 sky docks, airships | Tier 4 cities (§16j) | → route cities thread |
| 2 | "How to make an axe hit feel heavy", built up in four layers: hit reaction + hitstop, red flash + screen shake, blood, slash + sparks | **The heavy hit recipe** and a layer toggle | §26a, `HitJuice` | this section (29b) |
| 3 | First person on a small wheeled cart with handlebars, rolling down a long straight timber boardwalk with rails, high above a cloud sea, green peaks and a far city | **Cloudwalks** and a **pedal cart** | Cloud Sea Peaks (§28), transport | → route cities/transport; cart idea here (29e) |
| 4 | A spear fighter's reel: wide teal crescents, overhead and behind-the-back spins, a vault kick off the planted shaft, a throw and catch, a low kneeling sweep, a handstand spin | **Spear moveset v2** | `movesets/spear.json` | this section (29c) |
| 5 | An empty overgrown world: a leaning lighthouse, a chunk of building floating in the sky, power lines over wheat, a church in a sea of flowers, a pale girl who says "I didn't disappear, I just…" | **The Quiet After**, a red gate world, and **the Lingering** | red gate worlds, §11 | this section (29f) |
| 6 | A dark timber room; the view turns to a big window framing a blossom branch and snowy peaks, a potted flower on the sill | **View windows** | town and city buildings | → route building polish |
| 7 | A bull-headed brute in a dark pillared maze; a door key item, a "9/10" counter, three glyph lamps over a sealed door, a boss bar with phase pips, a red charge lane on the floor, and a "TAP SPACE — BREAK THE FALL" prompt after a throw | **The Turning Halls** gate and **Old Ironbrow** | gates (§9), bosses (§10) | this section (29g), bosses thread to model |
| 8 | A town under snow with a "season changes in 00:05, spring is coming" notice, then the same town in spring: lotus pond, pavilion, blossom, harbour | **Seasons** | a new world system | this section (29h) |

### 29b. The heavy hit recipe (clip 2) **[Built 2026-12-19, compiled, not yet seen in game]**

Built in `skills/HitJuice` (`meleeImpact` with the weapon, its class and the move; `Rim`; smear; falling embers or chips), `client/HitFeelRenderer` (flinch tilt, step back and knee dip about the feet, hot or dusty rim tick), a new `FLINCH` visual kind (appended to `ClientSkillVisuals.Kind`), `client/EnemyReactions` (blood layer gate) and `combat/hit/HitFeelLayers` (`/pz feel layers <digits|all|none>`, per player, not saved). Skill hits flinch too, with no rim. Flinch and flash follow the `hitFlash` client option.

The clip adds one layer at a time to the same axe swing and shows how each one sells weight. We already have most layers (`HitJuice.meleeImpact`: hitstop, white flash, sparks, camera shake; §10 blood types). What we take is the **order and the balance**, plus the two layers we lack.

- **Layer 1, hit reaction + hitstop.** We freeze the attacker's pose; the clip also throws the **victim's whole body** away from the blow (head snaps, knees buckle on a heavy). Ours: a directional flinch pose on every jointed mob and NPC, picked from the hit's direction (front, left, right, back) and weight (light: head and shoulders; heavy: a step back and a knee dip; finisher: a stagger). Bosses with super armour only flinch the struck part.
- **Layer 2, flash + shake.** Ours stays a white flash (the System's colour), but heavy and finisher hits add a **one-tick red-hot rim** on the victim for blades that cut and a dust-grey rim for blunt weapons, so the flash also says what hit. Shake stays heavy-only.
- **Layer 3, blood.** Built (§10). Tune the burst to leave the wound in the swing's direction and scale with weight, not with damage.
- **Layer 4, slash + sparks.** The clip's bright one-frame streak along the edge's path, plus embers that **fall** after the burst. Ours: a 2-tick smear in the weapon's material colour (steel white, bone ivory, wyvern bone ember) and sparks that arc down with gravity.
- **A/B toggle:** `/pz feel layers <1-4|all>` turns layers on and off live so the owner can feel each one, the same way the clip teaches it. Cheap, and it makes every future tuning pass faster.

### 29c. Spear moveset v2 (clip 4)

Our spear has three lights, a heavy, a charged heavy, a running, a jumping and a plunge attack, all thrusts and one sweep. The reel shows how a long weapon earns its reach with **movement**. Ours, in our own colours (no teal crescents: the trail takes the spear head's material tint):

- **Wheel** (charged heavy alternative, hold longer): the spear spins overhead, then behind the back, hitting all round in a `RING` twice. Super armour on the second turn.
- **Vault Kick** (dodge + attack): plant the butt, swing round the shaft and kick, landing past the target. Counts as the dodge's i-frames, ends behind them.
- **Low Reap** (crouch + heavy): a kneeling sweep along the ground that **trips** (knockdown on small mobs, poise damage on big ones). It's the spear's answer to fast low enemies.
- **Cast and Close** (a skill, not a basic move): throw the spear; press again within 3 s to dash to where it struck and pull it free with a cut. If not pressed it returns on its own after 3 s; empty-handed until then. Needs a thrown-spear entity.
- **Each move** gets full first- and third-person poses (AGENTS.md rule), uses the five-phase timing in `.agents/skills/game-feel`, and stays data-driven in `movesets/spear.json`.

### 29d. The Field of Left Blades (clip 1a)

A rare Bloodmoon Steppe landmark: a low hill of blood grass where hundreds of old weapons stand point-down, the place hunters of a lost age came to lay down their blades. Ours swaps the clip's swords-only hill for **mixed weapons from every class** (spears, axes, staves, broken greatswords), each rusted or bone-pale, and replaces the vortex sky with the steppe's own red sky. A few are **Left Blades**: pull one (once per player) and you get a worn old weapon with one fixed trait and a line of the owner's last words in the tooltip. Pulling more than one per visit wakes the field's warden (a mini-boss to be designed). Fits §21b's crafter road: Left Blades are good reforging bases.

### 29e. The pedal cart (clip 3)

The clip's charm is the long straight ride with the view rolling past. **→ route:** the boardwalk itself (a timber sky road between Cloud Sea Peaks towns) belongs to the cities/continents thread, and the cloud sea under it to the atmosphere thread. One thing for transport to consider: a **pedal cart** (a hand-pumped rail cart) players can buy in Tier 1–2 towns to ride the rail lines between stations without a ticket, slower than the train, with a first-person handlebar view and a camera bob tied to speed.

### 29f. The Quiet After and the Lingering (clip 5)

The edit's mood is loneliness in a pretty world: nature has won, nobody is left, and one person who should not be there is.

- **The Quiet After** (a red gate world, A rank): our world's own near future, long abandoned. Power lines over wheat fields, a leaning lighthouse on a dry sea bed, a white chapel in a sea of wild flowers, chunks of street lifted into the sky and hanging still. Hardly any monsters at first; the danger is the hazard (§9 red worlds): the longer you stay, the more of the world **fades** (blocks greying, sound dropping out), and you must finish before it takes you. Changed from the clip: no anime character or town, our own palette (faded pastels, not the clip's saturated blue sky).
- **The Lingering:** a pale girl who appears only at the edge of your view in the Quiet After, and talks if you stop moving. She is the last memory of the people who lived there. Her few lines (`TODO(claude-text)`) carry the world's story and lead to its boss. Story fit: a hint toward §24's lore of what gates do to worlds.
- **System glitch moment** (§11): the clip's blue overlay with floating plus signs. Ours: once, when you first enter the Quiet After, the System's blue window tears and repeats a line, the only time the System seems unsure.

### 29g. The Turning Halls and Old Ironbrow (clip 7)

The clip's structure works: find the key, light the door, enter the maze, the boss hunts you through it, then the arena. Ours:

- **The Turning Halls** (a gate dungeon theme, C to B rank): a labyrinth of tall dark pillars and meander-carved floors. Three **lamp seals** over the arena door, each lit by a lamp-stone found in the maze. The maze walls **shift** a quarter turn each in-game hour, so a map drawn on one visit is wrong on the next.
- **Old Ironbrow** (the boss): not a minotaur. A blind, horn-crowned **stone jailer** who once kept the maze, with a ring of keys hanging from its belt. It hunts **by sound** in the maze phase: running and fighting draw it, sneaking does not. In the arena it charges, grabs and throws.
- **Our rules change two things from the clip.** No floor warning lanes (§10 and game-feel: no warning overlays): instead its past charges leave **scored grooves** in the floor, so the player can read its paths, and the charge has its own scrape and bellow. No "TAP SPACE" prompt: instead a **landing roll** (dodge within 6 ticks of hitting the ground after a throw) skips the knockdown for every throw in the game, taught once by the Hunter's Road guide.
- **Boss bar phase pips** like the clip's are a good fit for `FloorBossController`'s multi-bar bosses. Ours: small diamond pips under our bar, one per bar left. **→ route** to the bosses thread for the model and the bar art.

### 29h. Seasons (clip 8)

A new world system; nothing like it exists yet.

- **The cycle:** spring, summer, autumn, winter, each a set number of in-game days (proposed 7, a gamerule `projectzero:seasonLength`, 0 turns seasons off). A System notice counts down the last minute before a change, in our System window style, not the clip's leaf banner.
- **The look:** grass and leaf tint moves by season (fresh green, deep green, gold and rust, grey-brown); in winter snow settles on the surface over a day in cold and temperate biomes and melts over a day in spring; ponds freeze at the edges; blossom trees flower only in spring and drop petals; autumn leaf-fall particles (§23h). Warm biomes only shift a little; deserts and jungles keep their look.
- **What it changes:** crops grow faster in spring and summer, stop in winter outside greenhouses; some mobs and gates are seasonal (frost gates more common in winter); NPC Life Moments get seasonal ones (snowball fights, spring market, harvest festival, the year's-end lantern night); the tavern menu changes.
- **Cost:** tinting is client-side and cheap; snow cover and melt touch blocks and must be spread over chunk ticks, never in a sweep. **→ route** the sky and weather side (winter fog, spring rain) to the atmosphere thread.

### 29i. Build order and who does it

1. **The heavy hit recipe (29b)** first: small, touches every fight, and builds on code that exists. Directional flinch poses, the coloured rim, the falling sparks, the smear, `/pz feel layers`.
2. **Spear moveset v2 (29c):** Wheel, Vault Kick and Low Reap are data and poses; Cast and Close needs a thrown-spear entity, so it comes last.
3. **Seasons (29h):** needs the owner's yes on season length and on snow cover touching blocks.
4. **The Turning Halls (29g)** with the next gate themes, the landing roll with it.
5. **The Field of Left Blades (29d)** with the next landmark batch.
6. **The Quiet After (29f)** after the next red gate world is chosen.

**Routed, not built here:** wrist ring and pool for the Upturned Palms (§28), dragon graves (§24g), Tier 4 sky docks (cities), cloudwalks and cloud seas (cities and atmosphere), pedal cart (transport), view windows (building polish), boss bar pips and Ironbrow's model (bosses).

**Open questions for the owner:**
- Which to build first: the heavy hit recipe (proposed), the spear moves, or seasons?
- Seasons: 7 in-game days each? Should winter snow really settle on blocks, or only look white (tint only, cheaper)?
- The Quiet After: our world's future (proposed) or another world entirely?

## 30. The mob wave: lifestyle, nature, dungeon, overworld and summons (owner idea 2026-12-20, defaults approved) **[Built 2026-12-20, compiled; not yet seen in a game client]**

A new set of 34 creatures apart from the Phase 2 roster. Summons take only the *feel* of graded summons from hunter manhwa (grades, a weak-looking summon hiding a grade above S, evolution lines); every name and design is our own. Proposal: Claude Doc "Project Zero: new mob wave proposal". The owner approved the recommended answers: hidden grade **Off-Scale**, contracts for **Beastcaller, Packlord and Gravewarden**, lifestyle animals live in towns.

**Code:** `com.projectzero.wave` (registries `WaveEntities` / `WaveItems`, hooked by one line in `ProjectZero`), `wave/base` (shared bases with one synced action for animations), `wave/summon`, `wave/life`, `wave/nature`, `wave/hostile`, client in `client/wave` (`WaveModel` animates every mob from its part names, `WaveRenderer` adds glow and Rift-touched skins). Models and textures: `tools/mobs/wave.py` (writes `client/wave/WaveLayers.java`). Data: `tools/mobs/wave_data.py` (attacks, affinities, loot, biome spawns, item models, lang in `assets/projectzero_wave/lang`).

### 30a. Summons
- Grades F to S plus Off-Scale. An Off-Scale summon shows a false grade (F? or S?) until form II.
- Bind a **Summon Contract** (summoner jobs only) to add the summon to the companion roster; it levels, takes stat points and gear like any companion. Forms at companion level 1 / 10 / 25.
- **Summoner's Sigil**: use to call a summon for mana (swap to the next if one is out), sneak-use to send it back. One out at a time. A fallen summon rests 60 s.
- Roster: Inkling (Off-Scale: Inkling > Inkshade > Brushwyrm; copies your hits, then binding seals), Spirit Hound (C; fire, then a Strength howl; also what Pack Howl calls now), Bramble Golem (B tank; taunt, root slam, damage cut, healing), Lantern Choir (B; soul bolts, then a healing halo), Glass Kestrel (C scout; marks foes: glow and +15/20/25% damage from you and your summons), Mendmoth Swarm (C healer; heals, cleanses, regeneration), Echo Knight (Off-Scale: takes the strength of the strongest foe you recently killed; lifesteal, blade shards).

### 30b. Lifestyle (towns)
Furrowback (milk, ride it at a walk), Downhen (eggs, feathers, slow fall), Burrwool (shear; wool colour by climate, regrows after grazing), Hearthkit (tame with fish, sits, defends, hunts nibblers), Postwing (circles town squares, feather gifts), Granary Nibbler (night pest that eats crops back), Packstrider (chest of 27 slots, lead it). `WaveTownLife` tops towns up to 10 animals while a player is inside, never closer than 20 blocks to them.

### 30c. Nature
Bracken Doe, Shardhare (burrows away), Glowshell Snail (hides in shell), Stiltwader (flock lift-off), Steam Toad (steam puffs), Shoot Badger (digs up finds), Glimmerfin (schooling fish, not bucketable), Petal Wisp (leads you to hidden containers), Driftmote (ambient). Born near corruption (24 blocks past a zone's edge), the six land animals turn **Rift-touched**: violet cracks, more health and damage, and they attack.

### 30d. Dungeon and overworld hostiles (Phase 2 attack framework)
Coffer Maw (chest mimic), Delve Eel (swims through the floor), Hushfang (hunts by sound: sneak past it), Cinderling (fire imp, spits cinders), Rotspinner (poison, web spit), Glyph Warden (rebuilds once unless a blunt blow breaks its core), Riftleech (drains mana). Overworld: Cliffcaller Harpy (mountains; dives, calls the flock), Duskprowler (night pouncer), Brine Scuttler (beaches; flip it with an axe or mace), Vent Skink (hot lands; spits fire). Gate pools in `WaveGatePools`.

## 31. Legendary classes, sword cultivators, wild spawns and wyrm nests (owner idea 2026-12-21) **[Built 2026-12-21, compiled and checked on a headless server; not yet seen in a game client]**

Owner list: "other legendary classes like sword saint, saintesses, heavenly demon", "cultivators as jobs", "flight with swords", "natural spawns of mobs", "nests for dragons". Every name below is our own; the archetypes (the sword saint, the saintess, the heavenly demon, the sword-riding cultivator) are genre ideas, not copied characters.

### 31a. Three legendary job lines
Rolled like every legendary job (§5, §6: the LEGENDARY column of the shard weights), each with one signature skill and an advanced form (§5) with its own. Each skill changes how you fight a boss, not just how hard you hit, and each has a readable tell.

| Base (legendary) | Skill | Advanced form | Skill |
|---|---|---|---|
| **Edgesage** (the sword saint) | **Severing Draw**: blade stays sheathed for 8 ticks while a thin line of light marks the cut (the tell), then one draw cuts everything 14 blocks along it; heavy poise damage | **Edgesaint** (+4 AGI, +3 STR, +2 SEN) | **Heaven-Parting Arc**: forehand, backhand, leaping overhead; each throws a crescent of sword light that flies 20 blocks |
| **Hallowed** (the saintess) | **Sanctum Hymn**: an 8-block dome of light for 8 s where it is cast: allies heal and shed one harmful effect each second, the undead and withered burn (Sun ailment), every hostile is pushed to the edge. Holds ground in a boss arena | **Living Saint** (+4 SEN, +3 INT, +2 VIT) | **Vow of Ten Lights**: for 30 s the caster and every player within 10 blocks refuse one killing blow and rise at 30% health in a burst of light (long cooldown, 90 s) |
| **Heavenscorn** (the heavenly demon) | **Heaven-Scorning Palm**: a crimson palm print opens 6 blocks ahead (the tell), half a second later a giant palm of demon qi slams it: drags in, pins (slowness), staggers | **Heavenscorn Tyrant** (+4 STR, +3 VIT, +2 AGI) | **Blood Demon Ascension**: 12 s frenzy: Strength II and speed, melee heals 15% of the damage and bursts 40% of it on enemies within 3 blocks of the target; the qi eats 1 HP a second (never below 1 heart) |

Hallowed and Living Saint boost Sun magic (§10a). Code: `jobs/legendary/LegendarySkillBehaviors`, lasting parts in `LegendaryEvents`.

**[Idea]** Monarch-route tie-ins for later: an Edgesaint who masters a sealed blade (§28d), a Living Saint whose vow can be taken by a Monarch (§24), a Heavenscorn tie to the Hanging Mist Sect's rivals (§22c); Sword Cultivators trained by the Sect (§22c). Not built.

### 31b. Sword cultivators and sword flight
**Sword Cultivator** (rare) → **Sword Ascendant** (rare advanced, +3 AGI, +3 SEN).
- **Sword Flight** (toggle): the sword lies flat under your feet and you fly on it (server-run ability flight, flying speed 0.08). It costs 12 mana to take off and 3 mana a second; you step off when you land, double-tap jump, cast again, run out of mana, touch water, mount something, or take a hit of 6 damage or more (thrown off, slow falling for 3 s). Creative players keep their own flight. State lives in the player's saved data, so a crash mid-flight resumes safely.
- **Myriad Sword Array** (Ascendant): 6 swords circle the shoulders for 10 s; every 0.6 s one flies at the nearest enemy you can see within 16 blocks.
- Animation: cast poses for both skills; while riding, a side-on balance stance in third person that rocks with the blade, and the hands drift out and rock in first person. The sword is your own held sword if you hold one, otherwise a plain steel blade, drawn for everyone in sight (`SkillVisualPacket` kinds `SWORD_RIDE` / `SWORD_ARRAY`, protocol 59).

### 31c. Natural spawns
The wave mobs (§30) and the Phase 2 overworld mobs already spawn in the wild. Added: hobgoblin war bands in the Baobab Savanna and Tsingy (spearmen, shieldbearers, a rare captain), Duskborn patrols in the Mana Wastes (blades, archers, hexweavers, a warden, a rare spellblade), and mist wraiths around the Sky Pillars. All use monster light rules. Dungeon-only, tower, guild and red-gate mobs stay where they are.

### 31d. Wyrm nests
Each wyvern and drake kind (§26d) has a nest feature in its own biomes: a shallow bowl of the kind's materials with a raised rim, woven branches, bones, two to four eggs of its kind, and an adult guardian (half the nests also hold a young one). Gloomhollow nests in cave chambers (any overworld biome), Reedmire in the Sunken Marsh, Rimecrest in the Crystal Tundra and Ice Cathedral, Cragback on the Sky Pillars, Shattered Plateau and Tsingy, Cinderhorn in the Bloodmoon Steppe and Geyser Basin, the Stormthread Serpent high (y 120+) in the Cloud Forest and Skyfall Isles. Nests skip steep ground and stay 48 blocks clear of towns; each fits inside the 3x3 chunks round its origin. Code: `mobs/drake/nest/WyrmNestFeature`. **[Planned]** nests for the larger dragon kinds once they have their own models.

## 32. Ten clips and a painting: a mace and shield, a four-winged dragon, spring chains, tracery and a lost empire (owner reference set 2026-12-21) **[In progress: SpringChain and the menace loom built 2026-12-21; lore folded into §24c]**

Owner, 2026-12-21: *"heres some videos use it as learning set, inspiration, integration, building skill etc etc"*, and earlier the same day: *"for inspiration you dont need to change colors or blocks or shapes just change a few details and for terrain none at all just make sure it adapts our biomes."*

Ten clips and one image: a snowy steep-roofed manor in a pine wood, a cinematic of an "Oaken Empire" raising a colossal tower and golem armies, an Unreal time-lapse of rocks dressed round a coastal castle, a jungle gorge with a plank bridge and a waterfall, a Maya dragon-rigging breakdown, a Gothic window tutorial, a giant ring portal in torn-up land, an anime mace-and-shield moveset, a dragon-riding flight edit, a four-winged dragon flight cycle, and a side-by-side of a Minecraft build made from an old winter painting of a town gate tower. Claude read 12 to 24 stills per clip. **The audio was not heard**; the only words read are on-screen captions. Rule for this batch (owner, above): keep the look, change a few details and every name; terrain ideas are taken as they are and fitted to our biomes.

Items marked **→ route** belong to work that already exists and are notes for it, not new builds.

### 32a. What the clips show and where each goes

| # | Clip (what it shows) | Becomes | Where | Owner |
|---|---|---|---|---|
| 1 | Snowy pine forest, a tall manor of pale plank and dark slate with a pointed spire, snow on every roof edge, warm windows, a small graveyard and broken fences, fog | **Hollowpine Manor**, a lone abandoned manor landmark | Crystal Tundra / snowy taiga edges | this section (32e) |
| 2 | "The day the Oaken Empire arrived": stone-head bridge pillars, a temple carved into a cliff, a colossal tiered tower with cable stays, a white colonnade wall, rows of golems in a vast arena, a dark golem stepping out; captions "they made us part of their vision", "we will never need protection again" | **The Unfinished Spire** and the **Warden Legions**: a lost empire that built a tower and a golem army instead of Hunters | story (§24), mesa/desert landmark, a red gate world | this section (32f); story → route §24 |
| 3 | Unreal: "6 hours of placing rocks and walls", boulders and cliff pieces layered round a hill, then a castle on an island with a long arched causeway and snow peaks behind | **Rock dressing** (layered boulders, trees in the gaps) for every structure that meets terrain, and an **island keep with a causeway** | settlements, landmarks | building skill (32h); keep → route landmarks |
| 4 | Jungle gorge, low-poly then detailed: a plank bridge with rope rails over teal water, a cave mouth, a waterfall with mist at its foot, ferns, light shafts | **Gorge crossings**: rope-rail plank bridges and waterfall mist in our jungle and cloud forest gorges | worldgen, ambience | → route landmarks/terrain; mist particle here (32g) |
| 5 | Dragon rigging: one bone chain head to tail, simple FK controls, then a spring solver per chain (stiffness, damping, gravity), repeated for legs, mane, whiskers and cloth | **`SpringChain`**: one reusable spring for every tail, neck, mane, banner, cape and strap | client models | this section (32c) |
| 6 | Gothic windows: a real tracery window broken into shapes, sketched in wool, then rebuilt with walls, stairs, slabs, shelves and trapdoors; a rose window and a spire | **Tracery stamps**: a small library of lancet and rose windows | grand cathedral (§16j), shrines (§28), the Spire | building skill (32h) and → route cities |
| 7 | A giant stone ring with a swirling violet portal, the land around it torn up in tilted slabs, floating chunks, vines and chains, golden clouds | **Torn gates**: S-rank and red gates rip the ground up round their ring as they age | gates (§9), gate aging | → route gate aging |
| 8 | Mace and kite shield, cape: running leap into an overhead slam with a dust burst, wide horizontal crescents, a shield bash, a spin, a plant-and-pivot, the shield swung off the back | **Mace and shield moveset** | `movesets/mace.json`, §26a | this section (32b) |
| 9 | Flying a dragon: diving through clouds, sun rays, speed lines, skimming dark water, a glowing ring burst, a red banner streaming from the saddle | confirms §23 riding; adds a **saddle banner** | wyvern riding | → route riding (banner allowed now, owner rule above) |
| 10 | A pale four-winged dragon's flight loop: a long front pair and a shorter rear pair beating out of step, spiked crest | **The Hailwing**, a four-winged drake kind | §26d dragon kinds | this section (32d) |
| 11 | Image: a Minecraft gate tower built from an old winter painting: brick tower over a big arched gate, a ladder to a side door, a stepped-gable house beside it, a snow-covered market lean-to | **Painting to build** method, and a **Tier 2 gate tower** with a stepped-gable house | building skill (32h), Tier 2 walls | → route settlements |

### 32b. Mace and shield moveset (clip 8) **[Built 2026-12-21. Code: `WeaponClass.MACE`, `WeaponClassRules`, `data/projectzero/movesets/mace.json`, `MoveSet.{shieldBashMove,afterRollMove}`, `MoveDef.{leap,shockRingRadius,riposteWindow}`, `ParryService.openRiposteWindow`, `DodgeService`/`ClientDodgeHandler` after-roll window. Poses (Claude): `MACE_CHOP`, `MACE_BACKHAND`, `MACE_CRESCENT`, `MACE_LEAP_SLAM`, `MACE_SHIELD_BASH`, `MACE_PIVOT_SWEEP` from `tools/anim/weapon_poses.py`; the shock ring uses `HitShapes.isValidTarget`]**
Today a vanilla mace counts as a hammer (`WeaponClassRules`). A one-handed mace with a shield in the off hand gets its own class and `movesets/mace.json`, all moves in the five-phase format (§26a):
- **Light chain (3):** short overhead chop, rising backhand, a wide flat crescent that sweeps the front 150°. Each hit does the hammer's guard-break poise.
- **Heavy:** run-up leap into an overhead slam; ground dust ring and a small shock ring that staggers anything within 2 blocks. Uses the heavy hit recipe (§29b).
- **Shield bash** (attack while guarding): a short shove that knocks back and opens a 0.5 s riposte window.
- **Pivot sweep** (attack after a roll): plant, spin once, sweep 360°.
- Without a shield the mace still works, with no bash.
- Detail changes from the clip: no cape tied to the moves; the shield stays our `HunterShieldItem` look.

### 32c. SpringChain (clip 5) **[Built 2026-12-21: `anim/SpringChain` (`Joint`, `Links`); wyrm neck and tail moved onto it with identical numbers]**
`WyrmModel` already lags necks and tails through the entity's own spring links. Lift that into one client class, `client/anim/SpringChain`: a list of joints with `stiffness`, `damping` and `gravity`, driven by the parent bone each frame, settled each tick. Use it for wyrm necks and tails (replacing the inline maths), manes and whiskers of the Stormthread Serpent, the Hailwing's crest and rear wings, saddle straps and the new saddle banner (clip 9), player capes when we add them, and tree-top sway for giants. Numbers live in the rig (`WyrmRigs`), not the solver.

### 32d. The Hailwing (clip 10) **[Built 2026-12-21. Code: `mobs/drake/HailwingDrakeEntity`, `WyrmKind.HAILWING`, `WyrmRules` flight tuning, `WyrmNestFeature`, `hailwing_drake_egg`, `hailwing_drake_spawns.json`. Rig (Claude): `tools/mobs/wyrms.py` hailwing_drake, wyvern-style walking wing-arms plus a `_rear` wing pair folded on the back (`WyrmRigs.Rig.rearFold`), beating a quarter cycle behind in `WyrmModel`]**
A four-winged drake for the Crystal Tundra and Rimewatch heights. Front wings long and narrow, rear wings a third shorter; the rear pair beats about a quarter cycle behind the front, so it never stops lifting. Pale blue-grey hide, a split ice crest, frost breath in short puffs. In a glide all four lock flat. Built on `AbstractWyrmEntity` (§26d) with a 4-wing rig in `tools/mobs/wyrms.py`; inspiration follows the owner's How to Train Your Dragon rule (look, movement, habits), never a copy. Changes from the clip: different head and crest, different wing-finger count, our colours on the belly.

### 32e. Hollowpine Manor (clip 1)
A lone manor in snowy pine woods, abandoned: pale planks, dark slate roofs, a spired tower, snow lips on every eave, a few still-lit windows. A small fenced graveyard behind it, broken fences, fog. Inside: a dusty hall, a hidden cellar with a gate seed that opens at night. Same blocks and look as the clip; our details: a second smaller tower, a broken greenhouse, a different floor plan.

### 32f. The Unfinished Spire and the Warden Legions (clip 2)
Lore: before the Gates, an empire tried to make Hunters unnecessary. It built golem legions and a tower meant to reach the sky, and both were left unfinished when the Gates opened. Pieces:
- **The Unfinished Spire:** a colossal tiered tower (100+ blocks) on a mesa, with scaffold and cable stays at its broken top. A late-game landmark you climb.
- **The Legion Field:** a red gate world, rows of dormant stone wardens in a vast sunken arena that wake in waves.
- **Cliff-carved temple fronts** as dungeon entrances in mesa and canyon biomes.
- Owner 2026-12-21 ("whatever enriches the mod"): folded into the story as **the Wardwright Dominion**, §24c.

### 32g. Small things
- **Waterfall mist** *(built 2026-12-22, §35)* at the foot of tall falls (clip 4): a soft white particle puff where falling water meets a pool. Cheap, client only.
- **Saddle banner** (clip 9): a cloth strip on the wyvern saddle, driven by `SpringChain`.

### 32h. Building skill
The method the clips teach (break a reference into shapes, sketch in wool, build in slabs/stairs/walls/trapdoors, layer rocks and plant into the gaps, build from paintings) is written up as `.agents/skills/build-from-reference/SKILL.md` for every AI that builds structures or templates.

### 32i. Build order and who does it
1. **SpringChain (32c)**: Claude, small, client only, improves every wyrm at once.
2. **Mace and shield moveset (32b)**: Gemini prompt `.agents/prompts/gemini-mace-and-hailwing.md` part 1 (code), Claude poses and polish.
3. **The Hailwing (32d)**: Gemini entity code (same prompt, part 2), then Claude's 4-wing model and animation.
4. **Hollowpine Manor (32e)** with the next landmark batch.
5. **The Unfinished Spire (32f)** after the owner confirms the lore.
6. The saddle banner (waterfall mist is done, §35) whenever a related thread is open.

Owner 2026-12-21: "ill go with the recommended whatever enriches the mod", so this order stands and the lore is in the story.

### 32j. The menace loom (owner clip 2026-12-21, sent after this set) **[Built 2026-12-21]**
Owner: the clip of a fiery wing-walking dragon towering over the player "is what i thought of when we were using the wing arches to crawl, like being a menace vibe". The clip shows the dragon reared up high on its planted wing-arms, a ridge of spines, the neck curling down over the player, and a temperament card (aggression, bravery, nerves) with "approach slowly, weapons away". What we take: a **threat display**, not a change to any walk (the Ember Wyvern's own wing-walk stays as it is).
- **When:** a wild adult on the ground rears up once (`WyrmHabit.THREAT_LOOM`, 2.5 s) before it attacks a player it has not fought yet; stay and it attacks when the loom ends, back off and it lets you go. Passive kinds (Gloomhollow, Reedmire) also loom at an armed or sprinting player inside 10 blocks but never attack for it. Revenge and nest guarding skip the warning. A warned player stays warned for 30 s. Numbers: `WyrmRules.LOOM_*`.
- **Pose (`WyrmModel`):** body reared on the planted wing-arms (front legs on drakes), the wing bones past the elbow half open into a membrane mantle, neck rising at the base and hooking down at the tip, jaws open with a tremble, a slow side-to-side weave, hind legs braced, tail raised and lashing. A growl as it rises, a hiss and a puff of smoke at the top.
- **Later:** the other habit poses (`WyrmHabit` TODOs: sniff, bask, preen, play bow, startle...) use the same blend pattern; a temperament stat for each wild wyrm (aggression, nerves) could scale how long it looms.

## 33. The deep sea, the hydra and the mythic bestiary (owner idea 2026-12-21) **[In progress — step 1 built (code), 2026-12-21; art/sounds still Claude's]**

Owner, 2026-12-21: *"maybe we can take inspiration from subnautica for sea monsters and also add a hydra, and other mythological beast and chinese beast inspiration"*. Same day, the reference rule: *"you dont need to change colors or blocks or shapes just change a few details and for terrain none at all just make sure it adapts our biomes."*

**Pillars and feel.** Bosses are fights; growth is earned. The sea should give **dread** (you hear the big thing before you see it), **curiosity** (glowing life, a reef on a whale's back, a mirage island) and **mastery** (burning a hydra's stumps in time, knowing which zone you can survive). The myth beasts add **wonder**: not everything old and huge is there to be killed.

**What we take from the sea-survival game we name only as an idea source:** the sea in **depth layers** that get darker and more dangerous the deeper you go; **leviathans** that roam rather than wait in lairs and announce themselves with a call; **gentle giants** you can stand on; bioluminescence; air as a resource. **What we never take:** names, creature designs, silhouettes, sounds, biome names or the story. Every creature below is our own (AGENTS.md §3), and each says what was changed from its seed.

**Terrain: none at all.** Following the owner's rule, nothing in this section adds or reshapes terrain. Sea zones are read from the biomes and water we already generate (vanilla oceans, Karst Tower Bay, sea stacks, ocean ravines and underwater caves). New lairs are structures dropped into existing terrain, like every lair before them.

**What already exists and stays** (this section builds on it, it doesn't repeat it): the Mire Hydra row (§22d, expanded in 33d), the Coil Beneath the Bay (§22e), the Lanternwhale (§28c), sea gates (§9), Glimmerfin schools and the Brine Scuttler (§30), Ninelamp the lantern fox, the Moss-Shell Sleeper (black tortoise) and Hoarfang (white tiger) for Chinese myth, Varghast, Trimaw, Nithrak, Goldhide, Needlequeen, Saltgaze, Stormroc, the Rime Jarl, the harpies and the giants for the Norse and Greek ones. Dragons stay under the How to Train Your Dragon rule (§26d) and are not part of this section.

### 33a. Sea zones (no terrain change) **[Built, code — 2026-12-21: `sea/SeaZone`, `sea/SeaRules`, `sea/SeaEvents`, `sea/SeaGrab`, `sea/SeaLeviathanTracker`, `wave/base/WaveSwimmer`, `client/sea/SeaFog`, `sea/TideglassHelmItem`, `sea/GillrootDraughtItem`]**

A helper, `sea/SeaZone.of(level, pos)`, names the zone of any water block from its biome and the **depth of water above it** (surface y minus the block's y) and the **distance to the seabed**. Mobs spawn by zone, the music and ambience change by zone, and the water fog thickens by zone. Thresholds live in `SeaRules`.

| Zone | Where (existing biomes) | Depth | Light | What it feels like |
|---|---|---|---|---|
| **Sunlit Shallows** | Karst Tower Bay, warm and lukewarm ocean, beach water | 0–12 | full | clear water, schools, coral, the first small predators |
| **Kelp Reaches** | ocean and cold ocean (vanilla kelp) | 0–24 | dimming | kelp walls, ambushers in the sand and the kelp |
| **The Blue** | deep ocean, deep lukewarm and deep cold ocean | open water over a floor 24+ down | dim blue | big open water, gentle giants, the first leviathan calls |
| **The Drop** | ocean ravines, underwater caves, any water more than 36 below the surface | 36+ | dark | bioluminescence only, the worst things live here |
| **Frozen Reaches** | frozen and deep frozen ocean | any | grey-white | under-ice swims, air holes in the ice, cold drains breath faster |
| **The Outer Deep** | any deep ocean more than `SeaRules.OUTER_DEEP_RADIUS` (proposal 9,000) blocks from the continent's centre | any | dark | the continent's edge; the Veilwyrm hunts here (33c) |

**Rules that come with the zones:**
1. **Sound first.** Leviathans have a call heard up to 128 blocks away, positional, louder as they close. No marker, no overlay, no compass ping (game-feel rule). A player who knows the call knows to leave.
2. **Bioluminescence.** In the Blue and below, sea creatures render their glow layer at full bright (the `WaveRenderer` glow path), so the dark has points of light that move.
3. **Water fog by zone.** Client fog distance shrinks zone by zone (Shallows vanilla, Drop about a third). Night Vision and a Conduit still help, which keeps vanilla tools useful.
4. **Air.** Vanilla breath stays. New: **Puffbells** refill it (33b), a **Tideglass Helm** (helmet, craft from Moorback barnacle shell + glass + Prismarine) adds 30 s of air and lessens the fog one step, and the herbalist sells a **Gillroot Draught** (3 minutes of water breathing). Frozen Reaches drain breath 1.5× unless the player is under an air hole.
5. **Boats are not safe.** A leviathan that grabs (Hollowcry) can take a boat: the boat breaks, the rider is dropped into the water, the boat drops as an item.
6. **No terrain griefing.** Sea creatures never break blocks; anything that looks like it (a whirl of sand, a burst of coral) is particles.

### 33b. Sea creatures **[Built, code — first wave 2026-12-21: `sea/SeaEntities`, `sea/mobs/{Puffbell,Lanternray,SiltSnapper,Kelpwarden,Platehead,Lampsnuffer,Hollowcry,Moorback}Entity`, `sea_wave_spawns.json`, `moorback_cache.json`. Art 2026-12-21 (Claude): six wave models in `tools/mobs/wave.py`, Hollowcry/Moorback in `tools/mobs/sea_giants.py` + `client/sea/{Hollowcry,Moorback}Renderer`, item icons + Tideglass armor in `tools/textures/sea_items.py`. Review fixes: leviathan region claims (one per region, saved home anchor), grab drag no longer compounds, peaceful sea life stays on Peaceful. Sounds are vanilla chains in sounds.json. Riftfin/Veilwyrm/Tidegrasp still planned]**

Ranks are where each usually appears; the usual one-rank-higher rare variant applies. Kind **Aquatic** (weak Storm / resists Sun) unless the row says otherwise.

| Creature | Seed (role, never design) | Zone | Rank | Look (our own) | Behaviour |
|---|---|---|---|---|---|
| **Puffbell** (peaceful) | an air-holding fish | Shallows, Kelp, Frozen | — | a slow, glassy bell-jelly with an air bubble trapped inside, pale pink rim lights | swim into it and it pushes its air bubble out: +6 bubbles of breath, then it drifts off and refills over 60 s. Harming it pops the air away. |
| **Lanternray** (peaceful) | a glowing gentle grazer | the Blue, the Drop | — | a manta-like ray with two rows of soft amber lights along its wing edges | follows a swimming player for a while, lighting the water around them. Some swim home to an underwater cave with a sunken cache (a guide, never a marker). |
| **Silt Snapper** | a sand ambusher | Shallows, Kelp floors | D | a flat, mottled fish-lizard with a wide hinge jaw, only the eyes show above the sand | lies buried (`HIDE`, like the Delve Eel); lunges when a player swims within 4 blocks over it; misses leave it stuck in the open for 1.5 s (the punish). |
| **Kelpwarden** | a kelp-forest patroller | Kelp Reaches | C | a long-necked seal-eel, dark green-brown hide with kelp-frond fins | patrols the kelp; grabs and drags a swimmer 6 blocks into the kelp; it hoards dropped items and ore in a kelp nest that you can loot (it does not steal from the player). |
| **Platehead** | an armoured ram | the Blue | C | a heavy fish with an overlapping bone helmet and a short tail fan | rams from range; frontal hits blocked by the helmet unless Blunt; turns slowly, so you swim round it. |
| **Lampsnuffer** | a dark-zone light killer | the Drop | B | six arms, a crab-shell back, a slit eye that glows violet before it pulses | its pulse snuffs light: Night Vision and Conduit Power off for 6 s, the player's own glowing items dim, mana drained 15. Hit it in the eye during the glow to cancel the pulse (Storm interrupts it too). |
| **Riftfin** | a rift-touched blinker | around sea gates, the Drop | B | a translucent fish with violet crack-lines like the Rift-touched (§30c) | blinks short distances; its bite can blink the player 8 blocks up or sideways, often out of the water; appears in packs of 2–3 near open sea gates. Kind Abyssal. |

**Leviathans (roaming elites).** They are not lords and have no lair: they roam their zone, one per ocean region (spacing about 64 chunks, `SeaRules`). They do not reset like a boss; they lose interest and leave if the player gets out of their zone. Killing one gives its parts and a Hunter's Notes page, and another moves in after 3 in-game days.

| Leviathan | Seed | Zone | Rank | Size | Look and what changed | Behaviour |
|---|---|---|---|---|---|---|
| **Hollowcry** | the big ambush leviathan with the scary call | edge of the Blue over the Drop | A | 28 long, 3 thick | segmented pale bone plates over a dark red body, **four hooked jaw-arms** that close into a cage (not two front mandibles), a fringe of red gill-frills, two rows of small eyes, a clicking call that rises into a wail | circles far out, calls, then charges. **Grab:** the jaw-cage closes on the player, drags them 8 blocks down and shakes (damage over 3 s); a hit on the open maw or 25 poise damage makes it let go. Can grab a boat (33a rule 5). Weak point: the throat between the jaw-arms. Multipart (head, 4 body links, tail). |
| **Moorback** (peaceful giant) | the gentle reef-backed giant, with the island-whale of sailors' myth | the Blue | — | 40 long, 9 high at the back | a broad, flat whale with a **back of coral, stone and a little sand isle** with two or three small trees and a wrecked rowboat, barnacle crust on its flanks | swims a slow loop through its region, surfacing every few minutes so its isle breaks the water. Players can stand and build nothing on it (no block placement), but can loot the wreck's cache (refills each in-game week) and harvest **barnacle shell** from its flanks (regrows). Hurting it makes it dive for 5 minutes. Never fights. |
| **Veilwyrm** | the translucent leviathan at the world's edge | the Outer Deep | S | 60 long, 5 thick | glass-clear skin with its organs, spine and a slow violet heart-light visible inside, long whisker-fins, no eyes | hunts anything that crosses into the Outer Deep and keeps hunting until they leave it. Juveniles (20 long, A rank) spawn more often. Killing an adult gives the **Veil Heart** trophy. This is the continent's natural edge: the reason Hunters fly between continents (§16i). |

**Sea gate bosses.** Today a sea gate's boss is a drowned (E–C) or an elder guardian (A–S) (§9). B to S sea gates get our own instead:
- **Tidegrasp** (seed: the kraken). A rank-scaled squid-thing wedged in the flooded boss chamber's back wall, body 8 across, **eight arms 16 long** that reach through holes in the chamber walls from every side. Each arm is a part with its own health; cutting four forces the body to surface into the chamber's air pocket and bite (the punish window). Ink clouds blind (fog, not an overlay). Look: barnacled slate-blue skin, pale suckers rimmed in coral pink, one huge gold eye. Kind Aquatic. Rank scaling makes the arms longer and adds an arm grab at A/S.

### 33c. The Outer Deep in the progression

The Veilwyrm makes swimming or boating to the edge of the continent a death wish at any level below the top of the continent's band. It does **not** block anything the player needs: other continents are reached by plane (§16i), and the Outer Deep holds only the Veilwyrm, its juveniles and rare wrecks. Open question for the owner: should killing an adult Veilwyrm be a continent milestone title?

### 33d. The Mire Hydra, built out (§22d) **[Built, code — 2026-12-21: `mobs/hydra/{HydraRules,HydraHeadPart,MireHydraEntity,HydraBrazierBlock,HydraCapstoneBlock,HydraEvents}`, `client/sea/MireHydraRenderer` (bezier necks, head/elder/stump by state, jaw bites), `worldgen/MireHydraTemple{Structure,Piece}`, `/pz lair test mire_hydra`. Review fixes 2026-12-21: head states and pools synced to the client, hydra can't drown or be pushed by water, heads sit higher/further out. Brazier and capstone block models + textures in `tools/textures/sea_items.py`]**

The hydra the owner asked for already has a slot: the **Sunken Ruins Marsh** biome lord, B rank, in a drowned temple. This is its full design. Working name **Vashra, the Mire Hydra**.

- **Size:** body 10 across and 4 high, necks rise to 8 (§17d target, keep). Multipart: the body plus one part per head.
- **Look (what changed from the Greek hydra):** not a dragon with heads. A swollen, low, turtle-backed marsh body crusted in **peat, drowned roots and temple stones** it grew around, so it looks half like the ruin it lives in. Necks are long and eel-like, mottled moss-green and black with yellow belly bands. Heads are blunt, frog-wide, with rows of needle teeth and milky eyes. The **Elder Head** in the middle is bigger, horned with old root, with one gold eye. Peat-water drips from every neck.
- **Kind:** Aquatic; weak Storm / resists Blight (§22d). Blood type bog-water.
- **Heads:** it starts with **five**: four ordinary heads and the Elder Head.
  1. Each ordinary head has its own health (`HydraRules.HEAD_HP_FRACTION` of the body, proposal 8%). At 0 it is **severed**: the neck becomes a stump.
  2. A stump **regrows two heads** after `REGROW_TICKS` (proposal 240, 12 s) unless it is **cauterised** first: any Sun damage, a Burn ailment, a flaming weapon or arrow, a fire charge, or a torch or flint-and-steel used on the stump. Aquatic resists Sun damage, but cauterising is a flag, not damage, so the resistance doesn't matter.
  3. A cauterised stump stays dead for the fight. The heads cap at **nine**; at nine it stops regrowing and gets faster instead.
  4. Killing heads does not kill the hydra; the **body** has the boss bar. The body takes ×0.5 damage while more than three heads are alive (they guard it) and full damage at three or fewer.
  5. **The Elder Head cannot be severed** until the body is below 15%. When it falls, it does not die: it lies twitching and regrows the whole hydra to 40% in 20 s unless the player **seals it** by using one of the arena's **capstones** (an interactable fallen temple slab beside it, 2 s channel). Sealing ends the fight. (From the myth's buried immortal head; ours is a puzzle beat, not a cutscene.)
- **Phase 1 (5 heads):** *Head Barrage* (heads strike one after another, each with its own rear-back tell, parryable); *Neck Sweep* (two heads sweep low across the front, jump it, not parryable); *Bog Spit* (a head spits a peat glob that leaves a poison puddle for 6 s).
- **Phase 2 (body below 60%):** it sinks into the temple's flooded centre and the fight moves to the pools: heads burst up out of different pools around the arena (the body under the water is hit only through the pool it surfaces in), *Drag Under* (a head grabs and pulls the player into a pool for 2 s), *Rearing Crash* (the body rises out of the centre and slams, a wave that knocks back and staggers; long punish window).
- **Phase 3 (body below 25%):** every remaining head attacks at once in a ring; regrowth time halves; the Elder Head joins the barrage.
- **Arena:** the drowned temple, floor 60 across (§17d: 5× body), a sunken centre pool and five side pools, broken colonnades spaced wider than the body, six **braziers** the player can light (a burning brazier sets a held weapon alight for 10 s when touched with it, the in-arena way to cauterise without a fire skill) and three capstones. Arena seal and reset per lair rules (§22d).
- **Drops:** first kill: **Elder Hydra Eye** (accessory: slowly regrow health after taking damage, stops while Burned); always: **hydra fangs** (spear and dagger tips, Blight), **peat-crust plates**, **regrowth gland** (alchemy: a strong regen brew), Awakening Shard.
- **Teaching:** the Hunter's Notes page fills from the first stump that regrows, with the line "burn what you cut".

### 33e. Mythic beasts

Each beast says where it sits on the ladder (§17d) and where it lives. Continent 1 already has its five mythical beasts and is full; new world-tier beasts go to Continents 2 and 3 (§16i: 3–5 world bosses each).

**Greek, Norse and other myth**

| Beast | Seed | Tier, rank, size | Where | Look (changed) | The fight or the encounter |
|---|---|---|---|---|---|
| **Cinderwake** | the phoenix | mythical beast, S, 9 tall, wingspan 30 | Continent 3, a caldera nest | a lean, long-legged ash-grey bird whose feathers are **embers that cool to black and flare again**; no gold, no rainbow tail; a crest like a split flame | *Rebirth:* at 0 health it collapses into an **ash egg**; break the egg (health 15% of the bird, takes Frost ×2) within 20 s or it hatches at 50%. It can do this twice; the third death is real. Fire dives, ember rain, a heat shimmer that bends its projectiles. Kind Infernal; weak Frost / resists Sun. |
| **Hookwing** | the griffin | monster and pack leader, B, 3 at the shoulder | Continent 2 cliffs and high meadows (wild spawn in `shattered_plateau` **[Built]**) | eagle front half with a **hooked, crested beak** and a lynx back half (tufted ears, short tail), grey-brown with storm-blue wing bands | dives in pairs, grabs and lifts the player 6 blocks and drops them (`myth/mobs/HookwingEntity`, `myth/LiftGrab`). **Tameable later** as the first non-dragon flying mount (owner-approved 2026-12-21, after the wyrm riding work). Kind Beast. |
| **Tarnmare** | the kelpie (water horse) | monster, C, horse-sized | rivers, lakes and swamps (`sunken_marsh`, `cloud_forest`) **[Built]** | a black-green horse with a wet weed mane and gills at the throat, hooves like river stones | stands in shallows looking like a tame horse with a saddle of reeds. If a player tries to mount it, it bolts into deep water and **drags them under** (`myth/mobs/TarnmareEntity`: rider stuck 4 s, a hit breaks it). Fights with kicks and a lunging bite. Kind Aquatic. |

**Chinese myth** (the Moss-Shell Sleeper, Hoarfang and Ninelamp already cover the black tortoise, the white tiger and the nine-tailed fox)

| Beast | Seed | Tier, rank, size | Where | Look (changed) | The fight or the encounter |
|---|---|---|---|---|---|
| **Vastfin → Vastwing** | Kun that becomes Peng (the fish of the northern sea that turns into a bird the size of the sky) | mythical beast, S, Continent 2; fish 70 long, bird wingspan 90 (hill-sized under the power-scaling rule, owner-approved 2026-12-21) | Continent 2's northern sea, a ring of sea stacks | as a fish: dark slate-blue, scales like cracked ice, whisker-barbels, a fan of fins that already look like folded wings. As a bird: the same fins opened into vast storm-grey wings, a fish's tail kept as a long trailing streamer | **Phase 1 (sea):** fought from the sea stacks and the water; *Swallow:* it can swallow a player whole. Inside is a short **belly arena** (stomach walls, acid pools); hitting the stomach's heart-knot three times makes it spit the player out with a big stagger on the beast. **Phase 2 (breach):** at 50% it leaps out of the sea and **turns into the bird mid-air** (a long, unskippable-but-short transformation pose). **Phase 3 (sky):** hurricane wing-beats push players toward the stack edges, dives that throw up walls of spray, a storm that rolls in. Kind Aquatic, then Beast in the sky (weakness changes with the form: Storm in the sea, Frost in the air). Trophy: **Kunfeather Scale**. |
| **The Ninefold Flood** | Xiangliu, the nine-headed serpent whose poison spoiled the land | mythical beast, S, Continent 2; body 14 long, heads rise 16 | a flooded valley of dead rice terraces | not the Mire Hydra: **nine human-like masks** on serpent necks (stone-pale, each with a different expression), one coiled black body, the water around it green with poison | heads do **not** regrow. Instead the fight is about **rising water**: each phase the valley floods a terrace higher (temporary water, restored after the fight like break corruption) and poisoned water drains health; you fight up the terraces. Each head that dies cleans part of the water. Kind Abyssal; weak Sun / resists Blight. |
| **Gorgemaw** | the taotie, the gluttonous beast on old bronzes | dungeon boss, A–S Ember Depths gates; 7, growing to 10 | Ember Depths gates | a squat beast that is **mostly mouth**, bronze-green hide with raised spiral patterns like a cast bronze vessel, short legs, horns that curl back | it **eats**: dropped items, its own minions (heals), projectiles and **spells cast at it** (absorbs them and grows 10% bigger and stronger each time). Melee and traps win. When it has eaten five spells it vomits them all back in one burst (the big tell). Kind Infernal. |
| **Hoardmaw** | the pixiu, the beast that eats gold and never gives it back | treasure monster, C–A in gates (rare, like a treasure goblin) | any gate, 2% chance per gate **[Built]** | a small winged lion-dog with a round belly, jade-green hide, one curled horn, coin-scale chest | appears, eats the gate's ore and dropped Marks, and runs for its own exit rift; it escapes in 30 s (`myth/wonders/HoardmawEntity`). Kill it first and it bursts with everything it ate plus a Marks bonus. Never attacks. |
| **The Yearbeast** | the Nian, scared off by red, noise and fire | town event, rank of the town's tier | every town | an ox-sized beast with a lion's mane of dark red, a single blunt horn and a wide grinning mouth, gold eyes | once a year, at the **real Lunar New Year** (owner 2026-12-21; dates in `YearbeastRules`), it **attacks a town at night**. It is hurt little by weapons but **driven off by red lanterns, banners, fireworks and loud sounds**: NPCs hang lanterns and set off firecrackers, the player buys **firecrackers** and lights braziers. Drive it off and the town holds a festival the next day (stalls, food buffs, a lantern sky). |
| **Lumenhoof** | the qilin, which walks without crushing grass and appears for the just | wonder encounter (never fought) | rare, Spirit Bamboo Sea and Elderwood at dawn **[Built]** | a deer-dragon with **moss-jade scales**, a single soft antler of white wood, a mane that trails light, hooves that leave flowers | appears only to players in good standing (`myth/MythStanding`, `myth/wonders/LumenhoofEntity`). It walks with you for a minute and gives `projectzero:lumen_blessing` (luck and regen for a day). Attacking it inflicts `projectzero:lumen_curse` and drops every faction a step. |
| **Lorehorn** | the Bai Ze, the beast that knew every monster | wonder encounter (never fought) | Continent 1, Hanging Mist pillar tops in fog, after Sect rank Inner **[Built]** | a pale goat-lion with six eyes (two open), a beard of white mist and a voice like a temple bell | it **talks** (`myth/wonders/LorehornEntity`): each visit (weekly) it fills in three Hunter's Notes pages the player hasn't completed and tells one rumour pointing toward a hidden beast or guardian. |
| **Stiffwalkers** | the jiangshi, hopping corpses that find you by breath | monster family, D–B | graveyards, the Monarch's Graveyard, Spirit Bamboo Sea at night **[Built]** | stiff, arms-forward corpses in **our own funeral wraps** (grey-blue cloth and paper talismans of the System's sigil), hopping | they hunt by breath (`myth/mobs/{AbstractStiffwalker,Stiffwalker,Gravewrapped,TalismanTorn}Entity`): **standing still and sneaking makes you invisible to them**. A **Binding Talisman** (`myth/item/BindingTalismanItem`) freezes one for 10 s. Kind Undead. |
| **Hazeclam** | the shen, the clam-dragon whose breath makes mirages | lord of the Blue (sea lord, owner-approved 2026-12-21), B, shell 8 across | Continent 1, the Blue under a mirage island | a giant ribbed clam with a pearl the size of a player, a dragon-whiskered mantle that shows between the shells | it breathes **mirages**: a phantom island and phantom ships appear above the sea over it (seen far off, gone up close). Its fight is illusions: copies of the player's party and of past bosses that vanish when hit, while the real clam opens only for its pearl beam. Kind Aquatic. Drops a **Mirage Pearl** (makes a decoy of yourself, like a weaker Mist Mirror). |

**Land and sky additions (owner 2026-12-22: "when i said hydra, chinese and greek mythological creaturs i didnt just mean sea creatures")**

The bestiary is not only for the sea. These walk and fly in our existing biomes (no terrain changes, owner 2026-12-21) and come **before** the second sea wave in §33g. Vashra itself is a marsh lord on land (Sunken Ruins Marsh), not a sea creature. Like the rest of §33, each takes the seed's idea and changes a few details; the names are ours.

*Greek*

| Beast | Seed | Tier, rank, size | Where | Look (changed) | The fight or the encounter |
|---|---|---|---|---|---|
| **Thricemaw** | the three-headed hound at the gate of the dead | dungeon boss, A, Bone Ossuary gates; 4 at the shoulder | Bone Ossuary gates (A and up) **[Built]** | a lean grey-black hound with three heads on one thick neck, **each head a different element**: a cinder head (ember drool), a rime head (frosted muzzle) and a rot head (blight-green gums); a mane of chain links | the heads share one health bar with independent poise (`myth/thricemaw/ThricemawEntity`, `ThricemawRules`): staggering a head shuts its element and combos off for 10 s. At 30% the three heads howl and summon Bone Ossuary undead. Kind Undead. |
| **Mazehorn** | the bull-headed beast in the labyrinth | dungeon boss, A–S; 5 tall | a new **Labyrinth** gate layout (rare, B+): hedge-and-stone corridors whose walls **shift** every 40 s | a hunched bull-man with **one broken horn and one huge swept one**, ox-blood hide, bronze nose ring, a stone maul | it hunts you through the maze by sound (sprinting is loud, sneaking is quiet). Its charge **smashes through maze walls** and leaves openings; it hits the arena's pillars and staggers itself. Kind Beast. |
| **Marblewidow** | the gorgon whose gaze turns you to stone | biome lord, B; 3 tall with a long serpent tail | Salt Mirror Flats, `marblewidow_garden` **[Built]** | a serpent-tailed woman of pale veined marble with **hair of slow-moving stone snakes**, a cracked porcelain mask over the eyes that slides off when she gazes | *Gaze:* when her mask is off, looking at her builds Petrify (`myth/marblewidow/MarblewidowEntity`, `MarblewidowGardenStructure`/`Piece`). Shield blocks; **Mirrorwall** reflects and staggers her for 4 s. Statues turn into loot chests on death. First kill **Widow's Mask**. Kind Construct. |
| **Mismane** | the chimera (lion, goat and serpent in one) | biome lord, A; 4 at the shoulder | Bloodmoon Steppe, `mismane_den` **[Built]** | a lion's body with a **ram's head growing from the shoulder** and a serpent for a tail; dusk-red mane, goat head black with gold eyes | three heads, three jobs (`myth/mismane/MismaneEntity`, `MismaneDenStructure`/`Piece`): lion bite/pounce, ram head casts (30 poise cancels), serpent tail rear 120° strike (10% HP weak point, cutting stops rear attacks). Phase 2 at 40% HP. First kill **Mismane Mantle**. Kind Beast. |
| **Shrikeflock** | the birds with bronze feathers that shot them like arrows | monster, C, flock of 6–10 | Sunken Ruins Marsh and Geyser Basin skies **[Built]** | heron-sized birds with **bronze-tipped feathers** and spoon-shaped beaks | they circle and volley `BronzeQuillArrowEntity` (`myth/mobs/ShrikeflockEntity`); a loud noise within 24 blocks scatters the flock for 20 s. Kind Beast. Drops Bronze Quills (arrows). |
| **Snatchwings** | the harpies | monster, D–C, packs of 3 | Shattered Sky Plateau and Tsingy cliffs **[Built]** | gaunt bird-women with tattered slate-grey wings and hooked feet, faces hidden by long hair | dive and steal the held item (`myth/mobs/SnatchwingEntity`, skipping `#projectzero:unstealable` and bound/quest items) and fly to a cliff nest in `MythWorldData` (3-day decay). Kind Beast. |
| **Wingmare** | the winged horse | wild animal, then a **mount** | Shattered Sky Plateau, only during thunderstorms | a storm-grey horse with **four short feathered wings** (two at the shoulder, two at the hip) and a mane like blown cloud | flees on sight. Tamed like a horse but only while it rests on a high peak in a storm, with Sky Apples (golden apple variant). A gliding-and-flapping mount below the wyverns: no fighting, fast, long glides. |
| **Riddlemaw** | the riddling sphinx | wonder encounter, fought only if you fail; A | Salt Mirror Flats, a half-buried gate of a lost temple | a lion-bodied guardian with a **featureless sandstone face that grows a mouth when it speaks**, wings folded like a cloak | it asks one riddle from the **Hunter's Notes** (the answer is a monster or place the player has met). Right: it opens a vault. Wrong: it fights (sand storms, wing gusts), and the vault stays shut for a week. |
| **Oneglare** | the one-eyed forge giants | neutral giant, S if provoked; 8 tall | Geyser Basin, a smithy cut into a steaming cliff | a bald, soot-black giant with **one eye that glows like a furnace mouth** and leather aprons, arms like anvils | never hostile on its own. Bring it the materials and it **forges one masterwork weapon** a week (ties into §16j Tier 2 forging). Steal from its forge and it fights. |
| **Bronzewarden** | the bronze giant that walked the island's shore | overworld giant, S, Continent 2; 18 tall | patrols the Continent 2 coast | a **Wardwright Dominion** construct (§24c): green-bronze, a single glowing vein of ichor from neck to heel, plugged at the ankle | it walks a long patrol route and throws boulders at ships. *Weak point:* pull the **ankle plug** (stagger it, climb the foot, interact) and its ichor drains; it slows and falls. Kind Construct. |

*Chinese*

| Beast | Seed | Tier, rank, size | Where | Look (changed) | The fight or the encounter |
|---|---|---|---|---|---|
| **The Four Perils** | the four evil beasts (hundun, qiongqi, taowu, taotie) | a set: three world beasts for Continent 3 plus **Gorgemaw** (already here as the taotie) | Continent 3 | see each row | beat all four for the title *Peril-Breaker* and a set reward. |
| **Blindwomb** | hundun, faceless chaos | mythical beast, S, Continent 3; 8 across | Mana Wastes of Continent 3 | a round, **faceless** red-gold sack of a body on six legs with **four wings**, no eyes, no mouth, always swaying as if dancing | it can't see: it finds you **by sound and by spellcasting**. Silence (sneaking, no spells) makes it lose you; it then dances and the ground around it turns to chaos (random elemental zones). Kind Spirit. |
| **Tigerwing** | qiongqi, the winged tiger that **punishes the good and rewards the wicked** | mythical beast, S, Continent 3; 4 at the shoulder, 14 wingspan | Bloodmoon Steppe of Continent 3 | a heavy tiger with **black and ox-blood stripes** and bat-like wings of hide | the **opposite of Lumenhoof**: it hunts players in **good** standing and ignores bad ones (it might even drop a gift for a murderer). Fast dives, roars that make you drop your weapon. Kind Beast. |
| **Bristlewrath** | taowu, the stubborn beast that never backs down | mythical beast, S, Continent 3; 6 tall | Tsingy Blade Forest of Continent 3 | a boar's tusks on a **long human-like face**, a tiger's body with a long ringed tail | it **never retreats and never staggers**; every hit it takes makes it angrier (attack speed up). Its tell: it has to stop and paw the ground before every charge. Kind Beast. |
| **Onestilt** | bifang, the one-legged crane whose cry starts fires | monster, B | Mana Wastes and Bloodmoon Steppe **[Built]** | a tall crane on **one jointed leg**, blue-black feathers with red spots, a white bone beak | hops on one leg (`myth/mobs/OnestiltEntity`); its cry (40-tick tell) ignites only grass, tall grass, ferns and leaves in a 6-block cone. Rain, water splashes or Frost damage ground it for 20 s. Kind Infernal. |
| **Truthhorn** | xiezhi, the one-horned beast that butts the guilty | town guardian (wonder, fought only if you are guilty) | the courtyards of Tier 3–4 cities | a sturdy goat-lion with **one straight horn** and a shaggy grey-blue coat | it lies in the court. If a player with a **bounty** or recent NPC murders walks past, it stands and charges them. Otherwise it lets players pet it for a small luck buff. |
| **Eclipse Hound** | tiangou, the sky dog that eats the sun | **world event**, once a month at a new moon | the whole overworld | a black dog's silhouette the size of the sky that slowly **covers the sun** | the sun goes dark at noon; shadow creatures spawn as at night. Players beat drums, fire **firework arrows** at the sky and ring town bells; when enough noise is made server-wide the hound **spits the sun out**, and everyone who helped gets a reward. |
| **Emberlid** | zhulong, the torch dragon whose open eye is the day | mythical beast, S, Continent 3; a coiled red serpent 60 long | Continent 3's polar ice (Ice Cathedral) | a red-scaled serpent with a **human-like face** and one eyelid the size of a door | its **eye controls the light**: eye open = blinding day inside its arena, eye shut = pitch-black night. Phases swap between the two; you fight light-weak minions in the dark and the serpent itself in the light. Kind Infernal. |

### 33f. Size targets (part of §17d)

| Creature | Where | Target size (blocks) |
|---|---|---|
| Vashra, the Mire Hydra | Marsh lord (B) | body 10 across, necks rise 8 (keep) |
| Hollowcry | leviathan (A) | 28 long, 3 thick |
| Moorback | gentle giant | 40 long, 9 at the back |
| Veilwyrm | leviathan (S) | adult 60 long, juvenile 20 |
| Tidegrasp | sea gate boss (B–S) | body 8, arms 16 |
| Hazeclam | sea lord (B) | shell 8 across |
| Vastfin → Vastwing | mythical beast (S, C2) | fish 70 long, wingspan 90 |
| The Ninefold Flood | mythical beast (S, C2) | body 14, heads rise 16 |
| Cinderwake | mythical beast (S, C3) | 9 tall, wingspan 30 |
| Gorgemaw | dungeon boss (A–S) | 7, growing to 10 |
| The Yearbeast | town event | 4 at the shoulder |
| Hookwing, Tarnmare, sea monsters | monsters | 1–3.5 |

### 33g. Build order and who does it

Big builds go to Gemini as prompts; Claude does the 3D models, textures and animation at the `TODO(claude-art)` markers and polishes.

1. **Sea base + first sea wave + the Mire Hydra** (Gemini prompt `gemini-sea-depths-hydra.md`): `SeaZone`, `SeaRules`, a swimming base on the Phase 2 attack framework (3D swim navigation, grab-and-drag, call sounds), zone fog, Puffbell, Lanternray, Silt Snapper, Kelpwarden, Platehead, Lampsnuffer, Hollowcry, Moorback; the Tideglass Helm and Gillroot Draught; Vashra and its drowned temple. Claude: models for all of them, the call sounds plan.
2. **Land and sky myth, Continent 1** **[Built, code — 2026-12-22: `myth/{MythRules,MythEntities,MythEffects,MythStanding,MythSpawns,MythEvents,MythCommands,LiftGrab,MythWorldData}`, `myth/mobs/*`, `myth/wonders/*`, `myth/marblewidow/*`, `myth/mismane/*`, `myth/thricemaw/*`, `worldgen/{MarblewidowGarden,MismaneDen}{Structure,Piece}`, `client/myth/{MythClient,MythPlaceholderRenderer}`]** (owner 2026-12-22, ahead of the second sea wave): Tarnmare, Stiffwalkers, Shrikeflock, Snatchwings, Onestilt, Hookwing (wild only), Hoardmaw, Lumenhoof and Lorehorn; lords Marblewidow and Mismane; Thricemaw as a Bone Ossuary boss. Placeholder box renderers/item models marked `TODO(claude-art)`.
3. **Myth events and set pieces:** the Yearbeast festival, the Eclipse Hound, Truthhorn, Riddlemaw, Oneglare's forge, the Wingmare mount, and Mazehorn with the Labyrinth gate layout.
4. **Second sea wave:** Riftfin, Tidegrasp for sea gates, Hazeclam, Veilwyrm and the Outer Deep.
5. **Gorgemaw** with the next dungeon boss round.
6. **With continents (roadmap 25):** Vastfin → Vastwing, the Ninefold Flood and Bronzewarden (Continent 2); Cinderwake, Emberlid and the Four Perils (Continent 3); Hookwing taming.

**Owner decisions (2026-12-21, "go with the recommended and for nian real lunar new year"):**
- The names stay as written.
- The deep ocean (the Blue) gets Hazeclam as its sea lord, an exception to "vanilla biomes get no lord" now that the sea has zones.
- The Yearbeast comes on the **real Lunar New Year** (the server's real date, during the festival's first days), not every 24 in-game days. `YearbeastRules` holds a date table of upcoming Lunar New Year dates and a `/pz yearbeast start` command for testing.
- Vastfin → Vastwing keeps its 90-block wingspan.
- Hookwing becomes a tameable flying mount later, after the wyrm riding work.

---

## 34. City structure and streetscape for modern Tier 3 and 4 cities (second continent, §36b) (owner reference clips 2026-12-22) **[Built: §34a–h; seen in the game client in the cloud 2026-12-22, waiting for the owner's playtest]**

> Since 2026-12-22 each continent has its own theme and the modern look belongs to the second continent: see §36.

Owner, 2026-12-22, with two clips: *"this one you can learn civilization structure and custom blocks you can add to enhance our advance civilizations"*. The reference rule of 2026-12-21 applies: change a few details, and no terrain changes at all, the city adapts to our biomes.

The clips were read as still frames: a bike ride along a timber boardwalk on a ridge above a hillside city, and a walk through a riverside town.

**What makes those towns work**, and what we take:

| Lesson | In our cities |
|---|---|
| The water edge is a place: wall, rail, lamps, seats | 34b promenade |
| Every level change is finished: a wall, a rail, steps beside the slope | 34b half steps and railings, 34e terraces |
| Roofs differ in colour and height along one street | 34c roofs |
| Shopfronts reach into the street: awning, parasol, planter, machine | 34c shops |
| Small everyday things (AC units, flower boxes) make walls look lived in | 34c walls |
| A high path gives a view over the whole town | 34f boardwalk |
| One quiet green place with water inside the city | 34g park |

**What we changed:** our own drawings for every block, our own proportions, and the pieces go into our street grid and our existing building types. No layout or building from the clips is rebuilt.

### 34a. The block set **[Built]**

29 blocks in `registry/ModStreetscape`, art and data from `tools/textures/streetscape_blocks.py` (rerun it, never hand-edit its output): vermilion, jade and slate roof tiles (block, stairs, slab), stucco, quay concrete and quay rib, promenade railing, stone balustrade, promenade lamp post and lantern, red, green and blue sloped awnings, café table and chair, green and ochre parasols, air conditioner, flower box, vending machine, boardwalk planks, slab and railing.

### 34b. The waterfront **[Built]**

- `WaterfrontPlanner` marks a band along real shores inside a Tier 3-4 city. Ponds, cliffs over y 72, and shore more than 22 blocks from a building stay wild.
- `SettlementTerrainBuilder.placeQuayPromenadeColumn` paves the five blocks nearest the water: ribbed concrete wall, kerb, railing, a lamp every nine blocks, pairs of chairs facing the water.
- The walk is entered and climbed in half steps, never a jump. The rail turns corners without a gap.
- City streets end at the wall with a rail instead of running on along the seabed.
- Terrace walls and main streets above a drop get a balustrade or railing.

### 34c. Homes and shops **[Built]**

- Apartments: about three in five are stucco with a tiled hip roof. Lots 12 wide or less become three-storey townhouses with a tiled gable.
- Shop rows: sloped awnings, flower boxes, AC units, sometimes a vending machine, and one of three tops: café terrace with parasols, tiled gable, or flat.
- A choice that must match across chunks uses `ModernBuildings.pick(ctx, salt, n)`, not `ctx.rng`.

### 34d. Checking a city without the game **[Built]**

`tools/scene/` plans and builds a city with the real code, checks rails and beds, and renders it. See its README.

### 34e. Terraced districts **[Built, offline-verified; in-game check pending]**

Where a second-continent modern Tier 3-4 city (City or Metropolis, §36b; `plan.modern && plan.tier >= 3`) already sits on a slope (4–14 blocks across a grid block), `SettlementPlanner.planTerracedBlocks` lines townhomes up in rows at uniform floor levels with a `TILE_TERRACE_WALL` (crowned with stone balustrades) between rows, 2-wide `TILE_STAIR_LANE` runs beside uphill streets with flat row landings, and flush `TILE_FOOTPATH` walkways to every door. Verified offline on Continent 2 Tier 3 (`seed 5`, normal & steep: 8/8 doors reachable from the square without jumping).

### 34f. The skywalk **[Built, offline-verified; in-game check pending]**

`SkywalkPlanner` (second-continent modern Tier 3–4 cities only, `plan.modern && plan.tier >= 3`, §36b) routes a deterministic 60–160 block boardwalk from the edge of the built area (street or footpath, never the square) along a clear ridge ≥ 12 blocks above the square within `plannedRadius + 40`, avoiding all lots, airports, stations, rail corridors, streets and water. Three-wide deck with half-block slabs 1–5 blocks above ground, solid curb planks under railings, dual side posts every 4 blocks, 4-high promenade lamps with lanterns every 12 on outer brackets, and a 7×7 railed lookout with two seats facing the square. Whole natural trees in the way are cleared via `SettlementPlan.fullBounds()` and `SettlementVegetationGuard`. The first step is level with the street and the last three with the lookout, the route never winds past the lookout, and no deck covers a street. Where the real street lies lower than the plan sampled it, a slab closes the step. Approach roads of modern Tier 3–4 cities climb in half steps too. Walk check on Continent 2 Tier 3 with `-Dridge=true`: all of seeds 1–10 pass from the square to the lookout and back without a jump (Gemini's first version passed 4 of 10).

### 34g. Lotus park **[Built, offline-verified; in-game check pending]**

One planned lot in second-continent modern Tier 3–4 cities only (`tier.modern() && tierNum >= 3`, §36b) uses a watertight stone pond (`y=-2..-1` bed, `y=0` rim all round, open boardwalk crossing), half-step `BOARDWALK_SLAB` rise from the paved loop path, guarded 3-wide boardwalk and 7×7 jade-roof pavilion with hand-wired railings, two leisure perches plus two café chairs on the loop path, four 4-high promenade lamps with lanterns, four bank trees outside the pond, and `ModNature.LOTUS_PAD` / `ModNature.FLOWERING_LOTUS`. Verified offline on Continent 2 Tier 3 seeds 5, 9, 13 (bidirectional `street <-> pavilion` no-jump walk, 161 water blocks, 0 leaks).

### 34h. Bicycle **[Built, ridden in the game client in the cloud 2026-12-22, waiting for the owner's playtest]**

- **What it is:** a Japanese town bicycle: sea-green step-through frame, wire basket, cream mudguards, covered chain, rack, bell and a stand that folds away when you get on. Faster than walking, slower than a horse. Crafted from iron, leather and string; works in every dimension; not placed in towns. Use to ride, sneak and use to pick up.
- **Riding:** sprint speed ×1.6 on city paving, asphalt and boardwalk, ×1.0 elsewhere, ×0.6 on sand and snow (measured in game: 9.0, 5.5 and 3.4 blocks a second). Climbs half steps, stops at a whole block, coasts, does not turn on the spot, leans into bends. Numbers are in `BicycleRules`.
- **Never used in combat:** no hitting, digging, casting or shooting while riding. Any hit puts the rider off without fall damage. Riding off a cliff still hurts.
- **How it moves:** the rider's own game moves it and the server follows, as with a boat; other players see it glide. Wheels and pedals turn by the distance really covered. Steering, lean and pedalling are synced.
- **How it looks:** `client/city/BicycleMesh` holds the shape (tubes between two points, so any angle), `tools/textures/bicycle.py` draws the sheet and the item model. The item shows the same model. `BicycleRiderPose` keeps the rider's feet on the pedals and hands on the grips by bending knees and elbows.
- Vending machines are built; see §37c.

## 35. Finish in layers: nature dressing, worn buildings and the gorge (owner reference 2026-12-22) **[Built 2026-12-22, compiled and checked on a headless server; not yet seen in a game client]**

Owner: "learn from this in styling our builds and nature", with the jungle gorge clip (§32a row 4). The clip starts as a plain gorge and gets one detail at a time until it looks real. The lesson is the order, not the gorge: **base shape, mottled material, moss on top faces, things hanging from edges, plants with space between them, wear where people touch, then mist and light.** Terrain shape and biomes are unchanged; every layer reads the biome it stands in.

### 35a. Nature
- `NatureDressing` is the shared finish for rocks and logs. It has four climates: *lush* (moss, vines, ferns), *temperate* (moss patches, grass, fern), *dry* (bare, cracked, dead bush) and *cold* (little moss, snow kept). Patches come from position noise, so a tone runs across a chunk border.
- Boulders: mixed stone tones, one to three broken chips beside the big one, moss on top, plants at the foot. Fallen logs: moss on the upper side, plants along it. Karst towers: patchy tones and bushes on ledges.
- `layered_patch` (undergrowth, fern carpet): a few tall plants with small ones around them and a minimum distance between tall ones. Undergrowth now also grows under trees; before, the heightmap put it on the canopy.
- `WaterfallMist` (client, option `waterfallMist`): white puffs and splashes where a fall of 4 blocks or more lands.

### 35b. Buildings
- `BuildWear` runs at the end of every older-style town building: mossy or cracked stone low on the walls, boards in two tones, some ivy, a few plants at the foot. Never at a door. Savanna towns get dried mud and no moss; taiga towns get no ivy. Modern city blocks stay clean.
- The town vegetation guard keeps ivy that hangs on a built wall.
- `rope_rail`: a rope handrail with alternating stakes, craftable, used on the gorge bridge.

### 35c. Fernfall Gorge (landmark)
A stream gorge with a sagging plank bridge on rope rails, a cave behind it with a chest, a waterfall and a boulder way down. Jungle, broadleaf and conifer versions share the shape and use their own trees and plants. Not in Sky Pillars, where the stone towers bury it.

### 35d. Landmarks are kept clear
`TownZones.touchesTown` also answers yes on a landmark, so lakes, boulders, giant trees, nests and gates no longer build on one. A lake had settled on the gorge bridge in a test world; the older landmarks had the same risk.

### 35e. Rope bridges that hold together and move
Owner, 2026-12-22: "the rope on the bridge is disconnected we could add like bridge physics and rope physics if it enriches the mod".
- **Whole ropes.** Every rail block used to draw its own bit of rope at a fixed height, so each step in a sagging deck broke the line. Now `client.RopeBridges` draws one rope from stake to stake, over steps and round corners, and ties the last one to the post or wall it meets. Works on rails in old worlds too.
- **Deck motion** (`nature.RopeBridgeSim`): columns tied together like a stretched rope. The deck dips under a load (heavier mobs more), bounces with steps, sprints and landings, leans to the side you stand on, and swings in the wind; more over a deep drop, in rain and in thunder. It settles in 2 to 3 seconds. The rail ropes lag behind and whip a little.
- **What you stand on does not move.** The blocks stay put for collision, so nobody falls through and mobs path as before. The drawn deck moves at most 0.2 blocks, people on it are drawn riding it, and the view tilts slightly. Client only, no network traffic.
- New block `bridge_board`: thin deck planks in four tones, top or middle of the block, craftable. Up to 9 wide counts as a bridge; a floor made of boards stays still.
- Used by Fernfall Gorge and by the Pillar Way at Mistfall Cave (one shared builder, `HouzhanArena.pillarWayRow`).
- Options: `ropeBridgePhysics` (on), `ropeBridgeCamera` (0.5; 0 = no tilt).
- Next: Houzhan cutting the Pillar Way's ropes (§22), rope bridges for towns and Sky Pillars.

---

## 36. Continents with their own theme (owner direction 2026-12-22) **[Built 2026-12-22: both continents, the plane, both airports and the flights; checked in the game client in the cloud, waiting for the owner's playtest]**

Owner: *"maybe for advanced civilizations we can have it in a different continent but the first continent will be like a huge kingdom. So each continent can have its theme but all of them have airports fitting their style besides the plane the plane should be standard"*, then *"Build the second continent then build them all"*.

This replaces "the world grows modern from tier to tier" (§16j) on the first continent: the world now grows modern from continent to continent. What a tier **does** (its services and unlocks, §16j) stays the same everywhere; only its look comes from the continent.

### 36a. The rule
| Continent | Theme | Tier 1 | Tier 2 | Tier 3 | Tier 4 |
|---|---|---|---|---|---|
| First (overworld) | One huge kingdom | Frontier Town | Market Town | Walled ducal city | Royal capital |
| Second | The modern land | Commuter Town | Borough | City | Metropolis |
| Third (owner picked it 2026-12-26) | Mountain and sky temples | Valley hamlet | Temple town | Monastery city | Sky capital |
| Fourth | Nordic islands and volcanoes, home of the dragons, rough sea (§36k, §36m) | Fishing Village | Harbour Town | Jarl City | High Hall |

Every continent has land of huge scale (owner 2026-12-26): great mountain ranges, not only big trees (§40d).

**Transport follows the terrain** (owner 2026-12-26: *"different continents have different ways of travelling from place to place because not every place can have trains"*, *"just viable transpo based on terrain"*). Trains run only where the land can carry a line. Planes stay the same everywhere and only join the continents (§36d).
| Continent | Between its towns |
|---|---|
| First and second | Trains (§16f), subway in the modern cities |
| Third | A mix (§36f): trains in the valleys, airships between the cities, cable cars up the steep sides, footpaths to hamlets and old temples |
| Fourth | No trains. Ferries between the harbours (§36m) and your own ship (§36l) |

Order of work: second continent, then the kingdom look, then the standard plane, then an airport in each style with flights.

### 36b. The second continent [Built 2026-12-22]
- Dimension `projectzero:continent_two`. The id is neutral; its display name ("Second Continent") waits for the owner.
- **Land:** the overworld's own terrain functions with renamed noises, so the same kind of land in a different shape. All of it is written by `tools/worldgen/continent_two.py`; run that again after changing the overworld's noise settings or a biome this land is built from.
- **Biomes:** 15 of its own (Emerald Downs, Heather Moor, Amberwood, Blossom Vale, Gloamwood, Drowned Grove, Frostpine Heights, Palefir Wilds, White Reach, Copper Steppe, Glasswind Desert, Painted Mesas, Rainveil Jungle, Greywind Heights, Basalt Shore). Each starts from an overworld biome with its own colours. Seas, rivers, beaches, the high peaks and caves are shared. First-continent strongholds and bosses (Thornkeep, Tiered Hollow and so on) stay on the first continent.
- **Towns:** `civilizations/continent2_tier*.json`. Every tier has asphalt streets on a grid, electric lights and today's buildings. No stone walls, gate towers, citadel or old quarter (`wall_style: none`). Small towns are shop rows and tiled townhouses with a few low flats; a borough adds offices, a department store and a hall on the square.
- **Look and size are separate in code:** `CivilizationTier.modern` decides the look, `tier` the size and services. `Continent.of(...)` says where a town stands. New code must not use `tier >= 3` to mean "modern".
- **Stations:** small towns get `station_metro` (one island, electric trains); cities keep the Tokyo-style ones. Each continent has its own rail network.
- **Shared clock:** sleeping there moves the same night on.
- **Waypoint stones** only link inside one continent, so the airport matters (§16i).
- The way there is the plane (§36d). Op shortcut for testing: `/pz continent 2`.

### 36c. The first continent as a kingdom [Built 2026-12-22]
- Tier 3 is the **Ducal City**, Tier 4 the **Royal Capital** (`tier3_city.json`, `tier4_kingdom_capital.json`, `modern: false`). They are as big and dense as the modern cities, with stone setts for streets, iron lamps, slate roofs and timber or stone houses instead of flats, offices and towers.
- Civic buildings keep their lot, door and services and change only their look (`building/KingdomBuildings`): royal palace (keep), duke's palace (city hall), Association hall (instead of the 40-storey headquarters), royal academy (institute), merchants' exchange (auction house), covered market (department store), infirmary (clinic). The arena is stone with fire bowls and the subway is a brick-vaulted Underground.
- Stations: `station_ducal` and `station_royal`, glass-roofed steam termini.
- Still open: one heraldry across the kingdom's smaller towns, and fiefdoms (§16i) as fiefs of this crown. Elves and the Hanging Mist Sect govern themselves.

### 36d. One plane, many airports [Built 2026-12-22]
- **The plane** (`transport/Airliner`) is one block model used by every airport and by the flight itself, so it cannot differ from place to place: 39 long, 31 across, 36 seats in pairs, luggage racks, a galley and an open cockpit. The cabin floor is five up.
- **The field** (`building/Airport`) is one fixed 128 x 64 layout: terminal, bridge from the upstairs lounge to the front door, plane stand, taxiway, runway. Only the look changes with the continent: stone hall, clock tower, round lantern tower and timber hangar in the kingdom; glass terminal, concrete tower and steel vault on the second continent.
- **Every capital gets one.** The planner takes flat ground first, then rougher ground, then a shore with shallow water filled in.
- **Flying** (`FlightService`, `FlightRide`): sit down in any passenger seat. After 15 seconds everyone seated takes off. The flight is a minute over a moving cloud deck in the same plane; passengers may walk about. It circles until the far airport is ready, then everyone is in the same seat on the other continent and walks out over the bridge. Someone who leaves the game in the air wakes up in the arrival lounge.
- **Price and rank (proposal, easy to change in `FlightService`):** 600 Marks each way, for a boarding pass (below); at an airstrip, taken at take-off. Out to the next continent needs a C-rank license, the rank that opens the train to the capital; flying back needs only a license. The continent seal of §16i replaces the rank once seals exist.
- **Border control [Built 2026-12-31]** (`transport/BorderControl`, scene in §16f): a check-in clerk downstairs and a border officer at the mouth of the boarding bridge. Both sell the boarding pass, the officer stamps it as you walk by, and it is used up at take-off. Going onto the bridge or into a seat without one brings the officer after you, down the aisle if need be. People coming off a plane and creative players are left alone. The two appear when somebody first comes near, so airports in old worlds get them too; the officer's desk and lamps are only in new ones. Airstrips have no staff. That the pass is bought at a desk and not in the seat is Claude's choice.
- **Route:** the next continent and the one before. A plane that carried you over always flies back to where you came from.
- **Capital or airstrip [Built 2026-12-26, all continents]** (owner: *"maybe you can get the option for flying from highest to highest once youve unlocked it but if not you have to do the recommended small airstrip by a hamlet"*). Until you have walked into a continent's capital yourself (`CapitalsVisited`, kept per player), planes set you down at a small airstrip by the hamlet nearest the middle of that continent (`Airstrip`: short runway, lamps, a hut, a wind sock, a path to the hamlet). That strip only flies you home. Once you have been to the capital, sitting down again in the plane switches between capital and strip; everyone aboard must have been there. Claude's reading of "unlocked" is reaching the capital; the owner has not confirmed it.
- Op commands: `/pz airport tp` (nearest capital's lounge on this continent), `/pz airport fly` (leave now, free).
- Not built: the plane secrets of §16i (sky gate, stowaway, cockpit takeover), other passengers, planes seen landing.

### 36e. The third continent: mountains and sky temples [Built 2026-12-26]
Owner: picked *"Mountain and sky temples"* from three themes, and *"all of them should have huge scaling"*, *"i dont mean to scale the trees as they are already big but the land itself"*.
- Dimension `projectzero:continent_three`, y -64 to 576. Written by `tools/worldgen/continent_three.py`; the ground height is Java (`worldgen/terrain/SkyLandFunction`), so towns, rails and paths can ask for it quickly (`GroundHeights`).
- **Land:** ranges up to about y 520 above broad green valleys. A sea of clouds lies at y 214 and never leaves (§15c), so high peaks are islands in it.
- **Biomes (12):** Jade Vale, Ladder Fields (rice terraces), Lotus Mere, Peachbloom Hollow, Redmaple Woods, Whisper Bamboo, Old Cedar Shade, Mistpine Slopes, Prayer Steppe, Stillsnow Plateau, Cloud Columns, Cloud Sea Peaks.
- **Old temples** (`tools/worldgen/temples.py`): Cloudcrown Temple on summits, Hanging Cloister on cliffs, Lantern Pagoda in the valleys, and Rainmane's Sky River Court (§26g).
- **Towns:** `civilizations/continent3_tier*.json`, look in `building/TempleBuildings`: white walls, red lacquer posts, jade, slate and vermilion roofs with raised corners.
- **[Planned]** Hoarfang, the White Causeway and the Ascending Stair, the continent's hostile trait and seal (§16i), a display name for the continent.

### 36f. Getting about on the third continent [Built 2026-12-26]
Owner: *"we can mix and match btw also we can have cable carts too"*, *"oh airship i meant not air balloon"*, *"but for old temples only a pathway should be right"*. The split by town level is Claude's proposal and not confirmed.
| Town | Ways out |
|---|---|
| Hamlet (Tier 1) | A footpath to the nearest temple town |
| Temple town (Tier 2) | Trains and a cable car up to a nearby peak |
| Monastery city (Tier 3) | Those and an airship dock |
| Sky capital (Tier 4) | All of those and the airport |
| Old temples | A footpath only |
- **Airships** (`AirshipService`, `AirshipEntity`): three looks, all in use (owner: *"All three"*). They sail live between the cities; you walk about on deck.
- **Cable cars** (`CableCarService`, `CableSites`): from a station at the edge of town to a platform on a peak, and back.
- **Footpaths** (`worldgen/path/`): a winding way planned from the terrain formula on `RailNetwork.planner()`, then laid chunk by chunk as the land loads and saved with the world. Steps where it is steep, planks on posts over water and drops, a lamp every 30 blocks, an arch near a temple. It goes round towns and other buildings. `/pz paths`, `/pz paths tp <number> <percent>`, `/pz paths walk`.
- **Towns give way to bigger towns [all continents]:** `civ/TownPrecedence`. A smaller town settles clear of a bigger one's land, or not at all. Before, a market town could stand on a capital's runway.

### 36k. The fourth continent: Nordic islands and volcanoes [Sea, ships, land, towns and ferries built, §36l, §36m; World Serpent built, §36n; Charybdis built, §36o; sirens built, §36p; gods built, §36q; giants, titans and ships that break planned]
Owner 2026-12-26: *"should another continent be nordic islands and volcanoes"*, *"a lot of greek and nordic bossess here for the fourth continent like charybdis and the world serpent, and the gods, giants, titans and many more from like odyssey and the such sirens too"*, *"you can choose either to defy the gods or be a power sort of like constellations in other manhwas but im sure theres a tradeoff when they give you power"*. The rest of this section is Claude's proposal and not confirmed.
- **Land and sea:** steep green and black islands, volcanoes, sea stacks. The dragons of §26d and §31 live here. The sea is part of the fight: long rolling swells, foam where a crest folds, ships that climb and drop with the water, storms, wrecks. Build order for the sea: waves, then boats that ride them, then foam and wakes, then clear shallows, then storms, then ships that break apart, then the monsters.
- **Getting around [boats and no trains: owner 2026-12-26, details proposed]:** no trains here. Every town has a harbour, and boats join the islands. The physics come from the owner's sea clip (571e): the hull reads the water's height at bow, stern and both sides, climbs a swell, tips over the crest and slams down with spray; the sail fills with the wind and a long V of foam stays behind. A ferry sails between harbours for a ticket, so nobody has to steer; an own boat goes anywhere and small ones suffer more in a storm. Harbours stand in sheltered bays, and a ferry waits out a storm.
- **Bosses:** Charybdis as a whirlpool opposite Scylla's cliff, the World Serpent whose coils look like islands, sirens who pull the wheel out of your hands (Sense resists them), frost and fire giants, a cyclops' island, one titan you climb, and the gods as the last tier. Old myths only, in our own designs and names where a name isn't free.
- **Gods, defied or served:** gods notice what a player does and offer to be their patron. One patron at a time; the power grows with their favor and always has a price (a sea god weakens your fire, a war god forbids fleeing, a god of the dead takes some of your health). Rival gods send their beasts; a broken oath is a curse and a fight. Who defies them all gets nothing for free and every god against them, but beating one in its hall gives a part of its power without a price. Monarch crown holders (§24) can't take a patron.

### 36l. The moving sea and the ships [Built 2026-12-26, seen in the game client in the cloud]
From the owner's sea clip (571e). It works in every ocean of every continent that exists: full waves on the fourth continent, half of them elsewhere. No block of water changes, so old worlds have it too.
- **Waves:** eight long and short swells added together (`sea/swell/Swell`, the same sums in `shaders/core/swell.vsh`; keep the two alike). They die away toward shores and shoals, and never go below the still water. The sea is the water of every biome in the tag `projectzero:moving_sea` (oceans, beaches, shores); up a river or into a bay of another biome it fades out over 44 blocks (`SeaCover.sea`), so no line shows between it and plain water (owner, 2026-12-26: "why do these water differ"). A new coast biome belongs in `is_ocean`, `is_beach` or that tag. In a storm folding crests break white.
- **How water looks (reworked 2026-12-28):** owner, on the first version: *"looks too low qual maybe we should copy the video instead"*, *"theres waves when there shouldnt be in isolated water and it should be just wind moving it"*, *"maybe we can imitate real life with different see types and logics"*. All water, sea and pond, uses one set of functions (`shaders/include/water.glsl`, set up by `client/water/WaterLook`): the light swallowed per block of depth (turquoise over sand, navy where it is deep), things under water bent by the ripples, the land and sky mirrored, soft light on the floor, wind ripples with gusts. Smooth swells and almost no foam in fair weather; the web of foam is gone. Own code and textures, the video was only looked at. The game's `rendertype_translucent` shader is overridden for this and draws everything but water as before.
- **Isolated water:** ponds, lakes, town pools and rivers never have waves. The sea starts only in water at least 4 cells wide of a `moving_sea` biome and runs on through joined water (`SeaCover`), so a pond on a beach is a pond. The sheet is cut to single blocks of water and never lies over land.
- **Kinds of sea (`sea/swell/SeaKind`) [numbers are Claude's]:** deep, open, cold, lukewarm, warm and frozen ocean, river, swamp and lake. Each has its own wave height, ripples, clearness and white caps: warm seas are clear and gentle, the deep ocean has the biggest swells, frozen seas lie nearly still, swamps are murky.
- **Settings:** `waterQuality` (client): FANCY, FAST (no mirror image and no light on the floor), OFF (the game's own water).
- **Storms:** rain and thunder build the sea up over 50 seconds and let it down again. `/pz sea`, `/pz sea rough <0..1>`, `/pz sea auto`.
- **What rides it:** ships, plain boats (they tilt), swimmers. A dragon's wings and beasts in the sea leave foam on it.
- **Ships [names, sizes and seats are Claude's, not confirmed]:** the faering (5.6 long, three people) and the longship (22 long, nine people). The hull reads the water at 14 points: it climbs, tips over, slams down with spray, heels in the wind. W sets the sail, S furls it and then backs with the oars, A and D steer. Sneak and click an empty ship to take it back. Ships stop at rocks and can be broken.
- **Setting:** `movingSea` (client) turns the drawing off; the sea still moves for the ships.
- **Next:** ships that break into floating planks, ferries with a ticket, tentacles and the sea bosses.

## 37. Escalators, elevators and Japanese-style stations (owner idea 2026-12-22) **[Built 2026-12-22, checked in the game client in the cloud, waiting for the owner's playtest]**

Owner: *"for modern cities i want a working escalator and elevator built in some of the areas like in a subway built in escalators and vending machines of course 3d following that japan theme all the way"*, *"even 3d escalators and elevators"*, *"make custom blocks if needed to complete the feel"*.

Only the second continent's modern towns use these (`plan.modern`, §36). The kingdom's buildings come out block for block as before. Everything is in `city/transit/` and `registry/ModTransit`; all art comes from `tools/textures/transit_blocks.py`.

### 37a. Escalator
- One block up for each block along, so it replaces a stair flight block for block. Steps move, flatten at both ends and disappear under comb plates; handrails only on the outer edges of a lane.
- It really carries you: 1.9 blocks a second, and walking adds to it. Players, townsfolk, animals and dropped items all ride. You step off by yourself at the end.
- Sneak and right-click a slope with an empty hand to turn a whole lane round. People keep left: going down, the down lane is on your left.
- The ride lifts the rider before moving along (`EscalatorRide.carry`). The game's own step-up climbs only the lowest slice of the ramp each tick, which made the ride up three times too slow.

### 37b. Elevator
- A 2 by 2 car in a shaft of any height: machine in the floor of the lowest stop, shaft blocks above it, a pair of doors at each stop, a call panel beside them. A stop is any height where the shaft has a door, so players can add floors.
- Right-click the panel or the doors to call it. Inside, right-click opens the floor buttons (1, 2, 3 and B1F, the Japanese way). It starts softly and reaches 8 blocks a second: 160 blocks in about 22 seconds. It stops on the way for other calls.
- Townsfolk do not use it; their stairs are still there.

### 37c. Vending machines and station fittings
- Three machines, each with its own goods: red (cold and hot drinks), white (tea and coffee), blue (snacks). Goods, prices and hot or cold are data in `data/projectzero/vending/{drinks,tea,snacks}.json`. The server checks the machine, reach, offer, Marks and bag space before it charges.
- Recycling bin, tactile paving (bars lead the way, dots mean stop), fare gate, line sign and exit sign.

### 37d. Where they stand
| Place | What |
|---|---|
| Subway station | One escalator up and one down beside the stair, an elevator from the square to the platform, fare gates, signs, tactile paving, machines in the hall and behind the entrance |
| Train stations (`station_metro`, `station_tokyo`, `station_grand`) | Escalators up and down and a glass elevator from every platform to the footbridge, machines and a bin on each platform |
| Department store | Escalators on every floor with glass balustrades, an elevator, two machines |
| Towers and Grand HQ | An elevator to every floor (up to 40), machines in the lobby |
| Office blocks, shop rows | An elevator (offices), one machine |

- `worldgen/civ/building/TransitKit` places them in lot space; `escalator_x` and `elevator_x` in `tools/worldgen/stations_v2.py` do the same for station templates. Rerun that script instead of editing the station files.
- Found on the way: the canopy over every island platform cut straight through the footbridge stair, so **no island platform could be reached** in any station with a footbridge, kingdom ones too. The canopy now stays open there and both ends of the bridge have rails.
- **Ideas, not built:** ticket gates that open with a ticket, station melodies, moving walkways in the airport.

## 38. Magic circles of monsters and the roof attacks (owner idea 2026-12-23) **[Built 2026-12-23, seen in the game client in the cloud, waiting for the owner's playtest]**

Owner: "is there animations for this and for mobs using magic you can use inspiration of the magic circles we have for wands and you can even make it have different applications like below the mob on top or on the wand etc etc not just particle so its interesting" and "we can even have it in sequence like magic circles appear around the edges of the roof of the room and there is a pattern when they shoot like shards at you / and we can make the shards even stick to the floor".

### 38a. Circles
- **Which circles** an attack opens is data: `data/projectzero/enemy_glyphs/<mob>.json`, written by `tools/mobs/enemy_glyphs.py`. A mob without a file shows none. 25 casters, 81 attacks. Beasts that only bite and slam keep their dust and sparks.
- **Places** (`EnemyGlyph.At`): under the feet, overhead (stacked), behind the back, in front (a barrel of rings), a fan over the shoulders, orbiting the body, a cage of turning bands, on the weapon or hand, under the target, above the target with a cone of light, and a trail along the floor.
- **Designs** (`tools/textures/enemy_glyphs.py`, own art): station clock, forge gear, book of names, star chart, eclipse, tomb sun, architect's draft, puppet strings, war paint, tide scales, hymn, bones and web. Mages of an element use the wand circles of that element. The players' magic files are not changed.
- **Life:** a circle draws itself in with the wind-up, flashes and throws a ring when the blow falls, and breaks into pieces when the caster is staggered. The "Spell flashes" setting tones the flash down.
- **Boss floor marks:** a den boss with a design marks the floor with its own circle; a ring inside fills up and touches the rim when it goes off.
- **Poses:** `invoke` (both hands lift, the body rises) and `draw` (the hand traces a circle) in `WaveModel`.

### 38b. Roof attacks
Circles open round the edge of the roof (`DenBossEntity.shot`, placed by looking for the walls), a shard grows in each one, flies and sticks in the floor (`GlyphShardEntity`). The floor shows where it will land, except for shards that follow the hunter. A stuck shard cuts whoever touches it, and one weapon swing breaks it (`Breakable`). They vanish when the boss dies.

| Boss | Attack | Pattern | What the stuck shards do |
|---|---|---|---|
| Aurelith | `balcony_stars` | one after another round the balcony, stars fall in a spiral, every fourth follows you | burst in the order they fell |
| Haesol | `nailed_decree` | column by column, right to left, like writing | slow whoever they hit in flight, then crumble |
| Brondt | `hanging_blades` | three beats, three rings of swords (five in the second half) | wait, and burst when he rings the anvil |
| Merrakhen | `court_spears` | rays from the middle outwards, like the sun on the tomb wall | the whole sun bursts at once |
| Orvane | `plotted_points` | points of a grid, row by row; the second half fills the gaps | burst row by row |
| Corvelle | `needlework` | needles on threads from the left, the right, the left | she pulls them back to her through whoever is in between |

Damage is 0.7 of the boss's attack for a hit or a burst and a quarter of that for a touch (`DenRules`). Claude's choices, not confirmed by the owner: which boss has which pattern, the damage, and that shards can be broken.

### 36m. The land of the fourth continent, its towns and ferries [Built 2026-12-26, seen in the game client in the cloud]
Owner: *"continue"* after §36l, and *"all of them should have huge scaling"*, *"for the nordic islands we have boats"*. Names, looks and town sizes are Claude's proposals. Needs a new world, or land nobody has visited.
- Dimension `projectzero:continent_four`, y -64 to 576, written by `tools/worldgen/continent_four.py`. The ground height is Java (`worldgen/terrain/IsleLandFunction`), one column at a time like §36e. About half of it is sea.
- **Land:** islands thousands of blocks long, ranges that stand with their feet in the water, fjords cut right through them, tablelands that end in sea cliffs, low green shores, ice caps, sea stacks.
- **Volcanoes:** cones up to 1650 blocks from middle to foot. Awake ones have a lava lake and one to three lava rivers that run down to the sea. Sleeping ones are low and mossy, their top fell in, and a lake with an islet lies between stepped walls.
- **Biomes (13):** Greenholm, Ling Moor, Birkshade, Pinefell, Greyfell, Whitefell, Hoarcap, Black Strand, Fjord, Cinderlands, Emberflow, Mosslava, Crater Lake. Cinderhorns nest in the ash, Hailwings on the snow, Cragbacks in the grey hills.
- **Towns:** `civilizations/continent4_tier*.json`, look in `building/NordicBuildings`: painted boards, turf and shingle roofs with crossed gable ends, longhouses, stave halls, a thing hall, a great hall instead of a keep. Towns look for low land with a shore first (`CivilizationStructure.findCenter`).
- **Harbours:** Tier 2 and up where a shore allows it (`SeaLanes.harbour`): a stone quay, a ferry house, drying racks, a crane, a pier, and a 47-block longship at its end. A town without such a shore has no ferry. The capital also has the airport.
- **Ferries** (`FerryEntity`, the airship's service with a sea of its own): sit down, use the seat again to pick another harbour, 15 seconds later it sails. The course round the islands is worked out from the height formula (`SeaLanes.course`); the ship steers round sea stacks, rides the swell and leaves a wake. The bell skips the way for all aboard. It waits out thunderstorms.
- Op commands: `/pz continent 4`, `/pz ferry tp`, `/pz ferry sail` (now, free, also in a storm).

### 36n. Jormungand, the World Serpent [Built 2026-12-26, seen in the game client in the cloud]

First of the great beasts of §36k. Details below are Claude's proposals, not confirmed by the owner.

- **Where**: one place per world, deep open sea on the fourth continent, 1,600 to 9,000 blocks from the middle, no island within 170 blocks (`SerpentWaters`, from the land's own formula, so the same for a seed). Ferries and airships plan their course round it.
- **Asleep**: 54 links, about 177 blocks, in a ring of radius 26. Three stretches of its back carry moss and shrubs, so the ring looks like a row of islets. Sail among them, or hit it, and it wakes.
- **Awake**: it circles the ship, keeps its body off the planks and lies with its head on the water after each attack, which is the time to hit it. The head takes more damage than the body, more still when it is staggered.
- **How it bends** (owner 2026-12-26: *"its turn is too sharp like the body is disconnected"*): the head never swims a circle tighter than 9 blocks, a link turns at most 17 degrees against the one ahead (23 in the neck), and a second piece of skin fills every bend.
- **It never swims through itself** (owner 2026-12-26: *"why is it going through itself"*): where the swum path crosses itself, the later coil is pushed off the earlier one, over the top when they lie right in each other, and slides back once it is past (`partCoils`, four rounds a tick, the same on server and client).
- **Attacks** (`enemy_attacks/jormungand`): serpent strike; tail fall, an arch that comes down across the deck; venom breath, which leaves pools on the water; breach, over the ship and into the sea; world coil, the ring closing round you.
- **Ships**: its blows shove a ship, heel it over and wear it down (`ShipEntity.shove`).
- **Second half**: below half health its runes brighten and the sea rises to a storm until it is dead or asleep again (`SeaService.stirredUntil`).
- **Reset**: with nobody left to fight it swims back to its ring, heals, and sleeps. After a world is loaded again it is asleep.
- **Reward**: the World Serpent's Fang, sell value 900. No recipe uses it yet.
- Look and model: `tools/mobs/jormungand.py`. Commands: `/pz serpent`, `/pz serpent tp`, `/pz serpent here`.

### 36o. Charybdis and her whirlpool [Built 2026-12-26, seen in the game client in the cloud]

Second of the great beasts of §36k. Details below are Claude's proposals, not confirmed by the owner.

- **Where**: one place per world, deep open sea on the fourth continent, at least 900 blocks from the World Serpent (`MaelstromWaters`; both look for their place with `sea/SeaSites`). Airships go round it.
- **The whirlpool** (`sea/swell/Whirl`, `WhirlService`): the sea itself sinks into a turning funnel with foam in its spiral. Ships and swimmers are drawn round and down. The water blocks inside are held back as `hollow_sea` while she lives and put back when she dies.
- **Asleep**: she lies stretched out under the water. Only a shallow, foaming eddy shows. Sail or swim within 40 blocks, or hit her, and she rises.
- **Awake**: a ring of teeth 17 blocks across at the bottom of the pit, five eyes, six arms that reach 56 blocks.
- **Attacks** (`enemy_attacks/charybdis`): arm slam; arm sweep; stone spit, a volley of boulders she has swallowed; swallow, the pit opens wide and pulls hard, and whatever reaches the teeth is bitten; then spew, all of it comes up again as a column of water with a ring wave that throws ships.
- **The time to strike**: after the spew the pit is shut and she lies spent at the surface with her arms on the water; she takes 1.6 times the damage. The gullet always takes more than the arms.
- **Second half**: below half health she calls the storm, the pit is deeper, and all arms come down one after another (arm storm).
- **Reset**: with nobody left to fight for 15 seconds she heals, sinks and sleeps. After a world is loaded again she is asleep.
- **Reward**: the Heart of the Maelstrom, sell value 900, hanging in the light over the closing pit. No recipe uses it yet.
- Look and model: `tools/mobs/charybdis.py`. Commands: `/pz charybdis`, `/pz charybdis tp`, `/pz charybdis here`.

---

### 36p. The sirens of the sea stacks [Built 2026-12-26, seen in the game client in the cloud]

Third part of the great beasts of §36k. The owner named sirens and the Odyssey. Details below are Claude's proposals, not confirmed by the owner.

- **Look.** Women to the waist, gulls below it: pale mask-like faces with a red mouth, green-black hair, gull wings, talons, and gold taken from drowned crews. Rank C, always three.
- **Where.** On a sea stack, at most one nest in 512 x 512 blocks and in 70% of those squares, never by a town or near the World Serpent or Charybdis. A nest is made the first time someone sails within 80 to 150 blocks of a stack: the trees on it are felled, two lower crags rise beside it, and there is a ring of driftwood with bones and a chest, and a wrecked longship at the foot. Killed sisters come back after three game days.
- **The song.** Three voices in harmony, heard 88 blocks away. It takes hold over about 20 seconds. Your hands turn the wheel to it, the sail goes up by itself, and on foot or in the water you walk or swim to it. About a fifth of the rudder always stays yours. Sense weakens it (half at 45 points), a blow wakes you for 4 seconds, and **beeswax in the ears** (honeycomb and string make two) stops it for 5 minutes.
- **The attack.** Whoever comes within 31 blocks of one of their seats has them all to deal with. Two fly out while the lowest voice stays and sings. They circle, hang still for a breath, then dive with the talons (a step aside is enough); near the ship they draw breath and scream in a ring of 11 blocks. Both hurt and push the ship.
- **Drop.** Siren's Plume (70%).
- **Commands.** `/pz sirens` (nearest nest), `/pz sirens tp`, `/pz sirens here` (make one on the nearest stack).

### 36q. The gods: serve one, or defy them [Built 2026-12-26, seen in the game client in the cloud]

Fourth part of the great beasts of §36k. The owner's idea: the player chooses to defy the gods or to take the power of one, like the constellations in other manhwa, and the power has a price. Who they are, the powers, the prices, the numbers and the halls are Claude's proposals, not confirmed by the owner.

- **Four gods, two pairs of rivals.** Poseidon and Thor; Ares and Hel. Each sleeps as a weathered stone idol, 7 blocks tall, on an oath seat in its own hall. An idol cannot be hurt and talks to whoever stands before it.
- **Halls** (landmarks, data from `tools/worldgen/god_halls.py`). Poseidon: a pillared temple in the sea, half its roof gone, reached by a causeway, with a scallop shell over the idol. Thor: a long hall of dark timber on the high fells, a smoke hole over the floor, a hammer as big as the wall. Ares: a round court of black stone in the ash, with a ring of fire under a grating and a shield as large as a house. Hel: a hall under the ice, down a stair between a whale's ribs. The game says where a hall lies when you ask an idol about its rival.
- **Serving.** One god at a time. The oath starts at rank 1 of 5 (Heard, Marked, Sworn Hand, Chosen, Champion; at 0, 100, 300, 600 and 1000 favour). Favour comes from kills (double for the kind the god likes) and from offerings, at most 120 a day. At rank 2 the god lends its own skill.

| God | Power, grows with rank | Skill | Price |
|---|---|---|---|
| Poseidon | +6% damage a rank in water or rain, breath and speed under water | Tidecall: a wave that carries enemies off | Fire hurts 35% more |
| Thor | Every 5th to 7th hit calls lightning that jumps to more enemies | Stormfall: a bolt where you look | In the rain, lightning hunts you; a ring on the ground warns first |
| Ares | +3% damage a rank, and fury: up to 7 kills in a row make you stronger | Warcry: strength for friends, enemies weaken and come for you | Run 30 blocks from a fight and lose 15 favour and your strength for 30 seconds |
| Hel | Kills heal, and death is refused once every 26 to 10 minutes | Gravecall: hands from the ground hold and hurt | A fifth less health |

- **Rivals.** From rank 2 the rival god sends beasts every 25 to 45 minutes, outdoors and away from towns: brine lancers, wargs, vowless sworn or rime husks.
- **Breaking an oath.** The idol wakes on the spot. For two days your blows are 15% weaker and wounds 15% deeper, unless you beat the god.
- **Defying.** "I kneel to no god." No god will take you, every idol wakes when you come near, and beasts come from all four, twice as often. Kneeling takes it back, as long as no god has been beaten.
- **Fighting a god.** Rank S, 900 health, two halves; the second half has its own attacks and helpers. It goes back to its seat and heals when nobody is left within 48 blocks for 10 seconds. A beaten god leaves its trophy (Sea King's Tine, Thunder Hammerhead, War God's Spearhead, Hel's Half Mask) and a **stolen spark**: its power at rank 2 and its skill, with no price, on top of any oath. The seat is empty for three game days.
- **The great ones of the sea.** Killing the World Serpent pleases Thor; killing Charybdis pleases Ares and angers Poseidon.
- **Monarchs** (§24) cannot swear: a crown kneels to nobody.
- **Commands.** `/pz gods`, with `swear`, `favour`, `break`, `defy`, `forget`, `spark`, `beasts`, `wake`, `sleep`, `return`, `hall <god> tp`.

## 39. Opening screens and System windows that float (owner idea 2026-12-23) **[Built 2026-12-23, checked in the game client in the cloud, waiting for the owner's playtest]**

Owner: *"we should customize the opening screens up to the creating world screen with our design"*, *"can we integrate the animations of appearing and disappearing of the panels and add more 3d details to this maybe like mobs and mob bites"*, *"the background screen can alternate between these but i like the style of the third"*, *"like with the system pop up"*. The look of the windows follows written descriptions of the anime and manhwa, not footage, and copies nothing.

### 39a. Opening screens (`client/menu/`)
- **Loading:** a gate ring fills with light over our logo. World loading shows the gate, the step it is at, a percentage and a hunter tip. The gate's ring is one even light all the way round (owner, 2026-12-25, on a ring in two halves: *"is the portal really also supposed to like that?"*).
- **Title:** logo top left, buttons in a tilted System pop-up. The scene changes through the gate: sunset with Varghast, night with Glasswing, day with Rainmane, all real mob models. The wolf stays 13 seconds and Glasswing 9, so the others come round soon (owner: *"Wheres the rotation of the mobs not just the wolf"*).
- **Varghast's entrance** (owner: *"instead of popping out like that it walks out step by step and a loud roar menacingly with effects"*): floating stones rise under each paw as it walks out of the gate, dust and a thud per step, then a roar with pressure rings, speed lines, a red edge and shaking. Loud the first time, quieter when the scene comes round again.
- **Varghast's look [Built 2026-12-24]:** the owner found the wolf odd from the front, with no eyes to see and straight legs, and picked the most detailed of three previews (*"C always"*). It has eyes in the front of the skull (right moon-white, left scarred and glowing like an ember), slanting brows, a stepped muzzle with lips and a full row of teeth, a shaggy mane and coat, toes with claws, and elbows, knees and hocks that bend at rest. It is the same model as the world boss (§22e).
- **Monster sounds [Built 2026-12-24]** (owner: *"only the dog has audio and i wish we have quick button on the corner to turn off and on that audio"*): Glasswing's wing beats and glassy cry, Rainmane's thunderous roar, each timed to the model and quieter when a scene comes round again. A speaker button in the top right corner switches all monster sounds, Varghast and the bite included; music and button clicks stay. The choice is saved.
- **The bite:** the first Singleplayer press per start breaks the window into the gate; Varghast roars and bites the viewer, and the world list opens behind the teeth. Any key or click skips it.
- **World list:** our own rows with the level and rank of the hunter in each world. **Create world:** game mode, difficulty, world type, seed, rules, experiments and data packs in our window; vanilla still does the work underneath.
- Vanilla menus (options, mods, multiplayer, pause) get our buttons, fields and backdrop.
- Client config `menus`: `customMenus`, `panelAnimations`, `titleBite`, `titleSounds`, `floatingPanels`.

### 39b. Windows that appear and disappear
Every System window opens from a line of light, glitches into place and folds back into a line (`PanelTransitions`). A screen joins by drawing with `SystemUi.window` or by calling `PanelTransitions.note` with its frame.

### 39c. Floating windows **[Status 2026-12-23, the other called windows 2026-12-24; waiting for the owner's playtest]**
Owner: *"stays in a positional part where we can look away from but we can look at to interact if we call the system but if we dont call the system it stays hidden, like in sao"*.
- Calling the System hangs the window in the air. It moves with you but does not turn with you, so you can look away, walk and fight. It dims while you look elsewhere.
- The crosshair is the cursor. A click or scroll on the window goes to the window; anywhere else it is a normal attack.
- The key again: brings the window back in front when it is out of view, sends it away when you look at it.
- It draws over blocks and only you see it.
- Floating: Status (with Standing and Guild), Skills, Summons, Story, Hunter's Notes, Rankings, Guild Directory. Opening one from another puts it in the same place.
- ESC sends the window away when you look at it; otherwise ESC pauses as usual. Holding the button and turning your head drags, for example a skill into a preset slot; click, look, click works too.
- Still normal screens: the world map (drag, zoom, whole screen), NPC talk, trade, tickets, vending, elevators, the Association desk, waypoints, founding a guild, duel requests, the hidden trial, the guide book, and everything with an inventory. They need typing, moving items or an answer.
- The Story key (L) is also vanilla's advancements key, so ours wins while they share it. Advancements stay in the pause menu.

## 40. Sixteen clips: a shield that breaks, dragons in the air, huge land, the scale model map and the ground ripple (owner reference set 2026-12-26) **[Built 2026-12-26]**

Owner: *"the magic sheild should have durability and can break and even still damage you if the strength of attack is strong enough"*, *"study the dragon movement and attacks ... look at the movement of the tail in the air"*, *"for diorama we can implement that too and an addition for sense"*, *"the ripple effect of bosses when slamming the ground"*, *"for like land itself with mountains and all id love if we had that. like realistic mountains shown in those videos"*. The clips are inspiration only; nothing in them is copied.

### 40a. The Lattice Ward wears out
Each panel has its own durability and wears with every blow, cracks showing how far. A blow stronger than what a panel has left breaks it and the rest reaches the caster. A perfect block still costs nothing. Numbers in `MagicRules`.

### 40b. Dragons in the air
- **Tail:** a wave from root to tip, each joint later than the last. While the tail is driven down its fan still points up, broad side to the air, so it looks like it gets hold of the air. In a turn it swings to the outside first, like a rudder.
- **Wings:** a fast wide downstroke, then the wrist folds and the tips trail on the way up. The skin sags and fills between the fingers.
- **Choice of maneuver** (`WyrmManeuvers`): wild dragons choose by height, speed and where the prey is: dive with folded wings, a climbing turn, a pass from the side, falling away. No scripted stunts for a rider; free flight stays free.
- **Formation:** dragons of one kind fly in a loose wedge. **Looks** (`WyrmGenes`): every dragon has its own markings, tint and build.
- **Breath** (owner: *"holding it down is just shoot stop shoot stop shoot stop when it should be continous"*): one unbroken stream for as long as the key is held (`BreathStream`). It thins as the reserve runs low but never stops, and fills again after a short rest. Fire, frost and venom each have their own drawn tongues, sound and ailment. The bite button chains a right bite, a left bite and a claw rake.
- **Water foam:** a low dragon presses the water down from 8 blocks up; foam rings, spray and a wake grow the lower it flies.
- **Planned:** walking on the dragon's back and wings in flight, stepping over to another dragon (owner 2026-12-26: future work, *"just make sure to refer to the video"*: the clip with the riders in the lightning, project notes `video-study-2026-12-26`, clip 71e7).

### 40c. Ground ripple
A heavy blow makes the ground hop in a ring that runs outward: near blocks first and highest, far ones later and lower, with dust at the front and cracks from the middle (`fx/GroundRipple`, `client/GroundRippleRenderer`). Only the picture moves. Dropped items hop for real. An enemy attack asks for it with `"ripple": <radius>` in its JSON (38 slams of bosses and big mobs so far); a leap ripples when the feet land. Players' plunge slams make a small one.

### 40d. Great ranges
- `projectzero:great_ranges` (`worldgen/terrain/`) draws long, branching mountain ranges with gullies on their flanks, shared with the third continent. On the first two continents they reach about y 360 and stand where the land is far inland; between them are broad valleys. Their shape, snow and loose rock were redone the same day, see §45.
- **Ground:** rock on every steep face whatever its direction (`projectzero:if_steep`), loose rock and snow where they would gather (§45).
- **Trees by height** (owner: *"trees should be adjusted accordingly to scale but its situational"*): forests, ours and vanilla's, thin out from y 165 and end at 212, cold ones at 240. Small lone spruces go on to 246, tall spruces stand in the valley floors. Elderwood's giant trees are as before.
- Fair-weather clouds pass above the peaks (y 360 instead of 236); rain and storm clouds hang on them.

### 40e. Sense feels everything, and the world map is a scale model
- **Sense:** the server sends each player the creatures within `16 + 128p / (p + 100)` blocks: every kind, not only enemies. On the minimap: red hostile, green calm, blue your own; one that hunts you pulses and holds the rim. On the world map: heads from the creatures' own models, with name, distance and height on hover.
- **World map (M):** the explored land stands up as a tilted scale model with shaded sides and hill shadows; places not explored yet lie under drifting clouds. Right-drag turns and tilts it, a button switches to the flat map. The mouse shows place, biome and distance.

## 41. Hits that sound like what they hit (owner idea 2026-12-26) **[Built 2026-12-26, not yet heard by the owner]**

Owner, on a short video about game sound: *"we should probably implement this for our weapons and stuff applicable also like situational sounds too what would it sound if it was a sword on a sheild vs a sword on a person or animal"*, *"watch this video too about consecutive hits"*. The video's lesson: the same recording twice in a row sounds like a machine gun, so vary pitch and volume and rotate several recordings.

### 41a. What struck, times what it met
- **Seven strikes:** slash, chop (heavy blades, axes), pierce (points, arrows), blunt, fist, lash, claw. A sword's thrust is a pierce and its cut a slash. Wooden weapons knock and never ring.
- **Sixteen surfaces:** flesh, hide, scale, chitin, bone, plate, mail, stone, wood, slime, crystal, spirit, soft, shield, iron shield, weapon.
- **Creatures** are sorted by entity type tags, `#projectzero:sounds_like/<surface>`, vanilla mobs too. In none of them means flesh. **Give every new mob its tag.**
- **Armour:** a blow finds the chest, legs, head or feet by chance; a bare spot sounds like the body under it.
- **Monsters** mostly carry weapons in their model, so the attack's name decides (`tail_slam` is blunt, `rime_claw` claws), then the held item, then the body. Attack files that name a special impact (glass, fire, a bell) keep it.
- **Walls and arrows** use the same table by block: stone, wood, metal, glass, earth.
- Bigger bodies sound deeper, heavy blows get a low thump underneath, one swing through a crowd gets quieter per body, and everything is dull under water.
- A **parry** has one bright ring of its own, so the ear learns it.

### 41b. Never the same twice
Four recordings per sound, dealt like a shuffled hand: all four come before any returns, and never the same twice across the seam. Each plays at its own pitch (within 8%, always clearly off the last) and volume (within 12%). Numbers in `HitSounds`.

Everything else (spells, rolls, monster roars) goes through a net: the same sound at the same pitch within five seconds is moved a little. Notes, bells and horns keep theirs.

### 41c. Where
`combat/sound/` (`Strike`, `Surface`, `HitSounds`, `HitSoundEvents`). Recordings: `tools/sounds/hits.py`, mixed from Kenney's CC0 packs (`tools/sounds/kenney/`) and our own synthesis. To listen: `/pz sounds play slash shield`, `/pz sounds tour slash`, `/pz sounds log`.

## 42. Great builds from the owner's references (owner idea 2026-12-26) **[Built 2026-12-26, not yet seen by the owner]**

Owner, with six clips and two pictures: *"the rest are just building inspiration especially the last video dont mind its text just the building"*. Nine builds came out of them. All are landmarks (§15b): new worlds only, found with `/locate structure projectzero:<id>`, each with one or two chests a player can walk to.

| Build | id | Where | From, and what is ours |
|---|---|---|---|
| Verdigris Court | `verdigris_court` | overworld plains, meadow, birch, cherry | last clip, white domed palace. Copper-green domes, winding stair in the great tower, bell tower, twin pools |
| Emberbrick Keep | `emberbrick_keep` | overworld dark forest, taiga, forest, capwood | last clip, dark red castle. Timber cone roofs, ramped gate, courtyard and hall |
| Candle Causeway | `candle_causeway` | overworld swamps, on the water | last clip, gate with red spires, marsh road and watchtower. One road joins all three; candles on the parapet |
| Echo Ring | `echo_ring` | overworld savanna, plains, desert, steppes | last clip, ring of arcades. An arena with seats, a fallen side, a cage under the sand |
| Hoarglass Palace | `hoarglass_palace` | snowy land, all three continents | last clip, white palace in snow. Bulb towers on open iron frames, frost star over the door, market sheds |
| Gullwatch Isle | `gullwatch_isle` | overworld shores and rivers | third clip, isle with ruined towers. The viaduct from the shore, its fallen arches patched with planks |
| Redleaf Locks | `redleaf_locks` | red maple woods, amberwood | fifth clip, autumn canals. Vaulted tile roofs, terraces and a humped bridge over its own water, with fish |
| Shattered Rose | `shattered_rose` | overworld dark forest, old taiga, forest; gloamwood | first picture. A ruined hall with a broken rose window, beams of light, a timber walk up to it |
| Lantern Eyrie | `lantern_eyrie` | cliffs on the mountain continent and overworld peaks | second picture. Hall and pavilion hung on the rock, a stair between them, a ladder up from the slope |

- **Water sites.** `site: water` in a landmark's structure file: most of the footprint must be water its piers can reach the bottom of (`max_relief` is the greatest depth, `water_share` the share of land allowed), and the end with the road must lie at a shore.
- **Cliff builds** may hang lower or higher: `hang` is how far the floor stands over the highest ground in front.
- **Towns come first.** A build 60 blocks or longer asks where towns will settle and stays clear. Railways go round them (`RailNetwork.room`).
- **Light Shaft** (`projectzero:light_shaft`): a slanting beam of light with dust in it, no collision, also in the creative tab.
- Not built from the last clip: its market street and its cave boardwalk. The caldera isle of the fourth clip went to the island continent.
- Generator: `tools/worldgen/grand_builds.py` writes templates, structure files, biome tags and loot. Change it there, never in the JSON.

---

## 43. The far view: land to the horizon without exploring it (owner, 2026-12-26) **[Built 2026-12-26, reworked 2026-12-27 after the owner played it, checked and made exact 2026-12-28, lighter and with villages the same day]**

The owner asked for what the SeedGen, Distant Horizons and Voxy mods do: "seeing thousands of chunks ahead without having to explore it", in our own game. It is our own code. Voxy and both SeedGen mods are All Rights Reserved and Distant Horizons is LGPL, so none of their code was looked at or used.

- **What you see.** Past the normal view distance the land goes on to 2,048 chunks (32 km): hills, seas, sea stacks, sky islands, woods with their own tree shapes, snow, and towns nobody has visited yet. Land you have explored shows as it really is, buildings included. On all four continents, in existing worlds too. No blocks change.
- **What stands there is really there (owner, 2026-12-26: "some previews werent even actually there like the ston pillars").** `FarWild` runs the biomes' own features, landmarks, towns and railways with the game's own dice on a `FarCanvas`, a piece of land that is never a chunk and never reaches the world. So every tree, pillar, floating island and lake nearer than about 1,600 blocks stands where it will stand when you get there. Only grass, flowers, ores, caves deep down and lava that has flowed since are left out.
- **How exact it is (owner, 2026-12-28: "you should check other details too not just the bridge if the far view is accurate").** Compared with the generated land in every biome that could be found, 33 landmark sites and four towns. Towns 93 to 99% and most landmarks 98 to 100% the same height within 2 blocks. Ground without trees is 97 to 100% nearly everywhere. Dense forest is lower, 76 to 95%: a tree there hangs on which chunk the game happens to grow first, so the game does not match itself any better (65 to 95% when the same chunks are grown in the other order). `FarCanvas.ground` works every column out from the noise as the game blends it (`GroundHeights.between`), small cave mouths included; steep rock, beaches and biome borders follow the very blocks.
- **Landmarks from afar ("i also didnt even see the world tree til i got close to it").** `FarBuilds` finds the World Trees, ruins, temples and great builds on their grids up to 12,000 blocks away, just as the game will. The client is told where the tall ones are (`FarMarksPacket`) and draws those spots finely from much further off than the land round them. Railway bridges are told as well: on cells of 8 blocks their legs and deck fall through, so they are kept at 4 or finer to about 3,000 blocks (`FarBuilds.bridge`), and the rough first version follows the track (`FarWild.decks`).
- **Air under things ("the railway literally looked like a warehouse").** A column is a floor and any number of layers (`FarCells`), so bridges, arches, mushrooms, branches and floating islands keep the air under them. `FarColumns` reads the layers from loaded chunks, saved chunks and the canvas alike.
- **Our sea ("the preview isnt using our water").** `far_land.fsh` draws the moving sea's own waves, colours, glint and foam, with the same numbers as the water near by (`SeaSheet.look`). The water near by takes its colour from the biome of each chunk (`Tint` in `swell.fsh`), no longer from the one you stand in, so both agree along any coast. Since 2026-12-28 `water()` in `far_land.fsh` and `FarColors.seaColor` are the cheap far version of `include/water.glsl`: change them together. Where the game has the sea but not yet the bridge or rock standing in it, the near water leaves out what the far land shows there (`hidden` in `swell.fsh`), and the far land only makes way once all of a chunk is drawn (`FarMask`).
- **Where the rest comes from.** The server works it out from the seed (`farview/`): ground heights from `GroundHeights.corner`, the block from the game's own surface rules, explored chunks from what was loaded or saved (`FarStore`). Beyond about 1,600 blocks trees are made up from each biome's own features (`FarPlants`), but rocks, landmarks and railways stay the real ones to about 3,000. The seed never leaves the server.
- **Tiles.** 64 x 64 columns, 1, 2, 4 ... 1024 blocks apart. On HIGH each level is used from 3 of its tile widths outwards: single blocks to about 400 blocks away, 2 to 800, 4 to 1,600, 8 to 3,000. The fine four levels are blocks, the coarser ones slopes. The three finest are cut out of patches of 128 x 128 blocks (`FarPatches`). A missing tile is filled by that part of the coarser one, so rough land shows first and sharpens.
- **Villages and the game's other buildings (owner, 2026-12-28: "vanilla villages also cant be seen in far view").** `FarBuilds` places them on the canvas like our own towns. Seen from about 350 blocks in all three tries, 96 to 99% the same as the real village. The game's templates are not made for several threads at once; `SharedTemplates` makes them so.
- **Open air under big things.** `FarColumns.read` looks past small dark hollows, up to 48 blocks of rock and hanging ponds before it calls a column solid, and goes back if there is no open air below. So floating islands float, and waterfalls of 4 blocks and more are drawn. A lake or cave with rock over it is left out. Saved chunks leave out sky light sections; those take the light of the section above, never "lit".
- **What it costs, and what Distant Horizons taught (owner, 2026-12-28: "see how distant horizon does it").** The ideas, in our own code: join faces, never draw what is hidden, keep finished land, show rough land first. Woods are by far the most to draw. Deep in them the crowns are taken to reach the ground (`FarMesher.thicken`), only faces turned to the camera are drawn, a corner takes 8 bytes, and tiles behind hills or houses are skipped (`FarHidden`: in a town street 523 of 625). Forest to the horizon went from 6.7 to 2.5 million faces. Past 700 MB the land not looked at for longest is dropped.
- **Finished land is kept on disk** (`FarDisk`, the world's `projectzero_far` folder; safe to delete). Everything is worked out once, after that a start is quick: 754 tiles in 20 seconds instead of 326 in 40. Raise `FarStore.FORMAT` whenever columns or canvas come out differently, or old land stays.
- **Cliffs are not flat curtains (owner, 2026-12-28: "missing details look to 2d").** `FarColumns` keeps all of a cliff's face down to y 56, also at a chunk's edge (`TALL`); before, everything more than 48 blocks under the top was one colour. `FarMesher.nook` darkens faces in corners, cracks and slots. Also in worlds already explored. About 2.5% more faces at a pillar grove.
- **No holes between tiles.** `thicken` must not guess in the outermost ring of a tile, because the neighbour may know better. Land and water sink by the same amount near the real chunks. Water that stands over its bank gets a side.
- **Drawing** (`client/farview/`). After the sky, into its own picture with its own depth, laid under the real chunks. Chunks the game has drawn are cut out of it, with one ring of overlap. Clouds and the cloud sea stop at its depth (`FarRenderer.depth()`). Faces carry the real textures of their blocks (`FarPictures`: how each pixel differs from the block's average, so the colour stays and the picture fades with the distance; 251 of them fit, picked by the vertex's alpha).
- **Biome mist lies low.** From about 50 blocks over the treetops you look out above it (`BiomeMist`), else a Cloud Forest would hide the World Tree beside it.
- **Haze (owner, 2026-12-30: "for looking very very far we can like shadow out the distance like in real life when were sky high we see far but the horizon grays out").** With the far view on, the game's fog moves out to the end of the land and air takes over: at sea level half the colour is gone after about 1,800 blocks, blue first, so each ridge is paler and cooler than the one in front, greyest halfway and the sky's own colour at the end. The air thins out over 500 blocks of height, so from high up one sees further while the horizon still goes grey. Rain and storms close it in, biome mist (from within) and white-outs still win. `farViewHaze` 0 to 3 scales it. After a jump to a new place the old fog stays until the land within 2,300 blocks is there.
- **No striped hillsides (owner, 2026-12-30: "also look at this farview and see whats wrong").** The stripes were in the land itself: where a beach or the Salt Mirror Flats climbed a mountain, every step had a line of sand, salt or water on it. `ModSurfaceRules.inland` keeps sand under about y 74 and salt under about y 104, with rock and grass above, and `SaltPoolFeature` only fills ground that is at least 80% level. New land only. Pools under 5 blocks deep now have their true depth's colour from afar.
- **Settings.** Client: on/off, distance, detail (LOW to ULTRA), haze. Server: on/off, largest distance, threads (0 = a quarter of the processor, 2 to 4), towns. Switching the far view off also stops the server's work for that player (`FarWantPacket.NO_MORE`).
- **Off** with Iris or Oculus, in gates and other dimensions, and under water.
- **Commands.** `/pz farview` (state and speed), `/pz farview compare` (makes the patch you stand in as if nobody had been there and compares it with the real one, with and without trees, and with itself when its chunks are grown the other way round: no guess can be closer than that), `/pz farview landmarks` (lists those within 6,000 blocks in the log), `/pz farview check` (how close its heights are to the real ones: 97 to 99% exact, over 99% within 2 blocks), `/pz farview time` (plans the nearest town, then what a tile of each level costs here).
- **Rule for new terrain.** New features, structures of ours and railways show by themselves. A feature must not touch anything but the level it is given; one that does (saved data, entities) skips that when the level is a `FarCanvas`, or goes into `FarWild.OURS_UNSEEN`. Rocks that stand out for kilometres belong in `FarWild.Plan.sort`, large plants in `FarPlants.ours`. Land changed by a feature after the noise (like the Shattered Plateau) needs its height in `FarBuilder.ground`.

---

## 44. Clouds that react (owner, 2026-12-26) **[Built 2026-12-26, not yet seen by the owner]**

The owner: "if you shoot fire through a cloud it leaves a hole or if you shoot lightning inside we can see it from outside or like a light flashing and shadow casting of objects in it like real life clouds", then "add more to cloud physics based on what you can think of". On all four continents, in existing worlds too. The first two rows are the owner's, the rest is Claude's choice.

| What happens | What the cloud does |
| --- | --- |
| Fire: fireballs, burning arrows, fire spells, dragon breath | A ragged hole along the path, its edge glowing like embers and cooling. It drifts with the wind and closes from the edges |
| Lightning, storm spells | The cloud lights up from inside, seen from outside. Creatures, flyers and the ground throw shadows through the lit cloud |
| Thunderstorms | Clouds flicker inside by themselves, with a rumble that arrives later the farther away it was |
| Explosions, meteors | A crater with a shock ring running outward |
| Flyers: players, dragons, airships, planes | A trail pushed open behind them, its sides curling. A fall or dive leaves a round hole |
| Frost breath and spells | The cloud whitens and thickens, and snow falls under it |
| A hole under a high sun | A sunbeam comes down through it |
| Your view inside a cloud | Water drops at the edges of the screen, first person only |

- **How it works.** The server (`nature/cloud/CloudStir`) only knows heights. It sends short strokes (`CloudStirPacket`) to players within 1,800 blocks. The client (`client/sky/CloudMarks`) knows where cloud is, drops strokes that met none, and keeps the rest in the cloud's own moving space, so holes drift with it. `CloudTextures` hands them to `sky_volume.fsh`, at most six per ray. Each client works out its own clouds, so two players see the same hole in the same cloud.
- **Fog and white-out follow the holes**, because `SkyVolume.densityAt` asks the marks too. The simple cloud sprites react as well.
- **Magic.** The friend's spells are untouched. Spell projectiles are watched as entities, beams and meteors in one line of `ModNetwork.sendToTrackingAndSelf`.
- **Settings.** Client `ambience.cloudReactions`. Flashes get softer with the spell flashes setting and with the game's own Hide Lightning Flashes.
- **Commands** (op): `/pz clouds fire|frost|force|wake [radius]` along your look, `/pz clouds blast|lightning` 120 blocks ahead.
- **Not built:** muffled sound inside clouds, clouds parting round mountain peaks.

## 45. Mountains at a realistic scale (owner, 2026-12-26) **[Built 2026-12-26, not yet seen by the owner]**

The owner, on a video of four maps made from one heightmap: *"you can implement where it fits plus look a terrain generation and the little details plus the mountains on them are realistic to scale"*, then *"but also study the logic behind it. the why and implement it only if it fits our mod because we might be copying too much"*. So nothing of those maps is here (no pirate sea, thorn arches or field patterns), only the reasons real land looks the way it does.

| Why it is so in nature | What our land does |
| --- | --- |
| Running water cuts gullies that branch downhill | `RangeShape` lays its gullies along the slope. It now reads the climate every 192 blocks and smoothed: the climate's fine crumple had bent every slope, so the gullies had no direction to follow |
| Sides stand at 30 to 45 degrees; only crags are steeper | Narrower ranges (`flank`), and vanilla's jagged noise fades out where a range stands |
| Frost breaks crests into teeth and notches | `crag`, near the crest only |
| Snow slides off the ribs and lies in the gullies | Snow line at y 216, up to 58 blocks lower in a gully and 30 higher on a rib. Above it, rock too steep to hold snow stays bare |
| Broken rock rolls down and gathers in the beds | Andesite, gravel and coarse dirt in the gullies from y 132 |
| Avalanches keep trees out of gullies | The tree line is up to 44 blocks lower in a gully and 14 higher on a rib, in the far view too |

- **The build ceiling** used to slice the tallest summits flat, most of all on the second continent. `projectzero:land_under_ceiling` rounds the land off from y 290 upwards instead. It leaves everything lower as it was.
- **Continents three and four** keep their shape to the block; only snow, loose rock and trees follow the gullies there. Snow lines 296 and 209.
- **How it works.** Every land that has ranges can say how deep in a gully a column lies (`RangeShape.Hollowed`, -1 rib to 1 bed). `Hollows` finds it in the world's terrain formula; the surface rule `projectzero:gathers` and `TreeLinePlacementFilter` ask it.
- **Left out on purpose:** snowier north sides, since Minecraft's sun shines on both alike.
- **Commands** (op): `/pz terrain scale`, `/pz terrain verify` (must say 0 differ).
- **Continent two is generated:** after changing the first continent's land files run `tools/worldgen/continent_two.py <vanilla data>`.

## 46. Koi ponds (owner, 2026-12-26) **[Built 2026-12-27, not yet seen by the owner]**

The owner: *"we can also implement underwater railways koi ponds"*. Which koi, where they live and how one keeps them is Claude's reading, not confirmed by the owner.

- **The koi.** Eleven kinds after real ones (kohaku, sanke, showa, tancho, bekko, utsuri, asagi, ogon, platinum, chagoi, karasu) with three patterns each, and the rare **mana koi**, whose lines glow. Real fish shapes: barbels, scaled flanks, big paired fins. Generator `tools/mobs/koi.py`.
- **How they move.** A slow tail wave that starts at once and dies away in the glide, a body that bends into turns, nose up to gulp at the surface, nose down to dig in the gravel. They rest, drift about in loose company, lie low at night and bolt from runners and waders.
- **Keeping them.** Hold koi feed (wheat, dried kelp, paper) and they gather at your feet; throw it on the water or feed one from the hand. Three meals and a koi trusts you: it comes to anyone standing still and no longer minds waders. Two fed adults leave a fry that takes after them, sometimes with a new colour; at most 14 koi close together. A fry grows up in a day, faster when fed. A water bucket takes a koi with its looks, age and trust.
- **Seen through the water.** Minecraft's water hides most of what swims in it. `KoiThroughWater` draws each near koi a second time over the water, half clear, every point slid along the line of sight up to the surface. Banks, pads and bridges still cover it. Off in Fabulous graphics.
- **Blocks.** Pond lantern (a low snow lantern), river pebbles, and the bamboo tipper: it fills, tips, pours and knocks on its stone.
- **Wild ponds** (`koi_pond`, `KoiPond`): in cherry groves, flower forests, bamboo jungles, Blossom Vale, Spirit Bamboo, Jade Vale, Lotus Mere, Peachbloom Hollow, Redmaple Woods, Whisper Bamboo and Old Cedar Shade. Two in three are a plain pond with rocks and lotus; one in three is a forgotten garden with an arched red bridge, a pine islet and a waterfall. Never in towns.
- **Town koi gardens** (`KoiGarden`, 25x25): one by the square of every town of tier 2 and up on continents two and three, with hedges, a gravel walk and a pavilion. A town with no level spot goes without (2 of 40 planned towns in the test). The Lotus Parks have koi too.
- **Not built:** koi shows or prices by pattern, a dragon gate for a koi that climbs a waterfall, winter ice.

## 47. Rare builds, well apart (owner, 2026-12-28) **[Built 2026-12-28, not yet seen by the owner]**

The owner: *"some structures are too common when in fact should be rare. some are out of place and some even spawn right next to each other"*. No structure was named, so all were counted. Every set of structures has its own grid and the game never compares two grids: some thirty sparse grids made a crowded land. All distances and rarities below are Claude's choice.

- **One rule for all our wild builds** (`WildBuild`, `WildSpacing`): 1,200 blocks between two of them, 4,000 between two of a kind, 160 from a town's edge, 220 from a village, outpost, mansion, desert pyramid or jungle temple. Where several could stand, first come lairs that few places suit, then the common lairs (World Tree, Glass Hollow, god halls), then the great builds, last what fits nearly anywhere (`precedence`). The answer hangs on the seed alone, so the far view and the railways see the same.
- **Counted** in 16,000 x 16,000 blocks on seed 3, before and after:

| Continent | Builds before | after | Nearest neighbour, half are closer than: before | after | Closest two: before | after |
|---|---|---|---|---|---|---|
| one | 354 | 49 | 338 | 1,412 | 16 | 1,201 |
| two | 170 | 24 | 443 | 1,826 | 58 | 1,307 |
| three | 531 | 42 | 295 | 1,453 | 23 | 1,204 |
| four | 87 | 19 | 577 | 2,318 | 101 | 1,457 |

- **The game's own structures** are rarer too (`tools/worldgen/vanilla_sets.py`): villages, outposts, desert and jungle temples, swamp huts, igloos, ruined portals, ocean ruins, shipwrecks, monuments. Ruined portals went from about 426 to 92 in the same square, ocean ruins from 315 to 70.
- **Small features** (nests, elven ruins, ancient gates, koi ponds, stilt huts, arches, islands, stacks) no longer roll dice per chunk, which bunches them up, but share grids (`lone_site`: spacing, separation and a share of the grid's spots).
- **Skyfall Isles:** the loose scraps of stone in the air are gone, islands are about one per nine chunks at most. Sky Pillars stand in groves with open valley between.
- **Sea stacks** follow the reason they exist: a stack is a piece of the cliff behind it. They stand only off high shores, never higher than the cliff, smaller the further out, now and then with an arch between two. Off low shores in shallow water lie long turfed skerries instead. Nothing far from a shore.
- **The Tethered Stacks** (`tethered_stacks`, all continents with cool shores): three stacks off a headland joined by rope bridges, a stair in a cleft, a turf-roofed keeper's hut with a chest, a bell frame with a signal fire. Idea from stills of the owner's flying clip (waves cut a cliff into a row, people span the gaps); shape, rock and huts are ours.
- **Tools:** `/pz wild census [radius]` lists every site and whether it stands, in `<world>/pz_terrain/wild_<dimension>.csv`.
- A new structure of the wild must extend `WildBuild`; if it fits nearly anywhere, add its set to `COMMON`.

---

## 48. Living ground and motion: grass, wild shrubs, doors, wings and slashes (owner, 2026-12-30) **[Built 2026-12-31, not yet seen by the owner]**

Owner, with fifteen files: "learn from this the best you can / like the animations / the wild shrubs". Studied from stills (project files, `notes/video-study-2026-12-30/`). Taken: ideas and timing. Our own: every drawing, kind, colour and name.

**48a. Grass on the ground.** Client only, in every world, no blocks. `client/foliage/`: `CoverMesh` looks at a chunk section's grassy blocks and makes a mesh in the background, `GroundCover` says what grows in a biome (ferns and broad leaves in woods, oat grass and flowers in meadows, heather, reeds, dry grass; litter under trees), in patches from noise so that it is the same for all players. Fewer tufts with distance, the last sink into the ground. Never higher than about a block, so that a small foe is not lost in it. Settings in `projectzero-client.toml`: `groundCover` OFF, LOW, MEDIUM, HIGH (default), ULTRA; `groundCoverChunks` 6. Off with Iris or Oculus.

**48b. Wind and feet.** `shaders/include/wind.glsl`: gusts cross the land as long fronts in the direction the clouds drift, stronger in rain and storms. The same gust moves the grass, the game's own plants, leaves, crops and hanging lanterns (`PlantWind` marks their models with short normals; `minecraft/shaders/core/rendertype_cutout*` read them). What walks presses plants down and outwards, they rise after six seconds; a dragon's downdraft and a boss's ground ripple do it too (`Pressed`). Setting `plantWind`.

**48c. Eight wild shrubs.** Bracken, emberleaf, dog rose, moorbell, silverbrush, juniper, broadfan, mirewillow: in thickets of one kind or as single bushes, each where the tag `worldgen/biome/shrub/<name>` says. New land only. Each gives a dye or sticks, burns, composts. All made by `tools/textures/wild_shrubs.py`.

**48d. The wing beat.** `client/mob/Wingbeat`, for all wyverns and drakes: the drive down is wide, flat and takes a little more than half of the beat; the way up is quick and folded, elbow back, wrist forward, fingers back, so the wings make an M; the wrist breaks first and opens last. Flight, stamina and controls are unchanged. Preview without the game: `tools/mobs/wyvern_flight_preview.py out.png beat`.

**48e. Slashes.** The crescent of a slash skill and the ribbon of a blade are thick and white-hot in front and drawn out to a thin coloured tail; sparks fly on along the cut after it has gone. No timing or damage changed.

**48f. Doors.** Doors, trapdoors, fence gates and levers swing instead of jumping (`client/motion/SwingingBlocks`): the block changes at once as ever, only its picture takes a third of a second. Records turn in the jukebox, a lectern's book turns its pages. Setting `blockMotion`.

## 49. Life in the characters: habits, eyes, talk and ways of walking (owner, 2026-12-30) **[Built 2026-12-31, not yet seen by the owner]**

The owner: *"we should also add character animations like little habits like shrugs moving hands when talking, tilting heads, blinking, moving eyes around, or locking eyes with you, and the way people walk like nonchalantly also for us players too like in one of the videos is a jolly hop. basically we need more life in the characters"*. Which walks, which gestures, the key and all timings are Claude's choice.

- **Gestures** (`manners.Gesture`, server): wave, nod, no, shrug, point, come here, bow, salute, clap, laugh, cheer, think, facepalm, hands on hips, halt, whistle, ask for papers, read papers and six ways of moving the hands while talking. `Gestures.play(who, gesture[, ticks])` works on every `AnimatedNpc` and on players; also `stop`, `lookAt`, `march`. A gesture only takes the parts it needs: the other arm and the legs go on walking. Station and border staff use them (`StaffGestures`).
- **Poses** are keyed in `client.manners.HumanClips`, shared by townspeople and players. `tools/anim/arm_reach.py` finds the arm angles that put a hand in a given place.
- **Small habits** (`IdleHabits`, client only): tilting the head, looking round, shifting weight, tapping a foot, scratching, yawning, fixing a collar, shrugging and more, chosen by temperament, cold, heat and rain. Players get them after 4.5 s of standing still, never in a fight.
- **Eyes** (`FaceMap`, `Gaze`, `FaceLayer`, client only): the eyes are found in the skin's own picture, so they work for any skin with a white and an iris. Blinking about every three seconds, small jumps of the eyes, resting on people. Look straight at somebody within 9 blocks and they turn and look back; how long depends on temperament (shy 1 s, grumpy a full minute). Skins without such eyes are left alone. Setting: `livingFaces`.
- **Talk:** hands go on for as long as the line takes to say, the mouth moves, then they listen. Neighbours chat in turns (`NpcTalk`): often in the tavern and on the plaza, now and then at work.
- **Walks** (`WalkStyle`, `WalkStyles`): nonchalant, jolly hop, proud, brisk, shy, weary, dreamy. Townspeople get one from temperament and trade; players choose. Below a quarter of health a player limps with a hand on the ribs by itself. Calm walks take shorter steps and the hips sink with the stride, so feet stay on the ground.
- **Players:** the Manners window (key **I**) shows the walk on your own figure and has sixteen gestures. The walk is saved with the player and seen by everyone. In chat and in conversations the hands follow the words (hello waves, "idk" shrugs, "lol" laughs). In first person your own hands make the gesture and carry the walk.

## 50. Old houses in the first continent's towns (owner, 2026-12-30) **[Built 2026-12-31, not yet seen by the owner]**

The owner sent pictures of medieval houses: *"learn from this the best you can"*. What they share, and what our houses took from them: a stone foot, timber floors that lean out over it, a steep roof laid in several layers with other blocks showing through, dormers, tall chimneys, one tower or odd limb that makes the outline, and green creeping up. Designs, plans and names are our own.

| House | What it is | Where |
| --- | --- | --- |
| Lanternstair, Broadeave, Crookridge, Threeskirt, Mosswain | family houses of 3 or 4 beds | every tier |
| Underway | a gate tower with a road under it between two houses | tier 2 and up |
| Rimehearth | a snowed-in lodge | towns in the taiga only |
| Threshwick, Rushwater | a windmill with a gallery, a water mill between two houses; farmers work there | "farms" district |
| Twinspire, Gildenmoor | a double tower on a rock, a manor | tier 2 and up |
| Whitlow | a white mansion with a garden and fountain | the royal capital, a ducal city only where a very large level spot is left |

- **How many:** `old_house`, `old_mill` and `old_manor` in the four `tierN_*.json` building mixes of the first continent. One or two houses in a frontier town, four to six in a market town, a few more in the cities. They take the place of ordinary houses; the number of buildings stays about the same.
- **How it works.** `HouseSketch` is a drawing board: rooms, attics, roofs, dormers, stairs, yards. `OldTownHouses` draws a whole house on it once and every chunk piece lays its part. `HouseFittings` furnishes the rooms and never blocks a way, a bed or a chest. Half the houses are mirrored. Wood, stone and plaster follow the town's biome.
- **The sails and the wheel turn** (`MillWheelBlock`, drawn by `MillWheelClient`). Both are blocks a player can craft and place; the hub is the block, the rest is only drawn.
- **Checking:** `tools/scene/HouseDump.java` builds the houses without the game and walks through them. 300 versions (12 designs, 5 biomes, 5 seeds, all facings, by chunk pieces too) had every bed and waypoint stone within reach.
- **Open:** a mill that grinds, sails that follow the wind, the same care for the ordinary houses.

---

## 51. What the System itself offers: Rift Keys, Sudden Quests, a store, hunters for hire (owner, 2026-12-30) **[Built 2026-12-31, not yet seen by the owner]**

Owner: *"we should also implement everything we can from solo leveling"*. The story was compared with the mod; these five were missing and fit. Names, numbers and texts are ours and Claude's choice. Raising the staged lords, swapping places with a shade and a domain for the host belong to the Monarch path (§8, §24).

**51a. Rift Keys** (`gates/keyed/`, numbers in `KeyRules`). One key for each rank, E to S. Held out and turned for a moment it opens an ordinary gate of that rank in front of you, with a second golden lip. Only the owner and whoever stood within 8 blocks may enter. Up to one rank above your own; one open gate for each hunter. It never grows, never breaks, and shuts when the boss has fallen or after a day with nobody inside. From: gate bosses (10%), Sudden Quests, caskets, the store.

**51b. Sudden Quests** (`sudden/`, `SuddenRules`). The System names a goal and a clock out of nowhere, in a small window at the left edge. Doing it pays 1 or 2 stat points, 8% of the next level, Marks by rank and now and then a casket or a key. Letting it pass costs nothing. *Ambush*: monsters or Ashen Hand cutthroats out in the wild, from level 8, about once an hour. Inside four gates in ten: *swift* (boss before the clock), *cull* (8 to 13 kills), *unbroken* (boss without dropping below a third of your health). *Hold*: help at a gate that broke nearby. *Betrayed*: see 51d.

**51c. The System store and the two caskets** (`store/`, `StoreRules`). A button in the status window from level 10, usable anywhere. Eight wares, the same all day for one hunter, each with a daily limit; one is the special of the day. It buys monster materials for 40% of what an Appraiser gives, so towns stay the better place to sell. The **Kind Casket** looks at what you are short of (worn gear, food, potions, an empty accessory slot). The **Grim Casket** holds what you want: a key one rank up, epic gear, a skillbook, stat points, shards, or in one case out of eight an ambush.

**51d. Hunters for hire** (`hired/`, `HireRules`). Hunters in an Association lounge take work: two or a full team of four (tank, striker, healer, mage), of your rank or one above, paid up front, for one gate or two days. They follow, fight, heal and draw monsters off you; a kill of theirs gives you half its XP, and bosses take half damage from them. After the boss they dig crystals out of the walls for 36 seconds. From the second team on, at D rank and up, one in eight belongs to the Ashen Hand: they turn on you when the boss is down. The only warning is what they say when you ask how they are. Beat them and you get your fee back and half as much again.

**51e. The mana reading** (`association/reading/`). Ask a Receptionist about your rank and have your mana measured: a ring rises for every rank you hold and a figure is counted up. It decides nothing. The first reading at each rank pays Marks and standing, and a first S is told to the whole server.

Tests: `/pz key <rank>`, `/pz sudden <kind>|finish|drop|info`, `/pz hire team|traitors <rank>|end|info`. Art: `tools/textures/system_icons.py`, `items_3d.py`, `townsfolk_skins.py`.

## 52. The peoples: elves at the World Tree, dwarves under the mountain (owner, 2026-12-30) **[Built 2026-12-31, not yet seen by the owner]**

Owner: "we should build settlements especially for certain races like elves and all for world tree", and "finish the phases we have" (ROADMAP 42 to 44). Reading: every people has its own kind of settlement in the place that suits it. Elves and dwarves are built; salt traders, sky folk, fungus folk and the drowned city are for later.

**52a. Aelunthir, the elves' city** (`peoples/settle/ElvenCity`), on every Living World Tree (`/locate structure projectzero:world_tree`; the dead one stays empty). Three wide decks round the trunk, joined by a stair that winds up outside: tea hall below, crafts and the enchanter in the middle, the elder and the lorekeeper on top. Six bridges lead from the first deck to an outer ring on stone piers, some of them carrying water, with round tree houses on both sides and the Singing Ring for duels. The city draws itself round the tree that is there, so it fits every seed. 15 people.
**52b. Boughstead** (`ElvenHamlet`, `projectzero:elven_hamlet`), six tree houses round a stair tree, rare in the Elderwood. 8 people.
**52c. The dwarven hold** (`DwarvenHold`, `projectzero:dwarven_hold`), in mountains: a gate between two stone smiths, 48 steps down, and at the bottom a pillared hall with stalls, the Great Forge with its anvil and falls of lava, homes, a mine, a brewhall and the rune ring. Every room brings its own shell, so caves and water stay out. 12 people.
- Both kinds obey the spacing rule (§47), count as towns for monsters and terrain (`TownZones`), and need new land.

**52d. The people** (`peoples/FolkEntity`, `FolkRole`): one entity, 17 roles besides the villagers, 69 painted skins with their own body shape and modelled hair, ears, beards, hats, aprons and tools (`tools/textures/peoples_skins.py`). They keep hours: work, a common meal, leisure, a bed of their own; wardens and shield guards are up at night. A name stone at each door belongs to one of them and brings a lost one back after some days.
- **What only they can do.** Elves: the enchanter wakes enchantments in a held thing, the tree singer's song gives a timed blessing. Dwarves: the runesmith cuts one lasting rune into a weapon, tool or armour, the weaponsmith mends anything. Better standing gives better work. Eleven shops with goods of their own.
- **Errands** (the grove keeper, the mine foreman): one a day, a bundle of something the people need, for Marks and standing.

**52e. Two Grandmaster paths** (`peoples/FolkTrials`; the common rules are in §22i). Needed first: Exalted, ten errands, and Nithrak beaten (elves) or an orc warboss (dwarves).
| | Elves, asked of the spirit elder | Dwarves, asked of the forge thane |
|---|---|---|
| 1 | **The Listening**, five nights: stand still, look at each light before it fades | **Seven Heats**, seven days: two drum beats, strike on the third, nine good blows of twelve |
| 2 | **The Seedlight**: carry a light 40 blocks down, no blow struck, not hit three times, no flying | **The Held Line**: three waves of orcs, without leaving the ring of fire |
| 3 | **Three questions** | **The Masterwork**: a weapon forged from a monster (§16), and metal for the fire |
| 4 | Duel with the bladesinger, three rounds, roots burst from the ground | Duel with the thane (on the ring 07:00 to 09:00 and 15:30 to 17:00), vents open |
| Gives | **Spirit Affinity**: Soul, Sun and Geomancy magic +2% a point, Rootwalkers and wood spirits leave you in peace | **Anvil Heart**: heavy weapons +2% a point, damage taken -0.4% a point (at most 30%) |

Nobody dies in a duel. Whoever is thrown off the ring is put back twice; the third time counts as lost.

**52f. Art.** Seven painted faction emblems and three icons for the sixth stats (`tools/textures/standing_emblems.py`). System notices now show whole messages instead of the first two lines.
- **Testing:** `/pz folk list | talk <role> | choose <role> <option> | trial`.
- **Claude's choices, for the owner to confirm:** all names, Anvil Heart, what the paths need, which people come later, all numbers (the balance pass comes afterwards).
