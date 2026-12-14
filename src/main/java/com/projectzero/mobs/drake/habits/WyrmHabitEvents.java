package com.projectzero.mobs.drake.habits;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.WyrmRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Triggers {@link WyrmHabit#STARTLE} on nearby idle wyrms when loud events occur
 * (explosions, lightning strikes, or rung bells within {@value WyrmRules#STARTLE_RADIUS} blocks).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WyrmHabitEvents {
    private WyrmHabitEvents() {}

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel sl) {
            BlockPos pos = BlockPos.containing(event.getExplosion().center());
            startleNearby(sl, pos);
        }
    }

    @SubscribeEvent
    public static void onLightning(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel sl && event.getEntity() instanceof LightningBolt bolt) {
            startleNearby(sl, bolt.blockPosition());
        }
    }

    @SubscribeEvent
    public static void onBellRing(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel sl
                && sl.getBlockState(event.getPos()).getBlock() instanceof BellBlock) {
            startleNearby(sl, event.getPos());
        }
    }

    private static void startleNearby(ServerLevel level, BlockPos pos) {
        AABB box = new AABB(pos).inflate(WyrmRules.STARTLE_RADIUS);
        for (AbstractWyrmEntity wyrm : level.getEntitiesOfClass(AbstractWyrmEntity.class, box, AbstractWyrmEntity::isAlive)) {
            wyrm.triggerStartle(pos);
        }
    }
}
