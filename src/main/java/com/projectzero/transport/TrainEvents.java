package com.projectzero.transport;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server Forge event hooks for Project Zero trains (DESIGN-DOCUMENT.md §16f). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TrainEvents {
    private TrainEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        TrainCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel sLevel) {
            TrainService.serverTick(sLevel);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;

        if (event.getLevel().getBlockState(event.getPos()).is(net.minecraft.world.level.block.Blocks.BELL)) {
            HaltService.onBell(sp, event.getPos());        // and it rings
            return;
        }
        if (TrainService.onInteractGateBlock(sp, event.getPos())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }
        if (TrainService.onInteractTicketMachine(sp, event.getPos())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }
        if (TrainService.trySitInCarriage(sp, event.getPos()) || JourneyWorld.trySit(sp, event.getPos())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    /** The moving train is scenery: nothing aboard can be broken. */
    @SubscribeEvent
    public static void onBreak(net.minecraftforge.event.level.BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof net.minecraft.world.level.Level lvl && JourneyWorld.isJourney(lvl)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof net.minecraft.world.level.Level lvl && JourneyWorld.isJourney(lvl)) {
            event.setCanceled(true);
        }
    }

    /** Riders of a moving train pass through the tunnel walls with it: no suffocation on the way in or out. */
    @SubscribeEvent
    public static void onRiderInWall(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getEntity().getVehicle() instanceof WalkableTrain
                && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) {
            event.setCanceled(true);
        }
    }

    /** Shift on a moving train does not get you off it: it gets you up from your seat, to walk about in it. */
    @SubscribeEvent
    public static void onGetOff(net.minecraftforge.event.entity.EntityMountEvent event) {
        if (!event.isDismounting() || !(event.getEntityMounting() instanceof ServerPlayer sp)) return;
        if (!(event.getEntityBeingMounted() instanceof WalkableTrain train)) return;
        if (!train.holdsRiders() || !sp.isAlive() || !sp.isShiftKeyDown()) return;
        event.setCanceled(true);
        if (train.riders().sneak(train, sp)) train.syncPlaces();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            JourneyWorld.onLogin(sp);
            TrainService.onPlayerLogin(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            TrainService.onPlayerLogout(sp);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        // passengers under way are put down where they are going when they come back (TrainService.onPlayerLogin)
        for (ServerPlayer sp : event.getServer().getPlayerList().getPlayers()) TrainService.onPlayerLogout(sp);
        StationTraffic.shutDownAll();
        TrainService.clearServerCaches();
        com.projectzero.npc.schedule.NpcFooting.clearServerCaches();
    }
}
