package com.projectzero.gates.hidden;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateService;
import com.projectzero.gates.hidden.rules.StillWaterRoom;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Forge event hooks for physical Hidden Dungeon sections (§9). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HiddenDungeonEvents {
    private HiddenDungeonEvents() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level.isClientSide() || !(event.level instanceof ServerLevel sLevel)) return;
        if (!sLevel.dimension().equals(GateService.DUNGEON)) return;
        HiddenDungeonService.tickDungeonLevel(sLevel);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HiddenDungeonService.onPlayerDeath(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        StillWaterRoom.clearCaches();
        com.projectzero.gates.hidden.rules.LastLightRoom.clearCaches();
        com.projectzero.gates.hidden.rules.OpenHandRoom.clearCaches();
        HiddenDungeonService.setForceNext(false);
    }
}
