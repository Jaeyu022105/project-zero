package com.projectzero.worldgen.town;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server Forge event hooks for Frontier Town placement, shed spawning, respawn fallback, and map sync. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TownEvents {
    private TownEvents() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ServerLevel overworld = event.getServer().overworld();
        if (overworld != null) {
            TownService.ensureSpawnTown(overworld);
            // Dev check: PZ_BUILDING_AUDIT=1 gradlew runServer builds every house type, writes the report, stops.
            if (System.getenv("PZ_BUILDING_AUDIT") != null) {
                TownCommands.runAudit(overworld, overworld.getSharedSpawnPos());
                event.getServer().halt(false);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel sLevel) {
            com.projectzero.worldgen.civ.SettlementTreeCleanup.tick(sLevel);
            if (sLevel.getGameTime() % 20 == 0) {
                TownService.tickPendingWorldgenTowns(sLevel);
            }
        }
    }

    /** New chunks inside a worldgen town get the trees that grew into it removed (see SettlementTreeCleanup). */
    @SubscribeEvent
    public static void onChunkLoad(net.minecraftforge.event.level.ChunkEvent.Load event) {
        if (event.isNewChunk() && event.getLevel() instanceof ServerLevel sLevel) {
            com.projectzero.worldgen.civ.SettlementTreeCleanup.onNewChunk(sLevel, event.getChunk());
        }
    }

    /** Runs at HIGH priority so first-join shed placement happens before Act I notices fire. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        TownKnowledge.migrate(player);
        TownService.handleFirstJoinShedStart(player);
        TownService.syncToPlayer(player);
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TownService.syncToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TownService.handleRespawnFallback(player);
            TownService.syncToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player instanceof ServerPlayer player && (player.tickCount + player.getId()) % 40 == 0) TownKnowledge.tick(player);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        TownKnowledge.copy(event.getOriginal(), event.getEntity());
        if (event.getOriginal().getPersistentData().getBoolean(TownService.TAG_FRONTIER_STARTED)) {
            event.getEntity().getPersistentData().putBoolean(TownService.TAG_FRONTIER_STARTED, true);
        }
    }

    @SubscribeEvent
    public static void onAddReloadListeners(net.minecraftforge.event.AddReloadListenerEvent event) {
        event.addListener(com.projectzero.worldgen.civ.CivilizationTierRegistry.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        TownCommands.register(event.getDispatcher());
        com.projectzero.worldgen.TerrainScaleCommands.register(event.getDispatcher());
    }
}
