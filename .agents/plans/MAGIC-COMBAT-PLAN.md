# Pure Magic Combat: Design Plan

**Status: [Planned], approved by the owner 2026-12-06 (drafted 2026-12-05; revised 2026-12-06 with the owner's feedback: quick-cast and full-cast on both catalysts, weather-shaping for specialized elements, the GTA-style spell wheel with no time slowdown, and chunk-sized ultimates that grow with mage level).** Folded into `DESIGN-DOCUMENT.md` §19 and `ROADMAP.md` (M1..M13) on 2026-12-06. Open decisions in §16 take the recommended answers.

**Owner's words (2026-12-05):** *"create a plan to include pure magic combat. review magic combat from the anime frieren, and other similar magic mods for minecraft like mahoutsukai and god of wand. I want pure awesomeness for magic combat with intricate details in animations and a variety of powers, attacks, defenses, and other similar things."*

**Pillars served:** **bosses are fights** (a mage must read, ward, counter and punish, not stand still and spam) and **growth is earned** (a mage's circles, catalysts and spell list visibly grow). The System pillar is served by mage rank and spell analysis showing up in System windows.

**What the player should feel:**
- **Mastery:** a duel of reading the enemy's mana and wind-up, warding at the right moment, then answering with the right element.
- **Power:** a charged spell that visibly builds (circle, rings, hum, mana wind in the robes) and lands with a hit you feel.
- **Awe:** late-game spells the size of the sky, used rarely.

**Originality rule (AGENTS.md §3).** We take ideas and structures only. No spell names, characters, art, sounds or exact effects from *Frieren*, *Fate*, Mahou Tsukai, God Wand, Iron's Spells or any other work. Every name below is ours.

Contents
1. What we take from the references
2. The core idea: four verbs
3. Casting flow and controls
4. Mana and mana control
5. Defense: wards, perfect wards and counters
6. Spell list by school (about 70 spells)
7. Elemental reactions and the environment
8. Enemy mages and anti-mage enemies
9. Animation and VFX detail
10. Progression
11. How it fits the existing systems
12. Formulas, numbers and tuning knobs
13. Build order (builder prompts)
14. Edge cases
15. Acceptance checks
16. Open decisions for the owner
17. Sources

---

## 1. What we take from the references

### 1a. *Frieren* (anime and manga)

What makes its magic fights great is that they are **duels of knowledge and reading**, not bigger numbers.

| In the show | What we take (our version) |
|---|---|
| A once-feared killing beam becomes everyone's "ordinary offensive spell" once mages study it, and everyone learns the defensive spell that blocks it. | **Piercing Ray** is our everyday mage attack. **Lattice Ward** is the everyday answer. Mage fights are about getting around wards, not raw damage. |
| Defensive magic is a shell of **hexagonal panels** that block magic well, cost mana per hit, and **are weak against physical attacks**. Attackers win by draining the defender's mana. | Lattice Ward is built from hex panels that crack and shatter one at a time. Absorbing costs mana. **Physical and Blunt hits crack panels twice as fast.** A ward fight is a mana race. |
| Mages **suppress their mana** to look weak, and read each other's mana to judge danger. A tiny **flicker** in suppressed mana gives a master away. | **Mana Veil** (hide your mana: mobs notice you later, enemy casters underestimate you) and **Mana Sense** (read a creature's mana tier). A veiled boss shows a faint flicker that high Sense can catch. |
| The heroine fights **fast and accurate** with plain spells; speed of casting beats raw power. | **Quick-cast vs full-cast:** most spells can be released early for less power. Rapid-fire bolt streams are a real build. |
| Each mage has a niche: water only where water exists, ice from moisture in the air, earth by touching ground, binding only while you can see the whole target, cutting anything you can *imagine* cutting, copying magic, illusion clones, golems, flight, flower fields. | **Environment matters** (Frost and water spells are stronger in rain or near water, Storm in thunderstorms, Geomancy needs ground). **Binding Gaze** needs line of sight. **Conviction Edge** cuts through wards on marked targets. **Mirror Double** clones, **Mana Golem**, **Bloomfield**. |
| Studying an enemy's spell lets you learn it and build its counter. | **Spell Analysis:** ward or counter an enemy's spell enough times and the System deciphers it; craft a skillbook of a weaker version. |
| Mages are **physically weak** up close; the best ones also train their body. | Pure mages are fragile in melee but get close-range answers (**Mana Cleave**, **Blink**, **Repulse**). Hybrids are allowed. |
| A **multi-stage mage exam** with rival candidates, judged on judgment and teamwork. | **Circle Trials** at the mage faction to rank up (§10c). |

### 1b. Mahou Tsukai (Minecraft mod, 1.21.1 NeoForge)

Fifty-plus spells in eight schools: area **boundaries** (barriers that drain mana while up), **projection** (conjured weapons), **displacement** (teleport, swapping), **exchange** (trade one resource for another), flashy **mystic** attacks, **familiars** for scouting, **mystic eyes** (timed sight buffs and curses). Mana **grows the more you spend it**; leylines change regen; casting starts from a blood circle.

We take: **mana capacity that grows with use** (capped, §10d), **mana veins** in the world that change regen (near Awakening crystals and in mana-dense dungeons), **toggled area wards that drain mana** (Sanctuary Dome), **familiars** for scouting, **sight-based curses**, a **swappable spell-loadout catalyst** (our tome). We do not take the Fate references, the blood-circle crafting or the named legendary weapons.

### 1c. God Wand (Minecraft mod, 1.20.1/1.21.1)

One wand, five skills, a **skill wheel**, and **hold-to-charge spells with visible build-up**: a spinning cyan orb before release; a **gravity orb that lifts blocks and mobs then slams them down** (terrain restored after); a **boulder drill** that rises out of the ground, spins and slams; a far-range **light column that marks the target** while a long charge builds; a **charged stone cannon** that pierces mobs and walls with damage by charge level.

We take: **charge tiers you can see** (the circle gains rings, the projectile grows and spins), **lifting terrain as a visual that is restored afterwards** (fits our "terrain scars that heal" rule in §19), and **heavy earth magic** as a mage's Blunt damage. We do not take permanent craters from ordinary spells (only cinematic ultimates scar, and they heal), and we do not put a ground marker at the *enemy's* target (no warning overlays).

### 1d. Other magic mods worth learning from

- **Iron's Spells 'n Spellbooks:** nine schools with their own gear; spellbooks as a loadout; spell levels from scrolls; **three cast types (instant, long cast, continuous)**; a counterspell; very good player cast animations. We take the cast types (§3c), school-themed gear sets and school-specific focus items.
- **Ars Nouveau and Electroblob's Wizardry:** spell **forms, effects and augments**; wand tiers (novice to master); **discovering unknown spells by casting them**. We take augments as **skill tiers II-V** (already built backend) and discovery as **Spell Analysis**.
- **Hex Casting / Psi:** drawing patterns to cast. Too slow for our combat, so we take only the look: **sigils traced in the air** for counters.

### 1e. What none of them do, and we will

- **Souls timing for magic.** Enemy casters have readable wind-ups you can **counter in their signal window**; your own wards have a **perfect timing**; spells have punish windows.
- **Hit juice for spells** (hitstop, flashes, element impacts) using the systems already in `HitJuice`, `ClientSkillVisuals` and `EnemyReactions`.
- **A visible mage rank:** the number of rings in your casting circle *is* your rank.

---

## 2. The core idea: four verbs

A pure mage fights with four verbs. Each has its own button, so the mage never needs a melee weapon.

| Verb | What it is | Input | Melee equivalent |
|---|---|---|---|
| **Strike** | The catalyst's basic attack: Mana Bolt chain, hold for Piercing Ray | Left-click (tap / hold) | Sword combo |
| **Ward** | Raise a hex-panel barrier; time it for a Perfect Ward | Right-click (hold / tap on time) | Block and parry |
| **Shape** | Prepared spells: attacks, control, mobility, summons, utility | `Z X C V` + presets (built), tome key | Skills |
| **Read** | Sense and hide mana, analyse spells, spot casters' wind-ups | Passive + Mana Veil toggle | Reading wind-ups |

**Commitment cost:** mana and cooldowns (no stamina bar, owner rule). Wards drain mana, so a mage who wards everything runs dry and must disengage. Moving while casting is slower; heavy casts root you.

**Strengths and weaknesses (so no class is dominant):**
- Mages are best at **range, area, elemental weakness hunting, control and counters**.
- Mages are worst at **sustained single-target damage when out of mana**, **fights in tight spaces**, and **enemies that hit wards physically** (Blunt brutes) or **eat magic** (§8b).

---

## 3. Casting flow and controls

### 3a. Catalysts (what you hold)

A **catalyst** is any item that casts. It is a new **weapon class** `CATALYST` next to the classes in `WeaponClass`, all **Light** weight.

| Catalyst | Hand | Strike (left-click) | Ward | Notes |
|---|---|---|---|---|
| **Wand** | Main, one-handed | Fast Mana Bolt chain (3-hit); every spell can be quick-cast or full-cast, at **wand scale** (smaller, see below) | Small ward (3 panels), slightly wider Perfect Ward window | **The off-hand is free: tome, orb, dagger or buckler.** This is the wand's real advantage. Cheap, early (E-D). |
| **Staff** (mage staff) | Two-handed | Slower, heavier bolts; every spell can be quick-cast or full-cast, at **full scale** | Big ward (7 panels) | Spell power and Intelligence scaling. Intermediate and high staffs need a level (§19). A **Staff Strike** melee bash for emergencies. Different item family from the monk's polearm staff (§22i). |
| **Tome** | Off-hand | none | none | Holds **2 extra "tome spells"** cast with a new key (`G` by default), so a wand mage has 6 spells live. Pages riffle on cast. |
| **Orb** | Off-hand | none | +ward panels and strength | Floats beside the hand and orbits on cast. The defensive off-hand. |
| **Spellblade** (later) | Main | Melee swings with a spell rider on the finisher | Small ward | For hybrids; any melee class can take a spellblade core instead. |

- **Catalyst cores** set the element of the catalyst's Strike: Arcane by default; slot a **Frost core** (from a Rime Slime core), **Sun core** (Sulfur Slime / infernal parts), **Storm core**, **Hex core**, **Soul core**, **Blight core** (Bog Slime) and so on. Cores come from monster parts (§18) and the Synthesizer. Swapping cores happens at the Skill Workbench, not mid-fight.
- Catalysts roll stats like accessories (§12): spell power, mana, cast speed, ward panels, an element bonus.
- **Worn, not hidden** (§12b): wand at the hip, staff across the back, tome on a belt chain, orb hovering at the hip. Drawing plays a **swap flourish** (wand twirl, staff spun once overhead and planted, tome snapped open).

**Quick-cast and full-cast on both (owner, 2026-12-06).** Wands and staffs cast every spell the same two ways:
- **Quick-cast:** tap the spell's key (or tap left-click for the loaded spell). It fires after the snap wind-up at the first charge tier: fast, cheaper, weaker.
- **Full-cast:** hold the key through all charge tiers and release. The circle grows ring by ring and the spell reaches full power and size.

The difference between them is **scale**, not which spells they can cast:

| | Wand | Staff |
|---|---|---|
| Spell size (area radius, projectile size, beam width) | ×0.65 | ×1.0 |
| Full-cast power ceiling (`chargeMult` at top tier) | ×1.25 | ×1.6 |
| Circle size | ×0.6, one circle at the wand tip | ×1.0, staff-head circle plus a ground circle from tier 2 |
| Ultimate radius | ×0.75 | ×1.0 |
| Wind-up | ×0.85 (quicker) | ×1.0 |
| Off-hand | **Free** (tome +2 spells, orb +2 ward panels, dagger, buckler) | None (two hands) |

So a wand mage trades size for flexibility: a smaller but faster spell plus whatever the off-hand brings. A staff mage hits bigger and wider but holds nothing else.

Players **without** a mage job can still use a wand or staff: Strike and Ward work, and they can learn spells from skillbooks. Mage jobs add bonuses (§10a).

### 3a2. Creative test wands (owner, 2026-12-06: for testing)

One **creative wand per element**: **Arcane, Sun, Frost, Storm, Hex, Soul, Blight and Geomancy** (`projectzero:test_wand_<element>`). They are testing tools, not loot.

- **Where:** only in a **"Project Zero: Testing"** creative tab and via `/pz wand <element>` (op only). Not craftable, never in loot or shops.
- **Who can use them:** a player in Creative mode or with op permission. For anyone else the wand does nothing and its tooltip says "Testing item".
- **What they cast:** **every spell of that school**, including ultimates and the weather ritual, whether or not you have learned it or reached its Circle. The spell wheel (§3e) shows the whole school.
- **Test modes:** shift + right-click cycles **Normal** (real mana, cooldowns and rules), **Free** (no mana cost), and **Free + no cooldown**. The mode shows on the action bar.
- **Test level:** shift + scroll sets a **test level from 1 to 200** for that wand. It is used for spell power, ultimate size (§6n) and weather radius (§7b), so one tester can check Skyfall at level 75, 100 and 200 without leveling. It never changes the player's real level.
- **Wand or staff scale:** a toggle (shift + middle-click) switches between wand scale and staff scale (§3a), so both can be checked with one item.
- **Look:** the normal wand model in the element's colors with a striped "test" grip, so it is never mistaken for real gear in screenshots.
- **Build order:** the Arcane test wand ships with M1; each school's test wand ships in the same prompt as that school (M5, M9).

### 3b. The cast state machine

Every spell runs the five phases from the `game-feel` skill, on the server, synced to clients:

| Phase | Player spells (20 TPS) | What you see |
|---|---|---|
| **Opening** (wind-up) | 2-6 ticks (snap), longer for charged | Pose starts, the circle draws itself |
| **Signal** | 1-2 ticks | The circle flashes, a rising chime |
| **Release** (strike) | 1-3 ticks | Burst, projectile or effect leaves |
| **End pose** | 4+ ticks | The hand stays out, the circle collapses into motes |
| **Return** | 4-12 ticks | Back to guard. Your punish window as seen by the enemy |

- **Interrupts:** taking a hit with poise damage above your **cast poise** during Opening or a charge cancels the spell (**Backlash**: a small mana loss, a spark-pop on the circle, a stumble pose). Heavy armor raises cast poise but slows casting (§11). Some spells grant cast poise while channeling (**Steady Mind** passive).
- **Movement:** walking while casting is at 60% speed, channeling at 40%, ritual casts root you. Sprinting cancels a charge.
- **Cooldowns belong to spells** and survive preset swaps (built).
- **Queueing:** a spell pressed during another spell's End pose is queued and starts on Return. This makes chains feel smooth (like combo chains in melee).

### 3c. Cast types

| Type | How it works | Example |
|---|---|---|
| **Snap** | Instant. 2-4 tick wind-up. | Mana Bolt, Blink, Counterseal |
| **Charged** | Hold to charge through **tiers** (each adds a circle ring, a louder hum and a bigger core), release to fire. Tap or release early for a weaker version (**quick-cast**); hold through every tier for the **full-cast**. Both work on wands and staffs (§3a). Holding past full charge for 2 s causes an **overcharge backlash**. | Piercing Ray, Glacial Spire, Stone Cannon |
| **Channel** | Hold to keep the effect going, mana per tick. You can steer slowly (turn rate cap 6°/tick). | Bolt Stream, Searing Beam, Soul Siphon |
| **Sigil** | Places a rune on a surface or in the air. It arms after a short delay, then triggers or lasts. Visible only as *your* rune on the block you chose, so it does not break the no-warning rule. | Static Snare, Stillfrost, Sanctuary Dome |
| **Stance** | A toggled aura that drains mana per second. One stance at a time. | Phoenix Mantle, Hailguard, Mana Veil |
| **Ritual** | 2-4 s rooted cast for ultimates; the camera pulls out (§19 cinematic rule). Can be warded by allies. | Starfall Lattice, Dawnbreak, Winter's Verdict |

### 3d. Aiming and the camera

- **Shoulder camera** for charged, channel and ritual casts (already planned in §19): eases from first person to over-the-shoulder with a small reticle, eases back after.
- **Soft aim assist:** projectiles bend up to 3° toward a hostile under the reticle. Off in PvP.
- **Target lock** stays optional and later (game-feel §4).
- **First person stays fully playable:** circles draw in front of the hand, scaled down and mostly transparent in the middle so they never block the view.

### 3e. The spell wheel (owner asked, 2026-12-06)

**Answer: yes, and it should be a core control, not an option.** A GTA-style weapon wheel suits catalysts well. Mages will know 20-40 spells but only have 4 keys (×3 presets). The wheel lets them reach the rest without opening a menu, and it gives the catalyst's left-click a reason to change during a fight. **No time slowdown** (owner, 2026-12-06): the world keeps running for everyone, which keeps it simple and fair in multiplayer.

**How it works:**
1. **Open:** hold `R` for 0.25 s while holding a wand or staff. Tapping `R` still cycles presets (built). The wheel fans open over 4 ticks around the crosshair.
2. **Segments:** 8 segments by role, like the GTA weapon categories: **Attack, Area, Defense, Control, Mobility, Summon, Utility, Ultimate**. Each segment holds every learned spell of that role. Hovering a segment shows its current spell; **the scroll wheel cycles the spells inside that segment** (GTA's "several guns per slot").
3. **Select:** move the mouse toward a segment and release `R`. The chosen spell becomes the catalyst's **loaded spell**: left-click casts it (tap = quick-cast, hold = full-cast). The default loaded spell is the Mana Bolt chain / Piercing Ray.
4. **Z/X/C/V stay** as instant hotkeys for the 4 preset spells. The wheel is for everything else and for changing what left-click does.
5. **While it's open:** you keep moving at 50% speed, can't attack or ward, and enemies keep attacking. Opening it mid-fight is a real risk, so players learn to pick during the punish windows.
6. **Switch lock:** selecting from the wheel locks casting for 6 ticks (shorter than the 10-tick preset lock), so swapping isn't free.
7. **Per catalyst:** each wand and staff remembers its own loaded spell and last segment choices (stored on the item's data component), so swapping from an "ice wand" to a "storm staff" swaps the whole setup.
8. **Off-hand tome:** a tome adds an **inner ring** with its 2 tome spells.
9. **Cooldowns** belong to the spell, as today. A spell on cooldown shows a sweep on its icon and can still be loaded.

**Look (System style, `system-ui-style`):** a translucent blue ring with thin cyan dividers. Each segment shows its spell icon, its element color as a thin rim, a cooldown sweep and the mana cost. The hovered segment pushes outward 3 px and brightens, with a soft tick sound. The centre shows the spell's name, element, cast type, charge tiers and a small silhouette of the held catalyst. The rest of the screen dims by 20% (client only, no slowdown). Closing it plays a quick fold-in.

**Server rules:** the client only sends "load spell X on this catalyst". The server checks that the spell is learned, isn't locked by a cast in progress, and that the catalyst is held, then saves it on the item. Nothing on the server pauses or slows down.

---

## 4. Mana and mana control

### 4a. The pool

- Max mana and regen are built (`Intelligence`: 10 mana per point, regen `1 + 2%/s`).
- **Out-of-combat regen** gets a ×2 bonus after 5 s without casting or being hit, so mages don't wait around between fights.
- **Mana veins:** areas near Awakening crystal formations, inside gates of rank C and up, and along rare surface **mana veins** (seen only with Mana Sense, like Mahou Tsukai's leylines) give +50% regen. Red gates and some sealed zones have **mana-dead** areas with -50% regen, a real threat to mages.
- **Mana potions and crystals:** Mana Crystal Shards (built) can be crushed for an instant refill with a long cooldown, so they don't replace regen.

### 4b. Mana Veil (suppression)

A stance with no mana drain but a cost: while veiled, your **spell power is capped at 70%**.

- Hostile mobs notice you at 60% of their normal range.
- Enemy casters and bosses with a **Read** behaviour **underestimate** you: they start with their weakest pattern and don't ward on reflex.
- The **first spell you fire from the veil** gets **Ambush**: +40% damage and +50% poise damage, then the veil drops.
- **Unveil:** dropping the veil on purpose releases your full mana in a burst: an aura flare in your element color, sized by your max mana. Mobs **two or more ranks below you flee** for 3 s (mobs just as weak as the first-gate ones in Frieren's "you've been hiding your mana" moment). Bosses are never scared but play a short recoil pose.

### 4c. Mana Sense (reading)

- **Passive:** looking at a creature for 0.5 s shows its **mana tier** (Faint, Low, Moderate, High, Vast, Abyssal) in the mob info panel (the §21e mob panel), never over the creature.
- **Active pulse** (`Mana Sense` spell): a soft ring of sound and a screen-edge shimmer; for 4 s, veiled or invisible creatures in range give off faint motes, hidden seals (§9 hidden ruins) hum, and mana veins glow. Range scales with Sense.
- **Veil flicker:** veiled enemies (and veiled players in PvP) shimmer for one tick every few seconds. With Sense above a threshold you see the flicker and the tier is shown as "?? (suppressed)".

---

## 5. Defense: wards, perfect wards and counters

Defense is half of mage combat. There are five layers, each answering a different threat.

### 5a. Lattice Ward (hold right-click)

- Panels unfold from the palm (or the staff head) as a curved shell of **hexagonal panels**: 3 for a wand, 5 with an orb, 7 for a staff. It covers a front cone of about 100°.
- Each panel has **panel HP**. Damage that hits the ward is taken by the panel it strikes and **costs mana** equal to the damage × ward efficiency.
- **Physical damage (Slash, Pierce) counts ×1.5 against panels, Blunt ×2.** Magic counts ×1. This keeps "wards are weak to physical" from the reference and gives melee a way to break turtling mages.
- When a panel breaks it **shatters into shards** and that part of the shell is open. Panels regrow one at a time after 1 s without damage.
- **Ward Break:** if every panel breaks, or mana hits zero, the caster is **staggered** (like a guard break) for 20 ticks.
- Magic blasts that **cannot be parried** (§10 rule) **can** be warded. Grabs ignore wards.

### 5b. Perfect Ward (tap right-click on the strike)

- Uses the same timing as the built parry (`ParryRules`, about 4 ticks, wider with Sense).
- On time: no damage and no mana cost, the panels flash white, a crystalline ring sound plays, and:
  - **Projectiles** (arrows, sling stones, enemy spell bolts) are **reflected** back along the aim line at 75% damage.
  - **Melee hits** knock the attacker back with a mana pulse and deal poise damage like a parry.
  - **Spell beams** split around you for their duration.
- Too early or late becomes a normal ward. Spamming costs mana.

### 5c. Counterseal (spell, snap cast)

- Trace a quick sigil in the air at a **casting enemy**. If it lands during the enemy's **Opening or Signal**, the enemy spell is **cancelled**, the enemy suffers a Backlash stagger, and you get half the mana cost back.
- Missed counters (no cast in progress) waste the mana and go on a short cooldown, so it is a read, not a spam.
- Bosses' biggest spells take **two** counters (or a counter plus a stagger), so ultimates stay scary.
- This is how mages answer magic attacks the way melee answers swings with a parry.

### 5d. Other defensive spells

| Spell | Type | What it does |
|---|---|---|
| **Mirror Ward** | Snap, 1 s | A flat mirror pane. Reflects curses, ailment spells and projectiles; doesn't stop melee. |
| **Sanctuary Dome** | Sigil, toggled | A party-sized hex dome (radius 4) that drains mana per second and per hit. Allies inside take reduced magic damage. |
| **Mana Skin** | Passive | A thin layer worth 10% of max mana that absorbs damage, recharges after 6 s out of combat. Visible as a faint sheen on hit. |
| **Unweave** | Snap | Dispels your ailments, or strips one enemy buff or ward layer. |
| **Null Field** | Sigil | A zone where nobody can start a spell for 4 s, you included. A duel tool for boss casters. |
| **Thorned Lattice** | Tier upgrade of Lattice Ward | Panels that break send their shards at the attacker. |
| **Earthen Bulwark** | Snap | A wall of raised blocks (restored later) that blocks physical damage and projectiles, but not area magic. The answer to brutes. |
| **Repulse** | Snap | A short-range mana shove that knocks back everything within 3 blocks. A mage's "get off me". |
| **Blink** | Snap | Short teleport (6-10 blocks) with 6 i-frame ticks. Not a dodge key, a spell with a cooldown, so it respects the owner rule. |

---

## 6. Spell list by school

About 70 spells across 11 schools, so there is real variety for builds. Each is a skill in the existing JSON system (§11h). **Tier** = the mage Circle needed (§10b): I (start) to VII. **Cast** = cast type. The VFX column is a one-line target; §9 has the full rules.

### 6a. Arcane (pure mana, the base school; neutral damage)

| Spell | Tier | Cast | Role | What it does and looks like |
|---|---|---|---|---|
| **Mana Bolt** | I | Snap | Strike | Basic 3-hit chain from the catalyst: bolt, bolt, **split shot** of three. White core, cyan edges, short streak trail. |
| **Piercing Ray** | I | Charged (3 tiers) | Strike | Our everyday attack spell: a straight beam that pierces through mobs. Tier 1 a thin needle, tier 3 a thick lance that leaves a fading line in the air and a scorch dot where it ends. |
| **Bolt Stream** | II | Channel | Attack | Rapid-fire stream of small bolts, 6 per second, slight spread. The fast, accurate sniper style. |
| **Seeker Motes** | II | Snap | Attack | 5 motes orbit you for 8 s and fire one at a time at whatever you hit. |
| **Mana Cleave** | II | Snap | Close defense | A crescent of raw mana swept in front of you (2.5 blocks). For when enemies reach you. |
| **Arcane Detonation** | III | Snap | Combo | Detonates all your lingering motes, bolts stuck in targets, and sigils at once. |
| **Prism Lance** | IV | Charged | Attack | The beam splits through a crystal prism into 3-5 rays that fan out. |
| **Starfall Lattice** | VI | Ritual | Ultimate | A huge circle opens in the sky and fires dozens of piercing rays down over 3 s. Radius 9 at unlock (18 blocks across, a little over a chunk), growing with level (§6n). |

### 6b. Warding (defense and counters, §5)

Lattice Ward (I), Perfect Ward (I, technique), Mana Skin (I passive), Repulse (I), Counterseal (II), Mirror Ward (III), Unweave (III), Sanctuary Dome (IV), Thorned Lattice (IV upgrade), Null Field (V), **Aegis of Panels** (VI ultimate: every ally in 12 blocks gets a full lattice for 8 s).

### 6c. Sun (fire and light; Burn)

| Spell | Tier | Cast | What it does and looks like |
|---|---|---|---|
| **Ember Lance** | I | Charged | A spinning fire spear that bursts and sets Burn. Embers fall off its tail. |
| **Flashpoint** | II | Snap | A blinding flash in a cone: mobs lose track of you for 2 s, undead flinch. A white frame on nearby screens (accessibility toggle). |
| **Searing Beam** | III | Channel | A thick orange-white beam that heats up: the longer it stays on one target the more it burns. |
| **Wings of Flame** | IV | Snap | Two sweeping arcs of fire from your back, leaving a wall of flame on the ground for 4 s (from the §21e spell reference). |
| **Phoenix Mantle** | V | Stance | Fire wraps your shoulders; melee attackers burn, and you leave a heat shimmer. |
| **Sunpillar** | V | Charged | A pillar of light drives down from the sky at your aim point after a 1 s delay. Huge vs Undead and Abyssal. |
| **Dawnbreak** | VII | Ritual | Cinematic ultimate: a second sun rises over the battlefield, then collapses into the target. Scorched ground heals afterwards. |
| **Skyfall** (meteor shower) | VI | Ritual | The sky splits into a ring of burning rifts and meteors rain down over 4-6 s. **Its size depends on the caster's level:** radius 12 at level 75 (1.5 chunks across), about 22 at level 100 (nearly 3 chunks), up to 32 (4 chunks) past the level ceiling. More meteors as it grows. Each meteor leaves a small crater that heals. See §6n. |

### 6d. Frost (cold; Chill → Freeze)

| Spell | Tier | Cast | What it does |
|---|---|---|---|
| **Rime Shards** | I | Snap | A shotgun of ice shards at short range. |
| **Glacial Spire** | II | Charged | A line of ice spikes erupts from the ground toward the target, one after another (ground-traveling, not a marker). |
| **Frostwalk** | II | Stance | Water freezes under your feet, you leave a frost trail; enemies on it are chilled. |
| **Hailguard** | III | Stance | Three ice plates orbit you and absorb one hit each, then re-form. |
| **Stillfrost** | IV | Sigil | A frost seal that freezes everything that walks over it once. |
| **Breath of Rime** | IV | Channel | A cone of freezing mist that builds Chill quickly. |
| **Winter's Verdict** | VII | Ritual | Cinematic ultimate: the sky dims, snow falls sideways, the ground freezes in a ring (radius 12 at unlock, growing with level, §6n) and every enemy is frozen and then shattered. Ice melts back over 30 s. |

**Environment:** Frost spells are +25% stronger in rain, snow or within 3 blocks of water, -15% in deserts and the Nether.

### 6e. Storm (lightning; Shock)

| Spell | Tier | Cast | What it does |
|---|---|---|---|
| **Arc Lash** | I | Snap | A whip of lightning that jumps to 2 more targets. |
| **Thunderstep** | II | Snap | Blink that leaves a lightning trail and shocks what you pass through. |
| **Static Snare** | II | Sigil | A rune that shocks and roots the first mob over it. |
| **Ball Lightning** | III | Charged | A slow, crackling orb that zaps everything near its path, then pops. |
| **Overcharge** | IV | Stance | Your Strike becomes lightning; every 5th hit calls a bolt. |
| **Stormcall** | VI | Ritual | A halo ring opens in the clouds and a serpent of lightning coils down onto the target area (from the §21e spell reference). |
| **Conjure Tempest** | V | Ritual (specialists only) | Calls a real local thunderstorm over a wide area around the caster: dark clouds roll in, rain falls, lightning strikes hostiles. See §7b. |

**Environment:** +25% in thunderstorms or rain; Shock jumps one extra target if the targets are wet or wearing metal armor. A Storm specialist can **make** that weather with Conjure Tempest (§7b).

### 6f. Hex (curses and binding; Curse)

| Spell | Tier | Cast | What it does |
|---|---|---|---|
| **Curse Brand** | I | Snap | A sigil burns onto the target: Curse and +10% damage taken from you. |
| **Binding Gaze** | II | Channel | Holds a target in place **as long as you keep it fully in view and keep channeling**. Losing line of sight or taking a heavy hit breaks it. Bosses resist after 1 s. |
| **Hex Chains** | III | Charged | Chains of violet glyphs erupt from the ground around the target and pull it down. |
| **Withering Veil** | III | Sigil | A zone of smoke that cuts healing and poise regen. |
| **Puppet Strings** | V | Channel | Briefly controls a mob two ranks below you: it attacks its allies. |
| **Conviction Edge** | V | Snap | An invisible cutting arc at 5 blocks. On a target carrying your Curse Brand it **ignores wards and shields**. Your own idea of "this can be cut", turned into a rule. |

### 6g. Soul (spirit; Drain)

| Spell | Tier | Cast | What it does |
|---|---|---|---|
| **Soul Siphon** | I | Channel | A teal tether that drains health and mana. |
| **Wisp Lanterns** | II | Snap | Three spirit wisps that drift to enemies and burst. |
| **Spirit Hand** | III | Snap | A ghostly hand that grabs a target and pulls it to you. |
| **Revenant Guard** | IV | Snap | A spectral knight appears and blocks one strike for you. |
| **Soul Shackle** | built | Gravewarden's signature (root + siphon). Gets new VFX. |
| **Requiem Bell** | VI | Ritual | A huge spectral bell tolls three times; each toll drains every enemy in range. |

### 6h. Blight and Verdant (nature, poison; Poison)

| Spell | Tier | Cast | What it does |
|---|---|---|---|
| **Thornbind** | I | Snap | Thorny vines grab the target's legs. |
| **Spore Burst** | II | Snap | A puff of spores that poisons in an area. |
| **Rootwall** | III | Snap | Roots burst up as a wall that blocks physical damage. |
| **Bloomfield** | II | Snap | A field of glowing flowers spreads around you; allies in it regenerate slowly. Mostly a joyful utility spell, and it un-corrupts soil. |
| **Verdant Grasp** | V | Charged | A giant hand of roots rises and crushes a target. |

**Environment:** Blight spells cost less in forests and jungles; Poison doesn't affect Plants and Duskborn (built rule).

### 6i. Geomancy (earth; deals Blunt)

The mage's **physical** answer: it breaks enemy wards, hits Ooze cores and Constructs.

| Spell | Tier | Cast | What it does |
|---|---|---|---|
| **Stone Bullet** | I | Snap | A fist-sized rock torn from the ground and thrown. Needs solid ground within 4 blocks. |
| **Stone Cannon** | III | Charged (4 tiers) | A drill-shaped boulder forms and spins faster with each tier, then fires and pierces mobs. Visual chunks of the ground lift to form it. |
| **Upheaval** | IV | Snap | Blocks in a line jump up and settle back tilted (restored), launching mobs. |
| **Gravity Well** | V | Charged | A dark orb lifts nearby mobs and loose blocks into the air; recasting collapses it and slams everything down. Terrain is restored. |

### 6j. Spatial (movement and position)

Blink (I), **Recall Anchor** (II, mark a spot and return to it within 10 s), **Displace** (III, swap places with a target), **Pocket Rift** (IV, catch one projectile in a small rift and send it back later), **Glide** (IV, slow fall and short hover on a disc of light; full flight is an open decision), **Rift Gate** (VI, a two-way portal for the party in combat range).

### 6k. Conjuration and illusion

| Spell | Tier | Cast | What it does |
|---|---|---|---|
| **Spectral Blade** | II | Snap | A translucent weapon appears in the air and slams down with your gesture (§21e reference). |
| **Mirror Double** | III | Snap | A clone that runs off and casts weak bolts; enemies may target it. It shatters like glass on hit. |
| **Mana Golem** | IV | Charged | A stocky golem of crystal and mana that guards you for 20 s. |
| **Familiar** | II | Snap | A small mana bird you can see through (scouting; 30 s). |
| **Blade Halo** | V | Stance | A ring of crystal blades orbits behind you and fires one per Strike. |

### 6l. Utility and System spells

Mana Sense (I), Light Mote (I), **Mending** (II, small heal; stronger for Healer job), **Analyse** (II, §10e), **Seal-Breaker** (III, opens hidden seals with mana instead of 3 shards), **Unveil** (technique, §4b).

### 6m. The built job skills get magic versions

The existing job signature skills join the new schools: **Tempest Call** (Storm, Stormweaver), **Solar Cataclysm** (Sun, Sunbreaker), **Soul Shackle** (Soul, Gravewarden), **Cursed Edge** (Hex, Hexblade). Their behaviour stays; they get circles, poses and VFX from §9.

### 6n. Ultimate scale (owner, 2026-12-06)

Ultimates (every Ritual spell of tier VI-VII) are **much wider** than ordinary spells, and they **grow with the mage's level**.

- **The smallest ultimates cover almost a chunk:** a minimum radius of 7-8 blocks (14-16 blocks across). Ordinary area spells stay at 3-6 blocks, so an ultimate always feels a different size.
- **Every ultimate grows with level:** `ultRadius = baseRadius + growth × (level − unlockLevel)`, capped at `maxRadius`, then × the catalyst scale (wand ×0.75, staff ×1.0, §3a).
- **Meteor shower (Skyfall) scales the most:** both the area and the number of meteors grow, so a level 100 mage's Skyfall is a different event from a level 75 one.

| Ultimate | Base radius (at unlock) | Growth per level | Max radius | At level 100 (staff) |
|---|---|---|---|---|
| Aegis of Panels | 8 | 0.15 | 16 | 11.75 (allies in range) |
| Requiem Bell | 8 | 0.2 | 18 | 13 |
| Starfall Lattice | 9 | 0.25 | 20 | 15.25 |
| Stormcall | 9 | 0.25 | 20 | 15.25 |
| Winter's Verdict | 12 | 0.3 | 24 | 15 (unlock lvl 90) |
| Dawnbreak | 12 | 0.3 | 24 | 15 (unlock lvl 90) |
| **Skyfall** | 12 | 0.4 | 32 | **22** (44 blocks across) |

Skyfall meteors: `meteorCount = 12 + (level − 75) / 2`, capped at 48. Damage per meteor stays the same as it grows, so a bigger shower covers more ground rather than hitting one target harder. Levels above 100 need the ceiling break (§2) or a Monarch job, so the 4-chunk Skyfall belongs to the very top of the game.

**Keeping huge ultimates fair and fast:**
- **Only hostiles take damage** (party and other players are safe outside PvP). In towns and claimed land, ultimates do their damage but leave no terrain scars.
- **Server cost:** damage is applied in a few pulses (one per meteor or per wave), not every tick. Terrain scars are capped at 600 changed blocks per ultimate and restored over 30-60 s from saved data.
- **Client cost:** at most 8 meteors are in flight at once (the rest queue); far meteors drop to a simple streak; circle and cloud layers are meshes, not particles. The 60 FPS budget (§9i) applies to the whole ultimate.
- **Cooldowns:** 3-5 minutes, plus the ritual root (2-4 s), so they stay rare.
- **Enemy ultimates** (boss rituals) use the same rules and are always readable from the caster's wind-up and the sky change, never a ground marker.

---

## 7. Elemental reactions and the environment

Ailments are already built (`AilmentService`). Reactions trigger when a second element hits a target carrying the first ailment. Each consumes the first ailment.

| First | Then | Reaction | Effect |
|---|---|---|---|
| Chill | Storm | **Shatter** | Bonus burst (40% of the hit) and big poise damage. Ice shards fly. |
| Burn | Frost | **Steam** | A cloud that blinds mobs for 2 s and puts out the fire. |
| Poison | Sun | **Combust** | The spores ignite: small explosion. |
| Curse | Soul | **Hollow** | The target can't heal and leaks mana to you for 5 s. |
| Shock | Wet (rain, water) | **Conduct** | Shock jumps to every wet target within 4 blocks. |
| any ailment | Arcane Detonation | **Rupture** | The ailment's remaining damage is dealt at once. |

Reactions give mages a reason to carry two elements, and give party play a reason to mix casters. Bosses take reactions at half strength.

### 7b. Weather-shaping: specialized elements change the sky (owner, 2026-12-06)

The owner wants specialized elements like Storm to be able to **conjure their weather over a fairly wide area**. This is the payoff for specializing.

**Who can do it: specialists.** At **Circle IV** a mage picks one **element specialty** (a mage job's own element is picked for them: Stormweaver = Storm, Sunbreaker = Sun, Gravewarden = Soul, Hexblade = Hex). Changing it later costs an Awakening Shard at the mage faction. The specialty gives +10% power in that element and unlocks its **weather-shaping ritual** at Circle V. Only Storm, Frost, Sun and Blight shape weather; Hex and Soul get an "Eclipse"-type sky change instead (below).

| Element | Ritual | The sky and ground | What it does in the zone |
|---|---|---|---|
| **Storm** | **Conjure Tempest** | Black clouds spiral in from the edges, heavy rain, wind bends grass and leaves, constant thunder | Everything is **Wet** (Conduct reactions, §7); Storm spells +25%; lightning strikes a hostile every 2-4 s (more often at higher level); fires go out; Sun spells -15% |
| **Frost** | **Whiteout** | Snow sweeps in sideways, frost spreads over the ground, breath fogs | Frost spells +25%; enemies build Chill slowly just by standing in it; water freezes at the edges; vision fogs at range for enemies |
| **Sun** | **Heatwave** | Clouds burn away, a harsh white sun, heat shimmer, grass yellows | Sun spells +25%; rain stops in the zone; Burn lasts 50% longer; undead in the open start smoking; Frost spells -15% |
| **Blight** | **Miasma** | A low green fog, spores drifting, flowers wilting into fungus | Blight spells +25%; Poison stacks build on enemies who stay; Plants heal; healing from potions -25% for enemies |
| Hex / Soul | **Eclipse** / **Spirit Tide** | The sky dims to dusk in the zone / pale mist and drifting wisps | Hex: enemies' poise regen and healing stop. Soul: wisps rise from defeated enemies and fight for you briefly |

**Size and duration (wide, and growing with level):**
- `weatherRadius = 48 + 0.6 × (level − 60)` blocks, capped at 96. At Circle V (level 60) that is 48 blocks, about **6 chunks across**; at level 100 about 72 blocks (9 chunks across); the cap of 96 is **12 chunks across**.
- Lasts `90 + 1 × (level − 60)` seconds (90-150 s). Cooldown 10 minutes. Cast as a 3 s ritual under **open sky** (it fails underground and in enclosed dungeon caves).
- The zone stays where it was cast; it does not follow the caster.

**How it works in Minecraft (multiplayer-safe):** vanilla weather is the same for a whole dimension, so we **don't change the vanilla weather**. The server keeps a list of **weather zones** (centre, radius, element, owner, end time) and syncs them to nearby clients. Every rule that checks "is it raining here?" (Storm and Frost environment bonuses, Wet, fire going out) asks `WeatherZoneService` first and then the vanilla weather. Clients draw the zone themselves: a dark cloud layer over the zone with soft edges, rain or snow particles only inside it, wind sway, a sky tint when the player is inside, and the zone's sound bed fading in at the edge. Lightning uses the vanilla lightning entity, aimed only at hostiles (it never strikes the caster's party, never sets fires in towns).

**Edge cases:** two opposing zones (Tempest vs Heatwave) cancel where they overlap; the higher-level caster's zone wins the overlap. A new zone from the same caster replaces their old one. The zone ends early if its caster dies or logs out. Towns and claimed land block the ground effects (fires, freezing water, wilting) but not the combat effects. Bosses may conjure weather too (Rift Magus Phase 2, Storm biome lords).

**Optional, owner call:** at Circle VII, a Storm specialist could turn the **real** dimension weather into a thunderstorm. That changes the weather for every player on the server, so it would be a server gamerule (default off).

---

## 8. Enemy mages and anti-mage enemies

### 8a. Enemy casters

Magic combat needs opponents who duel back.

- **Enemy casters show circles on themselves** as part of their wind-up (recommended answer to the open question in §19). This is the body tell, not a target marker, so it keeps the no-warning-overlay rule. Circle size tells the spell's size. The circle's color tells the element.
- **Counter windows:** an enemy spell's Opening + Signal is the Counterseal window (at least 10 ticks for E-rank casters, down to 7 for S-rank).
- **Enemy wards:** some casters raise Lattice Wards; you break them with Blunt, Geomancy, Conviction Edge, or by outlasting their mana.
- **Roster (our own):**
  - Goblin Hexer (built) gets a small circle and a counterable curse.
  - **Duskborn Spellblade** (C-B): wards, blinks, a counter of its own (so you must feint).
  - **Rift Magus** (proposed dungeon boss, B): floats inside a sphere of orbiting element orbs, switches elements by phase, has a Phase 2 where it veils its mana and you must catch the flicker to find the real one among Mirror Doubles.
  - **Archive Wraith** (sealed zones): steals your last-cast spell and casts it back at you.

### 8b. Anti-mage enemies

So mage play is not a free win:
- **Spelleaters:** slimes or constructs whose core **absorbs** magic and grows (use Geomancy or melee).
- **Ward-breakers:** hobgoblin brutes with maces that crack panels fast.
- **Silencers:** Duskborn with Null Field.
- **Mana-dead zones** in red gates (§4a).

---

## 9. Animation and VFX detail

The owner asked for intricate detail. This section is the art bible for magic, built on game-feel (§3 juice order, §5 guard rails) and the AGENTS.md rules (everything animated, our own code, pixel art).

### 9a. Element palettes

Core = the white-hot centre; edge = the coloured rim; trail and aftermath use the edge color darkened.

| Element | Core | Edge | Particle sprites | Aftermath | Sound bed |
|---|---|---|---|---|---|
| Arcane | `#FFFFFF` | `#7FD8FF` (System cyan) | square motes, thin glyph shards | fading glyphs where bolts hit | glassy hum, crystal ping |
| Sun | `#FFF6D0` | `#FF9A2E` | embers, flame tongues, light rays | scorch decals, rising embers 2 s | roar, crackle |
| Frost | `#F0FBFF` | `#7CC8FF` | snowflakes, ice chips | frost patch on blocks 3 s | crisp crack, wind |
| Storm | `#FFFDE0` | `#9AB6FF` | jagged arcs, sparks | static flickers on metal | snap, rolling thunder |
| Hex | `#E3B6FF` | `#6E2BB8` (Shadow Step tint) | smoke wisps, eye glyphs | clinging smoke on the target | whisper, low drone |
| Soul | `#E9FFFB` | `#3FE0C5` | wisps, small skulls of light | wisps pulled out of the target | choir breath, bell |
| Blight | `#EFFFC2` | `#6BBF3A` | spores, petals, thorns | moss and flowers for 3 s | rustle, wet pop |
| Geomancy | `#F4E8C8` | `#9C8460` | rock chunks, dust | cracked ground, settling dust | grinding, thud |

### 9b. Magic circle anatomy

Circles are rendered **quads with pixel-art textures**, not particles, so they cost almost nothing against the particle budget.

1. **Outer ring:** a band of runes (our own alphabet, 8x8 glyphs), rotating clockwise.
2. **Inner ring:** a second rune band, counter-rotating at 1.5× speed.
3. **Geometry:** an element shape inside: Arcane a nested square, Sun a sunburst, Frost a six-arm snowflake, Storm a jagged triangle, Hex a pentagon with an eye, Soul twin crescents, Blight knotted vines, Geomancy a cracked hexagon.
4. **Core sigil:** the spell's own symbol in the centre.
5. **Rank rings:** **one thin extra ring per mage Circle** (§10b), so a Circle V mage's circles have 5 halo rings. You can tell a mage's rank by looking at their casting.
6. **Charge rings:** each charge tier adds a temporary ring that snaps in with a flash.

**Life of a circle:**
- **Draw (2-6 ticks):** the outer ring draws itself as a stroke from 0° to 360° with a bright tip, glyphs stamp in one by one, then the geometry and core fade in.
- **Hold/charge:** rings rotate; motes flow **inward** into the core (anticipation, game-feel juice step 1); each tier pulses brighter and raises the hum pitch.
- **Fire (1-2 ticks):** the circle **collapses inward** to the core, then bursts outward as a thin shockwave ring, throwing a few glyph shards.
- **Fade (6 ticks):** leftover glyphs drift and dissolve.
- **Backlash:** the circle cracks across, flickers and pops into dim shards.

**Placement:** wand: vertical circle in front of the wand tip (0.5 m). Staff: circle at the staff head, plus a **ground circle under the caster** from tier 2, plus a **tilted third circle** for ultimates (the §21e "stacked circles" look). Ritual: a sky circle as wide as the ultimate's area. Circles are always on or above the caster, never at the enemy.

**Sizes:** snap 0.6 m, charged 1-2 m (×0.6 on a wand), ritual: a sky circle as wide as the ultimate's area (14 to 64 blocks, §6n), so the circle shows how big the strike will be.

### 9c. Player casting poses

Our own keyframed poses in `client/anim`, using the built elbows and knees. Each catalyst gets its own set (owner rule: every item its own animation). Times are ticks.

**Wand snap (Mana Bolt):**
- 0-1: wrist cocks back, elbow coils, off-hand opens slightly.
- 2: flick forward, elbow snaps straight, wand tip flares.
- 3-6: end pose, arm extended, wand angled down, a wisp of mana off the tip.
- 7-12: return to guard (wand held low at the hip).
- Chain: hit 2 is a backhand flick, hit 3 a two-handed push that throws the split shot.

**Staff charged (Piercing Ray):**
- 0-3: back foot steps back, staff swings forward to point, off-hand rises palm-out beside the staff head.
- Charge: knees bend a bit more each tier, cloak and hair lift in a **mana updraft**, the staff head trembles at tier 3.
- Release: a forward lunge of the staff, recoil pushes the caster back 0.3 blocks, cloak whips back.
- End pose: 5 ticks holding the thrust; the staff head smokes.

**Channel (Bolt Stream, Searing Beam):** both hands push forward, back foot braced, small recoil jitter on both forearms each pulse, hair and cloak blown back by the stream.

**Ward:** off-hand palm pushes out; panels unfold from the palm outward in a hex wave over 3 ticks; while held, each impact pushes the arm back a little (bigger for heavier hits); a breaking panel jolts the shoulder. **Perfect Ward:** a sharp palm snap, every panel flashes white at once.

**Counterseal:** two fingers trace a fast "slash and hook" sigil in the air; the line hangs for 4 ticks and flies at the target.

**Blink:** the body dissolves into motes from the feet up (2 ticks), a streak line, then motes converge into you at the destination. The departure leaves a faint mana afterimage (reuses `AfterimageRenderer` in your element color).

**Tome:** the tome snaps open, pages riffle fast, a glowing page tears out and folds into the projectile.

**Orb:** the orb leaves the hand and orbits you once per cast, firing from wherever it is.

**Ritual:** the caster rises a little off the ground, arms spread, robes and cloak float, circles stack around the body from feet to head (the §21e "lattice of rings" reference), then both hands come down.

**First person:** the off-hand always shows when warding or channeling; the wand flicks visibly; the staff head is in the lower right; recoil nudges the view a fraction of a degree (≤ 0.3°, toggle).

**Idle and movement:** wand held low and spun once every so often; staff carried at a slant; while sprinting, a mage at Circle IV+ trails a few motes; mage robes sway on the cloak slot.

### 9d. Projectiles, beams and impacts

- **Never out of thin air:** every projectile forms at the circle core first (2+ ticks), with a white core and coloured rim.
- **Trails:** short and sharp (0.2 s), tracing the projectile, the 3-layer slash recipe adapted (white core, coloured edge, quick fade).
- **Beams:** a rendered ribbon with a scrolling pixel texture, a bright start flare at the circle, wobbling width, and a burning contact point with directional sparks.
- **Impacts:** game-feel juice order: flash, directional sparks away from you, victim white flash and flinch, hitstop tier (bolt light 1, charged tier-3 heavy 3, ultimates finisher 6 with anime extras), impact sound on the impact tick, element aftermath.
- **Element marks on the body:** the built `EnemyReactions` skill marks (burn, sparks, hex aura, soul wisps), plus frost rime and blight moss.

### 9e. Wards

- Panels are flat hexes with a subtle refraction shimmer (pixel shader-free: a scrolling highlight texture), cyan for Arcane, tinted for orbs with an element.
- Each hit sends a ripple across the struck panel and a **crack line** grows from the hit point; at 50% panel HP the crack branches; at break the panel **shatters into 6 shard particles** that fall and fade.
- Mana cost on hit shows as motes pulled from the caster into the panel.
- **Ward Break** plays a glass-burst sound and a short screen-edge crack overlay for the caster only.

### 9f. Mana aura

- **Unveil:** a vertical flare of the element color around the caster, ring shockwave on the ground, sized by max mana; low-rank mobs flinch and run.
- **High mana idle (Circle VI+):** a slow shimmer around the hands.
- **Veiled:** no aura at all; the flicker every few seconds is a one-tick glint at the chest.

### 9g. Cinematics (ultimates only)

Follows §19: camera pulls out, 2-4 s, client-only slow motion, terrain scars that heal (recorded and restored like corruption spread), a client option to shorten to the impact. Each element has one (Starfall Lattice, Dawnbreak, Winter's Verdict, Stormcall, Requiem Bell, Aegis of Panels).

### 9h. Sound

Our own sounds (sound-and-music skill), with **separate charge, release and impact sounds** per element, played on the right tick. The charge hum rises a semitone per tier so you can hear a charge is full. Enemy casters' circles have their own audible charge, so players learn by ear.

### 9i. Budgets and options

- ≤ 40 particles per hit, fewer at distance; circles and wards are meshes.
- A boss arena with 4 players casting should stay at 60 FPS on a mid-range PC.
- Client options: circles on/off for other players, screen flashes, shoulder camera, cinematic length, recoil.

---

## 10. Progression

### 10a0. Starting out: how a new player becomes a mage

1. **Get a wand (level 1+).** Starter wands are cheap at the magic store of the lowest-tier town and at the Association, and drop in E-D gate chests. Holding one lets you use Mana Bolt, Piercing Ray and Lattice Ward right away (Circle I). No job is needed.
2. **The System notices.** The first time you hit a monster with a spell, a [System] notice appears and the Association offers **"The Apprentice's First Lesson"**: kill 10 monsters with spells and Perfect Ward 3 attacks. The reward is a Hedge-mage hat and robe, a blank tome page and a first skillbook (Ember Lance, Rime Shards or Arc Lash, your pick).
3. **Build Intelligence.** Ability points in Intelligence give more mana and spell power (§12a). Sense helps with Perfect Wards and Agility helps cast speed.
4. **Learn more spells** from skillbooks (gate loot) and from lessons at magic stores.
5. **Level 10 job:** the job is still random. A mage job (Stormweaver, Sunbreaker, Gravewarden, Hexblade, or the proposed Arcanist) boosts its element. Any other job can stay a mage through catalysts and skillbooks, or reroll at an Awakening Stone, using a charged shard for better odds.
6. **Level 15:** take the first **Circle Trial** at the mage faction to reach Circle II (tier II spells, tome slot). After that, Apprentice robes, school robes and staffs follow the gear ladder (§10g, §10h).

### 10a. Who is a mage

- **Mage jobs** (built: Stormweaver, Sunbreaker, Gravewarden, Hexblade) get: +20% spell power in their element, -20% mana cost in it, and their element's school opened one Circle early.
- **Proposed new job: Arcanist** (Uncommon), so a pure mage isn't a 1% roll. Signature skill: **Prism Lance**. Advances to **Archmage** through a Mirror Dungeon re-awakening (§5). Owner decision.
- **Anyone** can still use catalysts, wards and skillbook spells, so hybrids (a Brawler who wards, a Duelist with a spellblade) are possible.

### 10b. Mage Circles (rank)

A mage rank from I to VII, shown on the Status window and as halo rings on every circle you cast.

| Circle | Needs | Unlocks |
|---|---|---|
| I | A catalyst | Mana Bolt, Piercing Ray, Lattice Ward, tier I spells |
| II | Level 15 + Circle Trial | tier II spells, tome slot |
| III | Level 30 + Trial | tier III, Counterseal mastery, second stance |
| IV | Level 45 + Trial | tier IV, stacked ground circle, **element specialty** (§7b) |
| V | Level 60 + Trial | tier V, Mana Sense reads suppressed tiers, **weather-shaping ritual** of your specialty |
| VI | Level 75 + Trial | tier VI ultimates |
| VII | Level 90 + grandmaster path | tier VII, sky-circle rituals |

**Circle Trials** take place at the mage faction (§10c). Each is a short exam with stages, inspired by the reference's mage exam but our own: a **ward test** (survive a barrage with Perfect Wards), a **reading test** (find the real caster among doubles by its mana flicker), a **duel** against an NPC examiner, and from Circle V a **team stage** with NPC candidates.

### 10c. The mage faction

Mage towers in advanced civilizations (§16a): **The Azure Spire** (name placeholder). It runs the trials, a **magic store** (§16b), spell lessons, catalyst crafting, and keeps standing like the other factions (§22i). Its grandmaster path gives a unique stat, **Mana Purity**: lower mana costs and stronger Arcane. Very hard and one per character, like every grandmaster path.

### 10d. Mana attunement (grows with use)

Max mana grows a little from **mana spent on spells that hit hostiles or wards that absorb real damage** (not from casting into the air), capped per level so it can't be farmed early. Formula in §12.

### 10e. Spell Analysis (learning enemy spells)

- Each enemy spell marked `learnable` has an analysis counter. Perfect-Warding it counts 2, Countersealing it 3, getting hit by it 1.
- At 10 points the System shows "**[Spell Deciphered]**" and the spell appears in Hunter's Notes with its timings.
- At the Skill Workbench you craft a **skillbook** of a weaker version (Mana Crystal Shards + the caster's parts). Boss spells need the boss trophy.

### 10f. Spell mastery and tiers

- **Skill tiers II-V** (built backend, Lv 15/30/50/75) become spell upgrades: an extra charge tier, a reaction rider, wider area, a second projectile. Each tier also changes the look (more rings, richer particles).
- **Mastery** (the §4 [Idea]): each spell gains mastery from use in real fights: up to -10% wind-up and a cleaner, sharper circle draw. Small numbers, mostly visual pride.

### 10g. Gear

- **Catalyst ladder:** wands (E-D), intermediate staffs (Lv 30-70, C-B), high staffs (70+, A-S), named boss staffs with one unique spell each, tomes and orbs from magic stores and caster bosses.
- **Mage armor:** robes, hats, mantles and capes by school. Full design in §10h.
- **Accessories** roll spell stats (spell power, cast speed, ward strength, element bonus).

### 10h. Mage armor and clothing (owner, 2026-12-06: inspired by the *Wizards* mod and *Iron's Spells 'n Spellbooks*)

**What we take from *Wizards*** (Modrinth, part of an RPG mod series): robe sets of **four pieces** (hat, robe top, robe bottom, boots) drawn as **their own 3D armor models** instead of vanilla armor; one **generalist set** that helps every school and **school sets** that help one school more, each with one **secondary stat**; a **stronger upgraded tier** of the same sets; robes sold by a **wizard merchant in wizard towers** and found in **tower and library loot**; robes crafted from **cloth plus a school reagent**; enchantments for spell power and cast speed. We take that structure only. Our names, shapes, colors and textures are our own, and our numbers are much smaller (their four pieces stack to +100% or more in one school; ours sit next to Intelligence's soft curve, §12).

**What we take from *Iron's Spells 'n Spellbooks*:** a plain **base caster set** that is the starting point for the others, **converted into a school set** by adding a school rune, keeping everything already put into it; **max mana on every piece** as well as spell power; a **spell resistance** stat; **three upgrade sockets per piece** filled at an arcane anvil (mana, cooldown, spell resistance, school power), with a stone that removes them and gives them back; a **spell woven into the robe** that you can cast while wearing it; **hood or hat** for the same stats; robes that **dye like leather** and keep the dye through upgrades; a **battlemage upgrade** that adds toughness and keeps everything; **cheap early sets** that can't be converted; and a few **unique boss chestpieces** with a built-in spell. Again: structure only, our own names, looks and smaller numbers.

**Slots.** Our armor already has extra slots (§12b), so a mage outfit is up to six pieces:

| Slot | Mage piece | Notes |
|---|---|---|
| Helm | Hat, hood, circlet or veil | Tall brimmed hats, deep hoods, crystal circlets |
| Chest | Robe top | Wide sleeves that slide back on the forearm when casting |
| Legs | Robe skirt or long coat tails | Drawn as hanging panels, not trousers |
| Boots | Soft boots or wrapped sandals | Quiet footsteps (a small Mana Veil bonus) |
| Shoulders | **Mantle** | Carries the **Circle rank embroidery** (one stitched ring per Circle) |
| Cloak | **Cape or long scarf** | Element trim; the piece that moves most |

All robes are **Light** weight (§12b): fastest casting (+10% cast speed from §11) and the least protection. A **Battlemage** variant of each set is **Medium** (plates over the robe, a single pauldron) for spellblades and hybrids: more armor, normal cast speed.

**Set ladder:**

| Tier | Rank | Sets | Where from |
|---|---|---|---|
| **Hedge-mage rags** | E | Cheap patched robes: mana only, no spell power. **Can't be converted** into a school set | Early chests, Mist Macaque and goblin drops, a few Marks at any store |
| **Apprentice robes** | E-D | The **base set**: small power to every school. Every school set is made from Apprentice pieces | Magic stores in low-tier towns, E-D gate chests, Tailor crafting |
| **School robes** | C-B | One per school: Arcane, Sun, Frost, Storm, Hex, Soul, Blight, Geomancy | **Converted** from an Apprentice piece + a **school rune** (made from that school's monster parts, e.g. a Rime Slime core for Frost) + Mana Crystal Shard; the piece keeps its dye, sockets and woven spell. Also sold by the mage tower merchant by Circle and found in library rooms |
| **Ascendant robes** | A-S | Upgraded school robes (stronger stat, extra glow and detail) | Upgrade at the Synthesizer with high-rank monster parts and Mana Crystal Shards |
| **Circle vestments** | Circle V+ | Mage faction robes, one per Circle rank, earned from the Circle Trials | The Azure Spire (§10c) |
| **Named regalia** | Boss | Boss sets that drop in pieces (Rift Magus and later caster bosses), plus a few **unique chestpieces** with a fixed woven spell that can't be changed | Boss loot, one unique set bonus each |
| **Battlemage** (upgrade) | any | Any Apprentice or school piece upgraded with high-rank metal at the blacksmith: becomes **Medium** weight, +armor and toughness, keeps every socket, dye and woven spell | Blacksmith (§16b) |

**Stats (starting numbers for the balance check):**

| Set | Per piece (4 core pieces) | Secondary per piece | Full set bonus (4 core pieces) |
|---|---|---|---|
| Apprentice | +3% all spell power | +2% mana | **Steady Study:** +10% mana regen |
| Arcane | +5% Arcane power | +1.5% cast speed | **Prism Thread:** quick-casts cost 15% less mana |
| Sun | +5% Sun power | +5% Burn duration | **Cinder Hem:** full-casts leave burning ground for 3 s |
| Frost | +5% Frost power | +4% ward panel HP | **Rimeguard:** a Perfect Ward chills the attacker |
| Storm | +5% Storm power | +5% Shock chance | **Static Charge:** every 5th spell jumps to one more target |
| Hex | +5% Hex power | +5% Curse duration | **Veiled Thread:** Mana Veil also hides you from Mana Sense |
| Soul | +5% Soul power | +3% siphon healing | **Lantern Bearer:** a wisp follows you and fires at what you hit |
| Blight | +5% Blight power | +1 max Poison stack | **Rootbound:** standing still for 1 s gives +20% cast poise |
| Geomancy | +5% Geomancy power | +4% cast poise | **Stoneskin:** Mana Skin absorbs physical hits at full value |
| Ascendant (any school) | +7% school power | secondary ×1.5 | the school's bonus, stronger |

- **Every piece also gives max mana and spell resistance** (from Iron's): Hedge-mage +30 mana; Apprentice +20 mana, 2% spell resist; School +30 mana, 3%; Ascendant +50 mana, 4%. Spell resistance reduces magic damage taken (enemy spells, Hex and Soul hits) and caps at 40% from all sources, so robes protect against casters while staying weak to swords.
- **Per-piece stats work alone**, so mixing is valid (two Frost and two Storm pieces give both halves). Only the full set bonus needs four pieces of one school.
- The **mantle and cape** add a smaller element bonus (+2%) and most of the look.
- So a full core set gives +20% (school robes) to +28% (Ascendant) in one school. Robes also roll small random stats like accessories (§12), within a narrow band.
- **Runestitch sockets** (from Iron's upgrade orbs): each robe piece has **3 sockets**, filled at the **Runeloom** (a new station next to the Skill Workbench, run by the Tailor). Stitches: **Mana** (+25 max mana), **Swiftweave** (-3% cooldowns), **Wardthread** (+2% spell resistance and +3% ward panel HP), and one **school stitch** per school (+3% that school's power). An **Unpicking Needle** removes all stitches from a piece and returns them, so builds can change. Stitches are crafted from Mana Crystal Shards and monster parts.
- **Woven spell** (from Iron's robe spell slot): the **robe top** can hold one spell you know, woven in at the Runeloom. It appears as an extra segment in the spell wheel (§3e) and on the tome key if no tome is held, so a staff mage gets one more spell without an off-hand. It keeps its normal cooldown (no discount), and weaving a new one replaces it.
- **Hat or hood:** every helm piece comes as a hat or a hood (and for some schools a circlet or veil) with the same stats, chosen at the Tailor.

**Look: our own designs, with intricate detail.** Every school's outfit has its own silhouette, palette (matching §9a), trim and a "living" detail that reacts to casting:

| School | Silhouette and palette | Living detail |
|---|---|---|
| Arcane | Deep navy robe, tall brimmed hat with a folded tip and a crystal pin, cyan rune embroidery along hems and sleeves | Embroidery glows and pulses with each charge tier, flashes on release |
| Sun | Crimson and gold layered robe, orange inner lining, hood with a sunburst clasp | The hem smoulders while channeling: tiny embers fall off it |
| Frost | Pale blue-white coat robe with fur trim, frost crystals on the mantle, hood with an icicle fringe | Breath fogs; frost creeps up the sleeves during a full-cast |
| Storm | Charcoal-grey robe with yellow-white zigzag trim, high collar, copper rods on the mantle | The rods spark while charging, arc to each other at full charge |
| Hex | Violet-black layered wraps, tattered hem, a veil or half-mask, an eye sigil on the back | Smoke trails from the hem; the eye sigil opens on a curse |
| Soul | Teal-white ceremonial vestments, a lantern on the belt | The lantern flame brightens with mana; wisps circle it |
| Blight | Mossy green robe with bark plates, mushrooms and flowers growing on the mantle | Petals fall when you move; flowers open on a full-cast |
| Geomancy | Earth-brown coat with stone bracers and one stone pauldron | Pebbles orbit the stone pauldron while charging |
| Apprentice | Plain wool robe in any dye color, simple pointed hat, leather satchel | Ink-stained sleeves; the hat tip droops |

Robes and hats can be **dyed** (main color), and the trim keeps the school color, so players can have their own look without hiding their school.

**Animation and physics (AGENTS.md §4b: everything moves):**
- **Robe skirt:** 4 hanging panels (front, back, two sides) hinged at the hips, not at the legs, so they never clip through the knees. They swing with the stride, flare out on quick turns and landings, lift in the **mana updraft** during a charge, and whip back on a release's recoil.
- **Hats:** the brim and the tip lag behind head turns and bounce on landing; a hood's edge flutters when sprinting.
- **Sleeves:** wide sleeves slide back to the elbow when the hand comes up to cast, and fall back after; seen in first person too.
- **Capes and scarves:** sway as in §12b, with extra lift from casting and a snap on Blink.
- **Glow:** emissive pixels only on trim and embroidery (pixel art, no bloom shader), ramping with charge tiers.
- **Mantle rings:** one stitched ring appears on the mantle when you rise a Circle, with a short [Circle Ascended] flash.

**Model notes for the builder:** our own `ModelPart`s like the worn backpacks and gauntlets (§12b), skins at least 64x64 per piece, shaded (pixel-art-style skill). Robe skirt panels hang from the body part, not the leg part; the leg armor model is hidden while a robe skirt is worn. The hat is its own part above the head with its own rotation lag state. Each set ships in both third and first person (sleeves).

**Who sells and makes them:** the **Tailor** NPC (a new artisan role next to the blacksmith, §16b) crafts robes, converts them into school sets and runs the Runeloom; magic stores and the Azure Spire merchant sell them by rank and Circle; gate dungeons get a rare **library room** with robe chests.

---

## 11. How it fits the existing systems

| System (package) | How magic uses it |
|---|---|
| **Stats** (`LevelingRules`, `StatEffects`) | Intelligence: mana (built) and **spell power** (new, same curve as Strength). Sense: Perfect Ward window, Mana Sense range, flicker detection. Agility: **cast speed**. Vitality: ward panel HP. Strength does nothing for spells, so hybrids are a choice. |
| **Skills** (`skills/`) | Every spell is a skill JSON with new optional fields (§11h). Z/X/C/V, three presets, preset lock, cooldowns per skill and the Skills window are reused. |
| **Parry and poise** (`ParryRules`, `PoiseService`) | Perfect Ward reuses the parry timing code. Spells deal poise damage; enemy staggers open riposte windows for big spells (a **Spell Riposte**: the next charged spell fires instantly at full charge). |
| **Weapon classes** (`WeaponClass`, `WeaponFeelRules`) | New `CATALYST` class (wand, staff, spellblade), Light, with its own wind-ups and swap flourish. |
| **Armor weight** (`gemini/weapon-classes`) | Light: +10% cast speed. Medium: normal. Heavy: -15% cast speed, +cast poise. |
| **Affinity** (`affinity/`) | Elements and ailments are reused. Proposed new **Arcane** damage tag: never weak or resisted by default, except Spirit (weak) and Spelleaters (absorb). Geomancy uses Blunt. |
| **Hit juice** (`HitJuice`, `ClientSkillVisuals`, `SkillVisualRenderer`, `EnemyReactions`) | Hitstop tiers, flashes and skill marks reused. New renderers add circles, wards and beams. |
| **Enemy framework** (`combat/enemy/`) | Enemy spells become `EnemyAttack`s of a new type `spell`, with a circle id, element, `counterable` and `learnable` flags. |
| **Hunter's Notes** | Shows deciphered spells and a creature's mana tier and ward habits. |
| **Accessories, gear, Synthesizer, Skill Workbench** | Catalyst stats, cores, skillbook crafting from analysis. |
| **Association and towns** | Magic stores sell wands, tomes and spell lessons by rank; mage bounties (rogue casters). |
| **Factions and grandmaster paths** (§22i) | The mage faction, its standing and Mana Purity. Elves' Spirit Affinity boosts Soul and Blight magic. |
| **Gates and dungeons** | Mana veins in C+ gates, mana-dead zones in red gates, caster bosses. Hidden seals can be opened by Seal-Breaker. |
| **System UI** | [Spell Deciphered], [Circle Ascended] notices; Circle shown on the Status window; spell wheel in System style. |

### 11h. Data and code shape (for the builder)

New fields on skill JSON (all optional, so old skills keep working):

```json
{
  "id": "projectzero:piercing_ray",
  "type": "active",
  "source": "school",
  "school": "arcane",
  "element": "arcane",
  "tier": 1,
  "cast": { "type": "charged", "windup_ticks": 4, "charge_tiers": [10, 24, 40], "overcharge_ticks": 40,
            "move_speed": 0.6, "interruptible": true },
  "circle": { "style": "arcane", "radius": 1.2, "placement": "catalyst" },
  "mana_cost": 20,
  "cooldown_ticks": 30,
  "behavior": "projectzero:piercing_ray",
  "params": { "damage": [6.0, 11.0, 18.0], "pierce": [1, 3, 6], "range": 32.0 },
  "analysis": { "learnable": false }
}
```

- **Server (Gemini/Codex):** `magic/` package: `MagicRules`, `CastService` (cast state machine, interrupts, queueing), `WardService`, `CounterService`, `ManaVeilService`, `ManaSenseService`, `SpellAnalysisService`, `CircleRankService`, `ReactionService`, catalyst items, a data-driven `SpellProjectileEntity` and `SpellBeam`, packets `CastStatePacket` and `WardStatePacket`. Server is the source of truth for every cast, ward hit, counter and reaction.
- **Client (Claude):** `client/magic/`: `MagicCircleRenderer`, `WardRenderer`, `BeamRenderer`, `SpellProjectileRenderer`, `CastPoses` (in `client/anim`), `ShoulderCamera`, `SpellWheelScreen`, element FX in `fx/`.

---

## 12. Formulas, numbers and tuning knobs

All numbers live in `MagicRules` with intent comments. These are starting points to playtest; **the balance check below is NOT ASSESSED** until the first spells exist (no data yet).

### 12a. Spell damage

`spellDamage = base[tier] × (1 + spellPower(pInt)) × catalystPower × chargeMult[chargeTier] × affinityMult × reactionMult`

`spellPower(p) = 0.02 × p / (1 + p / 200)`  (same soft cap as Strength)

| Symbol | Type | Range | Meaning |
|---|---|---|---|
| `pInt` | int | 0-495 | Intelligence points above 10 |
| `catalystPower` | double | 0.8 (starter wand) - 2.2 (S staff) | from the catalyst roll |
| `chargeMult` | double | 0.5 (quick-cast) - 1.25 (wand full) / 1.6 (staff full) | per charge tier |
| `affinityMult` | double | 0.25-2.0 | built `AffinityService` clamp |

Range: `spellPower` is 0 at p = 0, +73% at 45, +133% at 100, +285% at 495. Example: level 30, all-in Intelligence (p = 145): spellPower = 0.02 × 145 / 1.725 = +168%. A tier-3 Piercing Ray (base 18) with a C staff (1.3) on a Frost-weak target: 18 × 2.68 × 1.3 × 1.6 × 1.5 ≈ 150.

### 12b. Ward

`panelHp = 4 + 0.03 × maxMana`  (wand 3 panels, orb +2, staff 7)
`manaPerAbsorbed = 0.8 × damage × typeMult`  (`typeMult` magic 1.0, Slash/Pierce 1.5, Blunt 2.0)
Example: base mana 100 → 7 HP panels; level 30 all-in (1550 mana) → 50 HP panels.

### 12c. Timing

`perfectWardTicks = 4 + 2 × pSense / (pSense + 100)`  (4 to under 6)
`castSpeedMult = 1 − 0.25 × pAgi / (pAgi + 80)`  (never below 0.75)
`castPoise = 4 + armorPoise + steadyMind`

### 12d. Mana attunement

`bonusMaxMana = min(5 × level, manaSpentOnValidHits / 50)`. At level 30 the cap is +150 mana. Only spells that hit a hostile, or wards that absorb real damage, count, so casting into the sky farms nothing.

### 12d2. Weather and ultimate size

`weatherRadius = min(96, 48 + 0.6 × (level − 60))`, `weatherSeconds = 90 + (level − 60)` (capped at 150).
`ultRadius = min(maxRadius, baseRadius + growth × (level − unlockLevel)) × catalystScale`
`meteorCount = min(48, 12 + (level − 75) / 2)`

| Symbol | Range | Meaning |
|---|---|---|
| `level` | 60-200 | player level (ceiling 100 until broken) |
| `catalystScale` | 0.75 (wand) / 1.0 (staff) | ultimate scale |
| `baseRadius`, `growth`, `maxRadius` | per spell (§6n table) | |

Range check: Skyfall on a wand at level 75 = 12 × 0.75 = 9 (18 across, still over a chunk); on a staff at level 125+ = 32 (64 across). Weather at level 60 = 48, at level 100 = 72, capped at 96 from level 140.

### 12e. Targets for the balance check

- **Sustained single-target:** a pure mage's damage over 60 s (including mana downtime) within ±10% of a same-level melee build with the best weapon class.
- **Burst:** a full charge + reaction may beat melee burst by up to 40%.
- **Area:** mages clearly best (+50% or more against packs of 5+).
- **Mana:** a fully warded boss fight with no Perfect Wards runs a pure mage out of mana in about 45-60 s; good timing doubles that.
- **Time-to-kill for bosses** stays in the Souls range set by §10.

### 12f. Tuning knobs

| Knob | Kind | Default | Safe range | Why |
|---|---|---|---|---|
| `SNAP_WINDUP_TICKS` | Feel | 3 | 2-6 | game-feel player rule |
| `CHARGE_TIER_TICKS` | Feel | 10/24/40 | ±50% | one beat per tier |
| `CAST_MOVE_SPEED` | Feel | 0.6 | 0.4-0.8 | commitment |
| `WARD_PHYSICAL_MULT` / `BLUNT_MULT` | Curve | 1.5 / 2.0 | 1.2-2.5 | wards weak to physical |
| `PERFECT_WARD_REFLECT` | Curve | 0.75 | 0.5-1.0 | reward without one-shots |
| `VEIL_POWER_CAP` | Curve | 0.7 | 0.5-0.85 | veil is a trade |
| `AMBUSH_BONUS` | Curve | 0.4 | 0.2-0.6 | first strike payoff |
| `UNVEIL_FEAR_RANK_GAP` | Gate | 2 | 1-3 | no feared bosses |
| `ATTUNE_CAP_PER_LEVEL` | Gate | 5 | 2-10 | no early farm |
| `CIRCLE_LEVELS` | Gate | 15/30/45/60/75/90 | | matches tiers II-V and ranks |
| `ENV_BONUS` | Curve | 0.25 | 0.1-0.4 | environment matters |
| `WAND_SPELL_SCALE` / `WAND_ULT_SCALE` | Curve | 0.65 / 0.75 | 0.5-0.85 | wand smaller, off-hand is its edge |
| `WAND_CHARGE_CEILING` | Curve | 1.25 | 1.1-1.4 | full-cast on a wand is weaker than a staff's |
| `WHEEL_OPEN_HOLD_TICKS` | Feel | 5 | 3-8 | tap R still cycles presets |
| `WHEEL_SWITCH_LOCK_TICKS` | Gate | 6 | 4-10 | swapping isn't free |
| `WHEEL_MOVE_SPEED` | Feel | 0.5 | 0.3-0.7 | no time slowdown, so moving slower is the cost |
| `WEATHER_BASE_RADIUS` / `_PER_LEVEL` / `_MAX` | Gate | 48 / 0.6 / 96 | 32-128 | wide, grows with level |
| `WEATHER_COOLDOWN_TICKS` | Gate | 12000 | 6000-24000 | a big moment, not always on |
| `ULT_MIN_RADIUS` | Curve | 7 | 6-9 | almost a chunk |
| `ULT_TERRAIN_BLOCK_CAP` | Gate | 600 | 200-1500 | server cost and restore time |
| `METEOR_MAX_IN_FLIGHT` | Feel | 8 | 4-12 | client cost |

---

## 13. Build order (builder prompts)

Replaces roadmap item 27 with a numbered set. Gemini/Codex = server and data; Claude = visuals, poses, models, sounds, review.

| # | Prompt | Who | Depends on |
|---|---|---|---|
| **M1** | **Casting core:** `MagicRules`, `CastService` (snap/charged/channel), `CATALYST` class, wand + staff items, Mana Bolt chain, Piercing Ray, `SpellProjectileEntity`, packets | Codex/Gemini | skills, weapon classes (built) |
| **M2** | **Circles and cast poses v1:** `MagicCircleRenderer` (draw, charge rings, collapse, backlash), wand and staff poses 1st/3rd person, bolt and ray VFX, sounds | Claude | M1 |
| **M3** | **Wards:** Lattice Ward, Perfect Ward (reflect), Ward Break, Mana Skin, Repulse, Blink; `WardRenderer` panels, cracks, shatter | both | M1, parry (built) |
| **M4** | **Shoulder camera, aim assist, spell wheel** (wheel screen and look: Claude; loaded-spell data on the catalyst and server checks: Codex/Gemini) | both | M2 |
| **M5** | **School pack 1:** Arcane, Sun, Frost, Storm (tiers I-III), reactions, environment bonuses, Arcane damage tag | both | M3, affinity (built) |
| **M6** | **Enemy casters and counters:** `spell` enemy attack type, enemy circles, Counterseal, Unweave, Mirror Ward, Goblin Hexer upgrade, Rift Magus boss | both | M5, enemy framework (built) |
| **M7** | **Mana control:** Mana Veil, Ambush, Unveil fear, Mana Sense pulse, flicker, mana veins and mana-dead zones | both | M5 |
| **M8** | **Progression:** Mage Circles, spell analysis, attunement, mastery, tier II-V spell upgrades, Arcanist job (if approved) | Codex/Gemini | M6, skill points (built) |
| **M9** | **School pack 2:** Hex, Soul, Blight, Geomancy, Spatial, Conjuration | both | M5 |
| **M10** | **Off-hands and gear:** tome, orb, catalyst cores, magic store | both | M8, Association (built) |
| **M10b** | **Mage armor and clothing (§10h):** robe set items and stats, school conversion, set bonuses, Runeloom sockets and woven spell, spell resistance, Tailor NPC (Codex/Gemini); 3D robe, hat, mantle and cape models, skirt and hat physics, glowing trim, dyes (Claude) | both | M10, 3D armor framework (§12b) |
| **M11** | **Mage faction and Circle Trials** | both | faction standing (roadmap 43) |
| **M12** | **Cinematic ultimates** with level-scaled size (§6n), Skyfall meteor shower, healing terrain scars | Claude-led | M9 |
| **M12b** | **Element specialty and weather-shaping:** `WeatherZoneService`, zone sync, local cloud/rain/snow rendering, Conjure Tempest first, then Whiteout, Heatwave, Miasma, Eclipse, Spirit Tide | both | M8, M12 |
| **M13** | **Balance pass** with `balance-check`, then the art polish pass | both | all |

M1-M3 are the smallest playable slice: a wand mage who can bolt, ray, ward and Perfect Ward against today's goblins.

---

## 14. Edge cases

- **Level 1 / E-rank:** a wand and Mana Bolt must be enough to clear an E gate carefully; wards are small and run dry fast (the hard start, §2).
- **Level 100 / S-rank:** sky ultimates are capped by cooldown (3-5 min) and the ritual root; S-rank casters counter back.
- **Death mid-cast or mid-ritual:** the cast cancels, no mana refund, terrain scars restore on schedule.
- **Logout mid-ritual or with sigils placed:** sigils and stances end; restored terrain is saved and restored on load (same store as corruption spread).
- **Server restart:** lifted Gravity Well and Upheaval blocks are restored from saved data.
- **Multiplayer:** reflected projectiles belong to the reflector; Null Field affects everyone; friendly fire follows the server rule; Puppet Strings never works on players; two players countering the same cast: the first lands, the second is refunded.
- **PvP:** aim assist off, Unveil fear does not affect players, Binding Gaze max 1 s on players.
- **Dimensions:** the dungeon dimension has its own mana veins; Nether gives Frost -15%; the End is mana-rich.
- **Empty hands / no catalyst:** spells still cast from slots at 70% power without a Strike or Ward. A catalyst is what makes a mage.
- **Vanilla:** vanilla witches and evokers get counterable casts too (a mixin-free approach: their existing spell goals are flagged as counterable by the framework).

---

## 15. Acceptance checks

Binary, tested in `runClient`:

1. With a wand, three left-clicks fire bolt, bolt, split shot; a fourth within 16 ticks restarts the chain.
2. Holding left-click with a staff shows a circle that adds one ring per charge tier at 10, 24 and 40 ticks, with a rising hum per tier; releasing fires a ray that pierces 1/3/6 mobs.
3. A goblin hitting a Lattice Ward with a club breaks a panel in half the hits a goblin sling stone needs.
4. A Perfect Ward timed on a sling stone reflects it and the slinger takes damage; a ward held 10 ticks early takes normal ward damage.
5. Taking a Hobgoblin Captain swing during a charge cancels the cast with a Backlash and a cracked-circle effect.
6. Counterseal during a Goblin Hexer's circle cancels its curse and staggers it; Counterseal with no cast in range wastes the mana.
7. A Frost hit then a Storm hit on the same mob triggers Shatter with the bonus damage tag.
8. Veiled, a hostile mob notices you from 60% of its normal range; the first spell from the veil shows an Ambush bonus.
9. Unveiling at level 40 makes E-rank mobs flee for 3 s and does not affect a boss.
10. Perfect-Warding a learnable enemy spell 5 times shows [Spell Deciphered] and adds it to Hunter's Notes.
11. A circle cast by a Circle IV mage visibly has four halo rings.
12. A boss arena with 4 casting players holds 60 FPS on the owner's PC; each impact stays at 40 particles or fewer.
13. Gravity Well lifts blocks and puts every one back within 10 s, including after a server restart mid-effect.
14. Toggling circles, flashes, shoulder camera and cinematics in client options works.
15. A wand and a staff can both quick-cast (tap) and full-cast (hold) the same spell; the wand version's area and circle are visibly smaller (×0.65 / ×0.6).
16. Holding `R` for 0.25 s with a catalyst opens the 8-segment wheel; the scroll wheel cycles spells in a segment; releasing loads the spell on left-click; tapping `R` still cycles presets. With two players on a server, opening the wheel slows nothing for anyone.
17. A level 60 Storm specialist's Conjure Tempest makes rain, clouds and lightning in a 48-block radius only; a player 60 blocks away sees dry weather; Storm spells inside get the +25% bonus; the vanilla weather is unchanged.
18. The smallest ultimate covers at least 14 blocks across; Skyfall at level 75 has radius 12 and at level 100 radius 22, with more meteors.
19. A full Frost robe set gives +20% Frost spell power and the Rimeguard bonus; removing one piece removes the set bonus. Robe skirt panels never clip through the legs while walking, sprinting, jumping or casting, in first and third person.
20. Converting a dyed Apprentice robe top with two stitches and a woven spell into a Frost robe top keeps the dye, both stitches and the spell; the Unpicking Needle returns the stitches; the woven spell shows as a wheel segment.
21. Each of the 8 creative test wands casts every spell of its school in Free + no cooldown mode; setting test level 100 makes Skyfall radius 22 on the Sun test wand; a survival non-op player can't use the wand.

---

## 16. Open decisions for the owner

1. **Enemy casters show circles** on themselves as their wind-up tell. *Recommend yes* (it is a body tell, not a marker).
2. **New Arcanist job** (Uncommon) and **Archmage** advanced form, so a pure mage isn't a rare roll. *Recommend yes.*
3. **Arcane** as a new neutral damage tag for pure mana. *Recommend yes.*
4. **Ward on right-click** with a catalyst, Perfect Ward on the existing parry timing. *Recommend yes.*
5. **Flight:** only Glide (hover and slow fall) for now, real flight later or never. *Recommend Glide only.*
6. **Mage faction and Mana Purity grandmaster stat.** *Recommend yes, after faction standing is built.*
7. ~~Spell wheel~~ **Decided (owner, 2026-12-06):** yes, GTA-style, no time slowdown (§3e).
9. **Real weather at Circle VII:** let a Storm specialist set the real dimension weather (affects every player). *Recommend a server gamerule, default off.*
10. **Specialty switching** costs an Awakening Shard at the mage faction. *Recommend yes.*
8. **Terrain lifting spells** (Gravity Well, Upheaval, Stone Cannon) that move blocks and restore them. *Recommend yes, restored within 10 s, never in claimed land.*

---

## 17. Sources

- God Wand mod page (CurseForge): https://www.curseforge.com/minecraft/mc-mods/god-wand
- Mahou Tsukai overview (Minecraft Guides): https://www.minecraft-guides.com/mod/mahou-tsukai/ and CurseForge page https://www.curseforge.com/minecraft/mc-mods/mahou-tsukai
- *Wizards* mod (Modrinth, armor and clothing inspiration): https://modrinth.com/mod/wizards and its guide https://www.minecraft-guides.com/mod/wizards/
- Iron's Spells 'n Spellbooks wiki (Minecraft Guides): https://www.minecraft-guides.com/mod/irons-spells-and-spellbooks/wiki/ and its armor pages (Wizard, Pyromancer, Netherite Battlemage sets): https://www.minecraft-guides.com/mod/irons-spells-and-spellbooks/wiki/wizard-armor-set/
- *Frieren* mages and spells (TV Tropes character page): https://www.tvtropes.org/pmwiki/pmwiki.php/Characters/FrierenBeyondJourneysEndMages
- The "ordinary offensive magic" history and defensive counters (Fiction Horizon): https://fictionhorizon.com/frieren-what-is-zoltraak-how-powerful-is-it/
- *Frieren* magic system overview: https://anime-review-site.vercel.app/article/frieren-magic-system-guide
- Project files read: `DESIGN-DOCUMENT.md` (§2-§12b, §19, §21e, §22b, §22i), `ROADMAP.md`, `PROGRESS.md`, skills `design-a-system`, `game-feel`, `balance-check`, and the repo's skill and job JSON (`tempest_call`, `solar_cataclysm`, `soul_shackle`, the job files) and `SkillRules`.
