package com.projectzero.mobs.rainmane;

/**
 * Numbers for Rainmane, the Sky River (DESIGN-DOCUMENT §26g, §17d). Base values before {@code MobScaling}.
 */
public final class RainmaneRules {
    private RainmaneRules() {}

    public static final double BASE_HEALTH = 680.0;
    public static final double BASE_ATTACK_DAMAGE = 14.0;
    public static final double ARMOR = 11.0;
    public static final double FOLLOW_RANGE = 96.0;
    public static final double ARENA_RADIUS = 100.0;
    public static final float PHASE_TWO_HEALTH_RATIO = 0.5F;
    public static final int STORM_TICKS = 80;
    public static final int PHASE_TWO_WINDUP_REDUCTION = 5;
    public static final int DEATH_TICKS = 110;

    // ---- body: a head about 6 blocks long, 40 links and a flame plume, about 64 blocks in all
    /** Blocks per model pixel (tools/mobs/rainmane.py). */
    public static final float PX = 0.1375F;
    public static final int LINKS = 40;
    /** Gap between links at full girth; thinner links sit a little closer. */
    public static final double LINK_SPACING = 1.46;
    /** The first link sits this far behind the head's centre. */
    public static final double NECK_GAP = 1.15;
    public static final float HEAD_SIZE = 3.4F;
    public static final float HEAD_HEIGHT = 3.0F;
    public static final float LINK_HITBOX = 2.9F;
    public static final float HEAD_MULT = 1.25F;
    public static final float STAGGER_HEAD_MULT = 1.6F;
    /** Links that carry the front and hind pair of clawed legs. */
    public static final int FRONT_LEGS = 7;
    public static final int HIND_LEGS = 23;
    /** From the mouth to the head's centre, and from the body's middle down to the claws. */
    public static final double MOUTH_FORWARD = 3.6;
    public static final double CLAW_DROP = 4.6;
    public static final double CLAW_SIDE = 2.2;

    // ---- flight
    public static final double PATROL_RADIUS = 30.0;
    public static final double PATROL_HEIGHT = 20.0;
    public static final double PATROL_SPEED = 0.42;
    public static final double CIRCLE_RADIUS = 17.0;
    public static final double CIRCLE_HEIGHT = 8.0;
    public static final double CIRCLE_SPEED = 0.62;
    /** Lowest the head's centre goes over the ground. */
    public static final double GROUND_CLEARANCE = 1.7;
    /** After a move it glides this low and slow, with its head in sword reach: the punish window. */
    public static final double REST_HEIGHT = 2.1;
    public static final double REST_SPEED = 0.16;

    // ---- attacks (timing and damage are in data/projectzero/enemy_attacks/rainmane/)
    public static final double DIVE_SPEED = 1.65;
    public static final double BITE_RADIUS = 2.5;
    public static final double RAKE_SPEED = 1.35;
    public static final double RAKE_HEIGHT = 4.9;
    public static final double RAKE_RADIUS = 2.4;
    /** How near the head must be for the arched body to bring its tail down on the target. */
    public static final double LASH_REACH = 28.0;
    /** The last link that stays on the flown path in a lash; everything behind it arches over. */
    public static final int LASH_ANCHOR = 11;
    public static final double LASH_LIFT = 11.0;
    public static final double LASH_RADIUS = 2.6;
    public static final double BREATH_RADIUS = 1.7;
    public static final double BREATH_BEFORE = 8.0;
    public static final double BREATH_PAST = 9.0;
    public static final double COIL_RADIUS = 9.5;
    public static final double COIL_TIGHT = 4.4;
    public static final double COIL_SPEED = 1.2;
    public static final double COIL_TOUCH = 2.0;
    /** Ticks into the coil's strike when the ring starts to close, and when it bursts upward. */
    public static final int COIL_CLOSE_TICK = 54;
    public static final int COIL_BURST_TICK = 82;
    public static final double COIL_BURST_RADIUS = 6.0;
    public static final int RAIN_FALL_TICKS = 18;
    public static final double RAIN_RADIUS = 2.3;

    /** Girth of link {@code i} (1 = thickest): a strong neck, full to the hind legs, then a long taper. */
    public static float girth(int i) {
        float t = i / (float) (LINKS - 1);
        if (t < 0.18F) {
            float u = t / 0.18F;
            return 0.74F + 0.26F * u * u * (3F - 2F * u);
        }
        if (t < 0.5F) return 1.0F;
        float u = (t - 0.5F) / 0.5F;
        return 1.0F - 0.62F * (float) Math.pow(u, 1.3);
    }

    /** Length scale of link {@code i}: thin links shorten less than they narrow. */
    public static float stretch(int i) {
        return 0.45F + 0.55F * girth(i);
    }

    /** Distance behind the head of every link, plus one last entry for the tail plume. */
    public static double[] linkDistances() {
        double[] d = new double[LINKS + 1];
        double at = NECK_GAP;
        for (int i = 0; i < LINKS; i++) {
            d[i] = at;
            at += LINK_SPACING * (stretch(i) + stretch(Math.min(LINKS - 1, i + 1))) * 0.5;
        }
        d[LINKS] = at;
        return d;
    }
}
