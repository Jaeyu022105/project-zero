package com.projectzero.gates;

import com.projectzero.ProjectZero;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-side Forge event hooks for Sealed Zones: ticking, teleport blocking, death release, sync, and commands. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SealedZoneEvents {
    private SealedZoneEvents() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel level) {
            SealedZoneService.tickServerLevel(level);
        }
    }

    @SubscribeEvent
    public static void onEnderPearl(EntityTeleportEvent.EnderPearl event) {
        ServerPlayer player = event.getPlayer();
        if (player == null || player.level().isClientSide()) return;
        SealedZoneSavedData.SealedZone zone = SealedZoneService.trappedZoneOf(player);
        if (zone != null && !SealedZoneRules.isInsideDome(zone.center, zone.radius, event.getTargetX(), event.getTargetY(), event.getTargetZ())) {
            event.setCanceled(true);
            SystemNotices.system(player, NoticeType.WARNING, Component.literal("SEALED ZONE"),
                    Component.literal("Ender Pearls cannot breach a Sealed Zone dome.").withStyle(ChatFormatting.WHITE), null);
        }
    }

    @SubscribeEvent
    public static void onChorusFruit(EntityTeleportEvent.ChorusFruit event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        SealedZoneSavedData.SealedZone zone = SealedZoneService.trappedZoneOf(player);
        if (zone != null && !SealedZoneRules.isInsideDome(zone.center, zone.radius, event.getTargetX(), event.getTargetY(), event.getTargetZ())) {
            event.setCanceled(true);
            SystemNotices.system(player, NoticeType.WARNING, Component.literal("SEALED ZONE"),
                    Component.literal("Chorus Fruit cannot breach a Sealed Zone dome.").withStyle(ChatFormatting.WHITE), null);
        }
    }

    @SubscribeEvent
    public static void onTravelToDimension(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        if (entity instanceof ServerPlayer player && SealedZoneService.isTrappedInSealedZone(player)) {
            event.setCanceled(true);
            SealedZoneService.notifyDimensionBlocked(player);
            return;
        }
        for (Entity passenger : entity.getIndirectPassengers()) {
            if (passenger instanceof ServerPlayer rider && SealedZoneService.isTrappedInSealedZone(rider)) {
                event.setCanceled(true);
                SealedZoneService.notifyDimensionBlocked(rider);
                return;
            }
        }
    }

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
