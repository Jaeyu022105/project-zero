package com.projectzero.npc.anim;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncNpcMomentsPacket;
import com.projectzero.npc.moments.NpcMomentRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;

/**
 * Forge event bus hooks for the shared NPC animation &amp; Life Moments system:
 * JSON reload listener, client moment sync, hurt-flinch trigger, cache cleanup, and debug commands.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NpcAnimEvents {
    private NpcAnimEvents() {}

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(NpcMomentRegistry.INSTANCE);
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        SyncNpcMomentsPacket pkt = new SyncNpcMomentsPacket(new ArrayList<>(NpcMomentRegistry.all()));
        if (event.getPlayer() != null) {
            ModNetwork.sendToPlayer(event.getPlayer(), pkt);
        } else {
            for (ServerPlayer sp : event.getPlayerList().getPlayers()) {
                ModNetwork.sendToPlayer(sp, pkt);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ModNetwork.sendToPlayer(sp, new SyncNpcMomentsPacket(new ArrayList<>(NpcMomentRegistry.all())));
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (event.getEntity() instanceof PathfinderMob mob && mob instanceof AnimatedNpc) {
            NpcAnimController.onNpcHurt(mob);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        NpcAnimCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        NpcAnimController.clearServerCaches();
    }
}
