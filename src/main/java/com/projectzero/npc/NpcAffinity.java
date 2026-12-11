package com.projectzero.npc;

import com.projectzero.standing.StandingService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Backward-compatible facade over {@link StandingService} (DESIGN-DOCUMENT.md §21b, §22i).
 * Keeps existing Hanging Mist Sect callers and old {@code projectzero:npc_affinity} saves working seamlessly.
 */
public final class NpcAffinity {
    private NpcAffinity() {}

    public static final String DATA_KEY = StandingService.DATA_KEY;
    public static final String FACTION_HANGING_MIST = StandingService.FACTION_HANGING_MIST;

    public static int standing(Player player, String faction) {
        return StandingService.standing(player, faction);
    }

    public static void addStanding(ServerPlayer player, String faction, int delta) {
        StandingService.addStanding(player, faction, delta);
    }

    public static boolean isColdShouldered(Player player, String faction) {
        return StandingService.isColdShouldered(player, faction);
    }

    public static void onHostileAttempt(ServerPlayer player, String faction) {
        StandingService.onHostileAttempt(player, faction);
    }

    public static void reset(ServerPlayer player, String faction) {
        StandingService.reset(player, faction);
    }

    public static void copy(Player from, Player to) {
        StandingService.copy(from, to);
    }
}
