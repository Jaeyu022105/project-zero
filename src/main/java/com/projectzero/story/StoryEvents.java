package com.projectzero.story;

import com.projectzero.ProjectZero;
import com.projectzero.leveling.PlayerLevelUpEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Forge event wiring for the main story framework (DESIGN-DOCUMENT.md §24).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StoryEvents {
    private StoryEvents() {}

    /** Tracks last synced value of projectzero:mainStory per player so gamerule toggles sync immediately. */
    private static final Map<UUID, Boolean> LAST_ENABLED = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(StoryRegistry.INSTANCE);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_ENABLED.put(player.getUUID(), StoryService.isEnabled(player));
            StoryService.ensureActiveAct(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        LAST_ENABLED.remove(id);
        StoryVoiceQueue.clear(id);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        PlayerStory.copy(event.getOriginal(), event.getEntity());
        String bKey = com.projectzero.story.objective.CompleteBountyObjectiveHandler.PERSISTENT_BOUNTY_TAG;
        if (event.getOriginal().getPersistentData().contains(bKey)) {
            event.getEntity().getPersistentData().put(bKey, event.getOriginal().getPersistentData().getCompound(bKey).copy());
        }
        String gKey = com.projectzero.story.objective.EnterGateObjectiveHandler.PERSISTENT_GATE_TAG;
        if (event.getOriginal().getPersistentData().contains(gKey)) {
            event.getEntity().getPersistentData().put(gKey, event.getOriginal().getPersistentData().getCompound(gKey).copy());
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StoryService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StoryService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            StoryService.onKill(player, event.getEntity().getType());
        }
    }

    @SubscribeEvent
    public static void onLevelUp(PlayerLevelUpEvent event) {
        StoryService.onLevelUp(event.getPlayer(), event.getNewLevel());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % StoryRules.PASSIVE_CHECK_INTERVAL_TICKS != 0) return;

        boolean enabled = StoryService.isEnabled(player);
        Boolean prev = LAST_ENABLED.put(player.getUUID(), enabled);
        if (prev != null && prev != enabled) {
            if (enabled) {
                StoryService.ensureActiveAct(player);
            } else {
                StoryVoiceQueue.clear(player.getUUID());
                StoryService.sync(player);
            }
            return;
        }
        if (enabled) {
            StoryService.tickPassive(player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server != null) {
            StoryVoiceQueue.tick(server);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST_ENABLED.clear();
        StoryVoiceQueue.clearAll();
        com.projectzero.story.npc.MentorEntity.clearServerCaches();
    }
}
