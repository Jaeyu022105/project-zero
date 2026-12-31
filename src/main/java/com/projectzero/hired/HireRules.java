package com.projectzero.hired;

import com.projectzero.gates.GateRank;

/** Numbers for hired hunters (DESIGN-DOCUMENT.md §51d). They help; the one who pays still wins the fight. */
public final class HireRules {
    private HireRules() {}

    /** What one hunter of a rank asks, E to S, in Marks. */
    private static final long[] FEE = {60, 150, 380, 950, 2400, 6000};
    /** Four together ask a little less each. */
    public static final double TEAM_SHARE = 0.9;
    /** A contract ends with one gate cleared, or after two Minecraft days. */
    public static final int CONTRACT_TICKS = 48_000;
    /** Never the first team a hunter hires, and never at E rank, but after that one team in eight belongs to the Ashen Hand. */
    public static final float TRAITOR_CHANCE = 0.125F;
    public static final GateRank TRAITOR_RANK = GateRank.D;
    /** Seconds between the boss's fall and the knives coming out. */
    public static final int TURN_SECONDS = 4;
    /** Honest teams mine the boss's cave for this long and hand over what they find. */
    public static final int WORK_SECONDS = 36, FIND_EVERY = 12;

    public static final double FOLLOW_START = 5, FOLLOW_TELEPORT = 34, SEEK = 16;
    /** Share of a kill's XP the employer gets when a hired hunter lands the last blow. */
    public static final double KILL_SHARE = 0.5;
    /** Bosses take less from them. */
    public static final double BOSS_DAMAGE = 0.5;
    public static final int TAUNT_EVERY = 110, HEAL_EVERY = 150;
    public static final double TAUNT_RANGE = 8;
    public static final float HEAL_BELOW = 0.75F, HEAL_SHARE = 0.18F;

    public static long fee(GateRank rank, int heads) { return Math.round(FEE[rank.ordinal()] * heads * (heads >= 4 ? TEAM_SHARE : 1)); }
    public static int shards(GateRank rank) { return 2 + rank.ordinal(); }
}
