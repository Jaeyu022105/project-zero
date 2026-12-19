package com.projectzero.mobs.beast;

/**
 * Numbers for the Phase 2 round 1 gate beasts (DESIGN-DOCUMENT §22f, roster "Phase 2 monster roster").
 * Base values are E/D-rank; {@code MobScaling} raises them with the gate's rank and level.
 * Sizes follow the ladder in DESIGN-DOCUMENT §17d: small things stay small for contrast.
 */
public final class BeastRules {
    private BeastRules() {}

    // ---- Crystal Gnawer (E, Beast): dog-sized rodent swarm, 5-8 per pack ----
    public static final float GNAWER_WIDTH = 0.7F;
    public static final float GNAWER_HEIGHT = 0.6F;
    /** About 3 sword hits for an E-rank hunter; the threat is the number of them. */
    public static final double GNAWER_HEALTH = 10.0;
    public static final double GNAWER_ATTACK = 2.5;
    public static final double GNAWER_SPEED = 0.32;
    public static final int GNAWER_PACK_MIN = 5;
    public static final int GNAWER_PACK_MAX = 8;
    /** Packmates that must fall (within {@link #GNAWER_PACK_RADIUS}) before the rest break and run. */
    public static final int GNAWER_FLEE_AFTER_DEATHS = 2;
    public static final double GNAWER_PACK_RADIUS = 16.0;
    public static final int GNAWER_FLEE_TICKS = 160;
    /** Blocks searched for an amethyst/mana crystal cluster to chew on while idle. */
    public static final int GNAWER_CHEW_SEARCH = 8;
    public static final int GNAWER_CHEW_TICKS = 80;

    // ---- Lantern Crawler (E, Beast/insect): long armored centipede ----
    public static final float CRAWLER_WIDTH = 0.9F;
    public static final float CRAWLER_HEIGHT = 0.55F;
    public static final double CRAWLER_HEALTH = 22.0;
    public static final double CRAWLER_ATTACK = 3.5;
    public static final double CRAWLER_SPEED = 0.27;
    /** Hits within this half-angle of its facing land on the lit, armored head segments. */
    public static final float CRAWLER_ARMOR_HALF_ANGLE_DEG = 55.0F;
    public static final float CRAWLER_FRONT_MULT = 0.55F;
    /** Side and rear hits land on the dark joints between lanterns. */
    public static final float CRAWLER_WEAK_MULT = 1.35F;

    // ---- Silkfang Brood (D, Beast): hand-sized pale spiders that drop on threads ----
    public static final float BROOD_WIDTH = 0.55F;
    public static final float BROOD_HEIGHT = 0.35F;
    public static final double BROOD_HEALTH = 7.0;
    public static final double BROOD_ATTACK = 2.5;
    public static final double BROOD_SPEED = 0.34;
    /** Hanging brood let go when a player walks within this horizontal radius below them. */
    public static final double BROOD_DROP_RADIUS = 3.0;
    /** Highest a brood will hang above the floor. */
    public static final int BROOD_HANG_MAX = 6;

    // ---- Loom Matron (D mini-boss, Beast): hunched spider with a loom of glowing web ----
    public static final float MATRON_WIDTH = 1.7F;
    public static final float MATRON_HEIGHT = 1.25F;
    /** Roughly a mini-boss: about 4x a Silkfang Hunter of the same rank. */
    public static final double MATRON_HEALTH = 70.0;
    public static final double MATRON_ATTACK = 6.0;
    public static final double MATRON_SPEED = 0.25;
    public static final double MATRON_KB_RESIST = 0.6;
    public static final int MATRON_NESTS = 3;
    public static final int MATRON_NEST_RADIUS = 7;
    /** Live brood the nests can keep around the Matron at once. */
    public static final int MATRON_BROOD_CAP = 4;
    /** Ticks between brood hatching from a standing nest while she fights. */
    public static final int MATRON_HATCH_INTERVAL = 140;
    public static final int SNARE_SLOW_TICKS = 50;
    public static final int SNARE_SLOW_AMPLIFIER = 3;

    // ---- Tusked Rampager (D, Beast): cart-sized moss-backed boar ----
    public static final float RAMPAGER_WIDTH = 1.7F;
    public static final float RAMPAGER_HEIGHT = 1.5F;
    public static final double RAMPAGER_HEALTH = 48.0;
    public static final double RAMPAGER_ATTACK = 7.0;
    public static final double RAMPAGER_SPEED = 0.26;
    public static final double RAMPAGER_KB_RESIST = 0.75;
    /** Charge: straight-line run speed (blocks/tick) and the longest it keeps running. */
    public static final double RAMPAGER_CHARGE_SPEED = 0.62;
    public static final int RAMPAGER_CHARGE_TICKS = 26;
    /** Ticks it stands dazed after ramming a wall: the punish window. */
    public static final int RAMPAGER_WALL_STUN_TICKS = 70;
    public static final float RAMPAGER_CHARGE_DAMAGE_MULT = 1.4F;

    // ---- Gravemoth (D, Beast): dust-winged moths, drawn to light ----
    public static final float MOTH_WIDTH = 0.8F;
    public static final float MOTH_HEIGHT = 0.6F;
    public static final double MOTH_HEALTH = 12.0;
    public static final double MOTH_ATTACK = 2.0;
    public static final double MOTH_FLY_SPEED = 0.55;
    public static final float DUST_RADIUS = 2.6F;
    public static final int DUST_CLOUD_TICKS = 90;
    /** Blindness the cloud keeps topping up while you stand in it; it wears off soon after you leave. */
    public static final int DUST_BLIND_TICKS = 40;
    public static final int MOTH_LIGHT_SEARCH = 10;
    /** Players holding a light are noticed from this far instead of the normal follow range. */
    public static final double MOTH_LIGHT_LURE_RANGE = 28.0;

    // ---- Bloodmoon Warg pack flanking (existing WargEntity) ----
    /** Wargs past the first on one target circle out this far to its sides before they commit. */
    public static final double WARG_FLANK_DISTANCE = 4.5;
    public static final double WARG_FLANK_ANGLE_DEG = 75.0;
}
