package com.projectzero.gates.keyed;

import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateSize;
import net.minecraft.util.RandomSource;

/** Numbers for gates opened with a Rift Key (DESIGN-DOCUMENT.md §51a). */
public final class KeyRules {
    private KeyRules() {}

    /** How long the rift waits with nobody inside before it shuts: one Minecraft day. */
    public static final int OPEN_TICKS = 24_000;
    /** Whoever stands this close when the key turns is let in as well. */
    public static final double GUEST_RANGE = 8.0;
    /** The rift stands this far in front of the player. */
    public static final int DISTANCE = 5;
    /** A key may be this many ranks above the hunter who turns it. */
    public static final int RANKS_ABOVE = 1;
    /** Chance that the boss of an ordinary gate drops the key of its rank. Never from a key's own gate, or keys would pay for themselves. */
    public static final float BOSS_DROP = 0.10F;

    /** Mostly small, so a key is a quick fight; the higher the rank the larger the place may be. */
    public static GateSize size(GateRank rank, RandomSource random) {
        return random.nextInt(100) < 25 + rank.ordinal() * 8 ? GateSize.MEDIUM : GateSize.SMALL;
    }
}
