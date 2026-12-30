package com.projectzero.association.hall;

import com.projectzero.ProjectZero;
import com.projectzero.association.QuestService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Once-a-second upkeep of drills, marks and contracts, and what has to survive a death. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HallEvents {
    private HallEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player) || (player.tickCount + player.getId()) % 20 != 0) return;
        HunterDrills.tick(player);
        HunterMark.tick(player);
        QuestService.tick(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HunterDrills.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        HunterMark.copy(event.getOriginal(), event.getEntity());
        HunterDrills.copy(event.getOriginal(), event.getEntity());
        MasterContracts.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HunterDrills.clear();
    }
}
