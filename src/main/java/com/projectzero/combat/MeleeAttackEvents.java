package com.projectzero.combat;

import com.projectzero.ProjectZero;
import com.projectzero.combat.hit.HitstopService;
import com.projectzero.combat.moves.MoveRunner;
import com.projectzero.combat.moves.MoveSetLoader;
import com.projectzero.network.MeleeAttackPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncMoveSetsPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server-side Forge hooks for Souls melee combat: cancels vanilla melee hits, registers the
 * {@link MoveSetLoader} reload listener, syncs movesets, and ticks {@link MoveRunner} &amp; {@link HitstopService}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MeleeAttackEvents {
    private MeleeAttackEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttackEntity(AttackEntityEvent event) {
        MeleeAttackPacket.cancelImmediateHit(event);
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(MoveSetLoader.INSTANCE);
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        SyncMoveSetsPacket pkt = SyncMoveSetsPacket.fromServer();
        if (event.getPlayer() != null) {
            ModNetwork.sendToPlayer(event.getPlayer(), pkt);
        } else {
            for (ServerPlayer player : event.getPlayerList().getPlayers()) {
                ModNetwork.sendToPlayer(player, pkt);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player instanceof ServerPlayer player) {
            MoveRunner.tickPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel level) {
            HitstopService.tickServerLevel(level);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            HitstopService.remove(event.getEntity().getUUID());
            if (event.getEntity() instanceof ServerPlayer player) {
                MoveRunner.forceCancel(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        MoveRunner.clear(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        MoveRunner.clear(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        MoveRunner.clearAll();
    }
}
