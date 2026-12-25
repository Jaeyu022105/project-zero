package com.projectzero.magic;

import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.PlayerStats;
import com.projectzero.leveling.Stat;
import com.projectzero.leveling.StatEffects;
import net.minecraft.world.entity.player.Player;

/**
 * Every magic number in one place (MAGIC-COMBAT-PLAN §12). Starting points to playtest; the balance
 * check is NOT ASSESSED until spells are tried in game. Each knob notes its intent and safe range.
 */
public final class MagicRules {
    private MagicRules() {}

    // ---- Cast timing (§3b, §12f) ----
    /** Feel. Snap wind-up for player spells (game-feel player rule). Safe 2-6. */
    public static final int SNAP_WINDUP_TICKS = 3;
    /** Feel. Ticks from the press at which charge tiers 1, 2 and 3 are reached; one beat per tier. ±50%. */
    public static final int[] DEFAULT_CHARGE_TIER_TICKS = {10, 24, 40};
    /** Feel. Ticks held past the top tier before an overcharge backlash. */
    public static final int OVERCHARGE_TICKS = 40;
    /** Feel. Hand stays out after a release. */
    public static final int END_POSE_TICKS = 4;
    /** Feel. Back to guard; the enemy's punish window. Pressing a spell here starts it at once. */
    public static final int RETURN_TICKS = 6;
    /** Feel. A left-click held at least this long becomes a charge of the loaded spell; shorter is a tap. */
    public static final int STRIKE_HOLD_TICKS = 5;
    /** Feel. Mana Bolt chain resets when the next tap comes later than this after the last bolt. */
    public static final int BOLT_CHAIN_RESET_TICKS = 16;
    /** Feel. Mana Bolt chain length: bolt, bolt, split shot. */
    public static final int BOLT_CHAIN_LENGTH = 3;
    /** Feel. Click bolts are conjured in small circles around the caster (owner, 2026-12-06). Circle radius before wand scale. */
    public static final double CONJURE_CIRCLE_RADIUS = 0.42;
    /** Feel. Ticks a click circle takes to draw before its bolt leaves. Safe 2-4. */
    public static final int CONJURE_DRAW_TICKS = 3;
    /** Feel. Extra ticks between the split shot's three bolts. Safe 0-2. */
    public static final int CONJURE_STAGGER_TICKS = 1;
    /** Feel. Ticks a click circle stays (fading) after its bolt leaves. */
    public static final int CONJURE_LINGER_TICKS = 7;
    /** Feel. How far out to the side the shoulder circles hang (blocks). Safe 1.0-1.5. */
    public static final double CONJURE_SIDE_DISTANCE = 1.2;
    /** Feel. Random offset of each circle so clicks never repeat exactly (blocks). */
    public static final double CONJURE_JITTER = 0.14;
    /** Safety. A queued bolt whose circle is this far from the caster's eyes (they blinked away) fires from the catalyst. */
    public static final double CONJURE_MAX_DRIFT = 4.0;
    /** Feel. Walking speed while casting (commitment). Safe 0.4-0.8. */
    public static final double CAST_MOVE_SPEED = 0.6;
    /** Feel. Walking speed while channeling. */
    public static final double CHANNEL_MOVE_SPEED = 0.4;
    /** Gate. Wheel switch lock (M4) and ward/cast transitions. */
    public static final int WHEEL_SWITCH_LOCK_TICKS = 6;

    /** Soft aim assist (§3d): projectiles bend up to this many degrees toward a hostile under the reticle. */
    public static final double AIM_ASSIST_DEGREES = 3.0;
    /** Aim assist search range in blocks. */
    public static final double AIM_ASSIST_RANGE = 40.0;

    // ---- Quick-cast vs full-cast (§3a) ----
    /** Curve. chargeMult of a quick-cast (tier 0). */
    public static final double QUICK_CAST_MULT = 0.5;
    /** Curve. Mana cost multiplier of a quick-cast. */
    public static final double QUICK_CAST_MANA_MULT = 0.6;
    /** Curve. Full-cast power ceiling on a staff (chargeMult at the top tier). */
    public static final double STAFF_CHARGE_CEILING = 1.6;
    /** Curve. Full-cast power ceiling on a wand: weaker than a staff's. Safe 1.1-1.4. */
    public static final double WAND_CHARGE_CEILING = 1.25;
    /** Curve. Spell size on a wand (area, projectile, beam width). Safe 0.5-0.85. */
    public static final double WAND_SPELL_SCALE = 0.65;
    /** Curve. Circle size on a wand. */
    public static final double WAND_CIRCLE_SCALE = 0.65;
    /**
     * Big spells (owner, 2026-12-06: "every spell bigger"). Knobs for the scale pass:
     * visuals (projectile bodies, glow, beam and tether width, trails, impact bursts, shockwave rings),
     * casting circles (snap about 1.2 m, charged 2-4 m, staff ground circle with them), and the
     * gameplay areas of non-ultimate spells (blasts, cones, sigils, walls, chain jumps). Damage is
     * unchanged and ultimates keep their §6n sizes. Bigger sprites and meshes, not more particles.
     */
    public static final float SPELL_VISUAL_SCALE = 2.0F;
    public static final float CIRCLE_VISUAL_SCALE = 2.0F;
    public static final double SPELL_AREA_SCALE = 1.5;
    /** Curve. Ultimate radius on a wand. */
    public static final double WAND_ULT_SCALE = 0.75;
    /** Feel. Wand wind-ups are quicker. */
    public static final double WAND_WINDUP_MULT = 0.85;
    /** Curve. Spells cast with no catalyst (slots only) work at this power. */
    public static final double NO_CATALYST_POWER = 0.7;

    // ---- Damage (§12a) ----
    /** Curve. Spell power from Intelligence points above 10: 0.02p / (1 + p/200), the Strength soft cap. */
    public static double spellPower(int pInt) {
        int p = Math.max(0, pInt);
        return 0.02 * p / (1.0 + p / 200.0);
    }

    /** Curve. Cast speed from Agility points: never below 0.75 of the base wind-up. */
    public static double castSpeedMult(int pAgi) {
        int p = Math.max(0, pAgi);
        return 1.0 - 0.25 * p / (p + 80.0);
    }

    /** chargeMult for a charge tier: quick-cast 0.5, tier 1 = 1.0, top tier = the catalyst's ceiling. */
    public static double chargeMult(int tier, int maxTier, boolean wand) {
        if (tier <= 0 || maxTier <= 0) return maxTier <= 0 ? 1.0 : QUICK_CAST_MULT;
        double ceiling = wand ? WAND_CHARGE_CEILING : STAFF_CHARGE_CEILING;
        if (maxTier == 1) return ceiling;
        return 1.0 + (ceiling - 1.0) * (Math.min(tier, maxTier) - 1) / (double) (maxTier - 1);
    }

    /** Gate. Test wands turn their test level into Intelligence points at this rate (an all-in build). */
    public static final int TEST_INT_PER_LEVEL = 5;

    /** Base catalyst power of a starter wand and a starter staff (§12a: 0.8 starter wand - 2.2 S staff). */
    public static final double STARTER_WAND_POWER = 0.8;
    public static final double STARTER_STAFF_POWER = 1.0;

    // ---- Interrupts (§3b, §12c) ----
    /** Gate. Cast poise: a hit at or above this (damage as the poise proxy) during Opening or charging backlashes. */
    public static final double CAST_POISE_BASE = 4.0;
    /** Curve. Share of the spell's mana lost on a Backlash. */
    public static final double BACKLASH_MANA_FRACTION = 0.25;
    /** Feel. Stumble after a Backlash: no casting or warding. */
    public static final int BACKLASH_LOCK_TICKS = 12;

