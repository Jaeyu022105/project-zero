package com.projectzero.myth;

import com.projectzero.ProjectZero;
import com.projectzero.npc.schedule.ScheduledNpc;
import com.projectzero.standing.StandingBand;
import com.projectzero.standing.StandingRules;
import com.projectzero.standing.StandingService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Shared standing gate for mythic wonders that approach peaceful hunters (§33e). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MythStanding {
    private MythStanding() {}

    public static final String DATA_KEY = ProjectZero.MOD_ID + ":myth_standing";
    public static final String LAST_NPC_KILL_KEY = "last_npc_kill_time";
    public static final String LAST_LOREHORN_VISIT_KEY = "last_lorehorn_visit_time";
    public static final String[] FACTIONS = {
            StandingService.FACTION_HANGING_MIST,
            StandingService.FACTION_ASSOCIATION,
            StandingService.FACTION_FRONTIER_TOWNS,
            StandingService.FACTION_ELVES,
            StandingService.FACTION_DWARVES
    };

    public record Check(boolean good, String reason) {}

    /** Checks the saved NPC-kill cooldown and every known faction on the server. */
    public static Check check(ServerPlayer player) {
        long lastKill = player.getPersistentData().getCompound(DATA_KEY).getLong(LAST_NPC_KILL_KEY);
        long now = player.level().getGameTime();
        long cooldown = MythRules.GOOD_STANDING_NPC_KILL_COOLDOWN_TICKS;
        if (lastKill > 0 && now - lastKill < cooldown) {
            long remaining = cooldown - Math.max(0L, now - lastKill);
            return new Check(false, "recent_npc_kill:" + remaining);
        }
        for (String faction : FACTIONS) {
            if (StandingService.band(player, faction) == StandingBand.HOSTILE) {
                return new Check(false, "hostile_faction:" + faction);
            }
        }
        return new Check(true, "clear");
    }

    /** True if no NPC was killed in the last three in-game days and no faction is hostile. */
    public static boolean isGood(ServerPlayer player) {
        return check(player).good();
    }

    /** Drops the player one full {@link StandingBand} with every known faction (Lumenhoof curse penalty). */
    public static void dropAllFactionsOneBand(ServerPlayer player) {
        StandingBand[] bands = StandingBand.values();
        for (String faction : FACTIONS) {
            StandingBand current = StandingService.band(player, faction);
            int targetValue = current.ordinal() > 0
                    ? bands[current.ordinal() - 1].maxInclusive
                    : StandingRules.MIN_STANDING;
            StandingService.setStanding(player, faction, targetValue);
        }
    }

    /** Copies myth standing and wonder visit timestamps across respawn/clone. */
    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
    }

    public static long lastLorehornVisit(Player player) {
        return player.getPersistentData().getCompound(DATA_KEY).getLong(LAST_LOREHORN_VISIT_KEY);
    }

    public static void markLorehornVisit(ServerPlayer player, long gameTime) {
        var root = player.getPersistentData().getCompound(DATA_KEY);
        root.putLong(LAST_LOREHORN_VISIT_KEY, gameTime);
        player.getPersistentData().put(DATA_KEY, root);
    }

    @SubscribeEvent
    public static void onNpcDeath(LivingDeathEvent event) {
        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof ServerPlayer player) || !(event.getEntity() instanceof ScheduledNpc)) return;
        var root = player.getPersistentData().getCompound(DATA_KEY);
        root.putLong(LAST_NPC_KILL_KEY, player.level().getGameTime());
        player.getPersistentData().put(DATA_KEY, root);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        MythCommands.register(event.getDispatcher());
    }
}
