package com.projectzero.rite;

import com.projectzero.ProjectZero;
import com.projectzero.den.mob.TallybackEntity;
import com.projectzero.den.shade.Shades;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;

/** Counts what a Monarch does towards the Daily Rite, and keeps its clock. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RiteEvents {
    private RiteEvents() {}

    /** Logs and ores somebody set down lately: breaking them again gathers nothing. */
    private static final LinkedHashSet<Long> PLACED = new LinkedHashSet<>();
    private static final int PLACED_MAX = 2048;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        boolean second = event.getServer().getTickCount() % 20 == 0;
        for (ServerPlayer p : List.copyOf(event.getServer().getPlayerList().getPlayers())) {
            RiteService.tick(p);
            if (second) RiteService.second(p);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) RiteService.died(p);
        if (event.getEntity().level().isClientSide || !(event.getEntity() instanceof Enemy) || event.getEntity() instanceof TallybackEntity) return;
        ServerPlayer by = behind(event.getSource().getEntity());
        if (by != null) RiteService.fought(by);
    }

    /** The player who struck, or whose shade or pet did. */
    private static @Nullable ServerPlayer behind(@Nullable Entity e) {
        if (e == null) return null;
        if (e instanceof ServerPlayer p) return p;
        ServerPlayer lord = Shades.owner(e);
        return lord != null ? lord : e instanceof OwnableEntity o && o.getOwner() instanceof ServerPlayer p ? p : null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer) || !counts(event.getPlacedBlock())) return;
        PLACED.add(event.getPos().asLong());
        if (PLACED.size() > PLACED_MAX) PLACED.remove(PLACED.iterator().next());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        BlockPos pos = event.getPos();
        if (event.getPlayer() instanceof ServerPlayer p && counts(event.getState()) && !PLACED.remove(pos.asLong())) RiteService.gathered(p);
    }

    private static boolean counts(BlockState s) {
        return s.is(Tags.Blocks.ORES) || s.is(BlockTags.LOGS) || s.is(ModBlocks.MANA_CRYSTAL.get())
                || s.getBlock() instanceof CropBlock crop && crop.isMaxAge(s) || s.getBlock() instanceof NetherWartBlock && s.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) { if (event.getEntity() instanceof ServerPlayer p) RiteService.joined(p); }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && RiteService.returnDrops(p, event.getDrops())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { if (event.getEntity() instanceof ServerPlayer p) RiteService.left(p); }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) { RiteService.clear(); PLACED.clear(); }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) { RiteCommands.register(event.getDispatcher()); }
}