    // ---- Wards (§5a, §12b) ----
    public static final int WAND_PANELS = 3;
    public static final int STAFF_PANELS = 7;
    /** Curve. Panel HP = 4 + 0.03 * max mana. */
    public static double panelHp(int maxMana) {
        return 4.0 + 0.03 * Math.max(0, maxMana);
    }
    /** Curve. Mana spent per point of damage a panel absorbs, before the type multiplier. */
    public static final double WARD_MANA_PER_DAMAGE = 0.8;
    /** Curve. Slash and Pierce count this much against panels: wards are weak to physical. Safe 1.2-2.5. */
    public static final double WARD_PHYSICAL_MULT = 1.5;
    /** Curve. Blunt counts this much against panels. */
    public static final double WARD_BLUNT_MULT = 2.0;
    /** Shape. Ward covers a front cone of about 100 degrees: cos(50°). */
    public static final double WARD_CONE_DOT = 0.64;
    /** Shape. The cone the panels span, in degrees. */
    public static final double WARD_ARC_DEGREES = 100.0;
    /** Feel. Panels start to mend after this long without a hit, then the worst one mends a step per interval. */
    public static final int PANEL_REGROW_DELAY_TICKS = 30;
    public static final int PANEL_REGROW_INTERVAL_TICKS = 10;
    /** Curve. Share of a panel's durability one step mends. */
    public static final double PANEL_REGROW_FRACTION = 0.25;
    /** Feel. Mending is this many times slower while the ward is held up. */
    public static final int PANEL_REGROW_RAISED_MULT = 2;
    /** Curve. Share of a blow's excess that cracks each panel beside the one it broke. */
    public static final double PANEL_CRACK_SHARE = 0.25;
    /** Feel. Damage that gets past a breaking panel is ignored below this (half a heart is 1). */
    public static final double WARD_LEAK_MIN = 0.5;
    /** Gate. After a Ward Break the shell is gone this long before it starts to mend. */
    public static final int WARD_REFORM_TICKS = 160;
    /** Gate. Ward Break stagger: no casting, warding, slowed. */
    public static final int WARD_BREAK_STAGGER_TICKS = 20;
    /** Gate. Perfect Ward window: 4 + 2 * pSense / (pSense + 100) ticks after raising the ward. */
    public static int perfectWardTicks(int pSense, boolean wand) {
        int p = Math.max(0, pSense);
        return 4 + (int) Math.floor(2.0 * p / (p + 100.0)) + (wand ? 1 : 0);
    }
    /** Curve. Reflected projectiles hit back for this share of their damage. Safe 0.5-1.0. */
    public static final double PERFECT_WARD_REFLECT = 0.75;
    /** Feel. Knockback on a melee attacker caught by a Perfect Ward. */
    public static final double PERFECT_WARD_KNOCKBACK = 0.9;
    /** Gate. Raising the ward again sooner than this after dropping it costs nothing but is ignored (spam guard). */
    public static final int WARD_PACKET_MIN_INTERVAL_TICKS = 2;
    /** Curve. Mana cost of a Perfect Ward attempt that catches nothing (spamming costs mana). */
    public static final int WARD_WHIFF_MANA = 2;

    // ---- Mana Skin (§5d) ----
    /** Curve. Absorb pool as a share of max mana. */
    public static final double MANA_SKIN_FRACTION = 0.10;
    /** Feel. Pool refills after this long out of combat. */
    public static final int MANA_SKIN_RECHARGE_TICKS = 120;

    // ---- Counterseal, Mirror Ward, Unweave (§5c, §5d) ----
    /** Gate. Counterseal reach in blocks. */
    public static final double COUNTER_RANGE = 16.0;
    /** Gate. Aim cone for Counterseal and Unweave (cos of about 20°). */
    public static final double COUNTER_AIM_COS = 0.94;
    /** Curve. Share of Counterseal's mana returned on a landed counter. */
    public static final double COUNTER_REFUND = 0.5;
    /** Gate. Mirror Ward life in ticks (snap, 1 s). */
    public static final int MIRROR_TICKS = 20;
    /** Gate. Mirror Ward faces this cone (dot of look and direction to the source, flat). */
    public static final double MIRROR_FRONT_DOT = 0.2;
    /** Curve. Damage multiplier on what the mirror sends back. */
    public static final double MIRROR_REFLECT = 1.0;
    /** Gate. Unweave reach in blocks when stripping an enemy. */
    public static final double UNWEAVE_RANGE = 12.0;

    // ---- Ultimates (§6n, §12d2) ----
    /** Gate. Ultimates aim at ground this far away; their sky circle hangs this high. */
    public static final double ULT_AIM_RANGE = 48.0;

    /** Aim reach of ultimates and long spells: the server config maxRange (default 256, up to 512). */
    public static double aimRange() {
        return com.projectzero.config.ServerConfig.maxRange();
    }
    public static final double ULT_SKY_HEIGHT = 22.0;
    /** Ultimate camera pull-out (§9g): 2 s for a small ultimate up to 4 s for the widest; no slow motion. */
    public static final int CINEMATIC_MIN_TICKS = 40, CINEMATIC_MAX_TICKS = 100;
    /** Client "short" cinematic option: cut to this many ticks (straight to the impact). */
    public static final int CINEMATIC_SHORT_TICKS = 24;
    /** Impact frames: frames shown, at most once per this many ticks per caster, seen this far from the hit. */
    public static final int IMPACT_FRAME_TICKS = 4, IMPACT_FRAME_COOLDOWN_TICKS = 30;
    public static final double IMPACT_FRAME_RANGE = 32.0;
    /** Impact frame opacity on screen (0..1). */
    public static final float IMPACT_FRAME_ALPHA = 0.28F;
    /** Movement while charging a staff spell or a ritual (pose lock): 15% of normal speed. */
    public static final double CAST_POSE_LOCK_SPEED = 0.15;
    /** Screen shaders (client): how long the bloom burst, shockwave ripple and release flash last, in ticks. */
    public static final int SHADER_BLOOM_TICKS = 14, SHADER_RIPPLE_TICKS = 16, SHADER_FLASH_TICKS = 4;
    /** Pressure stage (last charge tier held): field-of-view pinch at full pressure. */
    public static final float PRESSURE_FOV_PINCH = 0.06F;
    /** How far the camera stands back: 3 blocks per block of radius plus 6, from 8 up to 140 blocks (radius-30 craters fit). */
    public static final double CINEMATIC_DISTANCE_PER_RADIUS = 1.8, CINEMATIC_MIN_DISTANCE = 40.0, CINEMATIC_MAX_DISTANCE = 200.0;
    /** Feel. Ultimates' effect areas (damage, sky circles, meteor spread) at world scale: ×6 at the level cap (~96). */
    public static final double ULT_EFFECT_SCALE = 6.0;

