package com.projectzero.mobs.jormungand;

/** Numbers for Jormungand, the World Serpent (DESIGN-DOCUMENT §36n, §17d). Base values before {@code MobScaling}. */
public final class JormungandRules {
    private JormungandRules() {}

    public static final double BASE_HEALTH = 1024.0; // the most the game lets a creature have
    public static final double BASE_ATTACK_DAMAGE = 19.0;
    public static final double ARMOR = 14.0;
    public static final double FOLLOW_RANGE = 112.0;
    public static final double ARENA_RADIUS = 130.0;
    public static final float PHASE_TWO_HEALTH_RATIO = 0.5F;
    public static final int WAKE_TICKS = 90;
    public static final int RAGE_TICKS = 90;
    public static final int PHASE_TWO_WINDUP_REDUCTION = 6;
    public static final int DEATH_TICKS = 150;

    // ---- body: a head about 15 blocks long and 54 links, about 180 blocks in all
    /** Blocks per model pixel (tools/mobs/jormungand.py). */
    public static final float PX = 0.17F;
    public static final int LINKS = 54;
    public static final double LINK_SPACING = 3.5;
    /** The first link sits this far behind the head's centre. */
    public static final double NECK_GAP = 3.6;
    public static final float HEAD_SIZE = 7.0F;
    public static final float HEAD_HEIGHT = 6.0F;
    public static final float SNOUT_HITBOX = 4.4F;
    public static final float LINK_HITBOX = 7.2F;
    public static final float HEAD_MULT = 1.3F;
    public static final float STAGGER_HEAD_MULT = 1.7F;
    /** The link that carries the breast fins. */
    public static final int FINS = 5;
    /** From the head's centre to between the fangs. */
    public static final double MOUTH_FORWARD = 9.0;

    // ---- how it bends. A body this thick can't turn on the spot: too tight and its links come apart.
    /** The tightest circle the head swims, blocks. */
    public static final double TURN_RADIUS = 9.0;
    /** The most one link turns against the one ahead of it; the neck behind the head gives a little more. */
    public static final double LINK_BEND = Math.toRadians(17), NECK_BEND = Math.toRadians(23);
    public static final int NECK_LINKS = 4;

    /** Coils closer than this at full girth push each other apart; links this near along the body don't count as another coil. */
    public static final double COIL_GAP = 7.9;
    public static final int COIL_APART = 7;
    /** Rounds of pushing a tick, and the most a link is moved by them, blocks. */
    public static final int COIL_PASSES = 4;
    public static final double COIL_PUSH = 2.6;

    // ---- asleep: a ring of islets
    public static final double RING_RADIUS = 26.0;
    public static final int RING_HUMPS = 5;
    public static final double RING_DEPTH = 4.6;
    public static final double RING_RISE = 5.6;
    /** A swimmer or a ship this near the middle of the ring wakes it. */
    public static final double WAKE_RADIUS = 21.0;
    /** With nobody left to fight, it swims this many rounds of its ring before it sleeps again. */
    public static final double SETTLE_ROUNDS = 1.3;

    // ---- swimming
    public static final double PATROL_SPEED = 0.45;
    public static final double CIRCLE_RADIUS = 33.0;
    public static final double CIRCLE_SPEED = 0.85;
    /** Blocks from one hump of the swimming body to the next, and how high it rises and dips. */
    public static final double SWIM_WAVE = 40.0;
    public static final double SWIM_RISE = 6.0;
    /** After a move it lies this near its target, its snout on the water beside them: the time to strike back. */
    public static final double REST_DISTANCE = 16.5;
    public static final double REST_SPEED = 0.16;

    // ---- attacks (timing and damage are in data/projectzero/enemy_attacks/jormungand/)
    /** Its head stops this short of the spot it strikes at; the jaws reach the rest. */
    public static final double STRIKE_SHORT = 9.0;
    public static final double STRIKE_REAR = 17.0;
    public static final double STRIKE_SPEED = 2.3;
    public static final double STRIKE_RADIUS = 4.6;
    public static final double LASH_REACH = 60.0;
    /** The last link that keeps to the swum path in a tail fall; everything behind it arches over. */
    public static final int LASH_ANCHOR = 24;
    public static final double LASH_LIFT = 24.0;
    public static final double LASH_RADIUS = 4.6;
    public static final double BREATH_RADIUS = 2.6;
    public static final double BREATH_BEFORE = 14.0;
    public static final double BREATH_PAST = 14.0;
    public static final double POOL_RADIUS = 3.6;
    public static final int POOL_TICKS = 200;
    public static final int POOL_STEP = 5;
    public static final double DIVE_DEPTH = 26.0;
    public static final double BREACH_SPEED = 2.1;
    public static final int BREACH_TURN_TICK = 13;
    public static final double BREACH_RADIUS = 6.0;
    public static final double BREACH_CRASH = 34.0;
    public static final double COIL_RADIUS = 25.0;
    public static final double COIL_TIGHT = 11.5;
    public static final double COIL_SPEED = 2.0;
    public static final double COIL_TOUCH = 4.4;
    /** Ticks into the coil's strike when the ring starts to close, and when it clenches. */
    public static final int COIL_CLOSE_TICK = 50;
    public static final int COIL_CLENCH_TICK = 92;
    public static final double COIL_CLENCH_RADIUS = 11.0;

    // ---- what its blows do to ships, and how near its head swims past one
    public static final double SHIP_BERTH = 9.5;
    public static final float SHIP_STRIKE = 30F, SHIP_TAIL = 36F, SHIP_BREACH = 30F, SHIP_CLENCH = 45F;

    /** Girth of link {@code i} (1 = thickest): the neck slimmer than the head, full in the middle, then a long taper. */
    public static float girth(int i) {
        float t = i / (float) (LINKS - 1);
        if (t < 0.2F) {
            float u = t / 0.2F;
            return 0.72F + 0.28F * u * u * (3F - 2F * u);
        }
        if (t < 0.55F) return 1.0F;
        float u = (t - 0.55F) / 0.45F;
        return 1.0F - 0.66F * (float) Math.pow(u, 1.35);
    }

    /** Length scale of link {@code i}: thin links shorten less than they narrow. */
    public static float stretch(int i) {
        return 0.5F + 0.5F * girth(i);
    }

    /** The links whose backs are overgrown; they come up as islets when it lies in its ring. */
    public static boolean isle(int i) {
        return Math.abs(i - 17) <= 2 || Math.abs(i - 29) <= 2 || Math.abs(i - 41) <= 2;
    }

    /** Distance behind the head of every link, plus one last entry for the tail. */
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

    /** Height of the sleeping ring's middle line over the sea at an angle; the head lies at angle 0, under water. */
    public static double ringHeight(double angle) {
        return -RING_DEPTH - RING_RISE * Math.cos(angle * RING_HUMPS);
    }
}
