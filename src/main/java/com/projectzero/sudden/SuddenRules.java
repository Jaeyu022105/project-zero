package com.projectzero.sudden;

/** Numbers for Sudden Quests (DESIGN-DOCUMENT.md §51b). Meant to come up about once an hour of play in the wild. */
public final class SuddenRules {
    private SuddenRules() {}

    /** Below this level the wild leaves a new hunter alone. */
    public static final int AMBUSH_LEVEL = 8;
    /** From here on Ashen Hand cutthroats may lie in wait instead of monsters. */
    public static final int ROGUE_LEVEL = 20;
    public static final float ROGUE_CHANCE = 0.35F;
    /** Every this many seconds in the wild an ambush may come, once the rest since the last one is over. */
    public static final int AMBUSH_EVERY = 60;
    public static final float AMBUSH_CHANCE = 0.12F;
    /** Rest after a Sudden Quest of the same sort, in ticks. */
    public static final long AMBUSH_REST = 20L * 60 * 40, HOLD_REST = 20L * 60 * 15;
    /** Nothing happens this soon after coming online. */
    public static final int QUIET_SECONDS = 300;
    public static final int FOES_MIN = 3, FOES_MAX = 5;
    public static final double FOE_NEAR = 11, FOE_FAR = 15;
    /** Ambushers are given up once the hunter is this far away from all of them. */
    public static final double ESCAPED = 64;
    /** No ambush this close to a town's edge. */
    public static final double TOWN_MARGIN = 48;

    /** Chance that a gate comes with a bonus goal the first time a hunter enters it. */
    public static final float GATE_CHANCE = 0.40F;
    public static final int CULL_MIN = 8, CULL_EXTRA = 5;
    /** UNBROKEN fails below this share of full health. */
    public static final float UNBROKEN_SHARE = 1F / 3;
    public static final int HOLD_KILLS = 8;
    public static final double HOLD_RANGE = 72;

    /** Share of the next level's XP, and Marks by rank: 40, 160, 360, 640, 1000, 1440. */
    public static final double XP_SHARE = 0.08;
    public static long marks(int rank) { return 40L * (rank + 1) * (rank + 1); }

    /** What comes on top: a Kind Casket, else a Grim Casket, else a Rift Key. Together under half the time. */
    public static final float KIND_CHANCE = 0.25F, GRIM_CHANCE = 0.07F, KEY_CHANCE = 0.12F;
}