    public static int cinematicTicks(double radius) {
        return (int) Math.max(CINEMATIC_MIN_TICKS, Math.min(CINEMATIC_MAX_TICKS, CINEMATIC_MIN_TICKS + radius * 1.25));
    }
    /** Curve. Ultimates on a wand are ×0.75 (not the ×0.65 of ordinary spells). */
    public static final double ULT_WAND_SCALE = 0.75;
    /** Feel/Gate. Meteor flight time, and at most this many meteors in the air at once (client cost, §6n). */
    public static final int METEOR_FLIGHT_TICKS = 14;
    public static final int METEOR_MAX_IN_FLIGHT = 8;
    /** Gate. Changed blocks per ultimate, and when scars heal (30-60 s). */
    public static final int SCAR_CAP = 600;
    /**
     * Feel. Spell block destruction (BlockBlast, owner 2026-12-06; Mahou Tsukai scale 2026-12-07: its
     * biggest blasts reach radius 30). Largest crater radius of a normal spell (blocks).
     */
    public static final double BLAST_MAX_RADIUS = 52.0;
    /** Feel. Craters are this much shallower than wide (a bowl, not a ball). */
    public static final double BLAST_DEPTH_FACTOR = 0.6;
    /** Safety. Most blocks one blast may break. */
    public static final int BLAST_MAX_BLOCKS = 260000;
    /** Safety. Blasts running at once (the oldest is dropped). */
    public static final int BLAST_MAX_JOBS = 24;
    /** Feel/perf. Blocks broken per server tick across all blasts (server config blastBlocksPerTick overrides). */
    public static final int BLAST_BLOCKS_PER_TICK = 2500;
    /** Perf. Above this many ms per tick the budget shrinks (never below the minimum). */
    public static final double BLAST_SLOW_MSPT = 40.0;
    public static final int BLAST_MIN_BLOCKS_PER_TICK = 200;
    /** Perf. Blocks closer to the centre than this share of the radius skip neighbour updates. */
    public static final double BLAST_INNER_FRACTION = 0.75;
    /** Feel. The crater's edge wanders between these shares of its radius (smooth noise): ragged, not a ball. */
    public static final double BLAST_EDGE_MIN = 0.72;
    public static final double BLAST_EDGE_MAX = 1.18;
    /** Feel. Extra flung rubble and debris per block of radius, on top of the caps below. */
    public static final double BLAST_FLUNG_PER_RADIUS = 2.5;
    public static final double BLAST_DEBRIS_PER_RADIUS = 2.0;
    /** Feel. Break dust and sound on one block in this many. */
    public static final int BLAST_DUST_EVERY = 5;
    /** Feel. About one broken block in this many flies out as debris, up to the cap per blast. */
    public static final int BLAST_DEBRIS_CHANCE = 4;
    public static final int BLAST_DEBRIS_CAP = 28;
    /** Gate. Hardest block (destroy speed) a normal blast breaks: stone, deepslate, ores; not iron blocks or obsidian. */
    public static final float BLAST_HARDNESS = 4.5F;
    /** Gate. Hardest block an ultimate breaks (still not obsidian). */
    public static final float BLAST_HARDNESS_ULTIMATE = 25F;
    /** Safety. Nothing breaks this close to Association or mage tower staff (their buildings). */
    public static final double BLAST_KEEPER_RADIUS = 40.0;
    /** Feel. In permanent mode about one surface block in this many is flung out whole as rubble, up to the cap per blast. */
    public static final int BLAST_FLUNG_CHANCE = 7;
    public static final int BLAST_FLUNG_CAP = 14;
    /** Feel. Ultimate-scale blasts (Zero Point, Collapse Star): their own size and block caps. */
    public static final double BLAST_ULT_MAX_RADIUS = 120.0;
    public static final int BLAST_ULT_MAX_BLOCKS = 3_000_000;
    /** Perf. A blast whose chunks are not loaded waits this long for them (a far target) before it carves what is there. */
    public static final int BLAST_CHUNK_WAIT_TICKS = 200;
    /**
     * Staff of Condensed Ruin (owner 2026-12-07). Damage is a share of max mana: the source idea's shares
     * ×4 for our much smaller pool. Costs are shares of max mana.
     */
    public static final int RUIN_CHARGE_TICKS = 20;
    public static final double RUIN_DETONATION_MANA_MULT = 0.048, RUIN_DETONATION_COST = 0.5;
    public static final int RUIN_DETONATION_COOLDOWN = 600;
    /** Feel. How long the storm a Grand Detonation charge calls in lasts (1 min). */
    public static final int RUIN_STORM_TICKS = 1200;
    /**
     * Feel. Swelling beams (owner, 2026-12-07: the same scale on every spell): held and full-charge beams
     * start ~3 wide, then after 35 ticks widen ×1.026 a tick up to radius 35 at level 200 (scaled by level,
     * wands ×0.65). A full-charge one-shot beam (Piercing Ray, Prism Lance, Erasure, Spiral Drill) lingers
     * this long after it fires, following your gaze; legendary beams swell while the item is held.
     */
    public static final double SWELL_START_RADIUS = 1.5, SWELL_GROWTH = 1.026, SWELL_MAX_RADIUS = 35.0;
    public static final int SWELL_GROW_AFTER = 35, SWELL_LINGER_TICKS = 160;
    /** Feel. A swelling beam bores a stretch this long every few ticks; past the trench cap it blasts a crater this often. */
    public static final double SWELL_DIG = 18.0;
    public static final int SWELL_DIG_EVERY = 5, SWELL_CRATER_EVERY = 20;
    /** Balance. A swelling beam's own hits come every this many ticks. */
    public static final int SWELL_HIT_EVERY = 4;
    /** Feel. Falling rubble dropped round the crater after a detonation: per block of radius, and most. */
    public static final double RUIN_RAIN_PER_RADIUS = 1.5;
    public static final int RUIN_RAIN_MAX = 200;
    public static final int RUIN_SCATTER_EVERY = 3;
    public static final double RUIN_SCATTER_MANA_MULT = 0.016, RUIN_SCATTER_COST = 0.012, RUIN_SCATTER_CONE = 6.0, RUIN_SCATTER_SPEED = 3.0;
    public static final double RUIN_BEAM_MANA_MULT = 0.004, RUIN_BEAM_COST_PER_TICK = 0.004, RUIN_BEAM_RAMP = 1.5;
    public static final int RUIN_BEAM_GROW_AFTER = 35;
    public static final double RUIN_BEAM_START_RADIUS = 0.25, RUIN_BEAM_GROWTH = 1.026, RUIN_BEAM_MAX_RADIUS = 35.0;
    /** Feel. The beam bores this far ahead of its touch point every few ticks. */
    public static final double RUIN_BEAM_DIG = 18.0;
    public static final int RUIN_BEAM_DIG_EVERY = 5;

    /** Debug. Blasts breaking at least this many blocks log their carve time and server tick load. */
    public static final int BLAST_REPORT_BLOCKS = 20000;
    /** Feel. Reach of Lakelight's surge and Stormspire's bolt; both bore all the way through. */
    public static final double LEGENDARY_BEAM_REACH = 170.0;
    /** Feel. Longest and widest bore (Erasure, Lakelight's surge). */
    public static final double BLAST_TUNNEL_MAX_LENGTH = 220.0;
    public static final double BLAST_TUNNEL_MAX_RADIUS = 8.0;
    /** Feel. Share of a blast's floor that takes on the element (glass, ice, fulgurite, rot...), and most floor spots kept. */
    public static final float BLAST_LINING_CHANCE = 0.7F;
    public static final int BLAST_LINING_CAP = 60000;
    /** Feel. Frost craters freeze still water out to this many times their radius. */
    public static final double BLAST_FREEZE_REACH = 1.5;
    /** Feel. Geomancy craters throw up this many rim spikes per block of radius, each up to this tall. */
    public static final double BLAST_SPIKES_PER_RADIUS = 0.8;
    public static final int BLAST_SPIKE_MAX_HEIGHT = 10;

    /**
     * Feel. Element terrain for every spell (owner, 2026-12-07: "that same scale and destructive capability to
     * our existing magics"; raised the same day to the biggest wand mods' scale: "virtually unlimited range with
     * the sheer scale and destruction"). Radii at level 200 on a staff (wand ×0.65); lower levels shrink them
     * by {@link #terrainLevelFactor}; the server config maxCraterRadius caps them all.
     * Click bolts 3-5, mid spells ~14, full-casts 30-50, ultimates 80-120, beams and hold attacks carve
     * trenches 160+ long.
     */
    public static final double TERRAIN_BOLT_RADIUS = 4.0;
    public static final double TERRAIN_MID_RADIUS = 14.0;
    public static final double TERRAIN_FULL_RADIUS = 40.0;
    public static final double TERRAIN_ULT_RADIUS = 110.0;
    /** Feel. Ticks between a dread sound and its first fake-reverb echo. */
    public static final int DREAD_ECHO_TICKS = 7;
    /** Feel. Volume of an ultimate's release; 16 blocks of hearing per point, so ~380 blocks. */
    public static final float DREAD_ULT_VOLUME = 24.0F;
    /** Feel. Every spell sound is pitched to this share (not under the floor) and made this much louder. */
    public static final float DREAD_PITCH = 0.72F, DREAD_MIN_PITCH = 0.35F, DREAD_VOLUME = 1.25F;
    /** Feel. Spell sounds at least this loud get a low echo. */
    public static final float DREAD_ECHO_FROM = 1.5F;
    /** Feel. Trench of a full-cast beam or hold attack, and its half-width (7 wide). */
    public static final double TERRAIN_TRENCH_LENGTH = 170.0;
    public static final double TERRAIN_TRENCH_RADIUS = 3.5;
    /** Feel. A channelled beam digs this far ahead of where it touches, this often (sweep it to cut a trench). */
    public static final double TERRAIN_CHANNEL_DIG = 14.0;
    public static final int TERRAIN_CHANNEL_EVERY = 10;
    /** Feel. Weather rituals: a calamity strike this often, at a foe or a random spot this far from the caster, up to the cap. */
    public static final int WEATHER_STRIKE_TICKS = 100;
    public static final double WEATHER_STRIKE_CLEAR = 16.0;
    public static final int WEATHER_STRIKE_CAP = 16;

