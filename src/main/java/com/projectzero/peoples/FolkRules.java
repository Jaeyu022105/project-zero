package com.projectzero.peoples;

/** Numbers of the elves and dwarves (DESIGN-DOCUMENT.md §48). First guesses, for the balance pass to change. */
public final class FolkRules {
    private FolkRules() {}

    // errands
    public static final int ERRAND_STANDING = 25;
    public static final long ERRAND_PAY = 120;
    /** Errands done for a people before its Grandmaster path opens. */
    public static final int ERRANDS_FOR_PATH = 10;

    // the enchanter and the runesmith: price by standing band (friendly, honored, revered, exalted)
    public static final long[] ENCHANT_PRICE = {400, 700, 1100, 1100};
    public static final int[] ENCHANT_LEVEL = {14, 21, 28, 33};
    public static final long[] RUNE_PRICE = {500, 900, 1400, 1400};
    public static final double[] RUNE_DAMAGE = {1.0, 1.5, 2.5, 3.0}, RUNE_ARMOR = {0.5, 1.0, 1.5, 2.0};
    public static final int SONG_TICKS = 20 * 60 * 5;

    // the elven trials
    public static final int NIGHTS = 5, WISPS = 6, WISP_TICKS = 100;
    public static final double LISTEN_RADIUS = 16;
    public static final int SEED_TICKS = 20 * 240, SEED_HITS = 3, SEED_DEPTH = 40, SEED_FOE_EVERY = 240, SEED_FOES = 6;

    // the dwarven trials
    public static final int HEATS = 7, BLOWS = 12, BLOWS_NEEDED = 9, BLOW_WINDOW = 5;
    public static final double ANVIL_RADIUS = 7;
    public static final int WAVES = 3, LINE_TICKS = 20 * 300, LINE_OUT_TICKS = 60;
    public static final double LINE_RADIUS = 9;

    // both duels
    public static final int DUEL_BARS = 3, DUEL_OUTS = 2;
    public static final double DUEL_RADIUS = 14, DUEL_HP = 280, DUEL_ATTACK = 15, DUEL_ARMOR = 12;
    public static final float DUEL_YIELD = 0.15F;
    /** Circles that bloom (elves) or burst with fire (dwarves) under the challenger from the second bar on. */
    /** When the thane is on the rune ring: 07:00 to 09:00 and 15:30 to 17:00. */
    public static final long PRACTICE_UNTIL = 3000, PRACTICE_AGAIN = 9500;
    public static final int CIRCLE_EVERY = 110, CIRCLE_WARNING = 28;
    public static final double CIRCLE_RADIUS = 2.6;
    public static final float CIRCLE_DAMAGE = 9;

    // what the sixth stats give per point
    public static final double SPIRIT_MAGIC = 0.02, HEART_DAMAGE = 0.02, HEART_GUARD = 0.004, HEART_GUARD_MAX = 0.30;
    public static final int XP_SPIRIT_HIT = 2, XP_HEART_HIT = 2, XP_HEART_BLOCK = 3;
}
