package com.projectzero.mobs.rootwalker;

import com.projectzero.ProjectZero;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Wakes sleeping {@link RootwalkerEntity} guardians whenever a player cuts logs within
 * {@link RootwalkerRules#LOG_CUT_WAKE_RADIUS} blocks (DESIGN-DOCUMENT.md §22f).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RootwalkerEvents {
    private RootwalkerEvents() {}

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sLevel)) return;
        if (!event.getState().is(BlockTags.LOGS)) return;
        Player player = event.getPlayer();
        if (player == null || player.isCreative() || player.isSpectator()) return;

        BlockPos pos = event.getPos();
        AABB scan = new AABB(pos).inflate(RootwalkerRules.LOG_CUT_WAKE_RADIUS);
        List<RootwalkerEntity> walkers = sLevel.getEntitiesOfClass(RootwalkerEntity.class, scan,
                w -> w.isAlive() && !w.isAwake());
        for (RootwalkerEntity walker : walkers) {
            walker.wake(player);
        }
    }
}