    /** terrainLevelFactor = 0.35 + 0.65 × level / 200 (full size at the level cap). */
    /**
     * Feel. Erasure as God Wand's Blue/Red/Purple (owner, 2026-12-07: "a purple sphere of destruction ... 64 blocks
     * tall and wide"). Sphere radius at level 200 on a staff (scaled by level, wands ×0.65); charge-sphere size
     * (base + per sphere radius); charge, fusion and swell ticks; travel speed (blocks/tick, out to the server's
     * maxRange); hit interval; creatures at or under this max health are erased outright (not players); the end
     * pillar's height above, depth below, life, column radius (× sphere radius) and outward crater (× sphere radius).
     */
    public static final double ERASURE_RADIUS = 32.0;
    public static final double ERASURE_CHARGE_SPHERE = 1.6, ERASURE_CHARGE_SPHERE_PER_RADIUS = 0.06;
    public static final int ERASURE_CHARGE_TICKS = 40, ERASURE_FUSE_TICKS = 16, ERASURE_GROW_TICKS = 14;
    public static final double ERASURE_SPEED = 2.5;
    public static final int ERASURE_HIT_EVERY = 5;
    /** Balance. Erasure's per-hit damage over the skill's erasure_damage (it hits every ERASURE_HIT_EVERY ticks). */
    public static final double ERASURE_DAMAGE_FACTOR = 2.0;
    public static final float ERASURE_ERASE_HEALTH = 100F;
    public static final double ERASURE_PILLAR_HEIGHT = 220.0, ERASURE_PILLAR_DEPTH = 96.0;
    public static final int ERASURE_PILLAR_TICKS = 120;
    public static final double ERASURE_PILLAR_RADIUS_FACTOR = 0.5, ERASURE_END_CRATER_FACTOR = 1.1;

    /**
     * Feel. A deployed singularity (Collapse Star, Stone Crown's cage): core radius (base + per hollowed radius),
     * ticks to rip the sphere loose, the implosion before the blast, and pull damage per half second (× the
     * spell's damage).
     */
    public static final double SINGULARITY_CORE = 1.2, SINGULARITY_CORE_PER_RADIUS = 0.06;
    public static final int SINGULARITY_RIP_TICKS = 50, SINGULARITY_IMPLODE_TICKS = 10;
    public static final double SINGULARITY_PULL_DAMAGE = 0.04;
    /** Feel. Collapse Star's hollowed sphere (× the full-cast crater) and how long it waits for a recast to collapse. */
    public static final double COLLAPSE_STAR_HOLLOW = 0.6;
    public static final int COLLAPSE_STAR_HOLD = 200;
    /** Feel. Stone Crown's cage singularity: hollowed sphere and collapse crater (× the mid and full craters). */
    public static final double CROWN_CAGE_HOLLOW = 0.5, CROWN_CAGE_CRATER = 0.7;

    /**
     * Feel. God Wand's showcase destruction on our spells (owner, 2026-12-07). Sky drill (Spiral Drill full cast):
     * cone base radius (× the mid crater), cone length (× its radius), shaft depth at level 200, descend and bore
     * ticks, shaft radius (× cone radius), how deep the rifling grooves cut, and the bottom crater (× full crater).
     */
    public static final double DRILL_CONE_RADIUS = 1.0, DRILL_CONE_LENGTH = 2.6, DRILL_DEPTH = 64.0;
    public static final int DRILL_DESCEND_TICKS = 24, DRILL_BORE_TICKS = 70;
    public static final double DRILL_SHAFT = 0.9, DRILL_RIFLING = 0.22, DRILL_BOTTOM_CRATER = 0.5;
    /** Feel. Zero Point's sky rift: height above the sky circle (× radius), slit length and devoured column (× radius), devour ticks. */
    public static final double RIFT_HEIGHT_PER_RADIUS = 0.3, RIFT_LENGTH = 0.9, RIFT_COLUMN = 0.3;
    public static final int RIFT_DEVOUR_TICKS = 40;
    /**
     * Feel. Golden blades gouge fissures where they land: God Wand's 160 blocks at full (level 200, staff), width
     * and depth at full, and the most fissures one stream cuts.
     */
    public static final double FISSURE_LENGTH = 160.0, FISSURE_WIDTH = 2.2, FISSURE_DEPTH = 9.0;
    public static final int FISSURE_MAX_PER_STREAM = 12;
    /** Feel. Stone Cannon's meteor strike crater at no charge and full charge (God Wand's 6.5-18.5) before our tier scaling. */
    public static final double CANNON_METEOR_MIN = 6.5, CANNON_METEOR_MAX = 18.5, CANNON_METEOR_TIER_SCALE = 2.0;
    /** Feel. Watcher's Gate: each lance's crater (× mid crater) and the finale's (× full crater). */
    public static final double WATCHER_LANCE_CRATER = 0.45, WATCHER_FINALE_CRATER = 1.4;

    public static double terrainLevelFactor(int level) {
        return 0.35 + 0.65 * Math.max(0, Math.min(com.projectzero.leveling.LevelingRules.MAX_LEVEL, level))
                / (double) com.projectzero.leveling.LevelingRules.MAX_LEVEL;
    }

    /**
     * Feel. Legacy size factors for blasts still sized in their own code (most spells now size through
     * {@link ElementBlast} tiers). World-scale pass, owner 2026-12-07.
     */
    public static double blastScale(String spell) {
        return switch (spell) {
            case "legendary" -> 7.0;          // Dawnlance pillars 1.3-2.1 -> 9-15
            case "spellBursts" -> 2.5;        // other bursting bolts: 3-5
            case "terrakinesis" -> 3.0;       // a thrown block's pit: 4
            case "thousandBlades" -> 3.0;
            default -> 1.0;
        };
    }

    /** Feel. Bore length factor of blasts sized in their own code. */
    public static double tunnelLengthScale(String spell) {
        return 1.0;                           // beams set their own 170-block reach
    }

    public static double tunnelRadiusScale(String spell) {
        return switch (spell) {
            case "legendary" -> 2.2;          // Lakelight 1.6 -> 3.5 (7 wide), Stormspire 1.2 -> 2.6
            default -> 1.0;
        };
    }
    /** Domain of Blades: arenas sit this far apart in the domain dimension, on ground at this height. */
    public static final int DOMAIN_SLOT_SPACING = 1024;
    public static final int DOMAIN_GROUND_Y = 64;
    /** Feel. Radius of the domain's plain, and of the ring the foes arrive on. */
    public static final int DOMAIN_RADIUS = 36;
    public static final double DOMAIN_FOE_RING = 12.0;
    /** Feel. Ticks a blade takes to climb out of the ground before it flies. */
    public static final int DOMAIN_RISE_TICKS = 6;

    // ---- Batch 3 arcana (BoundarySpells, PathSpells, SecretArts, ArcanaEvents) ----
    /** Balance. Mana gained per point of damage Siphon Ring deals. */
    public static final double SIPHON_MANA_PER_DAMAGE = 1.5;
    /** Feel. Blocks Evasive Blink carries you away from the blow. */
    public static final double EVASIVE_DISTANCE = 6.0;
    /** Balance. Share of the blocked damage Reversal heals. */
    public static final float REVERSAL_HEAL = 0.5F;
    /** Balance. Adaptive Ward cuts a damage type it has already seen by this much. */
    public static final float ADAPTIVE_RESIST = 0.6F;
    /** Balance. Soul Ledger's mark multiplies the caster's next hit on it. */
    public static final float LEDGER_MULT = 1.5F;
    /** Balance. Health Fate Bender leaves you at when it saves you. */
    public static final float FATE_HEALTH = 8.0F;
    /** Balance. Share of a linked foe's wound the others take (Pain Link). */
    public static final float PAIN_LINK_SHARE = 0.5F;
    /** Balance. Mana Exchange: share of max health spent, mana per health, share of max mana spent, health per mana. */
    public static final float MANA_EXCHANGE_HEALTH = 0.2F;
    public static final double MANA_EXCHANGE_MANA_PER_HEALTH = 4.0;
    public static final double MANA_EXCHANGE_FRACTION = 0.3;
    public static final double MANA_EXCHANGE_HEAL_PER_MANA = 0.15;
    /** Balance. Starheart Nova erases any foe whose max health is at most this (bosses take normal damage). */
    public static final float NOVA_ERASE_HEALTH = 40F;
    /** Feel. Blocks the Stone Crown needs before it spreads into wings in the air. */
    public static final int CROWN_WING_MIN = 6;
    /** Feel. Hex Shot stacks fall off after this long without a new hit. */
    public static final int HEX_STACK_TICKS = 160;
    /** Feel. Healing ground (gamerule magicTerrainHeal) comes back after 60-120 s. */
    public static final int BLAST_HEAL_MIN_TICKS = 1200;
    public static final int BLAST_HEAL_MAX_TICKS = 2400;
    /** Feel. A lance or ball burst this big or bigger also blows a crater, of this fraction of its radius. */
    public static final double BLAST_MIN_BURST = 1.8;
    public static final double BLAST_BURST_CRATER = 0.6;
    /** Feel. A full-charge Piercing Ray bores a tunnel this long (wand ×0.65) and wide. */
    public static final double BLAST_TUNNEL_LENGTH = 14.0;
    public static final double BLAST_TUNNEL_RADIUS = 1.3;
    /** Feel. Skyfall meteor crater and Dawnbreak crater (fraction of the ultimate's radius, capped by BLAST_MAX_RADIUS). */
    public static final double BLAST_METEOR_CRATER = 2.6;
    public static final double BLAST_DAWNBREAK_CRATER = 0.3;
    public static final int SCAR_RESTORE_MIN_TICKS = 600;
    public static final int SCAR_RESTORE_MAX_TICKS = 1200;

