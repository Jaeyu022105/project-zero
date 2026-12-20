package com.projectzero.mobs.vowless;

/**
 * Numbers for the Vowless Knights (C-rank haunted armor, Phase 2 roster round 2, DESIGN-DOCUMENT.md §22f):
 * empty plate held together by a cold blue flame where the face should be.
 */
public final class VowlessRules {
    private VowlessRules() {}

    public static final float KNIGHT_WIDTH = 0.75F;
    public static final float KNIGHT_HEIGHT = 2.1F;

    public static final double SWORN_HEALTH = 44.0;
    public static final double SWORN_ATTACK = 8.0;
    public static final double SWORN_ARMOR = 10.0;
    public static final double SWORN_SPEED = 0.26;
    /** The Sworn's shield: frontal hits outside its own swings land at this fraction (Blunt ignores it). */
    public static final float SWORN_SHIELD_MULT = 0.5F;

    public static final double LANCER_HEALTH = 40.0;
    public static final double LANCER_ATTACK = 7.0;
    public static final double LANCER_ARMOR = 9.0;
    public static final double LANCER_SPEED = 0.27;
    public static final double LANCER_CHARGE_SPEED = 0.55;
    public static final int LANCER_CHARGE_TICKS = 22;
    public static final float LANCER_CHARGE_DAMAGE_MULT = 1.5F;

    public static final double BANNERET_HEALTH = 52.0;
    public static final double BANNERET_ATTACK = 7.0;
    public static final double BANNERET_ARMOR = 10.0;
    public static final double BANNERET_SPEED = 0.25;
    /** Knights within this radius of a fighting Banneret get Resistance I and Strength I. */
    public static final double BANNER_RADIUS = 10.0;
    public static final int BANNER_REFRESH_TICKS = 40;

    /**
     * The flame: a pool on top of health. Sun and Blunt damage burn it at {@link #FLAME_DRAIN_MULT}x, every
     * other hit at {@link #FLAME_OTHER_MULT}x. At zero the flame goes out and the armor falls apart.
     */
    public static final float FLAME_SHARE = 0.45F;
    public static final float FLAME_DRAIN_MULT = 1.5F;
    public static final float FLAME_OTHER_MULT = 0.15F;

    /** The salute before the first blow. */
    public static final int SALUTE_TICKS = 30;

    /** The duel line: one champion engages; the rest hold a line this far from the hunter. */
    public static final double LINE_DISTANCE = 7.0;
    public static final double LINE_SPACING = 2.2;
    public static final double DUEL_SEARCH_RADIUS = 24.0;
    /** A knight struck by the hunter it is waiting on joins the fight for this long. */
    public static final int AFFRONT_TICKS = 160;
}
