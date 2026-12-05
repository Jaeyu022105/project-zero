package com.projectzero.sect;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Minimal extensible contract for Hanging Mist Sect trials so future trials (stolen relics,
 * water across the bridge, Houzhan the Ape King) slot in cleanly.
 */
public interface SectTrial {
    String id();

    SectRank requiredRank();

    @Nullable SectRank rewardRank();

    void onTick(ServerPlayer player, SectTrialService.TrialSession session);

    default void onCancel(ServerPlayer player, SectTrialService.TrialSession session, boolean logout) {}
}