    /** ultRadius = min(maxRadius, baseRadius + growth × (level − unlockLevel)) × catalystScale. */
    public static double ultRadius(double base, double growth, double max, int level, int unlockLevel, boolean wand) {
        double r = Math.min(max, base + growth * Math.max(0, level - unlockLevel));
        return r * (wand ? ULT_WAND_SCALE : 1.0);
    }

    /** meteorCount = min(48, 12 + (level − 75) / 2). */
    public static int meteorCount(int level) {
        return barrage(Math.min(48, 12 + Math.max(0, level - 75) / 2), level);
    }

    /**
     * Feel. Barrage ultimates (Skyfall, Starfall Lattice, Stormcall, Blade Rain, Hanging Armory) fire this many
     * times their base count at level 200 (God Wand scale, owner 2026-12-07), less at lower levels; the server
     * option maxBarrage (default 1200) caps one cast.
     */
    public static final double BARRAGE_MULT_AT_CAP = 5.0;
    /** Feel. Only this many shots of one barrage carve their own crater; the rest strike without one. */
    public static final int BARRAGE_CARVING_SHOTS = 48;
    /**
     * Feel. Blade minigun (Hanging Armory, Thousand-Blade Gate, Blade Rain; owner 2026-12-07): blades a second
     * at the start and at full spin (level 200; less below), ticks to spin up and to wind down, ticks a blade
     * holds aimed before it flies, its speed, and how long it stays stuck where it hit.
     */
    public static final double BLADE_STREAM_START_RATE = 4.0, BLADE_STREAM_MAX_RATE = 30.0, BLADE_STREAM_SPEED = 2.8;
    public static final int BLADE_STREAM_SPIN_UP = 30, BLADE_STREAM_WIND_DOWN = 15, BLADE_STREAM_HOLD_TICKS = 3,
            BLADE_STREAM_STUCK_TICKS = 30;
    /** Feel. Ultimate sequence: longest wind-up held in the pose, sky rings that assemble, their height step. */
    public static final int ULT_SEQUENCE_MAX_WINDUP = 80, ULT_SEQUENCE_RINGS = 5;
    public static final double ULT_SEQUENCE_RING_STEP = 6.0;
    /** Feel. Lifted ground hovers this long past the wind-up before it is flung anyway. */
    public static final int ULT_SEQUENCE_HOLD = 60;
    /** Feel. Chunks of ground lifted per block of ultimate radius (capped by maxDebris / 6). */
    public static final double ULT_SEQUENCE_LIFTS_PER_RADIUS = 1.2;

    public static int barrage(int base, int level) {
        double k = (terrainLevelFactor(level) - 0.35) / 0.65;
        int n = (int) Math.round(base * (1 + (BARRAGE_MULT_AT_CAP - 1) * k));
        return Math.max(1, Math.min(com.projectzero.config.ServerConfig.maxBarrage(), n));
    }

    /** Of {@code count} shots, every this-many-th carves a crater (so a barrage carves about 48). */
    public static int carveEvery(int count) {
        return Math.max(1, (int) Math.ceil(count / (double) BARRAGE_CARVING_SHOTS));
    }

    // ---- Element specialty and weather-shaping (§7b, §12d2, M12b) ----
    /** Gate. The element specialty is picked at this Circle and gives this much power in its element. */
    public static final int SPECIALTY_CIRCLE = 4;
    public static final double SPECIALTY_POWER = 0.10;
    /** Tick. Whiteout Chill, Miasma Poison, Heatwave smoking and Tempest fire-quench pulse this often. */
    public static final int WEATHER_PULSE_TICKS = 40;
    /** Ground effects (§7b): columns tried per pulse, the most blocks one zone may change, and how long it takes to recede. */
    public static final int WEATHER_GROUND_COLUMNS = 24, WEATHER_GROUND_CAP = 900, WEATHER_GROUND_HEAL_SPREAD = 200;
    /** Whiteout freezes water in this outer share of its radius (its edges). */
    public static final double WHITEOUT_FREEZE_BAND = 0.3;
    /** Tick. Tempest lightning: every 2-4 s at level 60, down to every 2 s by level 140. */
    public static final int TEMPEST_STRIKE_MIN_TICKS = 40;
    public static final int HEATWAVE_UNDEAD_FIRE_TICKS = 60;
    /** Curve. Miasma: healing of hostiles inside it. */
    public static final double MIASMA_HEAL_MULT = 0.75;
    /** Spirit Tide: wisps that rise from each defeated enemy in the zone (§7b). */
    public static final int SPIRIT_TIDE_WISPS = 2;
    public static final int SPIRIT_TIDE_WISP_LIFE = 100;

    /** Curve. Spirit Tide wisp damage = 4 + 0.08 × (level − 60). */
    public static double spiritWispDamage(int level) {
        return 4.0 + 0.08 * Math.max(0, level - 60);
    }

    /**
     * Zone damage (Tempest bolts, Spirit Tide wisps) × this, from the caster's Intelligence. M13: the flat
     * numbers alone did 2-5% of a B-rank mob's health, so the zone did nothing at the rank it opens at.
     */
    public static double zoneSpellMult(net.minecraft.world.entity.player.Player owner) {
        return 1.0 + spellPower(intPoints(owner));
    }

    /** Aegis of Panels (Warding VI): ticks each ally keeps the lattice; its pool is a full staff lattice of the caster's. */
    public static final int AEGIS_TICKS = 160;
    public static final double AEGIS_POOL_MULT = 1.0;

    /** weatherRadius = min(96, 48 + 0.6 × (level − 60)) blocks. */
    public static double weatherRadius(int level) {
        return Math.min(96.0, 48.0 + 0.6 * Math.max(0, level - 60));
    }

    /** weatherSeconds = min(150, 90 + (level − 60)), in ticks. */
    public static int weatherTicks(int level) {
        return 20 * Math.min(150, 90 + Math.max(0, level - 60));
    }

    public static int tempestStrikeMaxTicks(int level) {
        return Math.max(TEMPEST_STRIKE_MIN_TICKS, 80 - Math.max(0, level - 60) / 2);
    }

    /** Tempest bolt damage: 8 at level 60, +0.1 a level. */
    public static double tempestStrikeDamage(int level) {
        return 8.0 + 0.1 * Math.max(0, level - 60);
    }

    // ---- Starting out (§10a0) ----
    /** The Apprentice's First Lesson: monsters defeated with spells, and Perfect Wards. */
    public static final int LESSON_KILLS = 10;
    public static final int LESSON_WARDS = 3;
    /** Gate chests: chance of a spell skillbook, a starter wand (E-D) and a robe piece. */
    public static final float GATE_SPELLBOOK_CHANCE = 0.25F;
    public static final float GATE_WAND_CHANCE = 0.10F;
    public static final float GATE_ROBE_CHANCE = 0.15F;

