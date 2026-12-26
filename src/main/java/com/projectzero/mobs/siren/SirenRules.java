package com.projectzero.mobs.siren;

/** Numbers for the sirens of the sea stacks (DESIGN-DOCUMENT §36p). Base values before {@code MobScaling}, rank C. */
public final class SirenRules {
    private SirenRules() {}

    /** About five good hits for a hunter of their own rank; they come three at a time. */
    public static final double HEALTH = 52.0, DAMAGE = 7.0, ARMOR = 2.0, FLY_SPEED = 0.6;
    public static final int SISTERS = 3;

    // ---- the song
    /** How far the song carries, and how near you must come before they leave the rock to tear at you. A longship aground on the
     *  rocks still has its helmsman some twenty blocks out. */
    public static final double SONG_RANGE = 88.0, HUNT_RANGE = 31.0, HUNT_LEASH = 60.0;
    /** Ticks between two reckonings of the song, and how much a full voice adds to its hold in one of them. */
    public static final int SONG_STEP = 10;
    public static final float HOLD_GAIN = 0.022F, HOLD_LOSS = 0.06F;
    /** Sense at which the song has half its hold on you. */
    public static final double SENSE_HALF = 45.0;
    /** A blow wakes you: no song takes hold for this many ticks. */
    public static final int WAKE_TICKS = 80;
    /** The call has this many strengths; the last one is a full hold. */
    public static final int STRENGTHS = 10;
    /** From this hold on the sail goes up by itself and will not come down. */
    public static final float SAIL_HOLD = 0.45F;
    /** Of the helmsman's own rudder this much always stays, so a hard-held wheel can still win far out. */
    public static final float LEFT_TO_YOU = 0.18F;

    /** Beeswax in the ears: five minutes without song. */
    public static final int WAX_TICKS = 6000;

    // ---- the hunt
    public static final int COIL = 14, DIVE = 24, RECOVER = 18, SCREAM_COIL = 24, SCREAM = 10;
    public static final double DIVE_SPEED = 1.05, CIRCLE_RADIUS = 11.0, CIRCLE_HEIGHT = 7.0, SCREAM_RADIUS = 11.0;
    public static final float SCREAM_SHARE = 0.7F;
    public static final float SHIP_DIVE = 4F, SHIP_SCREAM = 3F;

    // ---- where they live
    /** One nest at most in a square of this many blocks, and in this share of the squares. */
    public static final int CELL = 512;
    public static final double CELL_SHARE = 0.7;
    public static final long RETURN_TICKS = 3 * 24000L;
}
