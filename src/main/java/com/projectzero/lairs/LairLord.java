package com.projectzero.lairs;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/**
 * Optional contract implemented by biome lords and mythical beasts spawned by a
 * {@link LairHeartBlockEntity} for custom phase resets and first-kill trophy drops.
 */
public interface LairLord {
    /** Resets lord-specific state (phases, summons, channels) when the arena wipes or empties. */
    default void resetLairFight(BlockPos heartPos) {}

    /** Grants this lord's unique first-kill trophy to {@code player}. */
    default void grantFirstKillTrophy(ServerPlayer player) {}
}