    // ---- Mage robes (§10h, M10b) ----
    /** Per core piece: spell power. Apprentice helps every school; school robes help their school. */
    public static final double ROBE_APPRENTICE_POWER = 0.03;
    public static final double ROBE_SCHOOL_POWER = 0.05;
    public static final double ROBE_ASCENDANT_POWER = 0.07;
    /** Mantle and cape: a smaller element bonus (Apprentice: to every school, half of it). */
    public static final double GARB_POWER = 0.02;
    /** Per piece: max mana and spell resistance (Hedge-mage, Apprentice, school, Ascendant). */
    public static final int[] ROBE_MANA = {30, 20, 30, 50};
    public static final double[] ROBE_RESIST = {0.0, 0.02, 0.03, 0.04};
    /** Mantle and cape give half the mana and 1% spell resistance. */
    public static final double GARB_RESIST = 0.01;
    /** Spell resistance from all sources caps here. */
    public static final double SPELL_RESIST_CAP = 0.40;
    /** Battlemage upgrade: extra armor per piece and toughness; Medium weight. */
    public static final int BATTLEMAGE_ARMOR = 2;
    public static final double BATTLEMAGE_TOUGHNESS = 1.0;
    /** Secondaries per piece (Ascendant ×1.5). */
    public static final int ROBE_APPRENTICE_MANA_SECONDARY = 5;
    public static final double ROBE_CAST_SPEED = 0.015;          // Arcane
    public static final double ROBE_BURN_EXTEND = 0.05;          // Sun: Burn lasts longer
    public static final double ROBE_PANEL_HP = 0.04;             // Frost
    public static final double ROBE_RIDER_CHANCE = 0.05;         // Storm Shock, Hex Curse, Blight Poison
    public static final double ROBE_SIPHON = 0.03;               // Soul: heal this part of the hit
    public static final double ROBE_CAST_POISE = 0.04;           // Geomancy
    public static final double ASCENDANT_SECONDARY_MULT = 1.5;
    /** Full set bonuses (4 core pieces of one school; Ascendant pieces count, numbers ×1.5 if all four are). */
    public static final double STEADY_STUDY_REGEN = 0.10;
    public static final double PRISM_THREAD_QUICK_COST = 0.15;
    public static final int CINDER_HEM_TICKS = 60;
    public static final double CINDER_HEM_DPS = 2.0;
    public static final int STATIC_CHARGE_EVERY = 5;
    public static final double STATIC_CHARGE_FRACTION = 0.5;
    public static final double LANTERN_FRACTION = 0.2;
    public static final int LANTERN_COOLDOWN_TICKS = 40;
    public static final int ROOTBOUND_STILL_TICKS = 20;
    public static final double ROOTBOUND_POISE = 0.20;
    public static final double STONESKIN_SKIN_MULT = 1.5;
    /** Runestitches (§10h): 3 sockets a piece. */
    public static final int STITCH_SOCKETS = 3;
    public static final int STITCH_MANA = 25;
    public static final double STITCH_COOLDOWN = 0.03;
    public static final double STITCH_RESIST = 0.02;
    public static final double STITCH_PANEL_HP = 0.03;
    public static final double STITCH_SCHOOL_POWER = 0.03;
    /** Runeloom costs in Mana Crystal Shards. */
    public static final int CONVERT_SHARDS = 1;
    public static final int ASCEND_SHARDS = 8;
    public static final int BATTLEMAGE_INGOTS = 4;
    public static final int WEAVE_SHARDS = 2;

    // ---- Off-hands and cores (§3a, M10) ----
    /** Gate. An orb beside a wand adds this many ward panels (3 -> 5) and this much panel HP. */
    public static final int ORB_BONUS_PANELS = 2;
    public static final double ORB_PANEL_HP_MULT = 1.2;
    /** Gate. The tome slot opens at Mage Circle II (§10b). */
    public static final int TOME_MIN_CIRCLE = 2;

    // ---- School pack 2 (§6f-§6k) ----
    /** Gate. Roots and holds on players last at most 1 s (§17 PvP). */
    public static final int PVP_ROOT_MAX_TICKS = 20;
    /** Gate. Binding Gaze breaks when the target leaves this view cone (cos of about 25°), and bosses break free after 1 s. */
    public static final double GAZE_VIEW_COS = 0.9;
    public static final int GAZE_BOSS_TICKS = 20;
    /** Curve. Curse Brand: damage the target takes from its caster. */
    public static final double BRAND_DAMAGE_TAKEN = 1.10;

    // ---- Progression (§10, §12d) ----
    /** Gate. Level needed for each Circle I..VII (VII also needs the grandmaster path). */
    public static final int[] CIRCLE_LEVELS = {0, 15, 30, 45, 60, 75, 90};
    /** Curve. Mage job bonus in its own element: +20% spell power, -20% mana cost (§10a). */
    public static final double JOB_ELEMENT_POWER = 0.2;
    public static final double JOB_ELEMENT_COST = 0.2;
    /** Gate. A cast counts for attunement and mastery if it lands within this many ticks. */
    public static final int ATTUNE_WINDOW_TICKS = 100;
    /** Curve. bonusMaxMana = min(5 × level, manaSpentOnValidHits / 50). */
    public static final int ATTUNE_CAP_PER_LEVEL = 5;
    public static final double ATTUNE_MANA_PER_POINT = 50.0;
    /** Curve. Landed casts for full mastery, and the wind-up cut at full mastery. */
    public static final int MASTERY_USES = 200;
    public static final double MASTERY_WINDUP = 0.10;
    /** Gate. Analysis points to decipher an enemy spell; points per Counterseal, Mirror Ward reflect, hit taken. */
    public static final int ANALYSIS_POINTS = 10;
    public static final int ANALYSIS_COUNTER = 3;
    public static final int ANALYSIS_REFLECT = 2;
    public static final int ANALYSIS_HIT = 1;

    /** The element a mage job boosts, or null (§10a). */
    public static @org.jetbrains.annotations.Nullable MagicElement jobElement(net.minecraft.resources.ResourceLocation job) {
        return switch (job.getPath()) {
            case "stormweaver" -> MagicElement.STORM;
            case "sunbreaker", "hallowed", "living_saint" -> MagicElement.SUN;
            case "gravewarden" -> MagicElement.SOUL;
            case "hexblade" -> MagicElement.HEX;
            case "arcanist", "archmage" -> MagicElement.ARCANE;
            default -> null;
        };
    }

    // ---- Mana control (§4) ----
    /** Curve. Regen multiplier after {@link #CALM_TICKS} without casting or being hit (§4a). */
    public static final double CALM_REGEN_MULT = 2.0;
    /** Gate. Ticks without casting or being hit before the calm regen bonus. */
    public static final int CALM_TICKS = 100;
    /** Curve. Regen multiplier on a mana vein (§4a). */
    public static final double VEIN_REGEN_MULT = 1.5;
    /** Curve. Regen multiplier in a mana-dead area (§4a). */
    public static final double DEAD_REGEN_MULT = 0.5;
    /** Gate. One overworld chunk in this many is a surface mana vein. */
    public static final int VEIN_CHUNK_ODDS = 48;
    /** Gate. Awakening crystals within this many blocks make a vein. */
    public static final int VEIN_CRYSTAL_RADIUS = 6;
    /** Curve. Spell damage while veiled (spell power capped at 70%, §4b). */
    public static final double VEIL_POWER_CAP = 0.7;
    /** Gate. Hostile mobs notice a veiled player at this share of their normal range. */
    public static final double VEIL_NOTICE = 0.6;
    /** Curve. Ambush: the first spell from the veil. */
    public static final double AMBUSH_DAMAGE = 1.4;
    public static final double AMBUSH_POISE = 1.5;
    /** Feel. Ticks between veil flickers (a one-tick glint at the chest). */
    public static final int VEIL_FLICKER_TICKS = 60;
    /** Curve. Unveil burst radius: base plus max mana / 40, capped. */
    public static final double UNVEIL_RADIUS_BASE = 4.0;
    public static final double UNVEIL_RADIUS_MAX = 16.0;
    /** Gate. Mobs this many hunter ranks below the player flee from an Unveil. */
    public static final int UNVEIL_RANK_GAP = 2;
    public static final int UNVEIL_FLEE_TICKS = 60;
    /** Gate. Mana Sense pulse: range = base + Sense points × per-point, for {@link #SENSE_PULSE_TICKS}. */
    public static final double SENSE_RANGE_BASE = 16.0;
    public static final double SENSE_RANGE_PER_POINT = 0.2;
    public static final int SENSE_PULSE_TICKS = 80;

    public static double unveilRadius(int maxMana) {
        return Math.min(UNVEIL_RADIUS_MAX, UNVEIL_RADIUS_BASE + maxMana / 40.0);
    }

