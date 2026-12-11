package com.projectzero.instance;

import com.projectzero.ProjectZero;
import com.projectzero.towers.TowerService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge bus event handlers implementing the layered instance protection rules
 * (DESIGN-DOCUMENT.md §14): break guard, build-height cap, explosion filtering, mob griefing block,
 * fluid containment, ender pearl / chorus fruit blocking, safety net tick, and audit command.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class InstanceProtectionEvents {
    private InstanceProtectionEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        InstanceAuditCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        InstanceProtectionService.clearRuntimeState();
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            InstanceProtectionService.onPlayerLeaveVisit(sp.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            InstanceProtectionService.onPlayerLeaveVisit(sp.getUUID());
        }
    }

    /** Break guard: in instance dimensions, survival/adventure players may break only their own placed blocks + #instance_breakable. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!InstanceProtectionService.isInstanceDimension(level.dimension())) return;

        ServerPlayer player = event.getPlayer() instanceof ServerPlayer sp ? sp : null;
        BlockPos pos = event.getPos();
        if (!InstanceProtectionService.canPlayerBreak(level, player, pos)) {
            event.setCanceled(true);
            if (player != null) {
                InstanceProtectionService.notifyBreakBlocked(player);
            }
            return;
        }
        InstanceSavedData.get(level).unmarkPlayerPlaced(pos);
    }

    /** Tracks player-placed blocks in instance dimensions and enforces bounds / red-world build-height cap. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!InstanceProtectionService.isInstanceDimension(level.dimension())) return;

        BlockPos pos = event.getPos();
        Entity placer = event.getEntity();
        if (placer instanceof ServerPlayer sp) {
            if (!sp.isCreative() && !sp.hasPermissions(2)) {
                InstanceSavedData.InstanceBounds bounds = InstanceProtectionService.resolveBounds(
                        level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sp);
                if (bounds != null) {
                    if (pos.getY() > bounds.buildHeightCap()) {
                        event.setCanceled(true);
                        sp.displayClientMessage(
                                Component.translatable("message.projectzero.instance.height_capped")
                                        .withStyle(ChatFormatting.GRAY), true);
                        return;
                    }
                    if (!bounds.contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0.0)) {
                        event.setCanceled(true);
                        return;
                    }
                }
            }
            InstanceSavedData.get(level).markPlayerPlaced(pos);
        }
    }

    /** Protects instance terrain, walls, ruins, and Thornkeep from TNT/creeper/wither/boss explosions. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        boolean inInstance = InstanceProtectionService.isInstanceDimension(level.dimension());
        event.getAffectedBlocks().removeIf(pos -> {
            BlockState state = level.getBlockState(pos);
            if (InstanceProtectionService.isUnbreakableSkin(state)) return true;
            if (inInstance) {
                if (!InstanceProtectionService.canExplosionDestroy(level, pos)) {
                    return true;
                }
                InstanceSavedData.get(level).unmarkPlayerPlaced(pos);
                return false;
            }
            return TowerService.isInsideTowerProtection(level, pos);
        });
    }

    /** Blocks Endermen, Withers, Ravagers, and our own mobs from griefing blocks in instances and floor towers. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMobGriefing(EntityMobGriefingEvent event) {
        Entity entity = event.getEntity();
        if (entity == null || !(entity.level() instanceof ServerLevel level)) return;
        if (InstanceProtectionService.isInstanceDimension(level.dimension())) {
            event.setResult(Event.Result.DENY);
            return;
        }
        if (TowerService.isInsideTowerProtection(level, entity.blockPosition())) {
            event.setResult(Event.Result.DENY);
        }
    }

    /** Prevents fluids from forming or escaping outside an instance's sealed bounds. */
    @SubscribeEvent
    public static void onFluidPlaceBlock(BlockEvent.FluidPlaceBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!InstanceProtectionService.isInstanceDimension(level.dimension())) return;
        BlockPos pos = event.getPos();
        InstanceSavedData.InstanceBounds bounds = InstanceProtectionService.resolveBounds(
                level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, null);
        if (bounds != null && !bounds.contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, -0.5)) {
            event.setNewState(event.getOriginalState());
        }
    }

    /** Blocks Ender Pearls from landing outside instance bounds or passing through unbreakable walls/seals. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEnderPearl(EntityTeleportEvent.EnderPearl event) {
        ServerPlayer player = event.getPlayer();
        if (player == null || !(player.level() instanceof ServerLevel level)) return;
        if (InstanceProtectionService.shouldBlockTeleport(level, player,
                event.getTargetX(), event.getTargetY(), event.getTargetZ())) {
            event.setCanceled(true);
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.translatable("message.projectzero.instance.teleport_blocked")
                            .withStyle(ChatFormatting.GRAY));
        }
    }

    /** Blocks Chorus Fruit from teleporting outside instance bounds or across room seals. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onChorusFruit(EntityTeleportEvent.ChorusFruit event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        if (InstanceProtectionService.shouldBlockTeleport(level, event.getEntity(),
                event.getTargetX(), event.getTargetY(), event.getTargetZ())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer sp) {
                SystemNotices.system(sp, NoticeType.WARNING,
                        Component.translatable("message.projectzero.instance.teleport_blocked")
                                .withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /** Safety net, last-safe-floor tracking, and elytra/flying-mount boundary containment. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player instanceof ServerPlayer sp) {
            InstanceProtectionService.tickPlayer(sp);
        }
    }
}
