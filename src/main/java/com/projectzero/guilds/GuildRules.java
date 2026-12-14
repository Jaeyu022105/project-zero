package com.projectzero.guilds;

import com.projectzero.association.HunterRank;
import com.projectzero.gates.GateRank;
import com.projectzero.standing.StandingBand;

/**
 * Tuning knobs for player and NPC guilds (DESIGN-DOCUMENT.md §23d).
 */
public final class GuildRules {
    private GuildRules() {}

    /**
     * Marks required to found a new guild at the Hunter's Association receptionist.
     * Placeholder awaiting the owner's final number (DESIGN-DOCUMENT.md §23d).
     */
    public static final long FOUNDING_FEE = 2000L;

    /** Minimum hunter rank required to found a guild. */
    public static final HunterRank MIN_FOUNDING_RANK = HunterRank.C;

    /** Minimum Association standing band required to found a guild. */
    public static final StandingBand MIN_FOUNDING_STANDING = StandingBand.FRIENDLY;

    /** Marks cost for a Guild Hall Charter at the receptionist (placeholder). */
    public static final long CHARTER_FEE = 500L;

    /** Marks cost for an additional Guild Chest at the receptionist (placeholder). */
    public static final long GUILD_CHEST_FEE = 100L;

    public static final int NAME_MIN_LEN = 3;
    public static final int NAME_MAX_LEN = 24;
    public static final int TAG_MIN_LEN = 2;
    public static final int TAG_MAX_LEN = 4;

    public static final int MAX_LEVEL = 10;
    public static final int BASE_CHEST_ROWS = 3;
    public static final int MAX_CHEST_ROWS = 6;

    /** Gate claim duration: 2 in-game days (48,000 ticks). */
    public static final long GATE_CLAIM_DURATION_TICKS = 48_000L;

    /** Search radius in blocks when claiming a nearby gate. */
    public static final int GATE_CLAIM_SEARCH_RADIUS = 24;

    /** Pending invite expiration (2 minutes). */
    public static final long INVITE_TIMEOUT_TICKS = 20L * 120L;

    /** Pending guild application expiration (3 in-game days = 72,000 ticks, §26b). */
    public static final long APPLICATION_EXPIRE_TICKS = 3L * 24_000L;

    /** Delay before an NPC guild master answers a player's application (1 in-game hour = 1,000 ticks, §26b). */
    public static final long NPC_APPLICATION_REPLY_TICKS = 1_000L;

    /** Cooldown after leaving a guild before joining another (1 in-game day = 24,000 ticks, §26b). */
    public static final long LEAVE_COOLDOWN_TICKS = 24_000L;

    /** Max length of a guild motto shown in the directory (§26b). */
    public static final int MOTTO_MAX_LEN = 60;

    /** Personal guild XP thresholds to rise inside an NPC guild: Recruit -> Member -> Officer (§26b). */
    public static final long NPC_RANK_MEMBER_XP = 300L;
    public static final long NPC_RANK_OFFICER_XP = 1_200L;

    /** Guild XP awarded when a member clears a floor boss (e.g. Thornkeep). */
    public static final long FLOOR_BOSS_XP = 350L;

    /** Guild XP awarded when a member turns in an Association bounty. */
    public static final long BOUNTY_XP = 90L;

    /** Cumulative guild XP required to reach {@code level} (level 1 = 0). */
    public static long xpForLevel(int level) {
        if (level <= 1) return 0L;
        int clamped = Math.min(level, MAX_LEVEL);
        long prev = clamped - 1L;
        return 500L * prev * prev;
    }

    /** Guild XP earned when members clear a gate of {@code rank}. */
    public static long gateClearXp(GateRank rank) {
        return switch (rank) {
            case E -> 40L;
            case D -> 80L;
            case C -> 160L;
            case B -> 300L;
            case A -> 550L;
            case S -> 1000L;
        };
    }

    public static int levelForXp(long xp) {
        int lv = 1;
        for (int next = 2; next <= MAX_LEVEL; next++) {
            if (xp >= xpForLevel(next)) {
                lv = next;
            } else {
                break;
            }
        }
        return lv;
    }
}