    // ---- Repulse and Blink (§5d) ----
    public static final double REPULSE_RADIUS = 3.0;
    public static final double REPULSE_KNOCKBACK = 1.4;
    public static final double REPULSE_POISE = 4.0;
    /** Shape. Blink range on a staff; a wand scales it down, never below the minimum. */
    public static final double BLINK_MAX_RANGE = 10.0;
    public static final double BLINK_MIN_RANGE = 6.0;
    /** Gate. Invulnerable ticks after a Blink (our own i-frames; vanilla invulnerableTime does not stop hits). */
    public static final int BLINK_IFRAME_TICKS = 6;

    // ---- Stat helpers ----
    public static int intPoints(Player player) {
        PlayerStats stats = LevelingService.get(player);
        return StatEffects.effectiveBonus(player, stats, Stat.INTELLIGENCE);
    }

    public static int agiPoints(Player player) {
        PlayerStats stats = LevelingService.get(player);
        return StatEffects.effectiveBonus(player, stats, Stat.AGILITY);
    }

    public static int sensePoints(Player player) {
        PlayerStats stats = LevelingService.get(player);
        return StatEffects.effectiveBonus(player, stats, Stat.SENSE);
    }

    public static int level(Player player) {
        return LevelingService.get(player).level();
    }

    // ---- M5: environment (§6d, §6e, §7) ----

    /** Frost and Storm spells are stronger in their weather (§6d, §6e). */
    public static final double ENV_BONUS = 0.25;
    /** Frost in deserts and the Nether, Sun in the rain (§6d, §7b). */
    public static final double ENV_PENALTY = 0.15;
    /** Frost counts water this close as its environment (blocks). */
    public static final int FROST_WATER_RADIUS = 3;

    /**
     * Element x environment multiplier at the caster. A conjured weather zone (§7b) rules first, then
     * the vanilla weather.
     */
    public static double environmentMult(MagicElement element, net.minecraft.server.level.ServerLevel level,
                                         net.minecraft.core.BlockPos pos) {
        boolean rain = level.isRainingAt(pos.above()) || level.isRainingAt(pos);
        boolean snow = level.isRaining() && level.getBiome(pos).value().coldEnoughToSnow(pos);
        boolean nether = level.dimension() == net.minecraft.world.level.Level.NETHER;
        MagicElement weather = WeatherZoneService.weatherAt(level, pos);
        if (weather != null) {
            switch (weather) {
                case STORM -> rain = true;
                case FROST -> snow = true;
                case SUN -> {
                    // Heatwave: rain stops, Sun +25%, Frost -15%.
                    if (element == MagicElement.SUN) return 1.0 + ENV_BONUS;
                    if (element == MagicElement.FROST) return 1.0 - ENV_PENALTY;
                    rain = snow = false;
                }
                case BLIGHT, HEX, SOUL -> {
                    // Miasma, Eclipse and Spirit Tide: their own element +25%.
                    if (element == weather) return 1.0 + ENV_BONUS;
                }
                default -> {}
            }
        }
        return switch (element) {
            case FROST -> {
                boolean desert = level.getBiome(pos).is(net.minecraftforge.common.Tags.Biomes.IS_DESERT);
                if (nether || desert) yield 1.0 - ENV_PENALTY;
                yield rain || snow || nearWater(level, pos) ? 1.0 + ENV_BONUS : 1.0;
            }
            case STORM -> rain || level.isThundering() && level.canSeeSky(pos) ? 1.0 + ENV_BONUS : 1.0;
            case SUN -> rain ? 1.0 - ENV_PENALTY : 1.0;
            // Blight thrives in forests and jungles (§6h).
            case BLIGHT -> level.getBiome(pos).is(net.minecraft.tags.BiomeTags.IS_FOREST)
                    || level.getBiome(pos).is(net.minecraft.tags.BiomeTags.IS_JUNGLE) ? 1.0 + ENV_BONUS : 1.0;
            default -> 1.0;
        };
    }

