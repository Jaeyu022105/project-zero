package com.projectzero.land;

import com.projectzero.ProjectZero;
import com.projectzero.land.build.BuildSiteService;
import com.projectzero.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Runs the survey and the building sites, and keeps strangers' hands, monsters and blasts off land somebody owns. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LandEvents {
    private LandEvents() {}

    private static final Map<UUID, Integer> STANDING_ON = new HashMap<>();

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level)) return;
        LandService.tick(level);
        BuildSiteService.tick(level);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer p) || p.tickCount % 10 != 3) return;
        BuildSiteService.showHeld(p);
        Plot here = LandData.get(p.serverLevel()).plotAt(p.blockPosition());
        Integer was = STANDING_ON.get(p.getUUID());
        int now = here == null ? 0 : here.id;
        if (was != null && was == now) return;
        STANDING_ON.put(p.getUUID(), now);
        if (here != null) p.displayClientMessage(describe(here), true);
    }

    static Component describe(Plot p) {
        return p.owner == null
                ? Component.translatable("land.projectzero.here.sale", LandService.name(p), p.price).withStyle(ChatFormatting.YELLOW)
                : Component.translatable("land.projectzero.here.owned", LandService.name(p), p.ownerName).withStyle(ChatFormatting.AQUA);
    }

    private static boolean barred(Player player, ServerLevel level, BlockPos pos) {
        if (LandService.mayUse(player, level, pos)) return false;
        Plot p = LandData.get(level).plotAt(pos);
        player.displayClientMessage(Component.translatable("land.projectzero.barred", p == null ? "" : p.ownerName).withStyle(ChatFormatting.RED), true);
        return true;
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (event.getState().is(ModBlocks.BUILDERS_CRATE.get()) && BuildSiteService.atCrate(level, event.getPos()) != null) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(Component.translatable("land.projectzero.crate_stays"), true);
        } else if (barred(event.getPlayer(), level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof Player p) {
            if (barred(p, level, event.getPos())) event.setCanceled(true);
        } else if (event.getEntity() != null && owned(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    /** Doors, chests, buttons and the like of somebody else. Waypoint stones and the stakes stay open to all. */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var s = level.getBlockState(event.getPos());
        if (s.is(ModBlocks.WAYPOINT_STONE.get()) || s.is(ModBlocks.PLOT_STAKE.get()) || s.is(ModBlocks.BUILDERS_CRATE.get())) return;
        if (LandService.mayUse(event.getEntity(), level, event.getPos())) return;
        // food may still be eaten and a bow drawn
        event.setUseBlock(Event.Result.DENY);
        if (event.getItemStack().getItem() instanceof net.minecraft.world.item.BlockItem || event.getItemStack().getItem() instanceof net.minecraft.world.item.BucketItem
                || event.getItemStack().is(net.minecraft.world.item.Items.FLINT_AND_STEEL) || event.getItemStack().is(net.minecraft.world.item.Items.FIRE_CHARGE)) {
            event.setUseItem(Event.Result.DENY);
        }
        if (event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND && event.getItemStack().isEmpty()) barred(event.getEntity(), level, event.getPos());
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getTarget() instanceof net.minecraft.world.phys.BlockHitResult hit)) return;
        if (barred(event.getEntity(), level, hit.getBlockPos()) || barred(event.getEntity(), level, hit.getBlockPos().relative(hit.getDirection()))) event.setCanceled(true);
    }

    private static boolean owned(ServerLevel level, BlockPos pos) {
        Plot p = LandData.get(level).plotAt(pos);
        return p != null && p.owner != null;
    }

    @SubscribeEvent
    public static void onBlast(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) event.getAffectedBlocks().removeIf(p -> owned(level, p));
    }

    @SubscribeEvent
    public static void onGriefing(EntityMobGriefingEvent event) {
        if (event.getEntity() != null && event.getEntity().level() instanceof ServerLevel level
                && !(event.getEntity() instanceof net.minecraft.world.entity.npc.Villager) && owned(level, event.getEntity().blockPosition())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STANDING_ON.remove(event.getEntity().getUUID());
        if (event.getEntity() instanceof ServerPlayer p) BuildSiteService.forget(p);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STANDING_ON.clear();
        LandService.clear();
        BuildSiteService.clear();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) { LandCommands.register(event.getDispatcher()); }
}
