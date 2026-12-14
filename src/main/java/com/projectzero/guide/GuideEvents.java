package com.projectzero.guide;

import com.projectzero.ProjectZero;
import com.projectzero.story.StoryService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Forge event wiring for The Hunter's Road guide book (DESIGN-DOCUMENT.md §27).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GuideEvents {
    private GuideEvents() {}

    private static final int CHECK_INTERVAL_TICKS = 40;
    private static final Map<UUID, Boolean> LAST_STORY_ENABLED = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(GuideRegistry.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        GuideCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_STORY_ENABLED.put(player.getUUID(), StoryService.isEnabled(player));
            GuideService.onLogin(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        LAST_STORY_ENABLED.remove(id);
        GuideService.onLogout(id);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        PlayerGuide.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            GuideService.sync(player, false);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            GuideService.sync(player, false);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player)) return;
        // Staggered 40-tick periodic check per player.
        if ((player.tickCount + player.getId()) % CHECK_INTERVAL_TICKS != 0) return;

        boolean storyNow = StoryService.isEnabled(player);
        Boolean prev = LAST_STORY_ENABLED.put(player.getUUID(), storyNow);
        boolean changed = GuideService.check(player);
        if (!changed && prev != null && prev != storyNow) {
            GuideService.sync(player, false);
        }
    }
}