    private static boolean nearWater(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) {
        int r = FROST_WATER_RADIUS;
        for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(pos.offset(-r, -2, -r), pos.offset(r, 1, r))) {
            if (level.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)) return true;
        }
        return false;
    }

    /** Wet for Conduct and Storm jumps: in water, rain or bubbles (§6e, §7). */
    public static boolean isWet(net.minecraft.world.entity.Entity e) {
        Boolean zone = WeatherZoneService.wetOverride(e);
        if (zone != null) return zone;
        return e.isInWaterRainOrBubble();
    }

    // ---- M5: reactions (§7) ----

    /** Shatter (Chill then Storm): bonus burst as a fraction of the hit, and poise. */
    public static final double SHATTER_BONUS = 0.40;
    public static final double SHATTER_POISE = 14.0;
    /** Steam (Burn then Frost): blinds mobs in this radius for this long. */
    public static final double STEAM_RADIUS = 2.5;
    public static final int STEAM_BLIND_TICKS = 40;
    /** Combust (Poison then Sun): small explosion damage as a fraction of the hit, radius. */
    public static final double COMBUST_FRACTION = 0.6;
    public static final double COMBUST_RADIUS = 2.5;
    /** Hollow (Curse then Soul): no healing and mana leak to the caster. */
    public static final int HOLLOW_TICKS = 100;
    public static final int HOLLOW_MANA_PER_SECOND = 3;
    /** Conduct (Storm on a wet target): jumps to every wet target in this radius at this fraction. */
    public static final double CONDUCT_RADIUS = 4.0;
    public static final double CONDUCT_FRACTION = 0.5;
    /** Bosses take reactions at half strength (§7). */
    public static final double BOSS_REACTION_MULT = 0.5;

    // ---- M5: cast types ----

    /** Channels spend their mana_cost per second in slices this often (ticks). */
    public static final int CHANNEL_MANA_INTERVAL = 5;
    /** Longest a channel runs if the button is never released (ticks). */
    public static final int CHANNEL_MAX_TICKS = 200;
    /** Stances drain this fraction of their mana_cost every second. */
    public static final double STANCE_DRAIN_FRACTION = 0.15;
    /** Sigils: default arm delay and lifetime (ticks), and how many a caster may keep at once. */
    public static final int SIGIL_ARM_TICKS = 20;
    public static final int SIGIL_LIFE_TICKS = 600;
    public static final int SIGIL_MAX_PER_CASTER = 3;
    public static final double SIGIL_PLACE_RANGE = 16.0;
    /** Seeker Motes: motes, how long they orbit, and the most motes kept at once. */
    public static final int MOTE_COUNT = 5;
    public static final int MOTE_TICKS = 160;
    /** Hailguard: plates and the time a used plate takes to re-form (ticks). */
    public static final int HAILGUARD_PLATES = 3;
    public static final int HAILGUARD_REFORM_TICKS = 100;
    /** Frostwalk: freeze radius under the feet and how long the frost trail chills (ticks). */
    public static final int FROSTWALK_RADIUS = 2;
    public static final int FROST_TRAIL_TICKS = 80;

    // ---- M11: the mage tower, Circle Trials and standing (§10b, §10c) ----

    /** Off: Circles come from level alone (the pre-M11 rule, for test worlds). */
    public static final boolean CIRCLE_TRIALS_REQUIRED = true;
    /** Trial fee in Marks by the Circle being tried for (index = target Circle). */
    public static final long[] TRIAL_FEE = {0, 0, 200, 800, 2500, 6000, 12000, 25000};
    /** Wait after a failed trial before trying again (ticks). */
    public static final int TRIAL_RETRY_TICKS = 6000;
    /** Pause between stages (ticks) and the trial ring radius (blocks from the examiner's post). */
    public static final int TRIAL_STAGE_PAUSE = 60;
    public static final double TRIAL_RING = 14.0;
    /** A trial stops (failed, nobody hurt) when the candidate drops under this share of max health. */
    public static final float TRIAL_MIN_HEALTH = 0.30F;

    /** Ward test: Perfect Wards needed, by target Circle; extra bolts allowed; ticks between bolts. */
    public static final int[] WARD_TEST_NEED = {0, 0, 3, 4, 5, 6, 7, 8};
    public static final int WARD_TEST_SLACK = 4;
    public static final int[] WARD_TEST_INTERVAL = {0, 0, 50, 44, 38, 34, 30, 26};
    public static final int WARD_TEST_TELL = 16;
    /** Ward-test bolt damage as a share of the candidate's max health (it never kills). */
    public static final float WARD_TEST_BOLT = 0.12F;

    /** Reading test: doubles beside the examiner, wrong guesses allowed, shuffle and flicker timing (ticks). */
    public static final int[] READING_DOUBLES = {0, 0, 0, 3, 4, 5, 6, 7};
    public static final int READING_STRIKES = 2;
    public static final int READING_SHUFFLE = 160;
    public static final int[] READING_FLICKER = {0, 0, 0, 40, 55, 70, 85, 100};
    public static final int READING_TIME = 1200;

    /** Duel: the examiner fights at the gate rank and level of the Circle tried for; yields at 15%. */
    public static final float DUEL_YIELD = 0.15F;
    public static final int DUEL_TIME = 2400;
    public static final double EXAMINER_BASE_HP = 60.0;
    public static final double EXAMINER_BASE_DAMAGE = 4.0;
    public static final int EXAMINER_BLINK_COOLDOWN = 80;

    /** Team stage (from Circle V): waves the candidate and two NPC candidates hold off. */
    public static final int TEAM_FIRST_CIRCLE = 5;
    public static final int TEAM_WAVES = 3;
    public static final int TEAM_TIME = 3600;
    /** An NPC candidate's ray: damage as a share of the wave mob's max health, and its cooldown (ticks). */
    public static final float CANDIDATE_RAY = 0.08F;
    public static final int CANDIDATE_RAY_TICKS = 30;
    public static final float CANDIDATE_DOWNED = 0.25F;

    /** Standing with the tower (thresholds for Initiate, Adept, Magister, Archmage). */
    public static final int[] STANDING_RANKS = {0, 10, 40, 100, 200};
    /** Standing from a passed trial: base plus per Circle. */
    public static final int STANDING_TRIAL_BASE = 10;
    public static final int STANDING_TRIAL_PER_CIRCLE = 5;
    /** Daily commission: monster parts asked for, the standing and Marks it gives. */
    public static final int COMMISSION_COUNT = 6;
    public static final int COMMISSION_STANDING = 5;
    public static final long COMMISSION_MARKS = 400;
    /** A hostile swing at a tower mage costs standing. */
    public static final int STANDING_HOSTILE = 3;

    /** Spell lessons from the Archivist: Marks by spell tier; three on offer each day. */
    public static final long[] LESSON_PRICE = {0, 300, 900, 2400, 6000, 14000, 40000, 80000};
    public static final int LESSONS_PER_DAY = 3;
    /** Ultimates need this standing rank (Magister) and the Circle of their tier. */
    public static final int ULTIMATE_STANDING_RANK = 3;
    /** Circle VII (the grandmaster path) needs Magister standing. Mana Purity: cost and Arcane power. */
    public static final int GRANDMASTER_STANDING_RANK = 3;
    public static final double PURITY_COST = 0.10;
    public static final double PURITY_ARCANE = 0.10;

    /** Skill Workbench: Mana Crystal Shards to bind a deciphered enemy spell into a skillbook. */
    public static final int WORKBENCH_SHARDS = 6;
    /** Which player spell each learnable enemy spell ("mob/attack") binds into at the Skill Workbench. */
    public static final java.util.Map<String, String> WORKBENCH_SPELLS = java.util.Map.of(
            "goblin_hexer/curse", "projectzero:curse_brand",
            "spire_examiner/arcane_lance", "projectzero:ricochet_bolt",
            "spire_examiner/sundering_ring", "projectzero:repulse",
            "duskborn_spellblade/dusk_lance", "projectzero:spectral_blade",
            "rift_magus/frost_lance", "projectzero:rime_shards");

    // ---- M6b: enemy mages (§8a) ----

    /** Duskborn Spellblade: base stats (B rank before gate scaling). */
    public static final double SPELLBLADE_HEALTH = 40.0;
    public static final double SPELLBLADE_ATTACK = 7.5;
    public static final double SPELLBLADE_SPEED = 0.31;
    /** Its counter: reaction delay after the player starts a cast, the range it reads, and the wait after (ticks). */
    public static final int SPELLBLADE_COUNTER_DELAY = 8;
    public static final double SPELLBLADE_COUNTER_RANGE = 12.0;
    public static final int SPELLBLADE_COUNTER_COOLDOWN = 120;
    /** Its ward: how long it soaks spells, the wait after, and the blink wait (ticks). */
    public static final int SPELLBLADE_WARD_TICKS = 40;
    public static final int SPELLBLADE_WARD_COOLDOWN = 160;
    public static final int SPELLBLADE_BLINK_COOLDOWN = 70;

    /** Rift Magus (B dungeon boss): base stats before boss scaling, hover height and the element swap (ticks). */
    // M13: 70 gave 1400 HP as a B boss, 58% of the Sentinel's 2400; 100 gives 2000 (about 40 s of
    // staff bolts at level 70), a little under the Sentinel because its doubles waste the player's hits.
    public static final double MAGUS_HEALTH = 100.0;
    public static final double MAGUS_ATTACK = 8.0;
    public static final double MAGUS_SPEED = 0.24;
    public static final double MAGUS_HOVER = 1.6;
    public static final int MAGUS_ELEMENT_TICKS = 300;
    /** Phase 2 (under half health): Mirror Doubles, their shuffle, the real one's flicker, a new set after all pop (ticks). */
    public static final float MAGUS_PHASE2 = 0.5F;
    public static final int MAGUS_DOUBLES = 4;
    public static final int MAGUS_SHUFFLE_TICKS = 200;
    public static final int MAGUS_FLICKER_TICKS = 50;
    public static final int MAGUS_DOUBLES_RESPAWN = 400;
    /** Chance a B-rank land gate's boss is the Rift Magus instead of the Riftbound Sentinel. */
    public static final float MAGUS_GATE_BOSS_CHANCE = 0.5F;

    // ---- Spell upgrade tiers II-V (§10f). Tier power, cooldown and mana per tier stay in SkillRules. ----

    /** Gate. Upgrade tier from which hits carry the reaction rider. */
    public static final int TIER_RIDER = 3;
    /** Curve. Rider: reaction bonus damage multiplier (shatter, conduct, steam...). */
    public static final double TIER_RIDER_REACTION_MULT = 1.5;
    /** Curve. Rider: poise damage multiplier of every hit. */
    public static final double TIER_RIDER_POISE_MULT = 1.3;
    /** Gate. Upgrade tier from which areas grow and projectiles split. */
    public static final int TIER_WIDE = 4;
    /** Curve. Area and size multiplier at tier IV+. */
    public static final double TIER_AREA_MULT = 1.25;
    /**
     * Curve. A tier IV+ projectile spell fires a twin at this share of the damage, this many degrees off.
     * M13: 0.5 made tier IV ×2.04 of tier I (melee skills ×1.36); 0.25 gives ×1.70, and the twin can miss.
     */
    public static final float TIER_TWIN_DAMAGE = 0.25F;
    /** Gate. Mana Bolt (the basic attack) stops at this rider tier: no twins, so sustained damage stays level with melee. */
    public static final int BOLT_MAX_RIDER_TIER = TIER_RIDER;
    public static final float TIER_TWIN_DEGREES = 7.0F;
    /** Gate. Upgrade tier that shortens the cooldown further. */
    public static final int TIER_QUICKEN = 5;
    /** Curve. Extra cooldown multiplier at tier V (stacks with SkillRules' per-tier cooldown). */
    public static final double TIER_QUICKEN_COOLDOWN = 0.8;

    /** Cooldown multiplier of the upgrade tier on top of SkillRules (tier V only). */
    public static double tierCooldownMult(int skillTier) {
        return skillTier >= TIER_QUICKEN ? TIER_QUICKEN_COOLDOWN : 1.0;
    }

    /** Area multiplier of the upgrade tier. */
    public static double tierAreaMult(int skillTier) {
        return skillTier >= TIER_WIDE ? TIER_AREA_MULT : 1.0;
    }

    /** Circle at which Lattice Ward becomes Thorned Lattice: broken panels throw their shards at the attacker. */
    public static final int THORNED_LATTICE_CIRCLE = 4;
    /** Curve. Thorn damage as a share of the damage the breaking panel soaked, and its cap. */
    public static final double THORN_DAMAGE_FRACTION = 0.6;
    public static final double THORN_DAMAGE_CAP = 20.0;
}
