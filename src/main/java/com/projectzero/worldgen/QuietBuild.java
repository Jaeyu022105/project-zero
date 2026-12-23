package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Supplier;

/**
 * Building over land that already exists (the first town, its track, a tower) without littering it. Grass, flowers and
 * the like that lose their ground pop off and drop themselves, whatever flags the block is set with, and a new world
 * started with some 180 seeds and saplings lying about the first town (owner playtest 2026-12-23). Whatever falls
 * while a build runs never enters the world.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class QuietBuild {
    private QuietBuild() {}

    /** Builds running on this thread (they can nest: a town builds its training yard). */
    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    public static <T> T run(Supplier<T> build) {
        int[] depth = DEPTH.get();
        depth[0]++;
        try {
            return build.get();
        } finally {
            depth[0]--;
        }
    }

    public static void run(Runnable build) {
        run(() -> {
            build.run();
            return null;
        });
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof ItemEntity) && !(event.getEntity() instanceof ExperienceOrb)) return;
        if (DEPTH.get()[0] > 0) event.setCanceled(true);
    }
}
