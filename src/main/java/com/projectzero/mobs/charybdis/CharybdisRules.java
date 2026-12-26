package com.projectzero.mobs.charybdis;

/** Numbers for Charybdis (DESIGN-DOCUMENT §36o, §17d). Base values before {@code MobScaling}. */
public final class CharybdisRules {
    private CharybdisRules() {}

    public static final double BASE_HEALTH = 1024.0; // the most the game lets a creature have
    public static final double BASE_ATTACK_DAMAGE = 19.0;
    public static final double ARMOR = 12.0;
    public static final double FOLLOW_RANGE = 112.0;
    public static final double ARENA_RADIUS = 120.0;
    public static final float PHASE_TWO_HEALTH_RATIO = 0.5F;
    /** How far under the bottom of her eddy she lies asleep. */
    public static final double SLEEP_LIFT = -9.0;
    public static final int WAKE_TICKS = 80, RAGE_TICKS = 80, DEATH_TICKS = 160;
    public static final int PHASE_TWO_WINDUP_REDUCTION = 6;

    /** Blocks per model pixel (tools/mobs/charybdis.py). */
    public static final float PX = 0.17F;

    // ---- the maw: a ring of lip round a gullet
    public static final int LIPS = 14;
    public static final double LIP_RADIUS = 8.6;
    /** Nothing covers the maw this far from its middle: the sheet of water has a hole there. */
    public static final double HOLE = 7.4;
    public static final double BITE_RADIUS = 7.6;
    public static final int EYES = 5;
    public static final float BODY_WIDTH = 11F, BODY_HEIGHT = 3F;
    /** How high the lip lies over the water at the bottom of the pit, and when she has come up to spew. */
    public static final double LIP_LIFT = 1.9, SPEW_LIFT = 3.4;

    // ---- six arms
    public static final int ARMS = 6, ARM_LINKS = 18;
    public static final double ARM_ROOT = 11.5, LINK_SPACING = 3.3;
    /** As far as an arm can hit, from the middle. */
    public static final double ARM_REACH = 56.0;

    // ---- the pit, by what she is doing: how far open, how hard it pulls
    public static final float PIT_ASLEEP = 0.44F, PIT_AWAKE = 0.75F, PIT_RAGE = 0.88F, PIT_SWALLOW = 1F;
    public static final float PULL_ASLEEP = 0.35F, PULL_AWAKE = 0.8F, PULL_SWALLOW = 1.7F;
    /** A swimmer or a ship this near the middle wakes her. */
    public static final double WAKE_RADIUS = 40.0;

    // ---- what hits her counts by where it lands
    public static final float ARM_MULT = 0.5F, GULLET_MULT = 1.4F;
    /** While she lies at the surface with her pit shut: the time to strike. */
    public static final float SPENT_MULT = 1.6F;

    // ---- attacks (timing and damage are in data/projectzero/enemy_attacks/charybdis/)
    public static final double SLAM_LIFT = 20.0, SLAM_RADIUS = 3.2, SLAM_SPLASH = 5.5;
    /** Ticks an arm takes to come down, and the ticks between blows of her rage. */
    public static final int SLAM_FALL = 6, STORM_STEP = 16;
    public static final double SWEEP_HALF = 1.15, SWEEP_RADIUS = 2.6;
    public static final int STONE_STEP = 9, STONE_FLIGHT = 46;
    public static final double STONE_GRAVITY = 0.07, STONE_RADIUS = 3.6;
    public static final int BITE_STEP = 12;
    public static final double SPEW_RADIUS = 15.0, SPEW_HEIGHT = 46.0;
    /** Ticks the ring of water she sends out can still throw a ship. */
    public static final int SPEW_RUN = 40;

    // ---- what her blows do to ships
    public static final float SHIP_SLAM = 30F, SHIP_SWEEP = 20F, SHIP_STONE = 18F, SHIP_BITE = 14F, SHIP_WAVE = 12F;

    /** Girth of arm link {@code i} (1 = thickest). */
    public static float girth(int i) {
        float t = i / (float) (ARM_LINKS - 1);
        return 1.0F - 0.62F * (float) Math.pow(t, 0.9);
    }

    /** Distance from the root of every link's middle, plus one last entry where the club begins. */
    public static double[] linkDistances() {
        double[] d = new double[ARM_LINKS + 1];
        double at = 0;
        for (int i = 0; i < ARM_LINKS; i++) {
            double half = LINK_SPACING * stretch(i) * 0.5;
            d[i] = at + half;
            at += half * 2;
        }
        d[ARM_LINKS] = at;
        return d;
    }

    /** Length scale of link {@code i}: thin links shorten less than they narrow. */
    public static float stretch(int i) { return 0.55F + 0.45F * girth(i); }
}
