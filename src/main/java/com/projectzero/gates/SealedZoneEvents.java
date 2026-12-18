package com.projectzero.gates;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-side Forge event hooks for Sealed Zones: ticking, death release, sync, and commands. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SealedZoneEvents {
    private SealedZoneEvents() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel level) {
            SealedZoneService.tickServerLevel(level);
        }
    }

    // Ender pearls, chorus fruit and dimension travel used to be cancelled here so the dome trapped
    // players. Jaime (2026-12-18): players must be able to leave a break, so nothing is blocked now.
    // Leaving the dome on foot drops a player from playersInside (SealedZoneService.tickServerLevel).

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.level().isClientSide()) {
            SealedZoneService.onPlayerDeath(player);
            return;
        }
        if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level
                && mob.getPersistentData().getBoolean(MobScaling.GATE_BOSS_KEY)) {
            String zoneIdStr = mob.getPersistentData().getString(SealedZoneService.SEALED_ZONE_ID_KEY);
            if (!zoneIdStr.isEmpty()) {
                ServerPlayer killer = event.getSource().getEntity() instanceof ServerPlayer sp ? sp : null;
                SealedZoneService.onZoneBossDeath(level, zoneIdStr, mob, killer);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SealedZoneService.syncPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SealedZoneService.syncPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SealedZoneService.clearServerCaches();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        SealedZoneCommands.register(event.getDispatcher());
    }
}
