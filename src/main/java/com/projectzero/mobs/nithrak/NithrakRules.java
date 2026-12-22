package com.projectzero.mobs.nithrak;

/** Numbers for Nithrak, the Root-Gnawer (DESIGN-DOCUMENT §22e, §17d). Base values before {@code MobScaling}. */
public final class NithrakRules {
    private NithrakRules() {}

    public static final double BASE_HEALTH = 720.0;
    public static final double BASE_ATTACK_DAMAGE = 15.0;
    public static final double ARMOR = 14.0;
    public static final double FOLLOW_RANGE = 64.0;
    public static final double ARENA_RADIUS = 50.0;
    /** Anyone higher above its heart than this is out on the surface and not in the fight. */
    public static final double ARENA_HEADROOM = 40;
    /** The middle of anything it aims at stays this near its spot, inside the hollow's wall. */
    public static final double ROAM_RADIUS = 34.0;
    public static final float PHASE_TWO = 0.66F, PHASE_THREE = 0.33F;
    public static final int TRANSITION_TICKS = 80;
    public static final int DEATH_TICKS = 120;

    // ---- body: a head about 9 blocks long, 24 links and a crystal mace: about 60 blocks long, 6 thick
    /** Blocks per model pixel (tools/mobs/nithrak.py). */
    public static final float PX = 0.26F;
    public static final int LINKS = 24;
    public static final double LINK_SPACING = 2.35;
    public static final double NECK_GAP = 3.1;
    public static final float HEAD_SIZE = 4.6F, HEAD_HEIGHT = 4.2F, LINK_HITBOX = 5.0F;
    /** The link that carries the digging claws. */
    public static final int CLAWS = 1;
    public static final double MOUTH_FORWARD = 5.6;
    public static final float HEAD_MULT = 1.25F, CAUGHT_HEAD_MULT = 1.7F;

    // ---- moving through the rock. Heights are the head's feet over the floor.
    /** It swims round its prey, its back breaking the floor as it goes. */
    public static final double SWIM_RADIUS = 17.0, SWIM_SPEED = 0.72, SWIM_MIDDLE = -4.5, SWIM_WAVE = 5.5;
    public static final double DEEP = -9.0;
    public static final double REST_SPEED = 0.10;

    // ---- attacks (timing and damage are in data/projectzero/enemy_attacks/nithrak/)
    public static final double BITE_RADIUS = 3.3;
    public static final double ERUPT_SPEED = 1.55, ERUPT_RADIUS = 4.2;
    public static final double LUNGE_SPEED = 1.7, LUNGE_PAST = 20.0;
    public static final double BREACH_SPEED = 1.45, BREACH_HEIGHT = 15.0, BREACH_SPAN = 19.0;
    public static final double PLUNGE_RADIUS = 8.0;
    public static final double CRUSH_LENGTH = 15.0, CRUSH_WIDTH = 3.4;
    public static final double SHARD_RADIUS = 2.0;
    public static final int SHARD_FLIGHT = 16;
    public static final int ROCK_FALL_TICKS = 40;
    public static final double ROCK_RADIUS = 2.4;
    /** One eruption of the chain. */
    public static final int CHAIN_TICKS = 30, CHAIN_LOCK = 11;
    /** How long its tusks stay buried in a great root, and the poise that costs. */
    public static final int CAUGHT_TICKS = 110;
    public static final double CAUGHT_POISE = 0.6;

    /** Girth of link {@code i} (1 = thickest). */
    public static float girth(int i) {
        float t = i / (float) (LINKS - 1);
        if (t < 0.12F) return 0.90F + t / 0.12F * 0.10F;
        if (t < 0.45F) return 1.0F;
        return 1.0F - 0.55F * (float) Math.pow((t - 0.45F) / 0.55F, 1.3);
    }

    public static float stretch(int i) {
        return 0.45F + 0.55F * girth(i);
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
}
